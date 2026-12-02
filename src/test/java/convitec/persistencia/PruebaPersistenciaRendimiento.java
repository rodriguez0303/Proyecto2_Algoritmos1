package convitec.persistencia;

import convitec.estructuras.ArbolAVL;
import convitec.estructuras.ListaEnlazada;
import convitec.inventario.ExistenciaProducto;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Producto;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;
import convitec.rutas.Entrega;
import convitec.ventas.EstadisticasVentas;
import convitec.ventas.GestorVentas;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;

/** Comprueba el rendimiento de las entregas después de cerrar y reiniciar. */
public class PruebaPersistenciaRendimiento {
    private static int correctas;

    public static void main(String[] args) throws Exception {
        Path carpeta = Files.createTempDirectory("convitec-estadisticas-");
        Sede primera = new Sede("ALAX", "Alajuela");
        GestorPedidos gestor1 = new GestorPedidos(primera);
        primera.getInventario().registrarProducto(new ExistenciaProducto("P1", 10));
        ArbolAVL<Producto> catalogo = new ArbolAVL<>();
        catalogo.insertar(new Producto("P1", "Producto", "Detalle", "Abarrotes",
                new BigDecimal("100.00")));
        EstadisticasVentas estad1 = new EstadisticasVentas(
                new GestorVentas(gestor1), catalogo, gestor1);
        Pedido pedido = new Pedido("PED-REINICIO", "Heredia");
        pedido.agregarDetalle(new DetallePedido("P1", 2, new BigDecimal("100.00")));
        verificar(gestor1.registrarPedido(pedido), "Pedido registrado");
        verificar(gestor1.confirmarPedido(pedido.getId()), "Pedido confirmado");
        verificar(gestor1.iniciarEntrega(pedido.getId()), "Inicio de entrega");
        verificar(gestor1.completarEntrega(pedido.getId(), "VENTA-REINICIO"), "Venta registrada");
        verificar(pedido.getEstado() == EstadoPedido.ENTREGADO, "Pedido entregado");
        ListaEnlazada<String> ruta = new ListaEnlazada<>();
        ruta.agregar("Alajuela");
        ruta.agregar("Heredia");
        Entrega entrega = new Entrega("ENT-REINICIO", ruta, LocalTime.of(11, 0), 20);
        entrega.agregarPedido(pedido);
        verificar(estad1.registrarEntrega(entrega), "Ruta asociada a la venta");
        verificar(estad1.calcularRendimientoPedido(pedido.getId())
                        .compareTo(new BigDecimal("10.00")) == 0,
                "Rendimiento inicial es 200 / 20 = 10");

        GestorArchivos archivos1 = new GestorArchivos(carpeta.toString(), primera, gestor1);
        archivos1.guardarTodo();
        PersistenciaEntregas.guardar(archivos1.getCarpetaSede(), estad1);
        verificar(Files.isRegularFile(archivos1.getCarpetaSede().resolve(
                PersistenciaEntregas.ARCHIVO)), "Historial persistido");

        Sede reiniciada = new Sede("ALAX", "Alajuela");
        GestorPedidos gestor2 = new GestorPedidos(reiniciada);
        GestorArchivos archivos2 = new GestorArchivos(carpeta.toString(), reiniciada, gestor2);
        verificar(archivos2.cargarTodo(), "Se restauran pedidos, reservas y ventas");
        EstadisticasVentas estad2 = new EstadisticasVentas(
                new GestorVentas(gestor2), catalogo, gestor2);
        PersistenciaEntregas.cargar(archivos2.getCarpetaSede(), estad2, gestor2);
        verificar(estad2.consultarEntregas().tamaño() == 1, "Ruta restaurada");
        verificar(estad2.calcularRendimientoPedido("PED-REINICIO")
                        .compareTo(new BigDecimal("10.00")) == 0,
                "Rendimiento conservado después del reinicio");
        verificar(estad2.obtenerPedidosMenorRendimiento().tamaño() == 1,
                "Informe de peores pedidos conserva la entrega");
        verificar(gestor2.getCantidadVentas() == 1,
                "No se duplicó la venta tras restaurar estadísticas");
        System.out.println("PruebaPersistenciaRendimiento: " + correctas
                + " verificaciones correctas, 0 fallidas.");
    }

    private static void verificar(boolean ok, String descripcion) {
        if (!ok) throw new AssertionError(descripcion);
        correctas++;
        System.out.println("OK: " + descripcion);
    }
}
