package convitec;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Sede;
import convitec.modelo.Venta;

public class PruebaVenta {

    private static void verificar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("FALLO: " + mensaje);
        }
        System.out.println("OK: " + mensaje);
    }

    private static void verificarRechazo(Runnable operacion, String mensaje) {
        try {
            operacion.run();
            throw new AssertionError("FALLO: " + mensaje);
        } catch (IllegalArgumentException e) {
            System.out.println("OK: " + mensaje);
        }
    }

    public static void main(String[] args) {
        Sede sede = new Sede("SJ", "San Jose");
        Inventario inventario = sede.getInventario();
        inventario.registrarProducto(new ExistenciaProducto("P001", 10));
        inventario.registrarProducto(new ExistenciaProducto("P002", 10));

        DetallePedido primero = new DetallePedido("P001", 3, new BigDecimal("0.10"));
        DetallePedido segundo = new DetallePedido("P002", 2, new BigDecimal("12.345"));
        Pedido pedido = new Pedido("PED001", "Cartago");
        pedido.agregarDetalle(primero);
        pedido.agregarDetalle(segundo);

        verificarRechazo(() -> new Venta("V001", pedido, "SJ"),
            "Se rechaza un pedido pendiente");

        verificar(inventario.reservarProducto("P001", 3)
                && inventario.reservarProducto("P002", 2),
            "Se preparan reservas para comprobar que Venta no altera el inventario");
        pedido.cambiarEstado(EstadoPedido.CONFIRMADO);
        verificarRechazo(() -> new Venta("V001", pedido, "SJ"),
            "Se rechaza un pedido confirmado");

        pedido.cambiarEstado(EstadoPedido.EN_ENTREGA);
        verificarRechazo(() -> new Venta("V001", pedido, "SJ"),
            "Se rechaza un pedido en entrega");
        pedido.cambiarEstado(EstadoPedido.ENTREGADO);

        LocalDateTime antes = LocalDateTime.now();
        Venta venta = new Venta(" V001 ", pedido, " SJ ");
        LocalDateTime despues = LocalDateTime.now();

        verificar(venta.getId().equals("V001")
                && venta.getIdPedido().equals("PED001")
                && venta.getCodigoSede().equals("SJ"),
            "Se conservan los identificadores y el código de sede");
        verificar(!venta.getFecha().isBefore(antes) && !venta.getFecha().isAfter(despues),
            "La fecha corresponde al momento del registro");
        verificar(venta.getCantidadDetalles() == 2, "Se copian los dos productos");
        verificarDetalle(venta.getDetalle(0), primero);
        verificarDetalle(venta.getDetalle(1), segundo);

        BigDecimal esperado = new BigDecimal("24.990");
        verificar(venta.getTotal().equals(esperado) && venta.calcularTotal().equals(esperado),
            "El total decimal es exacto");

        verificar(pedido.getEstado() == EstadoPedido.ENTREGADO
                && pedido.getCantidadDetalles() == 2
                && pedido.getDetalle(0) == primero
                && pedido.getDetalle(1) == segundo
                && pedido.getTotal().equals(esperado),
            "El pedido conserva su estado, detalles y total");
        verificar(inventario.consultarCantidadTotal("P001") == 10
                && inventario.consultarCantidadTotal("P002") == 10
                && inventario.consultarCantidadReservada("P001") == 3
                && inventario.consultarCantidadReservada("P002") == 2,
            "Las existencias y las reservas se conservan");

        verificarRechazo(() -> new Venta(null, pedido, "SJ"), "Se rechaza un ID nulo");
        verificarRechazo(() -> new Venta("  ", pedido, "SJ"), "Se rechaza un ID en blanco");
        verificarRechazo(() -> new Venta("V001", pedido, null), "Se rechaza una sede nula");
        verificarRechazo(() -> new Venta("V001", pedido, ""), "Se rechaza una sede vacía");
        verificarRechazo(() -> new Venta("V001", null, "SJ"), "Se rechaza un pedido nulo");

        // Pedido impide entregar un pedido vacío. Se simula esa entrada para
        // comprobar también la validación defensiva de Venta.
        Pedido vacio = new Pedido("PED002", "Cartago") {
            @Override
            public EstadoPedido getEstado() {
                return EstadoPedido.ENTREGADO;
            }
        };
        verificarRechazo(() -> new Venta("V001", vacio, "SJ"),
            "Se rechaza un pedido entregado sin productos");

        Pedido cancelado = new Pedido("PED003", "Cartago");
        cancelado.agregarDetalle(primero);
        cancelado.cambiarEstado(EstadoPedido.CANCELADO);
        verificarRechazo(() -> new Venta("V001", cancelado, "SJ"),
            "Se rechaza un pedido cancelado");

        System.out.println("=== PRUEBAS DE VENTA EXITOSAS ===");
    }

    private static void verificarDetalle(DetallePedido copia, DetallePedido original) {
        verificar(copia != original
                && copia.getCodigoProducto().equals(original.getCodigoProducto())
                && copia.getCantidad() == original.getCantidad()
                && copia.getPrecioUnitario().equals(original.getPrecioUnitario()),
            "El detalle de " + original.getCodigoProducto() + " es una copia independiente");
    }
}
