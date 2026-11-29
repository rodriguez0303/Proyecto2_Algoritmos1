package convitec.persistencia;

import convitec.estructuras.ListaEnlazada;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Reserva;
import convitec.modelo.Sede;
import convitec.modelo.Venta;
import convitec.pedidos.GestorPedidos;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

// Pruebas del paquete convitec.persistencia (sin JUnit, con main propio).
// Cada prueba usa una carpeta temporal nueva, así no deja basura en el proyecto.
// Se prueba:
    //  - formato (escape de '|', '\' y saltos de línea),
    //  - guardar/cargar inventario, pedidos, reservas y ventas,
    //  - archivos dañados o cortados (no se cargan datos parciales),
    //  - escritura segura (si falla, el archivo anterior queda intacto),
    //  - reconstrucción completa de una sede con GestorArchivos,
    //  - que al reiniciar no haya doble venta ni se pierdan reservas.
public class PersistenciaTest {

    private static int pasadas = 0;
    private static int fallidas = 0;

    ////////////////////

    public static void main(String[] args) throws Exception {

        System.out.println("=== Pruebas de Persistencia ===");

        probarFormato();
        probarInventario();
        probarInventarioCorrupto();
        probarEscrituraSegura();
        probarPedidos();
        probarReservas();
        probarVentas();
        probarGestorArchivosCompleto();
        probarGestorArchivosValidaciones();
        probarDosSedesMismaCarpeta();

        System.out.println("\nResultado: " + pasadas + " pasadas, " + fallidas + " fallidas.");
        if (fallidas > 0) {
            System.exit(1);
        }
    }

    ////////////////////

    private static void probarFormato() {
        System.out.println("\n-- Formato --");

        String raro = "A|B\\C\nD\rE";
        String linea = FormatoArchivo.unir("X", raro, "", "fin");
        verificar("la línea no tiene saltos reales", linea.indexOf('\n') < 0 && linea.indexOf('\r') < 0);

        String[] campos = FormatoArchivo.dividir(linea);
        verificar("4 campos", campos.length == 4);
        verificar("campo con | \\ y saltos se recupera", raro.equals(campos[1]));
        verificar("campo vacío se recupera", "".equals(campos[2]));
        lanza("escape incompleto", ArchivoCorruptoException.class,
            () -> FormatoArchivo.dividir("A|B\\"));
    }

    ////////////////////

    private static void probarInventario() throws IOException {
        System.out.println("\n-- PersistenciaInventario --");

        Path carpeta = Files.createTempDirectory("convitec-inv");
        PersistenciaInventario p = new PersistenciaInventario(carpeta.resolve("inventario.txt"));

        verificar("no existe al inicio", !p.existeArchivo());
        verificar("cargar sin archivo da inventario vacío", p.cargar().getCantidadProductos() == 0);

        Inventario inv = new Inventario();
        inv.registrarProducto(new ExistenciaProducto("LECHE-1L", 50));
        inv.registrarProducto(new ExistenciaProducto("PAN|INT", 20));   // código con '|'
        inv.registrarProducto(new ExistenciaProducto("CAFE", 0));
        inv.reservarProducto("LECHE-1L", 8);

        p.guardar(inv);
        verificar("existe después de guardar", p.existeArchivo());
        verificar("no queda .tmp", !Files.exists(FormatoArchivo.rutaTemporal(p.getArchivoInventario())));

        Inventario c = p.cargar();
        verificar("3 productos", c.getCantidadProductos() == 3);
        verificar("total LECHE 50", c.consultarCantidadTotal("LECHE-1L") == 50);
        verificar("reservada LECHE 8 (no se pierde la reserva)", c.consultarCantidadReservada("LECHE-1L") == 8);
        verificar("disponible LECHE 42", c.consultarDisponibles("LECHE-1L") == 42);
        verificar("código con | intacto", c.consultarCantidadTotal("PAN|INT") == 20);
        verificar("producto con 0 unidades", c.contieneProducto("CAFE") && c.consultarCantidadTotal("CAFE") == 0);

        // Un .tmp sobrante de una caída NO afecta la carga.
        Files.writeString(FormatoArchivo.rutaTemporal(p.getArchivoInventario()), "basura");
        verificar(".tmp sobrante se ignora", p.cargar().getCantidadProductos() == 3);

        verificar("eliminarArchivo true", p.eliminarArchivo());
        verificar("eliminarArchivo borra .tmp", !Files.exists(FormatoArchivo.rutaTemporal(p.getArchivoInventario())));
        verificar("eliminarArchivo false si no existe", !p.eliminarArchivo());
        lanza("ruta null", IllegalArgumentException.class, () -> new PersistenciaInventario((Path) null));
        lanza("inventario null", IllegalArgumentException.class, () -> p.guardar(null));
    }

    ////////////////////

    private static void probarInventarioCorrupto() throws IOException {
        System.out.println("\n-- Inventario dañado --");

        Path carpeta = Files.createTempDirectory("convitec-inv-mal");
        Path archivo = carpeta.resolve("inventario.txt");
        PersistenciaInventario p = new PersistenciaInventario(archivo);

        escribir(archivo, "CONVITEC|INVENTARIO|1\nP|A|5|0\n");                // sin FIN (cortado)
        lanza("sin FIN", ArchivoCorruptoException.class, p::cargar);

        escribir(archivo, "CONVITEC|INVENTARIO|1\nP|A|5|0\nFIN|2\n");         // conteo distinto
        lanza("FIN con conteo distinto", ArchivoCorruptoException.class, p::cargar);

        escribir(archivo, "CONVITEC|PEDIDOS|1\nFIN|0\n");                     // otro tipo
        lanza("encabezado de otro tipo", ArchivoCorruptoException.class, p::cargar);

        escribir(archivo, "CONVITEC|INVENTARIO|1\nP|A|5|9\nFIN|1\n");         // reservada > total
        lanza("reservada mayor que total", ArchivoCorruptoException.class, p::cargar);

        escribir(archivo, "CONVITEC|INVENTARIO|1\nP|A|5|0\nP|A|3|0\nFIN|2\n"); // repetido
        lanza("producto repetido", ArchivoCorruptoException.class, p::cargar);

        escribir(archivo, "CONVITEC|INVENTARIO|1\nP|A|cinco|0\nFIN|1\n");     // número inválido
        lanza("número inválido", ArchivoCorruptoException.class, p::cargar);

        escribir(archivo, "CONVITEC|INVENTARIO|1\nP|A|5\nFIN|1\n");           // faltan campos
        lanza("faltan campos", ArchivoCorruptoException.class, p::cargar);

        escribir(archivo, "CONVITEC|INVENTARIO|1\nFIN|0\nP|A|5|0\n");         // datos tras FIN
        lanza("datos después de FIN", ArchivoCorruptoException.class, p::cargar);

        escribir(archivo, "");                                               // vacío
        lanza("archivo vacío", ArchivoCorruptoException.class, p::cargar);
    }

    ////////////////////

    private static void probarEscrituraSegura() throws IOException {
        System.out.println("\n-- Escritura segura --");

        Path carpeta = Files.createTempDirectory("convitec-seguro");
        Path archivo = carpeta.resolve("inventario.txt");
        PersistenciaInventario p = new PersistenciaInventario(archivo);

        Inventario inv = new Inventario();
        inv.registrarProducto(new ExistenciaProducto("A", 10));
        p.guardar(inv);
        String antes = Files.readString(archivo);

        // Se fuerza un error de escritura: el .tmp es una CARPETA, así que no se
            // puede abrir como archivo. El guardado debe fallar sin tocar el real.
        Files.createDirectory(FormatoArchivo.rutaTemporal(archivo));
        inv.registrarProducto(new ExistenciaProducto("B", 99));
        lanza("error de escritura se informa", java.io.UncheckedIOException.class, () -> p.guardar(inv));
        verificar("archivo anterior intacto", antes.equals(Files.readString(archivo)));
        verificar("se sigue pudiendo cargar el anterior", p.cargar().getCantidadProductos() == 1);
        Files.deleteIfExists(FormatoArchivo.rutaTemporal(archivo));

        p.guardar(inv);
        verificar("después de corregir, guarda el nuevo", p.cargar().getCantidadProductos() == 2);

        // Crea carpetas intermedias que no existen.
        PersistenciaInventario profundo = new PersistenciaInventario(carpeta.resolve("a/b/c/inv.txt"));
        profundo.guardar(inv);
        verificar("crea carpetas faltantes", profundo.existeArchivo());
    }

    ////////////////////

    private static void probarPedidos() throws IOException {
        System.out.println("\n-- Pedidos --");

        PersistenciaPedidosVentas p = nuevaPersistencia("convitec-ped");
        verificar("cargar sin archivo da lista vacía", p.cargarPedidos().estaVacia());

        LocalDateTime fecha = LocalDateTime.of(2026, 11, 28, 10, 15, 30, 123456789);
        EstadoPedido[] estados = EstadoPedido.values();
        ListaEnlazada<Pedido> lista = new ListaEnlazada<>();

        for (int i = 0; i < estados.length; i++) {
            ListaEnlazada<DetallePedido> det = new ListaEnlazada<>();
            det.agregar(new DetallePedido("LECHE-1L", 3, new BigDecimal("950.50")));
            det.agregar(new DetallePedido("PAN", 1, new BigDecimal("1250.00")));
            lista.agregar(Pedido.restaurar("P-" + i, "San José | Centro\nPiso 2", fecha.plusDays(i), estados[i], det));
        }
        // Pedido pendiente sin productos (válido).
        lista.agregar(Pedido.restaurar("P-VACIO", "Limón", fecha, EstadoPedido.PENDIENTE, new ListaEnlazada<>()));

        p.guardarPedidos(lista);
        ListaEnlazada<Pedido> c = p.cargarPedidos();

        verificar("misma cantidad de pedidos", c.tamaño() == lista.tamaño());
        boolean iguales = true;
        for (int i = 0; i < estados.length; i++) {
            Pedido o = lista.obtener(i);
            Pedido r = c.obtener(i);
            iguales &= o.getId().equals(r.getId())
                && o.getDestino().equals(r.getDestino())
                && o.getFechaCreacion().equals(r.getFechaCreacion())
                && o.getEstado() == r.getEstado()
                && r.getCantidadDetalles() == 2
                && r.getDetalle(0).getPrecioUnitario().equals(new BigDecimal("950.50"))
                && r.getDetalle(1).getPrecioUnitario().equals(new BigDecimal("1250.00"))
                && o.getTotal().equals(r.getTotal());
        }
        verificar("id, destino raro, fecha (nanos), estado y detalles iguales", iguales);
        verificar("BigDecimal conserva la escala (1250.00)", c.obtener(0).getDetalle(1).getPrecioUnitario().scale() == 2);
        verificar("pedido vacío restaurado", c.obtener(estados.length).getCantidadDetalles() == 0);

        Path a = p.getArchivoPedidos();
        escribir(a, "CONVITEC|PEDIDOS|1\nPED|P|SJ|2026-11-28T10:00|CONFIRMADO|2\nDET|A|1|5\nFIN|2\n");
        lanza("faltan líneas DET", ArchivoCorruptoException.class, p::cargarPedidos);
        escribir(a, "CONVITEC|PEDIDOS|1\nPED|P|SJ|ayer|PENDIENTE|0\nFIN|1\n");
        lanza("fecha inválida", ArchivoCorruptoException.class, p::cargarPedidos);
        escribir(a, "CONVITEC|PEDIDOS|1\nPED|P|SJ|2026-11-28T10:00|PERDIDO|0\nFIN|1\n");
        lanza("estado inválido", ArchivoCorruptoException.class, p::cargarPedidos);
        escribir(a, "CONVITEC|PEDIDOS|1\nPED|P|SJ|2026-11-28T10:00|CONFIRMADO|0\nFIN|1\n");
        lanza("confirmado sin productos", ArchivoCorruptoException.class, p::cargarPedidos);
        escribir(a, "CONVITEC|PEDIDOS|1\nPED|P|SJ|2026-11-28T10:00|PENDIENTE|0\nPED|P|SJ|2026-11-28T10:00|PENDIENTE|0\nFIN|2\n");
        lanza("pedido repetido", ArchivoCorruptoException.class, p::cargarPedidos);
        escribir(a, "CONVITEC|PEDIDOS|1\nPED|P|SJ|2026-11-28T10:00|PENDIENTE|1\nDET|A|1|-5\nFIN|2\n");
        lanza("precio negativo", ArchivoCorruptoException.class, p::cargarPedidos);
    }

    ////////////////////

    private static void probarReservas() throws IOException {
        System.out.println("\n-- Reservas --");

        PersistenciaPedidosVentas p = nuevaPersistencia("convitec-res");
        ListaEnlazada<Reserva> lista = new ListaEnlazada<>();

        Reserva pendiente = new Reserva("R1", "P1", "A", "SJ", "SJ", 2);
        Reserva confirmada = new Reserva("R2", "P1", "B", "SJ", "SJ", 3);
        confirmada.confirmar();
        Reserva consumida = new Reserva("R3", "P2", "A", "SJ", "LIM", 1);
        consumida.confirmar();
        consumida.consumir();
        Reserva cancelada = new Reserva("R4", "P3", "C", "SJ", "SJ", 4);
        cancelada.cancelar();
        lista.agregar(pendiente);
        lista.agregar(confirmada);
        lista.agregar(consumida);
        lista.agregar(cancelada);

        p.guardarReservas(lista);
        ListaEnlazada<Reserva> c = p.cargarReservas();

        verificar("4 reservas", c.tamaño() == 4);
        boolean ok = true;
        for (int i = 0; i < 4; i++) {
            Reserva o = lista.obtener(i);
            Reserva r = c.obtener(i);
            ok &= o.getId().equals(r.getId()) && o.getIdPedido().equals(r.getIdPedido())
                && o.getCodigoProducto().equals(r.getCodigoProducto())
                && o.getSedeOrigen().equals(r.getSedeOrigen()) && o.getSedeDestino().equals(r.getSedeDestino())
                && o.getCantidad() == r.getCantidad() && o.getEstado() == r.getEstado();
        }
        verificar("datos y estados (PENDIENTE/CONFIRMADA/CONSUMIDA/CANCELADA) iguales", ok);

        escribir(p.getArchivoReservas(), "CONVITEC|RESERVAS|1\nRES|R|P|A|SJ|SJ|0|CONFIRMADA\nFIN|1\n");
        lanza("cantidad 0", ArchivoCorruptoException.class, p::cargarReservas);
        escribir(p.getArchivoReservas(), "CONVITEC|RESERVAS|1\nRES|R|P|A|SJ|SJ|1|RARA\nFIN|1\n");
        lanza("estado de reserva inválido", ArchivoCorruptoException.class, p::cargarReservas);
    }

    ////////////////////

    private static void probarVentas() throws IOException {
        System.out.println("\n-- Ventas --");

        PersistenciaPedidosVentas p = nuevaPersistencia("convitec-ven");
        LocalDateTime fecha = LocalDateTime.of(2026, 11, 20, 8, 0);

        ListaEnlazada<DetallePedido> det = new ListaEnlazada<>();
        det.agregar(new DetallePedido("A", 2, new BigDecimal("1250.25")));
        det.agregar(new DetallePedido("B", 1, new BigDecimal("0.50")));
        ListaEnlazada<Venta> lista = new ListaEnlazada<>();
        lista.agregar(Venta.restaurar("V-1", "P-1", "SJ", fecha, det));
        lista.agregar(Venta.restaurar("V-2", "P-2", "SJ", fecha.plusHours(1), det));

        p.guardarVentas(lista);
        ListaEnlazada<Venta> c = p.cargarVentas();

        verificar("2 ventas", c.tamaño() == 2);
        Venta v = c.obtener(0);
        verificar("id, pedido y sede", "V-1".equals(v.getId()) && "P-1".equals(v.getIdPedido()) && "SJ".equals(v.getCodigoSede()));
        verificar("fecha original (no now())", fecha.equals(v.getFecha()));
        verificar("total exacto 2501.00", v.getTotal().compareTo(new BigDecimal("2501.00")) == 0);
        verificar("detalles copiados", v.getCantidadDetalles() == 2 && "B".equals(v.getDetalle(1).getCodigoProducto()));

        Path a = p.getArchivoVentas();
        escribir(a, "CONVITEC|VENTAS|1\nVEN|V|P|SJ|2026-11-28T10:00|999|1\nDET|A|1|5\nFIN|2\n");
        lanza("total que no coincide", ArchivoCorruptoException.class, p::cargarVentas);
        escribir(a, "CONVITEC|VENTAS|1\nVEN|V1|P|SJ|2026-11-28T10:00|5|1\nDET|A|1|5\n"
            + "VEN|V2|P|SJ|2026-11-28T10:00|5|1\nDET|A|1|5\nFIN|4\n");
        lanza("dos ventas del mismo pedido", ArchivoCorruptoException.class, p::cargarVentas);
        escribir(a, "CONVITEC|VENTAS|1\nVEN|V1|P|SJ|2026-11-28T10:00|0|0\nFIN|1\n");
        lanza("venta sin productos", ArchivoCorruptoException.class, p::cargarVentas);
        lanza("restaurar fecha null", IllegalArgumentException.class,
            () -> Venta.restaurar("V", "P", "SJ", null, det));
    }

    ////////////////////

    // Escenario completo: una sede trabaja, se guarda, "se apaga" y se
        // reconstruye en objetos nuevos. Luego se sigue operando normalmente.
    private static void probarGestorArchivosCompleto() throws IOException {
        System.out.println("\n-- GestorArchivos: guardar, reiniciar y seguir operando --");

        String base = Files.createTempDirectory("convitec-sede").toString();

        // ---- Primera ejecución ----
        Sede sede = crearSede("SJ");
        GestorPedidos gestor = new GestorPedidos(sede);
        GestorArchivos archivos = new GestorArchivos(base, sede, gestor);

        verificar("primer arranque: cargarTodo devuelve false", !archivos.cargarTodo());

        Pedido p1 = pedido("P1", "A", 5, "B", 2);   // quedará CONFIRMADO
        Pedido p2 = pedido("P2", "A", 3);           // quedará ENTREGADO (venta V1)
        Pedido p3 = pedido("P3", "B", 1);           // quedará CANCELADO
        Pedido p4 = pedido("P4", "C", 1);           // quedará PENDIENTE
        Pedido p5 = pedido("P5", "C", 4);           // quedará EN_ENTREGA
        gestor.registrarPedido(p1);
        gestor.registrarPedido(p2);
        gestor.registrarPedido(p3);
        gestor.registrarPedido(p4);
        gestor.registrarPedido(p5);
        gestor.confirmarPedido("P1");
        gestor.confirmarPedido("P2");
        gestor.iniciarEntrega("P2");
        boolean vendio = gestor.completarEntrega("P2", "V1");
        gestor.confirmarPedido("P3");
        gestor.cancelarPedido("P3");
        gestor.confirmarPedido("P5");
        gestor.iniciarEntrega("P5");

        verificar("preparación: venta V1 registrada", vendio && gestor.getCantidadVentas() == 1);

        Inventario inv = sede.getInventario();
        int totalA = inv.consultarCantidadTotal("A");
        int resA = inv.consultarCantidadReservada("A");
        int resB = inv.consultarCantidadReservada("B");
        int resC = inv.consultarCantidadReservada("C");

        archivos.guardarTodo();
        verificar("se crearon los 4 archivos", archivos.hayDatosGuardados()
            && Files.exists(archivos.getCarpetaSede().resolve(GestorArchivos.ARCHIVO_VENTAS))
            && Files.exists(archivos.getCarpetaSede().resolve(GestorArchivos.ARCHIVO_RESERVAS)));

        // Un .tmp sobrante de una "caída" se limpia al iniciar.
        Path tmp = FormatoArchivo.rutaTemporal(archivos.getCarpetaSede().resolve(GestorArchivos.ARCHIVO_PEDIDOS));
        Files.writeString(tmp, "medio archivo...");

        // ---- Reinicio: objetos nuevos, mismos archivos ----
        Sede sede2 = new Sede("SJ", "San José");
        GestorPedidos gestor2 = new GestorPedidos(sede2);
        GestorArchivos archivos2 = new GestorArchivos(base, sede2, gestor2);

        verificar("cargarTodo devuelve true", archivos2.cargarTodo());
        verificar(".tmp sobrante eliminado", !Files.exists(tmp));

        Inventario inv2 = sede2.getInventario();
        verificar("inventario: mismos productos", inv2.getCantidadProductos() == 3);
        verificar("inventario: total A igual", inv2.consultarCantidadTotal("A") == totalA);
        verificar("reservas del inventario iguales (A, B, C)",
            inv2.consultarCantidadReservada("A") == resA
            && inv2.consultarCantidadReservada("B") == resB
            && inv2.consultarCantidadReservada("C") == resC);
        verificar("5 pedidos", gestor2.getCantidadPedidos() == 5);
        verificar("estados restaurados",
            gestor2.buscarPedido("P1").getEstado() == EstadoPedido.CONFIRMADO
            && gestor2.buscarPedido("P2").getEstado() == EstadoPedido.ENTREGADO
            && gestor2.buscarPedido("P3").getEstado() == EstadoPedido.CANCELADO
            && gestor2.buscarPedido("P4").getEstado() == EstadoPedido.PENDIENTE
            && gestor2.buscarPedido("P5").getEstado() == EstadoPedido.EN_ENTREGA);
        verificar("fecha del pedido conservada",
            p1.getFechaCreacion().equals(gestor2.buscarPedido("P1").getFechaCreacion()));
        verificar("reservas restauradas", gestor2.obtenerReservas().tamaño() == gestor.obtenerReservas().tamaño());
        verificar("1 venta restaurada", gestor2.getCantidadVentas() == 1 && gestor2.buscarVenta("V1") != null);
        verificar("fecha de venta conservada",
            gestor.buscarVenta("V1").getFecha().equals(gestor2.buscarVenta("V1").getFecha()));

        // ---- Seguir operando después del reinicio ----
        verificar("NO hay doble venta: P2 no se puede entregar otra vez", !gestor2.completarEntrega("P2", "V9"));
        verificar("NO se reutiliza el id V1", !gestor2.completarEntrega("P5", "V1"));
        verificar("P5 (en entrega antes del reinicio) se completa", gestor2.completarEntrega("P5", "V2"));
        verificar("ahora hay 2 ventas", gestor2.getCantidadVentas() == 2);
        verificar("se descontó C del inventario", inv2.consultarCantidadTotal("C") == 6
            && inv2.consultarCantidadReservada("C") == 0);
        verificar("cancelar P1 restaurado libera sus reservas", gestor2.cancelarPedido("P1")
            && inv2.consultarCantidadReservada("A") == 0 && inv2.consultarCantidadReservada("B") == 0);
        verificar("P4 pendiente se puede confirmar", gestor2.confirmarPedido("P4"));
        verificar("se pueden registrar pedidos nuevos", gestor2.registrarPedido(pedido("P6", "A", 1)));
        verificar("no se registra un id restaurado", !gestor2.registrarPedido(pedido("P1", "A", 1)));

        // Se guarda otra vez y se vuelve a reconstruir (segunda vuelta).
        archivos2.guardarTodo();
        Sede sede3 = new Sede("SJ", "San José");
        GestorPedidos gestor3 = new GestorPedidos(sede3);
        new GestorArchivos(base, sede3, gestor3).cargarTodo();
        verificar("segunda vuelta: 6 pedidos y 2 ventas",
            gestor3.getCantidadPedidos() == 6 && gestor3.getCantidadVentas() == 2);
        verificar("segunda vuelta: reserva de P4 conservada",
            sede3.getInventario().consultarCantidadReservada("C") == 1);

        // Métodos individuales del UML.
        Sede sede4 = new Sede("SJ", "San José");
        GestorPedidos gestor4 = new GestorPedidos(sede4);
        GestorArchivos archivos4 = new GestorArchivos(base, sede4, gestor4);
        archivos4.cargarInventario();
        archivos4.cargarPedidos();
        archivos4.cargarVentas();
        verificar("métodos individuales cargan lo mismo",
            gestor4.getCantidadPedidos() == 6 && gestor4.getCantidadVentas() == 2
            && sede4.getInventario().getCantidadProductos() == 3);
        archivos4.guardarInventario();
        archivos4.guardarPedidos();
        archivos4.guardarVentas();
        verificar("métodos individuales guardan", archivos4.hayDatosGuardados());

        verificar("eliminarTodo", archivos4.eliminarTodo() && !archivos4.hayDatosGuardados());
    }

    ////////////////////

    private static void probarGestorArchivosValidaciones() throws IOException {
        System.out.println("\n-- GestorArchivos: validaciones --");

        String base = Files.createTempDirectory("convitec-val").toString();
        Sede sj = crearSede("SJ");
        GestorPedidos gSj = new GestorPedidos(sj);

        lanza("ruta vacía", IllegalArgumentException.class, () -> new GestorArchivos(" ", sj, gSj));
        lanza("sede null", IllegalArgumentException.class, () -> new GestorArchivos(base, null, gSj));
        lanza("gestor de otra sede", IllegalArgumentException.class,
            () -> new GestorArchivos(base, sj, new GestorPedidos(new Sede("LIM", "Limón"))));

        GestorArchivos a = new GestorArchivos(base, sj, gSj);
        a.guardarTodo();

        // Cargar sobre una sede que ya tiene productos no se permite.
        Sede llena = crearSede("SJ");
        lanza("cargar sobre inventario con datos", IllegalStateException.class,
            () -> new GestorArchivos(base, llena, new GestorPedidos(llena)).cargarInventario());

        // Cargar pedidos dos veces en el mismo gestor no se permite.
        Sede s2 = new Sede("SJ", "San José");
        GestorPedidos g2 = new GestorPedidos(s2);
        g2.registrarPedido(pedido("X", "A", 1));
        lanza("restaurar sobre gestor con pedidos", IllegalStateException.class,
            () -> new GestorArchivos(base, s2, g2).cargarPedidos());

        // Reserva confirmada que el inventario no respalda -> se detecta.
        Path carpeta = a.getCarpetaSede();
        escribir(carpeta.resolve(GestorArchivos.ARCHIVO_PEDIDOS),
            "CONVITEC|PEDIDOS|1\nPED|P1|SJ|2026-11-28T10:00|CONFIRMADO|1\nDET|A|5|100\nFIN|2\n");
        escribir(carpeta.resolve(GestorArchivos.ARCHIVO_RESERVAS),
            "CONVITEC|RESERVAS|1\nRES|R1|P1|A|SJ|SJ|5|CONFIRMADA\nFIN|1\n");
        Sede s3 = new Sede("SJ", "San José");
        lanza("reserva perdida en inventario", ArchivoCorruptoException.class,
            () -> new GestorArchivos(base, s3, new GestorPedidos(s3)).cargarTodo());

        // Reserva de un pedido que no existe.
        escribir(carpeta.resolve(GestorArchivos.ARCHIVO_RESERVAS),
            "CONVITEC|RESERVAS|1\nRES|R1|NADIE|A|SJ|SJ|5|CANCELADA\nFIN|1\n");
        Sede s4 = new Sede("SJ", "San José");
        lanza("reserva sin pedido", IllegalArgumentException.class,
            () -> new GestorArchivos(base, s4, new GestorPedidos(s4)).cargarTodo());

        // Venta de un pedido que no existe.
        escribir(carpeta.resolve(GestorArchivos.ARCHIVO_RESERVAS), "CONVITEC|RESERVAS|1\nFIN|0\n");
        escribir(carpeta.resolve(GestorArchivos.ARCHIVO_VENTAS),
            "CONVITEC|VENTAS|1\nVEN|V1|NADIE|SJ|2026-11-28T10:00|5|1\nDET|A|1|5\nFIN|2\n");
        Sede s5 = new Sede("SJ", "San José");
        lanza("venta sin pedido", IllegalArgumentException.class,
            () -> new GestorArchivos(base, s5, new GestorPedidos(s5)).cargarTodo());
    }

    ////////////////////

    private static void probarDosSedesMismaCarpeta() throws IOException {
        System.out.println("\n-- Dos sedes en la misma ruta base --");

        String base = Files.createTempDirectory("convitec-dos").toString();
        Sede sj = crearSede("SJ");
        Sede lim = new Sede("LIM", "Limón");
        lim.getInventario().registrarProducto(new ExistenciaProducto("Z", 7));

        GestorArchivos aSj = new GestorArchivos(base, sj, new GestorPedidos(sj));
        GestorArchivos aLim = new GestorArchivos(base, lim, new GestorPedidos(lim));
        aSj.guardarTodo();
        aLim.guardarTodo();

        verificar("carpetas distintas", !aSj.getCarpetaSede().equals(aLim.getCarpetaSede()));

        Sede lim2 = new Sede("LIM", "Limón");
        new GestorArchivos(base, lim2, new GestorPedidos(lim2)).cargarTodo();
        verificar("LIM no recibe productos de SJ",
            lim2.getInventario().getCantidadProductos() == 1 && lim2.getInventario().contieneProducto("Z"));

        Sede rara = new Sede("San José/Centro", "Rara");
        GestorArchivos aRara = new GestorArchivos(base, rara, new GestorPedidos(rara));
        verificar("código con '/' y espacio -> carpeta segura",
            aRara.getCarpetaSede().getFileName().toString().equals("San_Jose_Centro"));
    }

    ////////////////////
    // AUXILIARES
    ////////////////////

    private static Sede crearSede(String codigo) {
        Sede sede = new Sede(codigo, "Sede " + codigo);
        sede.getInventario().registrarProducto(new ExistenciaProducto("A", 20));
        sede.getInventario().registrarProducto(new ExistenciaProducto("B", 10));
        sede.getInventario().registrarProducto(new ExistenciaProducto("C", 10));
        return sede;
    }

    // Crea un pedido con pares (código, cantidad). Precio fijo 1000.50.
    private static Pedido pedido(String id, Object... pares) {
        Pedido p = new Pedido(id, "San José");
        for (int i = 0; i < pares.length; i += 2) {
            p.agregarDetalle(new DetallePedido((String) pares[i], (Integer) pares[i + 1], new BigDecimal("1000.50")));
        }
        return p;
    }

    private static PersistenciaPedidosVentas nuevaPersistencia(String prefijo) throws IOException {
        Path c = Files.createTempDirectory(prefijo);
        return new PersistenciaPedidosVentas(c.resolve("pedidos.txt"), c.resolve("ventas.txt"), c.resolve("reservas.txt"));
    }

    private static void escribir(Path archivo, String texto) throws IOException {
        Files.writeString(archivo, texto, StandardCharsets.UTF_8);
    }

    private interface Accion {
        void ejecutar() throws Exception;
    }

    private static void verificar(String nombre, boolean condicion) {
        if (condicion) {
            pasadas++;
            System.out.println("  [OK]    " + nombre);
        } else {
            fallidas++;
            System.out.println("  [FALLA] " + nombre);
        }
    }

    private static void lanza(String nombre, Class<? extends Throwable> esperada, Accion accion) {
        try {
            accion.ejecutar();
            verificar(nombre + " (debía lanzar " + esperada.getSimpleName() + ")", false);
        } catch (Throwable t) {
            boolean ok = esperada.isInstance(t);
            verificar(nombre + (ok ? "" : " (lanzó " + t + ")"), ok);
        }
    }
}
