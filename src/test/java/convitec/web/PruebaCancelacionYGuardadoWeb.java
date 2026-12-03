package convitec.web;

import convitec.estructuras.ArbolAVL;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.InventarioGlobal;
import convitec.mensajeria.GestorMensajeria;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Producto;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;
import convitec.persistencia.GestorArchivos;
import convitec.rutas.CargadorGrafoJSON;
import convitec.rutas.GrafoDistribucion;
import convitec.rutas.PlanificadorEntregas;
import convitec.ventas.EstadisticasVentas;
import convitec.ventas.GestorVentas;

import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Pruebas HTTP de:
 *  1. POST /api/pedidos/cancelar (cancelar pedidos y liberar reservas).
 *  2. Autoguardado estricto: si el guardado en disco falla, la web responde
 *     500 en lugar de confirmar la operación.
 *
 * No necesita RabbitMQ: usa el flujo local de ServicioWeb (sin coordinador).
 */
public class PruebaCancelacionYGuardadoWeb {
    private static int correctas;
    private static final HttpClient CLIENTE = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        probarCancelacion();
        probarGuardadoFallidoEnServidor();
        probarGuardadoFallidoEnServicio();
        System.out.println("PruebaCancelacionYGuardadoWeb: " + correctas
                + " verificaciones correctas, 0 fallidas.");
    }

    // ------------------------------------------------------------------
    // 1. CANCELACIÓN DE PEDIDOS
    // ------------------------------------------------------------------
    private static void probarCancelacion() throws Exception {
        Escenario e = new Escenario();
        AtomicInteger guardados = new AtomicInteger();
        ServidorWeb web = new ServidorWeb(0, "/", e.servicio);
        web.setAlModificarDatos(guardados::incrementAndGet);

        try (ServidorTemporal servidor = new ServidorTemporal(web)) {
            URI url = URI.create("http://127.0.0.1:" + servidor.puerto() + "/");

            verificar(post(url, "api/pedidos", pedido("P-C1", 3)).statusCode() == 201,
                    "Pedido P-C1 confirmado");
            verificar(e.sede.getInventario().consultarCantidadReservada("P001") == 3,
                    "P-C1 reserva 3 unidades");
            int guardadosAntes = guardados.get();

            HttpResponse<String> cancelado = post(url, "api/pedidos/cancelar", "id=P-C1");
            verificar(cancelado.statusCode() == 200
                    && cancelado.body().contains("PEDIDO CANCELADO"),
                    "Cancelar pedido confirmado responde 200");
            Pedido p1 = e.pedidos.buscarPedido("P-C1");
            verificar(p1.getEstado() == EstadoPedido.CANCELADO, "P-C1 queda CANCELADO");
            verificar(e.sede.getInventario().consultarCantidadReservada("P001") == 0,
                    "Las reservas de P-C1 se liberan");
            verificar(e.sede.getInventario().consultarCantidadTotal("P001") == 10,
                    "Las existencias totales no cambian al cancelar");
            verificar(guardados.get() == guardadosAntes + 1,
                    "La cancelación se guarda en disco antes de responder");
            verificar(e.planificador.generarRecorrido().estaVacia(),
                    "El pedido cancelado no aparece en los recorridos");
            verificar(!contieneIncidencia(e.planificador, "P-C1"),
                    "El pedido cancelado no deja incidencias en el planificador");

            HttpResponse<String> otraVez = post(url, "api/pedidos/cancelar", "id=P-C1");
            verificar(otraVez.statusCode() == 409 && otraVez.body().contains("CANCELADO"),
                    "Cancelar dos veces responde 409");
            verificar(guardados.get() == guardadosAntes + 1,
                    "Una cancelación rechazada no dispara guardado");

            verificar(post(url, "api/pedidos/cancelar", "id=NO-EXISTE").statusCode() == 404,
                    "Pedido inexistente responde 404");
            verificar(post(url, "api/pedidos/cancelar", "otro=1").statusCode() == 400,
                    "Falta el id: 400");
            verificar(get(url, "api/pedidos/cancelar").statusCode() == 405,
                    "GET a cancelar no está permitido");

            // Un pedido entregado no se puede cancelar.
            verificar(post(url, "api/pedidos", pedido("P-C2", 2)).statusCode() == 201,
                    "Pedido P-C2 confirmado");
            String idEntrega = e.planificador.generarRecorrido().obtener(0).getId();
            verificar(post(url, "api/entregas", "idEntrega="
                    + URLEncoder.encode(idEntrega, StandardCharsets.UTF_8)).statusCode() == 200,
                    "P-C2 entregado");
            HttpResponse<String> entregado = post(url, "api/pedidos/cancelar", "id=P-C2");
            verificar(entregado.statusCode() == 409
                    && e.pedidos.buscarPedido("P-C2").getEstado() == EstadoPedido.ENTREGADO,
                    "Pedido entregado no se cancela (409)");
            verificar(e.sede.getInventario().consultarCantidadTotal("P001") == 8,
                    "La venta de P-C2 sigue descontando el inventario");

            // Tras cancelar, las unidades vuelven a estar disponibles para otro pedido.
            verificar(post(url, "api/pedidos", pedido("P-C3", 8)).statusCode() == 201,
                    "Las unidades liberadas se pueden volver a reservar");
        }
    }

    // ------------------------------------------------------------------
    // 2a. FALLO DE GUARDADO DETECTADO POR EL SERVIDOR WEB (pedidos, entregas)
    // ------------------------------------------------------------------
    private static void probarGuardadoFallidoEnServidor() throws Exception {
        Escenario e = new Escenario();
        ServidorWeb web = new ServidorWeb(0, "/", e.servicio);
        web.setAlModificarDatos(() -> {
            throw new UncheckedIOException(new java.io.IOException("disco lleno (simulado)"));
        });

        try (ServidorTemporal servidor = new ServidorTemporal(web)) {
            URI url = URI.create("http://127.0.0.1:" + servidor.puerto() + "/");

            HttpResponse<String> respuesta = post(url, "api/pedidos", pedido("P-G1", 1));
            verificar(respuesta.statusCode() == 500,
                    "Pedido aplicado pero no guardado responde 500, no 201");
            verificar(respuesta.body().contains("NO pudo guardarse"),
                    "La respuesta explica que no se guardó en disco");
            verificar(!respuesta.body().contains("PEDIDO CONFIRMADO"),
                    "No se muestra la confirmación al navegador");

            HttpResponse<String> cancelar = post(url, "api/pedidos/cancelar", "id=P-G1");
            verificar(cancelar.statusCode() == 500,
                    "Cancelación sin guardar responde 500");

            verificar(get(url, "api/inventario").statusCode() == 200,
                    "Las consultas GET no se ven afectadas");
            verificar(post(url, "api/pedidos/cancelar", "id=NO-EXISTE").statusCode() == 404,
                    "Los errores normales mantienen su código");
        }
    }

    // ------------------------------------------------------------------
    // 2b. FALLO DE GUARDADO DENTRO DE ServicioWeb (productos y unidades)
    // ------------------------------------------------------------------
    private static void probarGuardadoFallidoEnServicio() throws Exception {
        Escenario e = new Escenario();
        // Un ARCHIVO en lugar de carpeta: crear la carpeta de la sede falla.
        Path archivo = Files.createTempFile("convitec-no-es-carpeta", ".txt");
        try {
            e.servicio.configurarPersistencia(
                    new GestorArchivos(archivo.toString(), e.sede, e.pedidos));

            try (ServidorTemporal servidor = new ServidorTemporal(
                    new ServidorWeb(0, "/", e.servicio))) {
                URI url = URI.create("http://127.0.0.1:" + servidor.puerto() + "/");

                HttpResponse<String> unidades = post(url, "api/inventario/unidades",
                        "codigo=P001&cantidad=5");
                verificar(unidades.statusCode() == 500
                        && unidades.body().contains("no pudo guardarse"),
                        "Agregar unidades sin guardar responde 500");

                HttpResponse<String> producto = post(url, "api/productos",
                        "codigo=P900&nombre=Mouse&categoria=Tecnologia&precio=100");
                verificar(producto.statusCode() == 500
                        && producto.body().contains("no pudo guardarse"),
                        "Crear producto sin guardar responde 500");
            }
        } finally {
            Files.deleteIfExists(archivo);
        }
    }

    // ------------------------------------------------------------------
    // APOYO
    // ------------------------------------------------------------------
    private static final class Escenario {
        final Sede sede = new Sede("ALA", "Alajuela");
        final ArbolAVL<Producto> catalogo = new ArbolAVL<>();
        final GestorPedidos pedidos;
        final PlanificadorEntregas planificador;
        final ServicioWeb servicio;

        Escenario() {
            catalogo.insertar(new Producto("P001", "Teclado", "Periférico", "Tecnología",
                    new BigDecimal("1500.00")));
            sede.getInventario().registrarProducto(new ExistenciaProducto("P001", 10));
            pedidos = new GestorPedidos(sede);
            GestorVentas ventas = new GestorVentas(pedidos);
            InventarioGlobal global = new InventarioGlobal(sede, new GestorMensajeria("ALA"));
            EstadisticasVentas estadisticas = new EstadisticasVentas(ventas, catalogo, pedidos);
            GrafoDistribucion grafo = new CargadorGrafoJSON().construirGrafo(
                    "{\"rutas\":[{\"origen\":\"Alajuela\",\"destino\":\"Heredia\",\"tiempo\":20}]}");
            ZoneId zona = ZoneId.of("America/Costa_Rica");
            Clock reloj = Clock.fixed(LocalDateTime.of(2026, 12, 1, 11, 0)
                    .atZone(zona).toInstant(), zona);
            planificador = new PlanificadorEntregas(grafo, pedidos, "Alajuela", reloj);
            servicio = new ServicioWeb(sede, catalogo, global, pedidos,
                    ventas, estadisticas, planificador);
        }
    }

    private static String pedido(String id, int cantidad) {
        return "id=" + id + "&destino=Heredia&codigoProducto=P001&cantidad="
                + cantidad + "&precioUnitario=1500.00";
    }

    private static boolean contieneIncidencia(PlanificadorEntregas planificador, String id) {
        var incidencias = planificador.obtenerIncidencias();
        for (int i = 0; i < incidencias.tamaño(); i++) {
            if (incidencias.obtener(i).contains(id)) {
                return true;
            }
        }
        return false;
    }

    private static HttpResponse<String> get(URI base, String ruta) throws Exception {
        return CLIENTE.send(HttpRequest.newBuilder(base.resolve(ruta)).GET().build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static HttpResponse<String> post(URI base, String ruta, String datos)
            throws Exception {
        return CLIENTE.send(HttpRequest.newBuilder(base.resolve(ruta))
                        .header("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(datos)).build(),
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private static void verificar(boolean condicion, String descripcion) {
        if (!condicion) {
            throw new AssertionError(descripcion);
        }
        correctas++;
        System.out.println("OK: " + descripcion);
    }

    private static final class ServidorTemporal implements AutoCloseable {
        private final ServidorWeb servidor;

        private ServidorTemporal(ServidorWeb servidor) throws Exception {
            this.servidor = servidor;
            servidor.iniciar();
        }

        private int puerto() {
            return servidor.getPuerto();
        }

        @Override
        public void close() {
            servidor.detener();
        }
    }
}
