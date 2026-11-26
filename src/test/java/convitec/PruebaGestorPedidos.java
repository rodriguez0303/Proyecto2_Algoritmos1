
package convitec;

import java.math.BigDecimal;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.inventario.Inventario;
import convitec.inventario.ExistenciaProducto;
import convitec.modelo.Pedido;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;

public class PruebaGestorPedidos {

    private static void verificar(
            boolean condicion, String mensaje) {

        if (!condicion) {
            throw new AssertionError("FALLO: " + mensaje);
        }

        System.out.println("OK: " + mensaje);
    }

    public static void main(String[] args) {

        System.out.println("=== PRUEBAS GESTOR PEDIDOS ===");

        Sede sede = new Sede("SJ", "San Jose");

        GestorPedidos gestor = new GestorPedidos(sede);

        verificar(gestor.getCodigoSedeLocal().equals("SJ"),
            "Sede local correcta");

        verificar(gestor.getCantidadPedidos() == 0,
            "Gestor inicialmente vacio");

        Pedido pedido = new Pedido("PED001", "Cartago");

        verificar(gestor.registrarPedido(pedido),
            "Pedido registrado");

        verificar(gestor.getCantidadPedidos() == 1,
            "Cantidad de pedidos correcta");

        verificar(gestor.buscarPedido("PED001") == pedido,
            "Pedido encontrado");

        verificar(!gestor.registrarPedido(pedido),
            "Pedido duplicado rechazado");

        verificar(!gestor.registrarPedido(null),
            "Pedido null rechazado");

        verificar(gestor.buscarPedido("NOEXISTE") == null,
            "Pedido inexistente controlado");

        try {
            new GestorPedidos(null);
            throw new AssertionError("Se acepto una sede null");
        } catch (IllegalArgumentException e) {
            System.out.println("OK: Sede null rechazada");
        }


        System.out.println("\n--- RESERVAS Y ROLLBACK ---");

        Inventario inventario = sede.getInventario();

        // Registrar existencias.
        verificar(inventario.registrarProducto(
            new ExistenciaProducto("P001", 10)
        ), "Existencias de P001 registradas");

        verificar(inventario.registrarProducto(
            new ExistenciaProducto("P002", 1)
        ), "Existencias de P002 registradas");

        // Caso 1: confirmar correctamente.
        pedido.agregarDetalle(new DetallePedido(
            "P001", 3, new BigDecimal("1200")
        ));

        verificar(gestor.confirmarPedido("PED001"),
            "Pedido confirmado con inventario");

        verificar(pedido.getEstado() == EstadoPedido.CONFIRMADO,
            "Estado confirmado");

        verificar(inventario.consultarDisponibles("P001") == 7,
            "Quedan 7 unidades disponibles");

        verificar(!gestor.confirmarPedido("PED001"),
            "No se confirma dos veces");

        // Caso 2: segundo producto sin existencias suficientes.
        Pedido fallido = new Pedido("PED002", "Heredia");

        fallido.agregarDetalle(new DetallePedido(
            "P001", 2, new BigDecimal("1200")
        ));

        fallido.agregarDetalle(new DetallePedido(
            "P002", 5, new BigDecimal("950")
        ));

        verificar(gestor.registrarPedido(fallido),
            "Segundo pedido registrado");

        verificar(!gestor.confirmarPedido("PED002"),
            "Pedido rechazado por stock insuficiente");

        verificar(inventario.consultarDisponibles("P001") == 7,
            "Rollback devuelve las 2 unidades de P001");

        verificar(inventario.consultarDisponibles("P002") == 1,
            "Inventario de P002 permanece intacto");

        verificar(fallido.getEstado() == EstadoPedido.PENDIENTE,
            "Pedido fallido permanece pendiente");

        // Caso 3: pedido sin productos.
        Pedido vacio = new Pedido("PED003", "Limon");

        verificar(gestor.registrarPedido(vacio),
            "Pedido vacio registrado");

        verificar(!gestor.confirmarPedido("PED003"),
            "Pedido vacio no puede confirmarse");

        System.out.println("\n--- CANCELACIONES ---");

        verificar(gestor.cancelarPedido("PED002"),
            "Se cancela un pedido pendiente despues del rollback");
        verificar(fallido.getEstado() == EstadoPedido.CANCELADO,
            "El pedido pendiente queda cancelado");
        verificar(inventario.consultarDisponibles("P001") == 7
                && inventario.consultarDisponibles("P002") == 1,
            "Cancelar el pendiente no libera unidades adicionales");
        verificar(!gestor.cancelarPedido("PED002"),
            "Se rechaza cancelar otra vez el pedido originalmente pendiente");

        Pedido otro = new Pedido("PED004", "Heredia");
        otro.agregarDetalle(new DetallePedido(
            "P001", 2, new BigDecimal("1200")
        ));
        verificar(gestor.registrarPedido(otro) && gestor.confirmarPedido("PED004"),
            "Otro pedido reserva el mismo producto");

        verificar(gestor.cancelarPedido(" PED001 "),
            "Se cancela un pedido confirmado");
        verificar(pedido.getEstado() == EstadoPedido.CANCELADO,
            "El pedido confirmado queda cancelado");
        verificar(inventario.consultarDisponibles("P001") == 8
                && inventario.consultarCantidadReservada("P001") == 2,
            "Se devuelven las 3 unidades y se conserva la otra reserva");

        verificar(!gestor.cancelarPedido("PED001"),
            "Se rechaza cancelar otra vez el pedido originalmente confirmado");
        verificar(!gestor.cancelarPedido("NOEXISTE"),
            "Se rechaza cancelar un pedido inexistente");
        verificar(inventario.consultarDisponibles("P001") == 8
                && inventario.consultarCantidadReservada("P001") == 2,
            "Las cancelaciones rechazadas no alteran el inventario");

        verificar(gestor.cancelarPedido("PED004")
                && inventario.consultarDisponibles("P001") == 10
                && inventario.consultarCantidadReservada("P001") == 0,
            "Se recupera el inventario completo al cancelar ambos pedidos");

        System.out.println("=== PRUEBAS EXITOSAS ===");
    }
}
