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
import convitec.rutas.CargadorGrafoJSON;
import convitec.rutas.GrafoDistribucion;
import convitec.rutas.PlanificadorEntregas;
import convitec.ventas.EstadisticasVentas;
import convitec.ventas.GestorVentas;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Pruebas HTTP reales de Etapa 4. Usa servidor en puerto efímero y módulos
 * existentes; no necesita acceso a la red ni al broker RabbitMQ.
 */
public class PruebaServidorWeb {
    private static int correctas;
    private static final HttpClient CLIENTE = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        verificar(RespuestaWeb.exito("Comillas \" y salto\n").aJSON().contains(
                "Comillas \\\" y salto\\n"), "JSON escapa comillas y saltos");
        verificar(RespuestaWeb.exito("x").agregarDato("otro", "😀").aJSON().contains(
                "\"otro\":\"😀\""), "JSON permite varios campos y Unicode");
        verificar(RespuestaWeb.error(404, "No existe").aJSON().contains("\"codigo\":404"),
                "Error HTTP se serializa correctamente");

        Sede sede = new Sede("ALA", "Alajuela");
        ArbolAVL<Producto> catalogo = new ArbolAVL<>();
        catalogo.insertar(new Producto("P001", "Teclado", "Periférico", "Tecnología",
                new BigDecimal("1500.00")));
        sede.getInventario().registrarProducto(new ExistenciaProducto("P001", 10));
        GestorPedidos pedidos = new GestorPedidos(sede);
        GestorVentas ventas = new GestorVentas(pedidos);
        GestorMensajeria mensajeria = new GestorMensajeria("ALA");
        InventarioGlobal global = new InventarioGlobal(sede, mensajeria);
        EstadisticasVentas estadisticas = new EstadisticasVentas(ventas, catalogo, pedidos);
        GrafoDistribucion grafo = new CargadorGrafoJSON().construirGrafo(
                "{\"rutas\":[{\"origen\":\"Alajuela\",\"destino\":\"Heredia\",\"tiempo\":20}]}");
        ZoneId zona = ZoneId.of("America/Costa_Rica");
        Clock reloj = Clock.fixed(LocalDateTime.of(2026, 12, 1, 11, 0)
                .atZone(zona).toInstant(), zona);
        PlanificadorEntregas planificador = new PlanificadorEntregas(
                grafo, pedidos, "Alajuela", reloj);
        ServicioWeb servicio = new ServicioWeb(sede, catalogo, global, pedidos,
                ventas, estadisticas, planificador);

        try (ServidorTemporal servidor = new ServidorTemporal(
                new ServidorWeb(0, "/", servicio))) {
            URI url = URI.create("http://127.0.0.1:" + servidor.puerto() + "/");
            verificar(get(url, "").statusCode() == 200, "Interfaz web responde 200");
            verificar(get(url, "").body().contains("ConviTEC"), "HTML del panel servido");
            verificar(get(url, "app.css").body().contains(".tarjeta"), "CSS disponible");
            verificar(get(url, "app.js").body().contains("api/pedidos"), "JavaScript disponible");

            HttpResponse<String> estado = get(url, "api/estado");
            verificar(estado.statusCode() == 200
                    && estado.body().contains("\"estado\":\"activo\""),
                    "Endpoint de salud responde JSON");
            verificar(estado.headers().firstValue("Content-Type").orElse("")
                    .startsWith("application/json"), "Tipo MIME JSON correcto");
            verificar(get(url, "api/inventario").body().contains("P001"),
                    "Inventario servido por ServicioWeb");
            verificar(get(url, "api/catalogo").body().contains("Teclado"),
                    "Catálogo global servido por ServicioWeb");
            verificar(get(url, "api/rutas").body().contains("RUTAS DE ENTREGA"),
                    "Rutas accesibles");
            verificar(get(url, "api/estadisticas").statusCode() == 200,
                    "Estadísticas accesibles");
            verificar(get(url, "api/pedidos/pendientes").statusCode() == 200,
                    "Consulta de pendientes disponible");
            verificar(get(url, "api/ventas").statusCode() == 200,
                    "Historial de ventas disponible");
            verificar(get(url, "api/entregas").statusCode() == 200,
                    "Consulta de entregas disponible");

            String formulario = "id=P-HTTP-1&destino=Heredia&codigoProducto=P001"
                    + "&cantidad=2&precioUnitario=1500.00";
            HttpResponse<String> creado = post(url, "api/pedidos", formulario);
            verificar(creado.statusCode() == 201
                    && creado.body().contains("PEDIDO CONFIRMADO"),
                    "Pedido HTTP registrado y confirmado");
            Pedido pedido = pedidos.buscarPedido("P-HTTP-1");
            verificar(pedido != null && pedido.getEstado() == EstadoPedido.CONFIRMADO,
                    "Pedido existe en gestor original");
            verificar(sede.getInventario().consultarCantidadReservada("P001") == 2,
                    "Reserva efectuada una sola vez");
            verificar(get(url, "api/pedidos").body().contains("P-HTTP-1"),
                    "Pedido visible en historial");
            verificar(get(url, "api/rutas/siguiente").body().contains("Heredia"),
                    "Próximo destino accesible");

            verificar(post(url, "api/pedidos", formulario).statusCode() == 409,
                    "Pedido duplicado rechazado");
            verificar(post(url, "api/pedidos",
                    "id=P-HTTP-2&destino=Heredia&codigoProducto=P001"
                    + "&cantidad=1&precioUnitario=1").statusCode() == 409,
                    "Precio distinto al catálogo rechazado");

            verificar(post(url, "api/pedidos", "id=A&id=B").statusCode() == 400,
                    "Campos duplicados rechazados");
            verificar(post(url, "api/pedidos", "id=%ZZ").statusCode() == 400,
                    "Escape de formulario inválido rechazado");
            verificar(post(url, "api/pedidos", "id=X").statusCode() == 400,
                    "Campos faltantes rechazados");
            verificar(post(url, "api/pedidos", "id=" + "x".repeat(17000))
                    .statusCode() == 413, "Cuerpo demasiado grande rechazado");

            String idEntrega = planificador.generarRecorrido().obtener(0).getId();
            String entregaForm = "idEntrega="
                    + URLEncoder.encode(idEntrega, StandardCharsets.UTF_8);
            HttpResponse<String> entregada = post(url, "api/entregas", entregaForm);
            verificar(entregada.statusCode() == 200
                    && pedido.getEstado() == EstadoPedido.ENTREGADO,
                    "Entrega ejecutada mediante HTTP");
            verificar(pedidos.getCantidadVentas() == 1,
                    "La entrega HTTP genera exactamente una venta");
            verificar(sede.getInventario().consultarCantidadTotal("P001") == 8,
                    "Inventario descontado correctamente");
            verificar(get(url, "api/ventas").body().contains("P-HTTP-1"),
                    "Venta visible por HTTP");
            verificar(post(url, "api/entregas", "idEntrega=inexistente").statusCode() == 409,
                    "Entrega inexistente rechazada");
            verificar(pedidos.getCantidadVentas() == 1,
                    "No aparecen ventas duplicadas");

            HttpResponse<String> metodoInvalido = post(url, "api/inventario", "x=y");
            verificar(metodoInvalido.statusCode() == 405,
                    "Método HTTP no permitido se rechaza");
            verificar(get(url, "api/ruta-desconocida").statusCode() == 404,
                    "Endpoint inexistente retorna 404");
            verificar(get(url, "privado.txt").statusCode() == 404,
                    "No se sirven archivos arbitrarios");

            HttpRequest preflight = HttpRequest.newBuilder(url.resolve("api/pedidos"))
                    .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                    .build();
            verificar(CLIENTE.send(preflight, HttpResponse.BodyHandlers.ofString())
                    .statusCode() == 204, "OPTIONS responde sin cuerpo");
        }

        try (ServidorTemporal servidor = new ServidorTemporal(
                new ServidorWeb(0, "/sede", servicio))) {
            URI url = URI.create("http://127.0.0.1:" + servidor.puerto() + "/");
            verificar(get(url, "sede/").statusCode() == 200,
                    "Contexto configurado sirve el frontend");
            verificar(get(url, "sede/api/estado").statusCode() == 200,
                    "API funciona dentro de un contexto no raíz");
            verificar(get(url, "api/estado").statusCode() == 404,
                    "No se expone la API fuera del contexto");
        }

        System.out.println("PruebaServidorWeb: " + correctas + " verificaciones correctas, 0 fallidas.");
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
