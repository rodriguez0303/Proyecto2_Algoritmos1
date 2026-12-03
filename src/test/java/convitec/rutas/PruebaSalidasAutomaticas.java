package convitec.rutas;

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
import convitec.ventas.EstadisticasVentas;
import convitec.ventas.GestorVentas;
import convitec.web.ServicioWeb;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** El disparador automático solo vende en turnos válidos, una vez por salida. */
public class PruebaSalidasAutomaticas {
    private static int correctas;

    public static void main(String[] args) {
        Sede sede = new Sede("AUTO", "Alajuela");
        sede.getInventario().registrarProducto(new ExistenciaProducto("P1", 10));
        ArbolAVL<Producto> catalogo = new ArbolAVL<>();
        catalogo.insertar(new Producto("P1", "Producto", "Prueba", "Alimentos",
                new BigDecimal("100.00")));
        GestorPedidos gestor = new GestorPedidos(sede);
        GestorVentas ventas = new GestorVentas(gestor);
        EstadisticasVentas estadisticas = new EstadisticasVentas(ventas, catalogo, gestor);
        InventarioGlobal global = new InventarioGlobal(sede, new GestorMensajeria("AUTO"));
        GrafoDistribucion grafo = new CargadorGrafoJSON().construirGrafo(
                "{\"rutas\":[{\"origen\":\"Alajuela\","
                + "\"destino\":\"Heredia\",\"tiempo\":20}]}");
        ZoneId zona = ZoneId.of("America/Costa_Rica");
        Clock reloj11 = Clock.fixed(LocalDateTime.of(2026, 12, 1, 11, 0)
                .atZone(zona).toInstant(), zona);
        PlanificadorEntregas plan = new PlanificadorEntregas(grafo, gestor, "Alajuela", reloj11);
        ServicioWeb servicio = new ServicioWeb(sede, catalogo, global, gestor,
                ventas, estadisticas, plan);

        Pedido pedido = new Pedido("AUTO-P1", "Heredia");
        pedido.agregarDetalle(new DetallePedido("P1", 2, new BigDecimal("100.00")));
        verificar(servicio.registrarPedido(pedido).startsWith("PEDIDO CONFIRMADO"),
                "Pedido listo para la salida");
        verificar(plan.esMinutoDeSalida(), "11:00 es horario válido");
        servicio.ejecutarSalidaAutomatica();
        verificar(pedido.getEstado() == EstadoPedido.ENTREGADO, "Salida automática entrega");
        verificar(gestor.getCantidadVentas() == 1, "Salida automática registra venta");
        verificar(estadisticas.consultarEntregas().tamaño() == 1,
                "Se registró el recorrido para calcular rendimiento");
        servicio.ejecutarSalidaAutomatica();
        verificar(gestor.getCantidadVentas() == 1
                        && estadisticas.consultarEntregas().tamaño() == 1,
                "Dos invocaciones en el mismo minuto no duplican ventas");
        verificar(estadisticas.calcularRendimientoPedido("AUTO-P1")
                        .compareTo(new BigDecimal("10.00")) == 0,
                "Rendimiento de la salida automática es correcto");

        Clock reloj12 = Clock.fixed(LocalDateTime.of(2026, 12, 1, 12, 0)
                .atZone(zona).toInstant(), zona);
        PlanificadorEntregas fuera = new PlanificadorEntregas(grafo, gestor, "Alajuela", reloj12);
        ServicioWeb servicioFuera = new ServicioWeb(sede, catalogo, global, gestor,
                ventas, estadisticas, fuera);
        Pedido otro = new Pedido("AUTO-P2", "Heredia");
        otro.agregarDetalle(new DetallePedido("P1", 1, new BigDecimal("100.00")));
        verificar(servicioFuera.registrarPedido(otro).startsWith("PEDIDO CONFIRMADO"),
                "Segundo pedido confirmado");
        verificar(!fuera.esMinutoDeSalida(), "12:00 no es turno válido");
        servicioFuera.ejecutarSalidaAutomatica();
        verificar(otro.getEstado() == EstadoPedido.CONFIRMADO
                        && gestor.getCantidadVentas() == 1,
                "No se ejecutan entregas fuera de horario");
        System.out.println("PruebaSalidasAutomaticas: " + correctas
                + " verificaciones correctas, 0 fallidas.");
    }

    private static void verificar(boolean condicion, String descripcion) {
        if (!condicion) throw new AssertionError(descripcion);
        correctas++;
        System.out.println("OK: " + descripcion);
    }
}
