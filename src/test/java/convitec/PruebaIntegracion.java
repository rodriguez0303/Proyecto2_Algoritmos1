
package convitec;

import java.math.BigDecimal;

import convitec.modelo.Producto;
import convitec.modelo.Sede;
import convitec.modelo.Pedido;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;

import convitec.estructuras.ArbolAVL;
import convitec.inventario.Inventario;
import convitec.inventario.ExistenciaProducto;

public class PruebaIntegracion {

    private static void verificar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("FALLO: " + mensaje);
        }
        System.out.println("OK: " + mensaje);
    }

    public static void main(String[] args) {

        System.out.println("=== INTEGRACION CONVITEC ===");

        // PAR 2: Registrar un producto en el catalogo AVL.
        ArbolAVL<Producto> catalogo = new ArbolAVL<>();

        Producto producto = new Producto(
            "P001",
            "Arroz",
            "Bolsa de 1 kg",
            "Abarrotes",
            new BigDecimal("1200.50")
        );

        verificar(catalogo.insertar(producto),
            "Producto registrado en AVL");

        Producto encontrado = catalogo.buscar("P001");

        verificar(encontrado != null,
            "Producto encontrado en catalogo");

        // PAR 1: Crear una sede con 10 unidades.
        Sede sede = new Sede("SJ", "San Jose");
        Inventario inventario = sede.getInventario();

        verificar(
            inventario.registrarProducto(
                new ExistenciaProducto("P001", 10)
            ),
            "Producto registrado en inventario"
        );

        verificar(inventario.consultarDisponibles("P001") == 10,
            "Inventario inicial de 10 unidades");

        // PAR 3: Crear un pedido por 3 unidades.
        Pedido pedido = new Pedido("PED001", "Cartago");

        pedido.agregarDetalle(new DetallePedido(
            encontrado.getCodigo(),
            3,
            encontrado.getPrecio()
        ));

        verificar(
            pedido.getTotal().compareTo(
                new BigDecimal("3601.50")
            ) == 0,
            "Total del pedido correcto"
        );

        // Reservar las unidades antes de confirmar.
        boolean reservado = inventario.reservarProducto(
            "P001", 3
        );

        verificar(reservado, "Reserva de 3 unidades");
        verificar(inventario.consultarDisponibles("P001") == 7,
            "Quedan 7 unidades disponibles");

        // Simular confirmacion y entrega.
        pedido.cambiarEstado(EstadoPedido.CONFIRMADO);
        pedido.cambiarEstado(EstadoPedido.EN_ENTREGA);

        inventario.descontarReserva("P001", 3);
        pedido.cambiarEstado(EstadoPedido.ENTREGADO);

        verificar(pedido.getEstado() == EstadoPedido.ENTREGADO,
            "Pedido entregado");

        verificar(
            inventario.consultarCantidadTotal("P001") == 7,
            "Inventario total actualizado"
        );

        verificar(
            inventario.consultarCantidadReservada("P001") == 0,
            "Reservas descontadas"
        );

        // Simular otro pedido que sera cancelado.
        Pedido segundoPedido = new Pedido("PED002", "Heredia");

        segundoPedido.agregarDetalle(new DetallePedido(
            "P001", 2, encontrado.getPrecio()
        ));

        verificar(inventario.reservarProducto("P001", 2),
            "Reserva para segundo pedido");

        segundoPedido.cambiarEstado(EstadoPedido.CANCELADO);
        inventario.liberarReserva("P001", 2);

        verificar(
            inventario.consultarDisponibles("P001") == 7,
            "Cancelacion devuelve las unidades disponibles"
        );

        // No debe permitir reservar mas de lo disponible.
        verificar(
            !inventario.reservarProducto("P001", 8),
            "Rechaza reserva sin existencias suficientes"
        );

        System.out.println("=== INTEGRACION EXITOSA ===");
    }
}
