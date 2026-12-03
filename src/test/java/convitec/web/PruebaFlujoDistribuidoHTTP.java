package convitec.web;

import convitec.coordinacion.CoordinadorReservas;
import convitec.estructuras.ArbolAVL;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.InventarioGlobal;
import convitec.mensajeria.GestorMensajeria;
import convitec.modelo.DetallePedido;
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

/** Integración real: dos sedes, RabbitMQ, catálogo remoto, HTTP y venta. */
public class PruebaFlujoDistribuidoHTTP {
    private static final HttpClient CLIENTE = HttpClient.newHttpClient();
    private static int correctas;

    public static void main(String[] args) throws Exception {
        String sufijo = String.valueOf(System.nanoTime());
        Sede origen = new Sede("TEST_A_" + sufijo, "Alajuela");
        Sede proveedor = new Sede("TEST_B_" + sufijo, "San José");
        ArbolAVL<Producto> catalogoA = new ArbolAVL<>();
        ArbolAVL<Producto> catalogoB = new ArbolAVL<>();
        catalogoA.insertar(new Producto("L101", "Galletas", "", "Alimentos",
                new BigDecimal("100.00")));
        catalogoB.insertar(new Producto("R202", "Café remoto", "Origen", "Bebidas",
                new BigDecimal("250.00")));
        origen.getInventario().registrarProducto(new ExistenciaProducto("L101", 5));
        proveedor.getInventario().registrarProducto(new ExistenciaProducto("R202", 4));

        GestorMensajeria mensajesA = new GestorMensajeria(origen.getCodigo());
        GestorMensajeria mensajesB = new GestorMensajeria(proveedor.getCodigo());
        InventarioGlobal globalA = new InventarioGlobal(origen, mensajesA);
        InventarioGlobal globalB = new InventarioGlobal(proveedor, mensajesB);
        globalA.configurarCatalogo(catalogoA);
        globalB.configurarCatalogo(catalogoB);
        ServidorWeb servidor = null;
        try {
            mensajesA.conectar("localhost", 5672, "guest", "guest");
            mensajesB.conectar("localhost", 5672, "guest", "guest");
            mensajesA.iniciarEscucha();
            mensajesB.iniciarEscucha();
            globalA.sincronizar();
            globalB.sincronizar();

            long limite = System.nanoTime() + 8_000_000_000L;
            while ((globalA.consultarProducto("R202") == null
                    || globalA.consultarDisponibles(proveedor.getCodigo(), "R202") != 4)
                    && System.nanoTime() < limite) {
                Thread.sleep(25);
            }
            verificar(globalA.consultarProducto("R202") != null,
                    "Catálogo remoto recibido por RabbitMQ sin compartir archivos");
            verificar(globalA.consultarDisponibles(proveedor.getCodigo(), "R202") == 4,
                    "Disponibilidad de la otra sede sincronizada");

            GestorPedidos gestor = new GestorPedidos(origen);
            GestorVentas ventas = new GestorVentas(gestor);
            EstadisticasVentas estadisticas = new EstadisticasVentas(ventas, catalogoA, gestor);
            GrafoDistribucion grafo = new CargadorGrafoJSON().construirGrafo(
                    "{\"rutas\":[{\"origen\":\"Alajuela\",\"destino\":\"Heredia\",\"tiempo\":20},"
                    + "{\"origen\":\"Liberia\",\"destino\":\"Cañas\",\"tiempo\":65}]}");
            Clock reloj = Clock.fixed(LocalDateTime.of(2026, 12, 1, 11, 0)
                    .atZone(ZoneId.of("America/Costa_Rica")).toInstant(),
                    ZoneId.of("America/Costa_Rica"));
            PlanificadorEntregas planificador = new PlanificadorEntregas(
                    grafo, gestor, "Alajuela", reloj);
            CoordinadorReservas coordinador = new CoordinadorReservas(gestor, globalA, mensajesA);
            coordinador.configurarValidacionRuta(planificador);
            ServicioWeb servicio = new ServicioWeb(origen, catalogoA, globalA,
                    gestor, ventas, estadisticas, planificador, coordinador);

            servidor = new ServidorWeb(0, "/", servicio);
            servidor.iniciar();
            URI base = URI.create("http://127.0.0.1:" + servidor.getPuerto() + "/");

            verificar(get(base, "api/catalogo").body().contains("Café remoto"),
                    "La web muestra un producto almacenado solo en otra sede");

            String contenido = "L101,2,100.00\nR202,1,250.00";
            String pedidoForm = "id=PEDIDO_REMOTO&destino=Heredia&detalles="
                    + URLEncoder.encode(contenido, StandardCharsets.UTF_8);
            HttpResponse<String> creado = post(base, "api/pedidos", pedidoForm);
            verificar(creado.statusCode() == 201
                            && creado.body().contains("PEDIDO CONFIRMADO"),
                    "Pedido web multiproducto con abastecimiento entre sedes: " + creado.body());
            Pedido pedido = gestor.buscarPedido("PEDIDO_REMOTO");
            verificar(pedido != null && pedido.getEstado() == EstadoPedido.CONFIRMADO
                            && pedido.getCantidadDetalles() == 2,
                    "Pedido confirmado con dos detalles distintos");
            verificar(origen.getInventario().consultarCantidadReservada("L101") == 2
                            && origen.getInventario().consultarCantidadReservada("R202") == 1,
                    "El inventario local contiene la reserva de ambos productos");

            limite = System.nanoTime() + 5_000_000_000L;
            while (proveedor.getInventario().consultarCantidadTotal("R202") != 3
                    && System.nanoTime() < limite) {
                Thread.sleep(25);
            }
            verificar(proveedor.getInventario().consultarCantidadTotal("R202") == 3,
                    "La sede dueña descuenta la mercancía remota antes del despacho");

            String idEntrega = planificador.generarRecorrido().obtener(0).getId();
            HttpResponse<String> entregado = post(base, "api/entregas", "idEntrega="
                    + URLEncoder.encode(idEntrega, StandardCharsets.UTF_8));
            verificar(entregado.statusCode() == 200
                            && pedido.getEstado() == EstadoPedido.ENTREGADO,
                    "Entrega programada desde HTTP y ventas registradas");
            verificar(gestor.getCantidadVentas() == 1
                            && origen.getInventario().consultarCantidadTotal("L101") == 3
                            && origen.getInventario().consultarCantidadTotal("R202") == 0,
                    "Venta única: se descuentan las cantidades exactas");
            verificar(get(base, "api/estadisticas").body().contains("ESTADISTICAS DE VENTAS"),
                    "Las estadísticas incluyen el recorrido completado");
            verificar(post(base, "api/pedidos", pedidoForm).statusCode() == 409,
                    "No se puede repetir el mismo pedido");

            HttpResponse<String> inaccesible = post(base, "api/pedidos",
                    "id=PEDIDO_SIN_RUTA&destino=Ca%C3%B1as&detalles="
                            + URLEncoder.encode("L101,1,100.00", StandardCharsets.UTF_8));
            verificar(inaccesible.statusCode() == 409
                            && gestor.buscarPedido("PEDIDO_SIN_RUTA").getEstado()
                                == EstadoPedido.CANCELADO,
                    "Destino aislado cancela el pedido sin reservar inventario");

            HttpResponse<String> sinStock = post(base, "api/pedidos",
                    "id=PEDIDO_AGOTADO&destino=Heredia&detalles="
                            + URLEncoder.encode("R202,99,250.00", StandardCharsets.UTF_8));
            verificar(sinStock.statusCode() == 409
                            && gestor.buscarPedido("PEDIDO_AGOTADO").getEstado()
                                == EstadoPedido.CANCELADO,
                    "Falta de existencias remotas cancela todo el pedido");
            verificar(gestor.getCantidadVentas() == 1
                            && proveedor.getInventario().consultarCantidadTotal("R202") == 3,
                    "Cancelaciones y reintentos no generan dobles descuentos");

            // Cancelación desde la web de un pedido confirmado con abastecimiento remoto.
            HttpResponse<String> aCancelar = post(base, "api/pedidos",
                    "id=PEDIDO_A_CANCELAR&destino=Heredia&detalles="
                            + URLEncoder.encode("L101,1,100.00\nR202,1,250.00",
                                    StandardCharsets.UTF_8));
            verificar(aCancelar.statusCode() == 201
                            && origen.getInventario().consultarCantidadReservada("L101") == 1
                            && origen.getInventario().consultarCantidadReservada("R202") == 1,
                    "Pedido distribuido a cancelar queda confirmado y reservado");
            HttpResponse<String> cancelado = post(base, "api/pedidos/cancelar",
                    "id=PEDIDO_A_CANCELAR");
            verificar(cancelado.statusCode() == 200
                            && gestor.buscarPedido("PEDIDO_A_CANCELAR").getEstado()
                                == EstadoPedido.CANCELADO,
                    "POST /api/pedidos/cancelar cancela el pedido confirmado: "
                            + cancelado.body());
            verificar(origen.getInventario().consultarCantidadReservada("L101") == 0
                            && origen.getInventario().consultarCantidadReservada("R202") == 0
                            && origen.getInventario().consultarCantidadTotal("R202") == 1,
                    "Se liberan las reservas; la unidad trasladada queda disponible en la sede");
            verificar(planificador.generarRecorrido().estaVacia(),
                    "El pedido cancelado sale de la planificación de entregas");
            verificar(post(base, "api/pedidos/cancelar", "id=PEDIDO_REMOTO")
                            .statusCode() == 409,
                    "Un pedido ya entregado no se puede cancelar");

            HttpResponse<String> productoNuevo = post(base, "api/productos",
                    "codigo=P303&nombre=Frutas&categoria=Frescos&precio=50.00");
            verificar(productoNuevo.statusCode() == 201
                            && catalogoA.buscar("P303") != null,
                    "El dependiente crea productos desde la web");
            HttpResponse<String> unidades = post(base, "api/inventario/unidades",
                    "codigo=P303&cantidad=7");
            verificar(unidades.statusCode() == 200
                            && origen.getInventario().consultarCantidadTotal("P303") == 7,
                    "El dependiente carga inventario y sincroniza existencias");

            System.out.println("PruebaFlujoDistribuidoHTTP: " + correctas
                    + " verificaciones correctas, 0 fallidas.");
        } finally {
            if (servidor != null) {
                servidor.detener();
            }
            mensajesA.cerrar();
            mensajesB.cerrar();
        }
    }

    private static HttpResponse<String> get(URI base, String path) throws Exception {
        return CLIENTE.send(HttpRequest.newBuilder(base.resolve(path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> post(URI base, String path, String body)
            throws Exception {
        return CLIENTE.send(HttpRequest.newBuilder(base.resolve(path))
                        .header("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static void verificar(boolean ok, String mensaje) {
        if (!ok) {
            throw new AssertionError(mensaje);
        }
        correctas++;
        System.out.println("OK: " + mensaje);
    }
}
