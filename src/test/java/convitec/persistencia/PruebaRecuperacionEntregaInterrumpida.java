package convitec.persistencia;

import convitec.inventario.ExistenciaProducto;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

/** No debe perder reservas ni duplicar ventas si se reinicia a mitad de entrega. */
public class PruebaRecuperacionEntregaInterrumpida {
    private static int correctas;

    public static void main(String[] args) throws Exception {
        Path carpeta = Files.createTempDirectory("convitec-entrega-interrumpida-");
        Sede sedeA = new Sede("A-REINICIO", "Alajuela");
        sedeA.getInventario().registrarProducto(new ExistenciaProducto("P1", 5));
        GestorPedidos gestorA = new GestorPedidos(sedeA);
        Pedido pedido = new Pedido("PED-REINICIO", "Heredia");
        pedido.agregarDetalle(new DetallePedido("P1", 2, new BigDecimal("100.00")));
        verificar(gestorA.registrarPedido(pedido), "Registro inicial");
        verificar(gestorA.confirmarPedido(pedido.getId()), "Se reservaron 2 unidades");
        verificar(gestorA.iniciarEntrega(pedido.getId()), "Entrega inició sin completar venta");
        verificar(pedido.getEstado() == EstadoPedido.EN_ENTREGA, "Estado EN_ENTREGA");
        new GestorArchivos(carpeta.toString(), sedeA, gestorA).guardarTodo();

        Sede sedeB = new Sede("A-REINICIO", "Alajuela");
        GestorPedidos gestorB = new GestorPedidos(sedeB);
        GestorArchivos archivosB = new GestorArchivos(carpeta.toString(), sedeB, gestorB);
        verificar(archivosB.cargarTodo(), "Se restauró la sede");
        verificar(gestorB.buscarPedido(pedido.getId()).getEstado()
                        == EstadoPedido.EN_ENTREGA, "Se identifica entrega interrumpida");
        verificar(gestorB.recuperarEntregasInterrumpidas() == 1,
                "Se reprograma la entrega interrumpida");
        verificar(gestorB.buscarPedido(pedido.getId()).getEstado()
                        == EstadoPedido.CONFIRMADO, "Pedido recuperado como confirmado");
        verificar(sedeB.getInventario().consultarCantidadReservada("P1") == 2,
                "Las reservas se conservaron sin duplicarse");
        verificar(gestorB.iniciarEntrega(pedido.getId()), "Reiniciar entrega sin nueva reserva");
        verificar(gestorB.completarEntrega(pedido.getId(), "V-REINICIO"),
                "Entrega reanudada genera venta");
        verificar(gestorB.getCantidadVentas() == 1
                        && sedeB.getInventario().consultarCantidadTotal("P1") == 3
                        && sedeB.getInventario().consultarCantidadReservada("P1") == 0,
                "Una sola venta y descuento exacto");
        archivosB.guardarTodo();

        Sede sedeC = new Sede("A-REINICIO", "Alajuela");
        GestorPedidos gestorC = new GestorPedidos(sedeC);
        GestorArchivos archivosC = new GestorArchivos(carpeta.toString(), sedeC, gestorC);
        verificar(archivosC.cargarTodo(), "Segundo reinicio");
        verificar(gestorC.recuperarEntregasInterrumpidas() == 0, "Sin nuevas entregas por recuperar");
        verificar(gestorC.getCantidadVentas() == 1
                        && sedeC.getInventario().consultarCantidadTotal("P1") == 3,
                "Historial e inventario exactos después del segundo reinicio");
        verificar(!gestorC.completarEntrega(pedido.getId(), "V-DUPLICADA"),
                "No se permite una venta duplicada");
        System.out.println("PruebaRecuperacionEntregaInterrumpida: " + correctas
                + " verificaciones correctas, 0 fallidas.");
    }

    private static void verificar(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        correctas++;
        System.out.println("OK: " + msg);
    }
}
