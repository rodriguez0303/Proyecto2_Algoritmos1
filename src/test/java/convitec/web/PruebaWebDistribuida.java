package convitec.web;

import convitec.coordinacion.CoordinadorReservas;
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
import java.util.function.BooleanSupplier;

/**
 * Comprueba el flujo real WEB -> ServicioWeb -> CoordinadorReservas -> RabbitMQ ->
 * sede remota -> inventario -> recorrido -> venta, con varios productos.
 */
public class PruebaWebDistribuida {
    private static int correctas;
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        String sufijo = String.valueOf(System.nanoTime());
        Sede origen = new Sede("WEB_A_" + sufijo, "Alajuela");
        Sede remota = new Sede("WEB_S_" + sufijo, "San José");

        ArbolAVL<Producto> catalogoLocal = new ArbolAVL<>();
        ArbolAVL<Producto> catalogoRemoto = new ArbolAVL<>();
        catalogoLocal.insertar(new Producto("T-LOCAL", "Teclado",
                "Teclado para oficina", "Tecnología", new BigDecimal("1000.00")));
        catalogoRemoto.insertar(new Producto("T-REMOTO", "Pantalla",
                "Monitor de oficina", "Tecnología", new BigDecimal("2500.00")));
        origen.getInventario().registrarProducto(new ExistenciaProducto("T-LOCAL", 8));
        remota.getInventario().registrarProducto(new ExistenciaProducto("T-REMOTO", 5));

        GestorMensajeria mOrigen = new GestorMensajeria(origen.getCodigo());
        GestorMensajeria mRemoto = new GestorMensajeria(remota.getCodigo());
        InventarioGlobal globalOrigen = new InventarioGlobal(origen, mOrigen);
        InventarioGlobal globalRemoto = new InventarioGlobal(remota, mRemoto);
        globalOrigen.configurarCatalogo(catalogoLocal);
        globalRemoto.configurarCatalogo(catalogoRemoto);
        ServidorWeb servidor = null;
        try {
            mOrigen.conectar("localhost", 5672, "guest", "guest");
            mRemoto.conectar("localhost", 5672, "guest", "guest");
            mOrigen.iniciarEscucha();
            mRemoto.iniciarEscucha();
            globalOrigen.sincronizar();
            globalRemoto.sincronizar();

            esperar(() -> globalOrigen.consultarProducto("T-REMOTO") != null
                    && globalOrigen.consultarDisponibles(remota.getCodigo(), "T-REMOTO") == 5);
            verificar(true, "Catálogo e inventario remoto sincronizados por mensajes");

            GestorPedidos pedidos = new GestorPedidos(origen);
            GestorVentas ventas = new GestorVentas(pedidos);
            EstadisticasVentas estadisticas = new EstadisticasVentas(ventas, catalogoLocal, pedidos);
            ZoneId zona = ZoneId.of("America/Costa_Rica");
            Clock reloj = Clock.fixed(LocalDateTime.of(2026, 12, 1, 11, 0)
                    .atZone(zona).toInstant(), zona);
            PlanificadorEntregas plan = new PlanificadorEntregas(
                    new CargadorGrafoJSON().construirGrafo(
                            "{\"rutas\":[{\"origen\":\"Alajuela\","
                                    + "\"destino\":\"Heredia\",\"tiempo\":20}]}"),
                    pedidos, "Alajuela", reloj);
            CoordinadorReservas coord = new CoordinadorReservas(pedidos, globalOrigen, mOrigen);
            coord.configurarValidacionRuta(plan);
            ServicioWeb servicio = new ServicioWeb(origen, catalogoLocal, globalOrigen,
                    pedidos, ventas, estadisticas, plan, coord);

            servidor = new ServidorWeb(0, "/", servicio);
            servidor.iniciar();
            URI base = URI.create("http://127.0.0.1:" + servidor.getPuerto() + "/");

            HttpResponse<String> catalogo = obtener(base, "api/catalogo");
            verificar(catalogo.statusCode() == 200
                    && catalogo.body().contains("Teclado")
                    && catalogo.body().contains("Pantalla"), "La web muestra productos de ambas sedes");

            String detalles = "T-LOCAL,2,1000.00\nT-REMOTO,3,2500.00";
            HttpResponse<String> resultado = enviar(base, "api/pedidos",
                    "id=WEB-P1&destino=Heredia&detalles="
                            + URLEncoder.encode(detalles, StandardCharsets.UTF_8));
            verificar(resultado.statusCode() == 201,
                    "Pedido HTTP multiproducto confirmado: " + resultado.body());
            verificar(pedidos.buscarPedido("WEB-P1") != null
                            && pedidos.buscarPedido("WEB-P1").getEstado() == EstadoPedido.CONFIRMADO,
                    "Pedido confirmado en la sede receptora");
            esperar(() -> remota.getInventario().consultarCantidadTotal("T-REMOTO") == 2);
            verificar(origen.getInventario().consultarCantidadReservada("T-LOCAL") == 2
                            && origen.getInventario().consultarCantidadReservada("T-REMOTO") == 3,
                    "Unidades aportadas por ambas sedes están reservadas localmente");
            verificar(remota.getInventario().consultarCantidadTotal("T-REMOTO") == 2,
                    "Sede remota descontó las unidades suministradas");

            HttpResponse<String> entrega = enviar(base, "api/entregas",
                    "idEntrega=" + URLEncoder.encode(
                            plan.generarRecorrido().obtener(0).getId(), StandardCharsets.UTF_8));
            verificar(entrega.statusCode() == 200
                            && pedidos.buscarPedido("WEB-P1").getEstado() == EstadoPedido.ENTREGADO,
                    "La entrega se ejecuta desde HTTP");
            verificar(pedidos.getCantidadVentas() == 1
                            && origen.getInventario().consultarCantidadTotal("T-LOCAL") == 6
                            && origen.getInventario().consultarCantidadTotal("T-REMOTO") == 0,
                    "Venta única y descuento total de inventario");

            HttpResponse<String> inalcanzable = enviar(base, "api/pedidos",
                    "id=WEB-P2&destino=Lim%C3%B3n&detalles="
                            + URLEncoder.encode("T-REMOTO,1,2500.00",
                                    StandardCharsets.UTF_8));
            verificar(inalcanzable.statusCode() == 409,
                    "Destino inalcanzable cancela el pedido completo");
            verificar(pedidos.getCantidadVentas() == 1
                            && remota.getInventario().consultarCantidadTotal("T-REMOTO") == 2,
                    "Rechazo no cambia ventas ni inventario remoto");

            System.out.println("PruebaWebDistribuida: " + correctas
                    + " verificaciones correctas, 0 fallidas.");
        } finally {
            if (servidor != null) servidor.detener();
            mOrigen.cerrar();
            mRemoto.cerrar();
        }
    }

    private static HttpResponse<String> obtener(URI base, String ruta) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(base.resolve(ruta)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> enviar(URI base, String ruta, String form) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(base.resolve(ruta))
                        .header("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
                        .POST(HttpRequest.BodyPublishers.ofString(form)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static void esperar(BooleanSupplier condicion) throws Exception {
        long fin = System.nanoTime() + 8_000_000_000L;
        while (!condicion.getAsBoolean() && System.nanoTime() < fin) {
            Thread.sleep(40);
        }
        if (!condicion.getAsBoolean()) {
            throw new AssertionError("No se recibió la sincronización por RabbitMQ");
        }
    }

    private static void verificar(boolean ok, String descripcion) {
        if (!ok) throw new AssertionError(descripcion);
        correctas++;
        System.out.println("OK: " + descripcion);
    }
}
