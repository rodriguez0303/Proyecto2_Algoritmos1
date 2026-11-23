
package convitec;

import java.math.BigDecimal;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;

public class PruebaPedido {

    public static void main(String[] args) {

        Pedido pedido = new Pedido("PED001", "Cartago");

        System.out.println("ID: " + pedido.getId());
        System.out.println("Destino: " + pedido.getDestino());
        System.out.println("Estado: " + pedido.getEstado());
        System.out.println("Fecha: " + pedido.getFechaCreacion());

        pedido.agregarDetalle(new DetallePedido(
            "P001", 3, new BigDecimal("1200.50")
        ));

        pedido.agregarDetalle(new DetallePedido(
            "P002", 2, new BigDecimal("950")
        ));

        System.out.println("Detalles: "
            + pedido.getCantidadDetalles());

        System.out.println("Total: " + pedido.getTotal());

        // Probar producto duplicado.
        try {
            pedido.agregarDetalle(new DetallePedido(
                "P001", 1, new BigDecimal("1200.50")
            ));
            throw new AssertionError(
                "Se acepto un producto duplicado"
            );
        } catch (IllegalArgumentException e) {
            System.out.println("OK: Producto duplicado rechazado");
        }

        // Probar transicion invalida.
        try {
            pedido.cambiarEstado(EstadoPedido.ENTREGADO);
            throw new AssertionError(
                "Se permitio entregar sin confirmar"
            );
        } catch (IllegalStateException e) {
            System.out.println("OK: Transicion invalida rechazada");
        }

        // Recorrer los estados validos.
        pedido.cambiarEstado(EstadoPedido.CONFIRMADO);
        pedido.cambiarEstado(EstadoPedido.EN_ENTREGA);
        pedido.cambiarEstado(EstadoPedido.ENTREGADO);

        System.out.println("Estado final: " + pedido.getEstado());

        // Confirmar que no se puede modificar el pedido entregado.
        try {
            pedido.agregarDetalle(new DetallePedido(
                "P003", 1, new BigDecimal("500")
            ));
            throw new AssertionError(
                "Se modifico un pedido entregado"
            );
        } catch (IllegalStateException e) {
            System.out.println("OK: Pedido entregado protegido");
        }

        // Probar que un pedido vacio no pueda confirmarse.
        Pedido vacio = new Pedido("PED002", "Heredia");

        try {
            vacio.cambiarEstado(EstadoPedido.CONFIRMADO);
            throw new AssertionError(
                "Se confirmo un pedido vacio"
            );
        } catch (IllegalStateException e) {
            System.out.println("OK: Pedido vacio rechazado");
        }

        // Prueba: obtener un detalle existente
        if (!pedido.getDetalle(0).getCodigoProducto().equals("P001")) {
            throw new AssertionError("Detalle incorrecto");
        }
        System.out.println("OK: Consulta de detalle");

        // Prueba: indice fuera de rango
        try {
            pedido.getDetalle(10);
            throw new AssertionError("Indice invalido aceptado");
        } catch (IndexOutOfBoundsException e) {
            System.out.println("OK: Indice invalido rechazado");
        }

        // Prueba: agregar detalle null
        Pedido nuevo = new Pedido("PED003", "San Jose");

        try {
            nuevo.agregarDetalle(null);
            throw new AssertionError("Detalle null aceptado");
        } catch (IllegalArgumentException e) {
            System.out.println("OK: Detalle null rechazado");
        }

        // Prueba: cancelar un pedido pendiente
        nuevo.cambiarEstado(EstadoPedido.CANCELADO);

        if (nuevo.getEstado() != EstadoPedido.CANCELADO) {
            throw new AssertionError("Cancelacion incorrecta");
        }
        System.out.println("OK: Cancelacion de pedido");

        // Prueba: no modificar un pedido cancelado
        try {
            nuevo.cambiarEstado(EstadoPedido.CONFIRMADO);
            throw new AssertionError("Pedido cancelado modificado");
        } catch (IllegalStateException e) {
            System.out.println("OK: Pedido cancelado protegido");
        }

        // Prueba: total de un pedido vacio
        if (vacio.getTotal().compareTo(BigDecimal.ZERO) != 0) {
            throw new AssertionError("Total de pedido vacio incorrecto");
        }
        System.out.println("OK: Total de pedido vacio");

        System.out.println("Pruebas finalizadas.");
    }
}
