package convitec.rutas;

import convitec.inventario.ExistenciaProducto;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;
import convitec.persistencia.GestorArchivos;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/** No debe perderse un pedido iniciado si el proceso se reinicia. */
public class PruebaReanudarEnEntrega {
    private static int correctas;

    public static void main(String[] args) throws Exception {
        String codigo = "ALAPRUEBA";
        Path carpeta = Files.createTempDirectory("convitec-reanudar-");

        Sede original = new Sede(codigo, "Alajuela");
        original.getInventario().registrarProducto(new ExistenciaProducto("P1", 4));
        GestorPedidos gestor = new GestorPedidos(original);
        Pedido p = new Pedido("P-REANUDAR", "Heredia");
        p.agregarDetalle(new DetallePedido("P1", 2, new BigDecimal("7.00")));
        verificar(gestor.registrarPedido(p), "Registrar pedido");
        verificar(gestor.confirmarPedido(p.getId()), "Confirmar y reservar");
        verificar(gestor.iniciarEntrega(p.getId()), "Iniciar entrega");
        verificar(p.getEstado() == EstadoPedido.EN_ENTREGA,
                "Pedido a medio entregar antes del reinicio");
        new GestorArchivos(carpeta.toString(), original, gestor).guardarTodo();

        Sede recuperada = new Sede(codigo, "Alajuela");
        GestorPedidos nuevoGestor = new GestorPedidos(recuperada);
        verificar(new GestorArchivos(carpeta.toString(), recuperada, nuevoGestor)
                .cargarTodo(), "Leer archivos guardados");
        Pedido recuperado = nuevoGestor.buscarPedido("P-REANUDAR");
        verificar(recuperado != null && recuperado.getEstado() == EstadoPedido.EN_ENTREGA,
                "Recuperación conserva el estado EN_ENTREGA");
        verificar(recuperada.getInventario().consultarCantidadReservada("P1") == 2,
                "Reserva conservada tras el reinicio");

        GrafoDistribucion grafo = new CargadorGrafoJSON().construirGrafo(
                "{\"rutas\":[{\"origen\":\"Alajuela\",\"destino\":\"Heredia\",\"tiempo\":20}]}");
        ZoneId zona = ZoneId.of("America/Costa_Rica");
        Clock reloj = Clock.fixed(LocalDateTime.of(2026, 12, 2, 11, 0)
                .atZone(zona).toInstant(), zona);
        PlanificadorEntregas plan = new PlanificadorEntregas(
                grafo, nuevoGestor, "Alajuela", reloj);
        plan.restaurarEnEntrega(recuperado);
        verificar(plan.generarRecorrido().tamaño() == 1,
                "La ruta interrumpida vuelve a planificarse");
        plan.ejecutarEntregas();
        verificar(recuperado.getEstado() == EstadoPedido.ENTREGADO,
                "Pedido en entrega se completa después del reinicio");
        verificar(nuevoGestor.getCantidadVentas() == 1,
                "Se genera exactamente una venta");
        verificar(recuperada.getInventario().consultarCantidadTotal("P1") == 2,
                "No se descuenta dos veces el inventario");
        plan.ejecutarEntregas();
        verificar(nuevoGestor.getCantidadVentas() == 1,
                "Repetir la misma salida no genera ventas duplicadas");

        new GestorArchivos(carpeta.toString(), recuperada, nuevoGestor).guardarTodo();
        Sede tercera = new Sede(codigo, "Alajuela");
        GestorPedidos tercero = new GestorPedidos(tercera);
        new GestorArchivos(carpeta.toString(), tercera, tercero).cargarTodo();
        verificar(tercero.getCantidadVentas() == 1
                && tercero.buscarPedido("P-REANUDAR").getEstado() == EstadoPedido.ENTREGADO,
                "Segundo reinicio conserva venta y pedido entregado");

        System.out.println("PruebaReanudarEnEntrega: " + correctas
                + " verificaciones correctas, 0 fallidas.");
    }

    private static void verificar(boolean ok, String mensaje) {
        if (!ok) {
            throw new AssertionError(mensaje);
        }
        correctas++;
        System.out.println("OK: " + mensaje);
    }
}
