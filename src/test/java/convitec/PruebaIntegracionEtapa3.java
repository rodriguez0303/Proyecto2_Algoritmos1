package convitec;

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
import convitec.persistencia.GestorArchivos;
import convitec.rutas.CargadorGrafoJSON;
import convitec.rutas.Entrega;
import convitec.rutas.GrafoDistribucion;
import convitec.rutas.PlanificadorEntregas;
import convitec.ventas.EstadisticasVentas;
import convitec.ventas.GestorVentas;
import convitec.web.ServicioWeb;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Prueba cruzada de los tres pares de Etapa 3: fachada -> pedido -> ruta ->
 * entrega -> venta -> archivos -> reinicio -> recuperacion -> entrega.
 * No requiere broker: el transporte RabbitMQ tiene su propia suite con broker real.
 */
public class PruebaIntegracionEtapa3 {
    private static int comprobaciones;
    private static final BigDecimal PRECIO = new BigDecimal("100.00");

    public static void main(String[] args) throws Exception {
        Path directorio = Files.createTempDirectory("convitec-etapa3-e2e-");
        String base = directorio.toString();

        // Primer arranque: venta al salir a las 11:00 y segundo pedido confirmado.
        Escenario inicial = new Escenario(base, false, 11);
        Pedido p1 = pedido("P1", "Heredia", 2);
        verificar(inicial.web.registrarPedido(p1).startsWith("PEDIDO CONFIRMADO"),
                "ServicioWeb registra y confirma el primer pedido");
        verificar(p1.getEstado() == EstadoPedido.CONFIRMADO
                && inicial.sede.getInventario().consultarCantidadReservada("P001") == 2,
                "Reserva local creada correctamente");

        Entrega primera = inicial.planificador.generarRecorrido().obtener(0);
        verificar(primera.calcularTiempoTotal() == 20, "Dijkstra planifica 20 minutos");
        inicial.web.ejecutarEntrega(primera.getId());
        verificar(p1.getEstado() == EstadoPedido.ENTREGADO
                && inicial.gestor.getCantidadVentas() == 1
                && inicial.sede.getInventario().consultarCantidadTotal("P001") == 8
                && inicial.sede.getInventario().consultarCantidadReservada("P001") == 0,
                "Venta y descuento exactamente una vez a las 11:00");
        verificar(inicial.ventas.consultarVentas().tamaño() == 1
                && inicial.ventas.consultarVentas().obtener(0).getTotal().compareTo(
                    new BigDecimal("200.00")) == 0,
                "GestorVentas consulta la venta efectuada por GestorPedidos");

        Pedido p2 = pedido("P2", "Cartago", 3);
        verificar(inicial.web.registrarPedido(p2).startsWith("PEDIDO CONFIRMADO"),
                "Segundo pedido confirmado para el proximo turno");
        verificar(inicial.sede.getInventario().consultarCantidadReservada("P001") == 3,
                "Reserva pendiente antes del reinicio");
        inicial.archivos.guardarTodo();

        // Segundo arranque: se conservan estados, venta y reserva; se reanuda P2.
        Escenario reiniciado = new Escenario(base, true, 15);
        verificar(reiniciado.gestor.buscarPedido("P1").getEstado() == EstadoPedido.ENTREGADO
                && reiniciado.gestor.buscarPedido("P2").getEstado() == EstadoPedido.CONFIRMADO,
                "Estados preservados tras reiniciar");
        verificar(reiniciado.gestor.getCantidadVentas() == 1
                && reiniciado.sede.getInventario().consultarCantidadTotal("P001") == 8
                && reiniciado.sede.getInventario().consultarCantidadReservada("P001") == 3,
                "Venta e inventario restaurados sin perdida de reservas");

        // El proceso de inicio debe volver a inscribir los pedidos confirmados
        // en el planificador, porque este guarda su cola solo en memoria.
        reiniciado.planificador.agregarPedido(reiniciado.gestor.buscarPedido("P2"));
        Entrega segunda = reiniciado.planificador.generarRecorrido().obtener(0);
        verificar(segunda.calcularTiempoTotal() == 40, "Ruta restaurada para Cartago");
        reiniciado.web.ejecutarEntrega(segunda.getId());
        verificar(reiniciado.gestor.buscarPedido("P2").getEstado() == EstadoPedido.ENTREGADO
                && reiniciado.gestor.getCantidadVentas() == 2
                && reiniciado.sede.getInventario().consultarCantidadTotal("P001") == 5
                && reiniciado.sede.getInventario().consultarCantidadReservada("P001") == 0,
                "Entrega posterior al reinicio registra una sola nueva venta");
        verificar(reiniciado.ventas.consultarVentas().tamaño() == 2,
                "Servicio de ventas ve el historial completo");

        reiniciado.archivos.guardarTodo();

        // Tercer arranque: no reaparece ningún pedido entregado, ni se duplica venta.
        Escenario finalizado = new Escenario(base, true, 11);
        verificar(finalizado.gestor.getCantidadVentas() == 2
                && finalizado.gestor.buscarPedido("P1").getEstado() == EstadoPedido.ENTREGADO
                && finalizado.gestor.buscarPedido("P2").getEstado() == EstadoPedido.ENTREGADO
                && finalizado.sede.getInventario().consultarCantidadTotal("P001") == 5,
                "Segundo reinicio mantiene dos ventas y el saldo");
        verificar(!finalizado.gestor.completarEntrega("P1", "V-NUEVA")
                && !finalizado.gestor.completarEntrega("P2", "V-OTRA"),
                "No es posible vender de nuevo pedidos ya entregados");
        verificar(finalizado.web.registrarPedido(pedido("P1", "Heredia", 1)).startsWith("ERROR:"),
                "ServicioWeb no permite reutilizar un ID de pedido restaurado");

        System.out.println("Etapa 3 integrada: " + comprobaciones + " verificaciones correctas, 0 fallidas.");
    }

    private static Pedido pedido(String id, String destino, int cantidad) {
        Pedido p = new Pedido(id, destino);
        p.agregarDetalle(new DetallePedido("P001", cantidad, PRECIO));
        return p;
    }

    private static void verificar(boolean resultado, String descripcion) {
        if (!resultado) {
            throw new AssertionError("FALLO: " + descripcion);
        }
        comprobaciones++;
        System.out.println("OK: " + descripcion);
    }

    private static final class Escenario {
        private final Sede sede = new Sede("ALA", "Alajuela");
        private final GestorPedidos gestor = new GestorPedidos(sede);
        private final GestorArchivos archivos;
        private final GestorVentas ventas;
        private final PlanificadorEntregas planificador;
        private final ServicioWeb web;

        private Escenario(String ruta, boolean restaurar, int hora) {
            archivos = new GestorArchivos(ruta, sede, gestor);
            if (restaurar) {
                verificar(archivos.cargarTodo(), "Se recupera el estado guardado");
            } else {
                verificar(!archivos.cargarTodo(), "Primer arranque sin datos anteriores");
                verificar(sede.getInventario().registrarProducto(
                        new ExistenciaProducto("P001", 10)), "Inventario inicial");
            }

            ArbolAVL<Producto> catalogo = new ArbolAVL<>();
            verificar(catalogo.insertar(new Producto("P001", "Teclado",
                    "Teclado de prueba", "Tecnologia", PRECIO)), "Catalogo disponible");

            GestorMensajeria mensajeria = new GestorMensajeria("ALA");
            InventarioGlobal global = new InventarioGlobal(sede, mensajeria);
            ventas = new GestorVentas(gestor);
            EstadisticasVentas estadisticas = new EstadisticasVentas(ventas, catalogo, gestor);
            String json = "{\"rutas\":["
                    + "{\"origen\":\"Alajuela\",\"destino\":\"Heredia\",\"tiempo\":20},"
                    + "{\"origen\":\"Alajuela\",\"destino\":\"Cartago\",\"tiempo\":40}]}";
            GrafoDistribucion grafo = new CargadorGrafoJSON().construirGrafo(json);
            ZoneId zona = ZoneId.of("America/Costa_Rica");
            Clock reloj = Clock.fixed(LocalDateTime.of(2026, 11, 28, hora, 0)
                    .atZone(zona).toInstant(), zona);
            planificador = new PlanificadorEntregas(grafo, gestor, "Alajuela", reloj);
            web = new ServicioWeb(sede, catalogo, global, gestor, ventas, estadisticas,
                    planificador);
        }
    }
}
