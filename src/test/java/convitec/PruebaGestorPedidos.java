
package convitec;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.inventario.Inventario;
import convitec.inventario.ExistenciaProducto;
import convitec.modelo.Pedido;
import convitec.modelo.Sede;
import convitec.modelo.Venta;
import convitec.pedidos.GestorPedidos;

public class PruebaGestorPedidos {

    private static void verificar(
            boolean condicion, String mensaje) {

        if (!condicion) {
            throw new AssertionError("FALLO: " + mensaje);
        }

        System.out.println("OK: " + mensaje);
    }

    public static void main(String[] args) throws Exception {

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

        probarEntrega();
        probarEntregaConSaldoInsuficiente();
        probarFalloAlPrepararVenta();
        probarCambioDeSaldoDuranteEntrega();
        probarReentradaDuranteEntrega();
        System.out.println("=== PRUEBAS EXITOSAS ===");
    }

    private static void probarEntrega() {
        System.out.println("\n--- ENTREGAS Y VENTAS ---");
        Sede sede = new Sede(" SJ ", "San Jose");
        Inventario inventario = sede.getInventario();
        inventario.registrarProducto(new ExistenciaProducto("P001", 10));
        inventario.registrarProducto(new ExistenciaProducto("P002", 8));
        GestorPedidos gestor = new GestorPedidos(sede);

        Pedido primero = new Pedido("PED101", "Cartago");
        primero.agregarDetalle(new DetallePedido("P001", 3, new BigDecimal("1.25")));
        primero.agregarDetalle(new DetallePedido("P002", 2, new BigDecimal("2.50")));
        verificar(gestor.registrarPedido(primero), "Se registra el primer pedido");
        verificar(!gestor.iniciarEntrega("PED101")
                && !gestor.completarEntrega("PED101", "V001")
                && !gestor.iniciarEntrega("NOEXISTE")
                && !gestor.completarEntrega("NOEXISTE", "V001"),
            "Se rechazan pedidos pendientes e inexistentes");

        Pedido segundo = new Pedido("PED102", "Heredia");
        segundo.agregarDetalle(new DetallePedido("P001", 2, new BigDecimal("1.25")));
        verificar(gestor.confirmarPedido("PED101")
                && gestor.registrarPedido(segundo)
                && gestor.confirmarPedido("PED102"),
            "Los dos pedidos reservan unidades del mismo producto");

        verificar(!gestor.completarEntrega("PED101", "V001")
                && gestor.iniciarEntrega(" PED101 ")
                && primero.getEstado() == EstadoPedido.EN_ENTREGA
                && !gestor.iniciarEntrega("PED101")
                && !gestor.cancelarPedido("PED101"),
            "Solo un pedido confirmado puede iniciar entrega una vez");
        verificar(!gestor.completarEntrega("PED101", null)
                && !gestor.completarEntrega("PED101", " ")
                && gestor.getCantidadVentas() == 0
                && inventario.consultarCantidadTotal("P001") == 10
                && inventario.consultarCantidadReservada("P001") == 5,
            "Iniciar entrega y rechazar IDs inválidos conserva el inventario");

        verificar(gestor.completarEntrega("PED101", " V001 ")
                && primero.getEstado() == EstadoPedido.ENTREGADO,
            "El primer pedido se entrega");
        Venta venta = gestor.buscarVenta("V001");
        verificar(gestor.getCantidadVentas() == 1 && venta != null
                && venta.getIdPedido().equals("PED101") && venta.getCodigoSede().equals("SJ")
                && venta.getCantidadDetalles() == 2
                && venta.getDetalle(0).getCantidad() == 3
                && venta.getDetalle(1).getCantidad() == 2
                && venta.getTotal().equals(new BigDecimal("8.75")),
            "La venta conserva el pedido, la sede, los detalles y el total");
        verificar(inventario.consultarCantidadTotal("P001") == 7
                && inventario.consultarCantidadReservada("P001") == 2
                && inventario.consultarDisponibles("P001") == 5
                && inventario.consultarCantidadTotal("P002") == 6
                && inventario.consultarCantidadReservada("P002") == 0,
            "Solo se consumen las reservas del pedido entregado");

        verificar(!gestor.completarEntrega("PED101", "V003")
                && !gestor.iniciarEntrega("PED101")
                && !gestor.cancelarPedido("PED101")
                && gestor.iniciarEntrega("PED102")
                && !gestor.completarEntrega("PED102", " V001 ")
                && segundo.getEstado() == EstadoPedido.EN_ENTREGA
                && gestor.getCantidadVentas() == 1
                && inventario.consultarCantidadTotal("P001") == 7
                && inventario.consultarCantidadReservada("P001") == 2,
            "Se rechazan la doble entrega y la reutilización del ID de venta sin descontar");
        verificar(gestor.completarEntrega("PED102", "V002")
                && gestor.getCantidadVentas() == 2
                && gestor.buscarVenta("V002").getIdPedido().equals("PED102")
                && inventario.consultarCantidadTotal("P001") == 5
                && inventario.consultarCantidadReservada("P001") == 0,
            "El segundo pedido consume sus propias unidades con otro ID de venta");

        Pedido cancelado = new Pedido("PED103", "Limon");
        verificar(gestor.registrarPedido(cancelado) && gestor.cancelarPedido("PED103")
                && !gestor.iniciarEntrega("PED103")
                && !gestor.completarEntrega("PED103", "V003"),
            "Un pedido cancelado no se puede entregar");

        Pedido sinReserva = new Pedido("PED104", "Limon");
        sinReserva.agregarDetalle(new DetallePedido("P001", 1, BigDecimal.ONE));
        verificar(gestor.registrarPedido(sinReserva), "Se registra el pedido sin reservas");
        sinReserva.cambiarEstado(EstadoPedido.CONFIRMADO);
        verificar(!gestor.iniciarEntrega("PED104"), "Iniciar entrega exige reservas del gestor");
        sinReserva.cambiarEstado(EstadoPedido.EN_ENTREGA);
        verificar(!gestor.completarEntrega("PED104", "V003") && gestor.getCantidadVentas() == 2,
            "Completar entrega también exige reservas del gestor");
    }

    private static void probarEntregaConSaldoInsuficiente() {
        Sede sede = new Sede("SJ", "San Jose");
        Inventario inventario = sede.getInventario();
        inventario.registrarProducto(new ExistenciaProducto("P001", 10));
        inventario.registrarProducto(new ExistenciaProducto("P002", 10));
        GestorPedidos gestor = new GestorPedidos(sede);

        Pedido primero = new Pedido("PED201", "Cartago");
        primero.agregarDetalle(new DetallePedido("P001", 3, BigDecimal.ONE));
        primero.agregarDetalle(new DetallePedido("P002", 2, BigDecimal.ONE));
        Pedido segundo = new Pedido("PED202", "Heredia");
        segundo.agregarDetalle(new DetallePedido("P002", 2, BigDecimal.ONE));
        verificar(gestor.registrarPedido(primero) && gestor.confirmarPedido("PED201")
                && gestor.iniciarEntrega("PED201") && gestor.registrarPedido(segundo)
                && gestor.confirmarPedido("PED202"),
            "Se preparan dos pedidos con reservas vigentes");

        // Simula una liberación de inventario por fuera del gestor.
        inventario.liberarReserva("P002", 1);
        verificar(!gestor.completarEntrega("PED201", "V201")
                && primero.getEstado() == EstadoPedido.EN_ENTREGA
                && gestor.getCantidadVentas() == 0
                && inventario.consultarCantidadTotal("P001") == 10
                && inventario.consultarCantidadReservada("P001") == 3
                && inventario.consultarCantidadTotal("P002") == 10
                && inventario.consultarCantidadReservada("P002") == 3,
            "Un faltante en el segundo producto evita cualquier descuento o venta");
        verificar(inventario.reservarProducto("P002", 1)
                && gestor.completarEntrega("PED201", "V201")
                && inventario.consultarCantidadTotal("P002") == 8
                && inventario.consultarCantidadReservada("P002") == 2,
            "Al restaurar el saldo se puede entregar conservando la otra reserva");
    }

    private static void probarReentradaDuranteEntrega() {
        Sede sede = new Sede("SJ", "San Jose");
        Inventario inventario = sede.getInventario();
        inventario.registrarProducto(new ExistenciaProducto("P001", 10));
        GestorPedidos gestor = new GestorPedidos(sede);
        Pedido primero = new Pedido("PED401", "Cartago");
        primero.agregarDetalle(new DetallePedido("P001", 2, BigDecimal.ONE) {
            private boolean primerAcceso = true;

            @Override
            public BigDecimal getPrecioUnitario() {
                if (primerAcceso) {
                    primerAcceso = false;
                    verificar(!gestor.completarEntrega("PED401", "V402"),
                        "El getter no puede completar otra vez el pedido en curso");
                    verificar(!gestor.cancelarPedido("PED402"),
                        "El getter no puede modificar las reservas de otro pedido del gestor");
                }
                return super.getPrecioUnitario();
            }
        });
        Pedido segundo = new Pedido("PED402", "Heredia");
        segundo.agregarDetalle(new DetallePedido("P001", 2, BigDecimal.ONE));
        verificar(gestor.registrarPedido(primero)
                && !new GestorPedidos(sede).registrarPedido(primero)
                && gestor.registrarPedido(segundo)
                && gestor.confirmarPedido("PED401") && gestor.confirmarPedido("PED402")
                && gestor.iniciarEntrega("PED401"),
            "Se preparan dos pedidos con reservas del mismo producto");
        try {
            primero.cambiarEstado(EstadoPedido.ENTREGADO);
            throw new AssertionError("Un pedido gestionado fue entregado directamente");
        } catch (IllegalStateException e) {
            verificar(primero.getEstado() == EstadoPedido.EN_ENTREGA,
                "El cambio directo a ENTREGADO se rechaza para pedidos gestionados");
        }
        verificar(!primero.completarEntregaConVenta(new Object(), "V401", "SJ", venta -> {
            throw new AssertionError("Se ejecutó un callback sin autorización");
        }), "Un control ajeno no puede publicar la entrega");
        verificar(gestor.completarEntrega("PED401", "V401")
                && !gestor.completarEntrega("PED401", "V403")
                && primero.getEstado() == EstadoPedido.ENTREGADO
                && gestor.getCantidadVentas() == 1 && gestor.buscarVenta("V401") != null
                && gestor.buscarVenta("V402") == null
                && inventario.consultarCantidadTotal("P001") == 8
                && inventario.consultarCantidadReservada("P001") == 2,
            "Solo se publica la venta exterior y se conserva la reserva del otro pedido");
        verificar(gestor.iniciarEntrega("PED402") && gestor.completarEntrega("PED402", "V402")
                && gestor.getCantidadVentas() == 2
                && inventario.consultarCantidadTotal("P001") == 6
                && inventario.consultarCantidadReservada("P001") == 0,
            "El segundo pedido puede usar intacta su propia reserva");
    }

    private static void probarFalloAlPrepararVenta() {
        Sede sede = new Sede("SJ", "San Jose");
        Inventario inventario = sede.getInventario();
        inventario.registrarProducto(new ExistenciaProducto("P001", 10));
        GestorPedidos gestor = new GestorPedidos(sede);
        Pedido pedido = new Pedido("PED250", "Cartago");
        pedido.agregarDetalle(new DetallePedido("P001", 3, BigDecimal.ONE) {
            private boolean primerAcceso = true;

            @Override
            public BigDecimal getPrecioUnitario() {
                if (primerAcceso) {
                    primerAcceso = false;
                    throw new IllegalStateException("Fallo simulado al preparar la venta");
                }
                return super.getPrecioUnitario();
            }
        });

        verificar(gestor.registrarPedido(pedido) && gestor.confirmarPedido("PED250")
                && gestor.iniciarEntrega("PED250"),
            "Se prepara un pedido para verificar el fallo de venta");
        verificar(!gestor.completarEntrega("PED250", "V250")
                && pedido.getEstado() == EstadoPedido.EN_ENTREGA
                && gestor.buscarVenta("V250") == null && gestor.getCantidadVentas() == 0
                && inventario.consultarCantidadTotal("P001") == 10
                && inventario.consultarCantidadReservada("P001") == 3,
            "Una excepción al preparar la venta conserva el pedido y el inventario");
        verificar(gestor.completarEntrega("PED250", "V250")
                && pedido.getEstado() == EstadoPedido.ENTREGADO
                && gestor.buscarVenta("V250") != null && gestor.getCantidadVentas() == 1
                && inventario.consultarCantidadTotal("P001") == 7
                && inventario.consultarCantidadReservada("P001") == 0,
            "Se puede reintentar con el mismo ID después del fallo");
    }

    private static void probarCambioDeSaldoDuranteEntrega() throws Exception {
        Sede sede = new Sede("SJ", "San Jose");
        Inventario inventario = sede.getInventario();
        ExistenciaProducto segundo = new ExistenciaProducto("P002", 10);
        inventario.registrarProducto(new ExistenciaProducto("P001", 10));
        inventario.registrarProducto(segundo);
        GestorPedidos gestor = new GestorPedidos(sede);
        Pedido pedido = new Pedido("PED301", "Cartago");
        CountDownLatch preparandoVenta = new CountDownLatch(1);
        CountDownLatch saldoModificado = new CountDownLatch(1);
        pedido.agregarDetalle(new DetallePedido("P001", 3, BigDecimal.ONE) {
            @Override
            public BigDecimal getPrecioUnitario() {
                preparandoVenta.countDown();
                try {
                    verificar(saldoModificado.await(5, TimeUnit.SECONDS),
                        "Se completó la escritura concurrente durante la preparación de la venta");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(e);
                }
                return super.getPrecioUnitario();
            }
        });
        pedido.agregarDetalle(new DetallePedido("P002", 2, BigDecimal.ONE));
        verificar(gestor.registrarPedido(pedido) && gestor.confirmarPedido("PED301")
                && gestor.iniciarEntrega("PED301"),
            "Se prepara una entrega con dos productos");
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            var entrega = ejecutor.submit(() -> gestor.completarEntrega("PED301", "V301"));
            try {
                verificar(preparandoVenta.await(5, TimeUnit.SECONDS), "La venta está en preparación");
                segundo.liberarReserva(1);
            } finally {
                saldoModificado.countDown();
            }
            verificar(!entrega.get(5, TimeUnit.SECONDS) && pedido.getEstado() == EstadoPedido.EN_ENTREGA
                    && gestor.buscarVenta("V301") == null && gestor.getCantidadVentas() == 0
                    && inventario.consultarCantidadTotal("P001") == 10
                    && inventario.consultarCantidadReservada("P001") == 3
                    && inventario.consultarCantidadTotal("P002") == 10
                    && inventario.consultarCantidadReservada("P002") == 1,
                "Un faltante posterior a la validación no deja descuentos, estado ni venta parciales");

            verificar(inventario.reservarProducto("P002", 1), "Se restaura el saldo reservado");
            CountDownLatch inicio = new CountDownLatch(1);
            var primerIntento = ejecutor.submit(() -> {
                verificar(inicio.await(5, TimeUnit.SECONDS), "Primer intento iniciado");
                return gestor.completarEntrega("PED301", "V301");
            });
            var segundoIntento = ejecutor.submit(() -> {
                verificar(inicio.await(5, TimeUnit.SECONDS), "Segundo intento iniciado");
                return gestor.completarEntrega("PED301", "V302");
            });
            inicio.countDown();
            verificar(primerIntento.get(5, TimeUnit.SECONDS) != segundoIntento.get(5, TimeUnit.SECONDS)
                    && pedido.getEstado() == EstadoPedido.ENTREGADO && gestor.getCantidadVentas() == 1
                    && inventario.consultarCantidadTotal("P001") == 7
                    && inventario.consultarCantidadReservada("P001") == 0
                    && inventario.consultarCantidadTotal("P002") == 8
                    && inventario.consultarCantidadReservada("P002") == 0,
                "Dos intentos concurrentes producen un descuento completo y una sola venta");
        }
    }
}
