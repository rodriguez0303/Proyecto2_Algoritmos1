package convitec.persistencia;

import convitec.estructuras.ListaEnlazada;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;
import convitec.modelo.Pedido;
import convitec.modelo.Reserva;
import convitec.modelo.Sede;
import convitec.modelo.Venta;
import convitec.pedidos.GestorPedidos;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.text.Normalizer;
import convitec.estructuras.ArbolAVL;
import convitec.modelo.Producto;
import java.math.BigDecimal;

// Fachada de persistencia de UNA sede. Es la única clase que el resto del
// sistema (Main, ServicioWeb) necesita conocer para guardar o reconstruir.
//
// Estructura de carpetas (archivos locales por sede, sin base de datos):
//      <rutaBase>/<codigoSede>/inventario.txt
//      <rutaBase>/<codigoSede>/pedidos.txt
//      <rutaBase>/<codigoSede>/reservas.txt
//      <rutaBase>/<codigoSede>/ventas.txt
// Así, aunque dos sedes corran en la misma computadora, cada una tiene sus
// propios archivos y no se pisan.
//
// DECISIÓN DE DISEÑO: los métodos del UML son void y sin parámetros
// (guardarInventario(), cargarPedidos(), ...). Para que funcionen, el gestor
// necesita saber QUÉ inventario y QUÉ pedidos guardar. Se evaluaron dos opciones:
//   A) Pasar el objeto en cada llamada: guardarInventario(Inventario).
//      Cambia las firmas del UML y obliga a todos los que llaman a tener
//      la referencia a mano.
//   B) Recibir la Sede y el GestorPedidos UNA vez en el constructor
//      (inyección por constructor). Se respeta el UML tal cual y queda claro
//      que un GestorArchivos pertenece a una sola sede.
// Se eligió B.
//
// ¿Por qué cargarInventario() COPIA los datos en vez de reemplazar el objeto?
// Sede crea su propio Inventario en el constructor y no tiene setter.
// InventarioGlobal y GestorPedidos ya guardaron una referencia a ESE objeto,
// así que reemplazarlo dejaría a esas clases apuntando a un inventario viejo.
// Copiar los productos al inventario existente mantiene todas las referencias.
public class GestorArchivos {

    // Manifiesto de transacción durable: recupera los cuatro archivos si una
    // interrupción ocurre entre sus reemplazos individuales.
    private static final String SNAPSHOT_PENDIENTE = ".convitec-snapshot-pendiente";
    private static final String SNAPSHOT_TIPO = "SNAPSHOT_SEDE";

    ////////////////////

    // Nombres de los archivos dentro de la carpeta de la sede.
    public static final String ARCHIVO_INVENTARIO = "inventario.txt";
    public static final String ARCHIVO_PEDIDOS = "pedidos.txt";
    public static final String ARCHIVO_RESERVAS = "reservas.txt";
    public static final String ARCHIVO_VENTAS = "ventas.txt";

    // Define el nombre del archivo utilizado para guardar
        // y recuperar el catalogo de productos de cada sede.
    public static final String ARCHIVO_CATALOGO = "catalogo.txt";

    // Atributos del UML.
    private final Path rutaBase;
    private final PersistenciaInventario persistenciaInv;
    private final PersistenciaPedidosVentas persistenciaPedVen;

    // Dueños de los datos de la sede (decisión B).
    private final Sede sede;
    private final GestorPedidos gestorPedidos;

    // Carpeta propia de la sede: <rutaBase>/<codigoSede>.
    private final Path carpetaSede;

    ////////////////////

    // Crea el gestor de archivos de una sede.
    // rutaBase: carpeta general de datos, por ejemplo "datos".
    public GestorArchivos(String rutaBase, Sede sede, GestorPedidos gestorPedidos) {

        if (rutaBase == null || rutaBase.isBlank()) {
            throw new IllegalArgumentException("La ruta base no puede estar vacía");
        }
        if (sede == null || gestorPedidos == null) {
            throw new IllegalArgumentException("La sede y el gestor de pedidos son obligatorios");
        }

        // El gestor de pedidos debe ser de la misma sede (evita mezclar datos).
        if (!sede.getCodigo().trim().equals(gestorPedidos.getCodigoSedeLocal().trim())) {
            throw new IllegalArgumentException("El gestor de pedidos pertenece a otra sede");
        }

        this.rutaBase = Path.of(rutaBase.trim());
        this.sede = sede;
        this.gestorPedidos = gestorPedidos;
        this.carpetaSede = this.rutaBase.resolve(nombreCarpeta(sede.getCodigo()));

        this.persistenciaInv = new PersistenciaInventario(carpetaSede.resolve(ARCHIVO_INVENTARIO));
        this.persistenciaPedVen = new PersistenciaPedidosVentas(
                carpetaSede.resolve(ARCHIVO_PEDIDOS),
                carpetaSede.resolve(ARCHIVO_VENTAS),
                carpetaSede.resolve(ARCHIVO_RESERVAS)
        );
    }

    ////////////////////
    // INVENTARIO
    ////////////////////

    // Guarda el inventario de la sede.
    // Se bloquea el inventario mientras se lee para tomar una "foto" coherente.
    public void guardarInventario() {
        Inventario inventario = sede.getInventario();
        synchronized (inventario) {
            persistenciaInv.guardar(inventario);
        }
    }

    // Reconstruye el inventario de la sede a partir de su archivo.
    // Debe llamarse al iniciar, cuando el inventario todavía está vacío.
    // Si todavía no hay archivo (primer arranque) no hace nada: se conserva el
    // inventario inicial que la sede ya tenga registrado.
    public void cargarInventario() {

        if (!persistenciaInv.existeArchivo()) {
            return;
        }

        Inventario destino = sede.getInventario();
        Inventario cargado = persistenciaInv.cargar(); // valida todo antes de tocar la sede

        synchronized (destino) {

            if (destino.getCantidadProductos() > 0) {
                throw new IllegalStateException(
                        "El inventario de la sede ya tiene productos; cargue antes de registrar datos");
            }

            String[] codigos = cargado.obtenerCodigos();
            for (int i = 0; i < codigos.length; i++) {
                String c = codigos[i];
                destino.registrarProducto(new ExistenciaProducto(
                        c, cargado.consultarCantidadTotal(c)));
                int reservada = cargado.consultarCantidadReservada(c);
                if (reservada > 0) {
                    destino.reservarProducto(c, reservada);
                }
            }
        }
    }

    ////////////////////
    // PEDIDOS (+ RESERVAS)
    ////////////////////

    // Guarda los pedidos y sus reservas. Se guardan juntos porque una reserva
    // sin su pedido (o al revés) dejaría un estado inconsistente.
    public void guardarPedidos() {
        ListaEnlazada<Pedido> pedidos;
        ListaEnlazada<Reserva> reservas;

        // Se toma la foto dentro del candado del gestor: así ningún pedido
        // cambia de estado entre la copia de pedidos y la de reservas.
        synchronized (gestorPedidos) {
            pedidos = gestorPedidos.obtenerPedidos();
            reservas = gestorPedidos.obtenerReservas();
        }

        String textoPedidos = persistenciaPedVen.serializarPedidos(pedidos);
        String textoReservas = persistenciaPedVen.serializarReservas(reservas);

        Path[] destinos = {persistenciaPedVen.getArchivoReservas(), persistenciaPedVen.getArchivoPedidos()};
        String[] contenidos = {textoReservas, textoPedidos};
        escribirTodoONada(destinos, contenidos);
    }

    // Reconstruye pedidos y reservas y los entrega al GestorPedidos.
    // Sin archivos (primer arranque) no hace nada.
    public void cargarPedidos() {
        if (!persistenciaPedVen.existeArchivoPedidos() && !persistenciaPedVen.existeArchivoReservas()) {
            return;
        }
        ListaEnlazada<Pedido> pedidos = persistenciaPedVen.cargarPedidos();
        ListaEnlazada<Reserva> reservas = persistenciaPedVen.cargarReservas();
        gestorPedidos.restaurarPedidos(pedidos, reservas);
    }

    ////////////////////
    // VENTAS
    ////////////////////

    public void guardarVentas() {
        persistenciaPedVen.guardarVentas(gestorPedidos.obtenerVentas());
    }

    // Reconstruye el historial de ventas. Debe ir DESPUÉS de cargarPedidos(),
    // porque GestorPedidos verifica que cada venta tenga su pedido.
    public void cargarVentas() {
        if (!persistenciaPedVen.existeArchivoVentas()) {
            return;
        }
        gestorPedidos.restaurarVentas(persistenciaPedVen.cargarVentas());
    }

    ////////////////////
    // CATALOGO DE PRODUCTOS
    ////////////////////

    // Guarda el catalogo de productos de la sede.
    public synchronized void guardarCatalogo(ArbolAVL<Producto> catalogo) {

        // Se verifica que el catalogo exista.
        if (catalogo == null) {
            throw new IllegalArgumentException("El catalogo no puede ser null");
        }

        //Se obtiene la ruta del archivo de la sede.
        Path archivoCatalogo = carpetaSede.resolve(ARCHIVO_CATALOGO);

        //Se obtienen los productos ordenados por codigo.
        ListaEnlazada<Producto> productos = catalogo.enOrden();

        //Se crea un arreglo para almacenar los registros.
        String[] lineas = new String[productos.tamaño()];

        //Se recorren los productos del catalogo.
        for (int i = 0; i < productos.tamaño(); i++) {

            Producto producto = productos.obtener(i);

            //Se almacenan los atributos de cada producto.
            lineas[i] = FormatoArchivo.unir(
                    "P",
                    producto.getCodigo(),
                    producto.getNombre(),
                    producto.getDescripcion(),
                    producto.getCategoria(),
                    producto.getPrecio().toString()
            );
        }

        //Se genera el contenido completo del archivo.
        String contenido = FormatoArchivo.armarContenido(
                "CATALOGO", lineas, lineas.length);

        //Se guarda el archivo
        try {

            FormatoArchivo.escribirSeguro(archivoCatalogo, contenido);

        } catch (IOException e) {

            throw new UncheckedIOException("No se pudo guardar el catalogo de la sede "
                            + sede.getCodigo(), e);
        }
    }

    // Carga el listado de productos almacenados en el archivo catalogo.txt
    public void cargarCatalogo(ArbolAVL<Producto> catalogo) {

        //Se verifica que el catalogo exista.
        if (catalogo == null) {
            throw new IllegalArgumentException("El catalogo no puede ser null");
        }

        //Se obtiene la ruta del archivo de la sede.
        Path archivoCatalogo = carpetaSede.resolve(ARCHIVO_CATALOGO);

        //Si el archivo no existe, se conserva el catalogo actual.
        if (Files.notExists(archivoCatalogo)) {
            return;
        }

        // Se verifica que el arbol AVL este vacio en memoria
            // antes de cargar los productos almacenados en el archivo,
                // para evitar duplicados o mezclar informacion existente.
        if (!catalogo.estaVacio()) {
            throw new IllegalStateException("El catalogo de la sede ya contiene productos");
        }

        //Se crea un arreglo para recuperar los registros.
        String[] lineas;

        //Se lee y valida la estructura del archivo.
        try {

            lineas = FormatoArchivo.leerValidado(
                    archivoCatalogo, "CATALOGO");

        } catch (IOException e) {

            throw new UncheckedIOException(
                    "No se pudo cargar el catalogo de la sede "
                            + sede.getCodigo(), e);
        }

        //Se crea un arbol temporal para validar los productos
            //antes de modificar el catalogo original.
        ArbolAVL<Producto> catalogoTemporal = new ArbolAVL<>();

        //Se recorren los registros recuperados.
        for (int i = 0; i < lineas.length; i++) {

            //Se separan y validan los campos del registro.
            String[] campos = FormatoArchivo.dividir(lineas[i]);

            FormatoArchivo.exigirCampos(campos, 6, lineas[i]);

            // Se verifica que el primer campo del registro sea "P",
                // identificador utilizado para los productos en el archivo catalogo.txt.
            if (!"P".equals(campos[0])) {

                throw new ArchivoCorruptoException(
                        "Registro desconocido en el catalogo: " + lineas[i]);
            }

            Producto producto;

            //Se reconstruye el producto con sus atributos.
            try {

                producto = new Producto(
                        campos[1],// Codigo del producto.
                        campos[2], // Nombre del producto.
                        campos[3], // Descripcion del producto.
                        campos[4], // Categoria del producto.
                        new BigDecimal(campos[5]) // Precio del producto.
                );

            } catch (IllegalArgumentException e) {

                throw new ArchivoCorruptoException(
                        "Producto invalido en el catalogo: " + lineas[i], e);
            }

            //Se inserta el producto en el arbol temporal.
            // Si el codigo esta repetido, se rechaza el archivo.
            if (!catalogoTemporal.insertar(producto)) {

                throw new ArchivoCorruptoException(
                        "Producto repetido en el catalogo: "
                                + producto.getCodigo());
            }
        }

        //Se obtienen los productos previamente validados.
        ListaEnlazada<Producto> productos =
                catalogoTemporal.enOrden();

        //Se incorporan los productos al catalogo original.
        for (int i = 0; i < productos.tamaño(); i++) {

            catalogo.insertar(productos.obtener(i));
        }
    }
    ////////////////////
    // OPERACIONES COMPLETAS (las que conviene usar desde Main / ServicioWeb)
    ////////////////////

    /** Serializa catalogo y estado bajo un mismo candado de archivos. */
    public synchronized void guardarEstadoCompleto(ArbolAVL<Producto> catalogo) {
        guardarCatalogo(catalogo);
        guardarTodo();
    }

    // Guarda TODO el estado de la sede como una sola foto coherente.
    //  1) Con los candados del gestor y del inventario (mismo orden que usa
    //     GestorPedidos.completarEntrega, así no hay interbloqueo) se convierte
    //     todo a texto. Nadie puede vender ni reservar a mitad de la foto.
    //  2) Se escriben los 4 archivos .tmp. Si alguno falla, se borran todos los
    //     .tmp y los archivos reales quedan como estaban (todo o nada).
    //  3) Se reemplazan los reales. Ventas va PRIMERO: si el programa se cae
    //     justo después, al reiniciar ya existe la venta y GestorPedidos no deja
    //     registrar otra para el mismo pedido (no hay doble venta).
    public synchronized void guardarTodo() {

        String tVentas, tReservas, tPedidos, tInventario;
        Inventario inventario = sede.getInventario();

        synchronized (gestorPedidos) {
            synchronized (inventario) {
                tVentas = persistenciaPedVen.serializarVentas(gestorPedidos.obtenerVentas());
                tReservas = persistenciaPedVen.serializarReservas(gestorPedidos.obtenerReservas());
                tPedidos = persistenciaPedVen.serializarPedidos(gestorPedidos.obtenerPedidos());
                tInventario = persistenciaInv.serializar(inventario);
            }
        }

        Path[] destinos = {
                persistenciaPedVen.getArchivoVentas(),
                persistenciaPedVen.getArchivoReservas(),
                persistenciaPedVen.getArchivoPedidos(),
                persistenciaInv.getArchivoInventario()
        };
        String[] contenidos = {tVentas, tReservas, tPedidos, tInventario};

        // Confirmar una generación de guardado ANTES de reemplazar sus cuatro
        // archivos reales. El manifiesto se elimina únicamente después del éxito.
        Path manifiesto = carpetaSede.resolve(SNAPSHOT_PENDIENTE);
        String[] copias = new String[contenidos.length];
        for (int i = 0; i < contenidos.length; i++) {
            copias[i] = Base64.getEncoder().encodeToString(
                    contenidos[i].getBytes(StandardCharsets.UTF_8));
        }
        try {
            FormatoArchivo.escribirSeguro(manifiesto,
                    FormatoArchivo.armarContenido(SNAPSHOT_TIPO, copias, copias.length));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo preparar el guardado recuperable", e);
        }
        escribirTodoONada(destinos, contenidos);
        try {
            Files.deleteIfExists(manifiesto);
        } catch (IOException e) {
            throw new UncheckedIOException("Guardado aplicado, pero el manifiesto no pudo retirarse", e);
        }
    }

    /** Reaplica una generación completa después de un corte entre reemplazos. */
    public synchronized boolean recuperarSnapshotPendiente() {
        Path manifiesto = carpetaSede.resolve(SNAPSHOT_PENDIENTE);
        if (!Files.isRegularFile(manifiesto)) {
            return false;
        }
        String[] copias;
        try {
            copias = FormatoArchivo.leerValidado(manifiesto, SNAPSHOT_TIPO);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el manifiesto pendiente", e);
        }
        if (copias.length != 4) {
            throw new ArchivoCorruptoException("El manifiesto no contiene cuatro archivos");
        }
        String[] textos = new String[4];
        try {
            for (int i = 0; i < textos.length; i++) {
                textos[i] = new String(Base64.getDecoder().decode(copias[i]),
                        StandardCharsets.UTF_8);
            }
        } catch (IllegalArgumentException e) {
            throw new ArchivoCorruptoException("El manifiesto de guardado está dañado");
        }
        Path[] destinos = {
                persistenciaPedVen.getArchivoVentas(),
                persistenciaPedVen.getArchivoReservas(),
                persistenciaPedVen.getArchivoPedidos(),
                persistenciaInv.getArchivoInventario()
        };
        escribirTodoONada(destinos, textos);
        try {
            Files.deleteIfExists(manifiesto);
        } catch (IOException e) {
            throw new UncheckedIOException("Recuperación aplicada, pero manifiesto no pudo borrarse", e);
        }
        return true;
    }

    // Reconstrucción al iniciar la sede (requisito del enunciado).
    // Orden obligatorio: inventario -> pedidos/reservas -> ventas.
    // Al final se verifica que el inventario tenga reservadas al menos las
    // unidades de las reservas confirmadas; si no, alguna reserva se perdió.
    // Devuelve true si había datos guardados, false si es el primer arranque.
    public boolean cargarTodo() {

        recuperarSnapshotPendiente();
        limpiarTemporales();
        boolean habiaDatos = hayDatosGuardados();

        cargarInventario();
        cargarPedidos();
        cargarVentas();

        verificarReservas();
        return habiaDatos;
    }

    // Indica si la sede tiene algún archivo guardado.
    public boolean hayDatosGuardados() {
        return persistenciaInv.existeArchivo()
                || persistenciaPedVen.existeArchivoPedidos()
                || persistenciaPedVen.existeArchivoReservas()
                || persistenciaPedVen.existeArchivoVentas();
    }

    // Borra todos los archivos de la sede (para pruebas o reinicio total).
    public boolean eliminarTodo() {
        boolean a = persistenciaInv.eliminarArchivo();
        boolean b = persistenciaPedVen.eliminarArchivos();
        return a || b;
    }

    ////////////////////
    // AUXILIARES
    ////////////////////

    // Escribe varios archivos con la regla "todo o nada" en la fase de escritura.
    private void escribirTodoONada(Path[] destinos, String[] contenidos) {

        Path[] temporales = new Path[destinos.length];

        // Fase 1: todos los temporales.
        try {
            for (int i = 0; i < destinos.length; i++) {
                temporales[i] = FormatoArchivo.escribirTemporal(destinos[i], contenidos[i]);
            }
        } catch (IOException e) {
            borrarTemporales(temporales);
            throw new UncheckedIOException(
                    "No se pudo guardar la sede " + sede.getCodigo() + "; los archivos anteriores se conservan", e);
        }

        // Fase 2: reemplazos (cada uno es atómico).
        try {
            for (int i = 0; i < destinos.length; i++) {
                FormatoArchivo.reemplazar(temporales[i], destinos[i]);
                temporales[i] = null;
            }
        } catch (IOException e) {
            borrarTemporales(temporales);
            throw new UncheckedIOException("Error al reemplazar los archivos de la sede " + sede.getCodigo(), e);
        }
    }

    private static void borrarTemporales(Path[] temporales) {
        for (int i = 0; i < temporales.length; i++) {
            if (temporales[i] != null) {
                try {
                    Files.deleteIfExists(temporales[i]);
                } catch (IOException ignorada) {
                    // si no se puede borrar, se ignora al cargar igualmente
                }
            }
        }
    }

    // Borra .tmp que hayan quedado de una caída anterior. Nunca se cargan,
    // porque pueden estar incompletos.
    private void limpiarTemporales() {
        Path[] reales = {
                persistenciaInv.getArchivoInventario(),
                persistenciaPedVen.getArchivoPedidos(),
                persistenciaPedVen.getArchivoReservas(),
                persistenciaPedVen.getArchivoVentas()
        };
        for (int i = 0; i < reales.length; i++) {
            try {
                Files.deleteIfExists(FormatoArchivo.rutaTemporal(reales[i]));
            } catch (IOException ignorada) {
                // no impide arrancar
            }
        }
    }

    // Comprueba que no se perdieron reservas: por cada producto, las unidades
    // reservadas en el inventario deben cubrir las reservas CONFIRMADAS.
    // (Pueden ser más, porque InventarioGlobal reserva para otras sedes sin
    // crear un objeto Reserva en este gestor.)
    private void verificarReservas() {

        Inventario inventario = sede.getInventario();
        ListaEnlazada<Reserva> reservas = gestorPedidos.obtenerReservas();
        String[] codigos = inventario.obtenerCodigos();

        for (int i = 0; i < codigos.length; i++) {
            long confirmadas = 0;
            for (int j = 0; j < reservas.tamaño(); j++) {
                Reserva r = reservas.obtener(j);
                if (r.getEstado() == Reserva.EstadoReserva.CONFIRMADA
                        && r.getCodigoProducto().equals(codigos[i])) {
                    confirmadas += r.getCantidad();
                }
            }
            if (confirmadas > inventario.consultarCantidadReservada(codigos[i])) {
                throw new ArchivoCorruptoException("Reservas inconsistentes para " + codigos[i]
                        + ": hay " + confirmadas + " confirmadas y el inventario solo reserva "
                        + inventario.consultarCantidadReservada(codigos[i]));
            }
        }

        // Una reserva confirmada de un producto que no existe también es error.
        for (int j = 0; j < reservas.tamaño(); j++) {
            Reserva r = reservas.obtener(j);
            if (r.getEstado() == Reserva.EstadoReserva.CONFIRMADA
                    && !inventario.contieneProducto(r.getCodigoProducto())) {
                throw new ArchivoCorruptoException("Reserva de producto inexistente: " + r.getId());
            }
        }
    }

    // Convierte el código de sede en un nombre de carpeta seguro:
    // quita tildes ("José" -> "Jose") y cambia por '_' todo lo que no sea
    // letra/dígito ASCII, '-' o '_' (evita '/', '\', ':' y espacios, que dan
    // problemas en Windows, y tildes, que dependen de la codificación del SO).
    private static String nombreCarpeta(String codigo) {
        String sinTildes = Normalizer.normalize(codigo.trim(), Normalizer.Form.NFD);
        StringBuilder sb = new StringBuilder(sinTildes.length());
        for (int i = 0; i < sinTildes.length(); i++) {
            char c = sinTildes.charAt(i);
            if (Character.getType(c) == Character.NON_SPACING_MARK) {
                continue; // la tilde separada por NFD se descarta
            }
            boolean seguro = (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '-' || c == '_';
            sb.append(seguro ? c : '_');
        }
        return sb.toString();
    }

    ////////////////////

    public Path getRutaBase() {
        return rutaBase;
    }

    public Path getCarpetaSede() {
        return carpetaSede;
    }

    public PersistenciaInventario getPersistenciaInv() {
        return persistenciaInv;
    }

    public PersistenciaPedidosVentas getPersistenciaPedVen() {
        return persistenciaPedVen;
    }
}
