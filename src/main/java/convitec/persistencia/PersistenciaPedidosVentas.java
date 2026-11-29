package convitec.persistencia;

import convitec.estructuras.ListaEnlazada;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Reserva;
import convitec.modelo.Venta;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

// Clase encargada de guardar y reconstruir los pedidos, las reservas y las
// ventas de una sede en archivos de texto locales.
// Todas las colecciones son ListaEnlazada (estructura propia del equipo).
//
// pedidos.txt                                     ventas.txt
//   CONVITEC|PEDIDOS|1                              CONVITEC|VENTAS|1
//   PED|P-1|San José|2026-11-28T10:15|CONFIRMADO|2  VEN|V-1|P-2|SJ|2026-11-28T11:00|2500.00|1
//   DET|LECHE-1L|3|950.00                           DET|PAN-INT|2|1250.00
//   DET|PAN-INT|1|1250.00                           FIN|2
//   FIN|3
//
// reservas.txt
//   CONVITEC|RESERVAS|1
//   RES|RES-P-1-1|P-1|LECHE-1L|SJ|SJ|3|CONFIRMADA
//   FIN|1
//
// Decisiones:
//  * Las reservas van en un archivo propio (no estaba en el UML). Se agregó
//    porque el acuerdo 3/7 exige no perder reservas al reiniciar y la firma
//    guardarPedidos(ListaEnlazada<Pedido>) no las recibe.
//  * La venta guarda SUS PROPIOS detalles y su total: es un registro histórico
//    independiente del pedido. Al cargar se recalcula el total y se compara con
//    el guardado; si no coincide el archivo se considera corrupto.
//  * El dinero se guarda con BigDecimal.toPlainString() (ej. "1250.50") para
//    no perder decimales ni usar notación científica (contrato: BigDecimal).
public class PersistenciaPedidosVentas {

    ////////////////////

    static final String TIPO_PEDIDOS = "PEDIDOS";
    static final String TIPO_RESERVAS = "RESERVAS";
    static final String TIPO_VENTAS = "VENTAS";

    private static final String MARCA_PEDIDO = "PED";
    private static final String MARCA_DETALLE = "DET";
    private static final String MARCA_RESERVA = "RES";
    private static final String MARCA_VENTA = "VEN";

    // Atributos del UML (+ archivoReservas).
    private final Path archivoPedidos;
    private final Path archivoVentas;
    private final Path archivoReservas;

    ////////////////////

    public PersistenciaPedidosVentas(Path archivoPedidos, Path archivoVentas, Path archivoReservas) {
        if (archivoPedidos == null || archivoVentas == null || archivoReservas == null) {
            throw new IllegalArgumentException("Las rutas de los archivos no pueden ser null");
        }
        this.archivoPedidos = archivoPedidos;
        this.archivoVentas = archivoVentas;
        this.archivoReservas = archivoReservas;
    }

    ////////////////////
    // PEDIDOS
    ////////////////////

    // Guarda todos los pedidos (con sus detalles) de forma segura.
    public void guardarPedidos(ListaEnlazada<Pedido> pedidos) {
        escribir(archivoPedidos, serializarPedidos(pedidos), "pedidos");
    }

    // Convierte la lista de pedidos a texto. Cada pedido ocupa 1 línea PED
    // más una línea DET por cada producto.
    // Complejidad: O(p · d) usando un índice; ListaEnlazada.obtener(i) es O(i),
    // por lo que el recorrido de la lista es O(p²) en el peor caso.
    String serializarPedidos(ListaEnlazada<Pedido> pedidos) {

        exigirLista(pedidos, "pedidos");

        // Se calcula primero cuántas líneas habrá para crear el arreglo exacto.
        int totalLineas = 0;
        for (int i = 0; i < pedidos.tamaño(); i++) {
            totalLineas += 1 + pedidos.obtener(i).getCantidadDetalles();
        }

        String[] lineas = new String[totalLineas];
        int k = 0;

        for (int i = 0; i < pedidos.tamaño(); i++) {
            Pedido p = pedidos.obtener(i);
            lineas[k++] = FormatoArchivo.unir(
                    MARCA_PEDIDO,
                    p.getId(),
                    p.getDestino(),
                    p.getFechaCreacion().toString(),
                    p.getEstado().name(),
                    String.valueOf(p.getCantidadDetalles())
            );
            for (int j = 0; j < p.getCantidadDetalles(); j++) {
                lineas[k++] = lineaDetalle(p.getDetalle(j));
            }
        }

        return FormatoArchivo.armarContenido(TIPO_PEDIDOS, lineas, k);
    }

    // Reconstruye los pedidos tal como estaban (mismo id, fecha y estado).
    // Si el archivo no existe devuelve una lista vacía.
    public ListaEnlazada<Pedido> cargarPedidos() {

        ListaEnlazada<Pedido> pedidos = new ListaEnlazada<>();
        String[] lineas = leer(archivoPedidos, TIPO_PEDIDOS, "pedidos");

        int i = 0;
        while (i < lineas.length) {

            String[] campos = FormatoArchivo.dividir(lineas[i]);
            FormatoArchivo.exigirCampos(campos, 6, lineas[i]);
            exigirMarca(campos, MARCA_PEDIDO, lineas[i]);

            String id = campos[1];
            String destino = campos[2];
            LocalDateTime fecha = leerFecha(campos[3]);
            EstadoPedido estado = leerEstadoPedido(campos[4]);
            int cantidadDetalles = FormatoArchivo.leerEntero(campos[5], "detalles de " + id);

            // Se leen exactamente 'cantidadDetalles' líneas DET.
            ListaEnlazada<DetallePedido> detalles = new ListaEnlazada<>();
            i = leerDetalles(lineas, i + 1, cantidadDetalles, detalles, id);

            // Pedido.restaurar (método agregado para la Etapa 3) crea el pedido
            // con la fecha y el estado originales sin repetir transiciones.
            try {
                pedidos.agregar(Pedido.restaurar(id, destino, fecha, estado, detalles));
            } catch (IllegalArgumentException | IllegalStateException e) {
                throw new ArchivoCorruptoException("Pedido inválido " + id + ": " + e.getMessage(), e);
            }
        }

        // Los ids deben ser únicos (GestorPedidos también lo verifica).
        for (int a = 0; a < pedidos.tamaño(); a++) {
            for (int b = a + 1; b < pedidos.tamaño(); b++) {
                if (pedidos.obtener(a).getId().equals(pedidos.obtener(b).getId())) {
                    throw new ArchivoCorruptoException("Pedido repetido: " + pedidos.obtener(a).getId());
                }
            }
        }

        return pedidos;
    }

    ////////////////////
    // RESERVAS
    ////////////////////

    public void guardarReservas(ListaEnlazada<Reserva> reservas) {
        escribir(archivoReservas, serializarReservas(reservas), "reservas");
    }

    String serializarReservas(ListaEnlazada<Reserva> reservas) {

        exigirLista(reservas, "reservas");
        String[] lineas = new String[reservas.tamaño()];

        for (int i = 0; i < reservas.tamaño(); i++) {
            Reserva r = reservas.obtener(i);
            lineas[i] = FormatoArchivo.unir(
                    MARCA_RESERVA,
                    r.getId(),
                    r.getIdPedido(),
                    r.getCodigoProducto(),
                    r.getSedeOrigen(),
                    r.getSedeDestino(),
                    String.valueOf(r.getCantidad()),
                    r.getEstado().name()
            );
        }

        return FormatoArchivo.armarContenido(TIPO_RESERVAS, lineas, lineas.length);
    }

    // Reconstruye las reservas. Reserva no necesita cambios: su estado se
    // recupera con sus propios métodos públicos, respetando sus reglas:
    //   PENDIENTE  -> (nada)
    //   CONFIRMADA -> confirmar()
    //   CONSUMIDA  -> confirmar() + consumir()
    //   CANCELADA  -> cancelar()
    public ListaEnlazada<Reserva> cargarReservas() {

        ListaEnlazada<Reserva> reservas = new ListaEnlazada<>();
        String[] lineas = leer(archivoReservas, TIPO_RESERVAS, "reservas");

        for (int i = 0; i < lineas.length; i++) {

            String[] c = FormatoArchivo.dividir(lineas[i]);
            FormatoArchivo.exigirCampos(c, 8, lineas[i]);
            exigirMarca(c, MARCA_RESERVA, lineas[i]);

            Reserva.EstadoReserva estado;
            try {
                estado = Reserva.EstadoReserva.valueOf(c[7]);
            } catch (IllegalArgumentException e) {
                throw new ArchivoCorruptoException("Estado de reserva inválido: " + c[7]);
            }

            try {
                Reserva r = new Reserva(c[1], c[2], c[3], c[4], c[5],
                        FormatoArchivo.leerEntero(c[6], "cantidad de reserva"));

                switch (estado) {
                    case PENDIENTE:
                        break;
                    case CONFIRMADA:
                        r.confirmar();
                        break;
                    case CONSUMIDA:
                        r.confirmar();
                        r.consumir();
                        break;
                    case CANCELADA:
                        r.cancelar();
                        break;
                }
                reservas.agregar(r);
            } catch (IllegalArgumentException | IllegalStateException e) {
                throw new ArchivoCorruptoException("Reserva inválida: " + lineas[i], e);
            }
        }

        return reservas;
    }

    ////////////////////
    // VENTAS
    ////////////////////

    public void guardarVentas(ListaEnlazada<Venta> ventas) {
        escribir(archivoVentas, serializarVentas(ventas), "ventas");
    }

    String serializarVentas(ListaEnlazada<Venta> ventas) {

        exigirLista(ventas, "ventas");

        int totalLineas = 0;
        for (int i = 0; i < ventas.tamaño(); i++) {
            totalLineas += 1 + ventas.obtener(i).getCantidadDetalles();
        }

        String[] lineas = new String[totalLineas];
        int k = 0;

        for (int i = 0; i < ventas.tamaño(); i++) {
            Venta v = ventas.obtener(i);
            lineas[k++] = FormatoArchivo.unir(
                    MARCA_VENTA,
                    v.getId(),
                    v.getIdPedido(),
                    v.getCodigoSede(),
                    v.getFecha().toString(),
                    v.getTotal().toPlainString(),
                    String.valueOf(v.getCantidadDetalles())
            );
            for (int j = 0; j < v.getCantidadDetalles(); j++) {
                lineas[k++] = lineaDetalle(v.getDetalle(j));
            }
        }

        return FormatoArchivo.armarContenido(TIPO_VENTAS, lineas, k);
    }

    // Reconstruye el historial de ventas. Se usa Venta.restaurar (agregado en
    // la Etapa 3) porque el constructor normal exige un Pedido ENTREGADO y
    // pone la fecha actual; al reiniciar se necesita la fecha original.
    // No se pueden duplicar ventas: se rechazan ids o pedidos repetidos.
    public ListaEnlazada<Venta> cargarVentas() {

        ListaEnlazada<Venta> ventas = new ListaEnlazada<>();
        String[] lineas = leer(archivoVentas, TIPO_VENTAS, "ventas");

        int i = 0;
        while (i < lineas.length) {

            String[] c = FormatoArchivo.dividir(lineas[i]);
            FormatoArchivo.exigirCampos(c, 7, lineas[i]);
            exigirMarca(c, MARCA_VENTA, lineas[i]);

            String id = c[1];
            BigDecimal totalGuardado = leerDinero(c[5]);
            int cantidadDetalles = FormatoArchivo.leerEntero(c[6], "detalles de " + id);

            ListaEnlazada<DetallePedido> detalles = new ListaEnlazada<>();
            i = leerDetalles(lineas, i + 1, cantidadDetalles, detalles, id);

            Venta venta;
            try {
                venta = Venta.restaurar(id, c[2], c[3], leerFecha(c[4]), detalles);
            } catch (IllegalArgumentException e) {
                throw new ArchivoCorruptoException("Venta inválida " + id + ": " + e.getMessage(), e);
            }

            // compareTo (no equals) para que 2500.0 y 2500.00 se consideren iguales.
            if (venta.getTotal().compareTo(totalGuardado) != 0) {
                throw new ArchivoCorruptoException("El total de la venta " + id
                        + " no coincide con sus detalles");
            }

            // Una venta por id y una venta por pedido (acuerdo 2: no duplicar).
            for (int j = 0; j < ventas.tamaño(); j++) {
                Venta otra = ventas.obtener(j);
                if (otra.getId().equals(venta.getId()) || otra.getIdPedido().equals(venta.getIdPedido())) {
                    throw new ArchivoCorruptoException("Venta duplicada: " + venta.getId());
                }
            }

            ventas.agregar(venta);
        }

        return ventas;
    }

    ////////////////////
    // ARCHIVOS
    ////////////////////

    public boolean existeArchivoPedidos() {
        return Files.isRegularFile(archivoPedidos);
    }

    public boolean existeArchivoVentas() {
        return Files.isRegularFile(archivoVentas);
    }

    public boolean existeArchivoReservas() {
        return Files.isRegularFile(archivoReservas);
    }

    // Borra los tres archivos (y sus .tmp). Devuelve true si borró alguno.
    public boolean eliminarArchivos() {
        boolean borrado = false;
        Path[] rutas = {archivoPedidos, archivoReservas, archivoVentas};
        for (int i = 0; i < rutas.length; i++) {
            try {
                Files.deleteIfExists(FormatoArchivo.rutaTemporal(rutas[i]));
                borrado |= Files.deleteIfExists(rutas[i]);
            } catch (IOException e) {
                // se sigue con los demás
            }
        }
        return borrado;
    }

    public Path getArchivoPedidos() {
        return archivoPedidos;
    }

    public Path getArchivoVentas() {
        return archivoVentas;
    }

    public Path getArchivoReservas() {
        return archivoReservas;
    }

    ////////////////////
    // AUXILIARES
    ////////////////////

    // Línea DET compartida por pedidos y ventas.
    private static String lineaDetalle(DetallePedido d) {
        return FormatoArchivo.unir(
                MARCA_DETALLE,
                d.getCodigoProducto(),
                String.valueOf(d.getCantidad()),
                d.getPrecioUnitario().toPlainString()
        );
    }

    // Lee 'cantidad' líneas DET a partir de 'inicio' y las agrega a 'destino'.
    // Devuelve el índice de la siguiente línea por leer.
    private static int leerDetalles(String[] lineas, int inicio, int cantidad,
                                    ListaEnlazada<DetallePedido> destino, String dueño) {

        if (cantidad < 0 || inicio + cantidad > lineas.length) {
            throw new ArchivoCorruptoException("Faltan detalles de " + dueño);
        }

        for (int k = inicio; k < inicio + cantidad; k++) {
            String[] c = FormatoArchivo.dividir(lineas[k]);
            FormatoArchivo.exigirCampos(c, 4, lineas[k]);
            exigirMarca(c, MARCA_DETALLE, lineas[k]);
            try {
                destino.agregar(new DetallePedido(c[1],
                        FormatoArchivo.leerEntero(c[2], "cantidad"), leerDinero(c[3])));
            } catch (IllegalArgumentException e) {
                throw new ArchivoCorruptoException("Detalle inválido de " + dueño + ": " + lineas[k], e);
            }
        }

        return inicio + cantidad;
    }

    private static void exigirMarca(String[] campos, String marca, String linea) {
        if (!marca.equals(campos[0])) {
            throw new ArchivoCorruptoException("Se esperaba una línea " + marca + ": " + linea);
        }
    }

    private static LocalDateTime leerFecha(String texto) {
        try {
            return LocalDateTime.parse(texto);
        } catch (DateTimeParseException e) {
            throw new ArchivoCorruptoException("Fecha inválida: " + texto, e);
        }
    }

    private static BigDecimal leerDinero(String texto) {
        try {
            return new BigDecimal(texto);
        } catch (NumberFormatException e) {
            throw new ArchivoCorruptoException("Monto inválido: " + texto, e);
        }
    }

    private static EstadoPedido leerEstadoPedido(String texto) {
        try {
            return EstadoPedido.valueOf(texto);
        } catch (IllegalArgumentException e) {
            throw new ArchivoCorruptoException("Estado de pedido inválido: " + texto);
        }
    }

    private static void exigirLista(ListaEnlazada<?> lista, String nombre) {
        if (lista == null) {
            throw new IllegalArgumentException("La lista de " + nombre + " no puede ser null");
        }
    }

    private static void escribir(Path ruta, String contenido, String nombre) {
        try {
            FormatoArchivo.escribirSeguro(ruta, contenido);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el archivo de " + nombre + " en " + ruta, e);
        }
    }

    // Lee un archivo; si no existe devuelve un arreglo vacío (primer arranque).
    private static String[] leer(Path ruta, String tipo, String nombre) {
        if (!Files.isRegularFile(ruta)) {
            return new String[0];
        }
        try {
            return FormatoArchivo.leerValidado(ruta, tipo);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo de " + nombre + " en " + ruta, e);
        }
    }
}
