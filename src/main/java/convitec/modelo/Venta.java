package convitec.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import convitec.estructuras.ListaEnlazada;

/**
 * Conserva los datos de una venta de una sede al registrar un pedido entregado.
 * El gestor de pedidos controla las ventas duplicadas por pedido.
 */
public final class Venta {

    private final String id;
    private final String idPedido;
    private final String codigoSede;
    private final LocalDateTime fecha;
    private final ListaEnlazada<DetallePedido> detalles;
    private final BigDecimal total;

    public Venta(String id, Pedido pedido, String codigoSede) {
        this(id, pedido, codigoSede, EstadoPedido.ENTREGADO);
    }

    // Pedido prepara la venta antes de aplicar la transición definitiva.
    static Venta prepararEntrega(String id, Pedido pedido, String codigoSede) {
        return new Venta(id, pedido, codigoSede, EstadoPedido.EN_ENTREGA);
    }

    private Venta(String id, Pedido pedido, String codigoSede, EstadoPedido estadoRequerido) {
        this.id = validarTexto(id, "El identificador de venta");
        this.codigoSede = validarTexto(codigoSede, "El código de sede");

        if (pedido == null || pedido.getEstado() != estadoRequerido) {
            throw new IllegalArgumentException("Se requiere un pedido en estado " + estadoRequerido);
        }

        int cantidadDetalles = pedido.getCantidadDetalles();
        if (cantidadDetalles == 0) {
            throw new IllegalArgumentException("El pedido debe tener productos");
        }

        this.idPedido = validarTexto(pedido.getId(), "El identificador de pedido");
        this.fecha = LocalDateTime.now();
        this.detalles = new ListaEnlazada<>();

        for (int i = 0; i < cantidadDetalles; i++) {
            DetallePedido detalle = pedido.getDetalle(i);
            detalles.agregar(new DetallePedido(
                    detalle.getCodigoProducto(),
                    detalle.getCantidad(),
                    detalle.getPrecioUnitario()
            ));
        }

        this.total = calcularTotal();
    }

    ////////////////////
    // RESTAURACIÓN DESDE ARCHIVO (agregado en Etapa 3 - Persistencia, José)
    // El constructor público exige un Pedido ENTREGADO y usa la fecha actual.
    // Al reiniciar la sede se necesita reconstruir la venta TAL COMO SE GUARDÓ
    // (mismo id, misma fecha, mismos detalles), sin volver a pasar por la entrega.
    // Solo lo usa convitec.persistencia.PersistenciaPedidosVentas.
    public static Venta restaurar(String id, String idPedido, String codigoSede,
                                  LocalDateTime fecha, ListaEnlazada<DetallePedido> detalles) {
        return new Venta(id, idPedido, codigoSede, fecha, detalles);
    }

    private Venta(String id, String idPedido, String codigoSede,
                  LocalDateTime fecha, ListaEnlazada<DetallePedido> detallesGuardados) {
        this.id = validarTexto(id, "El identificador de venta");
        this.idPedido = validarTexto(idPedido, "El identificador de pedido");
        this.codigoSede = validarTexto(codigoSede, "El código de sede");

        if (fecha == null) {
            throw new IllegalArgumentException("La fecha de la venta no puede ser null");
        }
        if (detallesGuardados == null || detallesGuardados.estaVacia()) {
            throw new IllegalArgumentException("La venta debe tener productos");
        }

        this.fecha = fecha;
        this.detalles = new ListaEnlazada<>();

        // Se copian los detalles para que la venta no comparta la lista.
        for (int i = 0; i < detallesGuardados.tamaño(); i++) {
            DetallePedido detalle = detallesGuardados.obtener(i);
            detalles.agregar(new DetallePedido(
                    detalle.getCodigoProducto(),
                    detalle.getCantidad(),
                    detalle.getPrecioUnitario()
            ));
        }

        this.total = calcularTotal();
    }

    private static String validarTexto(String valor, String campo) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(campo + " no puede estar vacío");
        }
        return valor.trim();
    }

    public String getId() {
        return id;
    }

    public String getIdPedido() {
        return idPedido;
    }

    public String getCodigoSede() {
        return codigoSede;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public int getCantidadDetalles() {
        return detalles.tamaño();
    }

    public DetallePedido getDetalle(int indice) {
        return detalles.obtener(indice);
    }

    public BigDecimal getTotal() {
        return total;
    }

    public BigDecimal calcularTotal() {
        BigDecimal suma = BigDecimal.ZERO;

        for (int i = 0; i < detalles.tamaño(); i++) {
            suma = suma.add(detalles.obtener(i).getSubtotal());
        }

        return suma;
    }
}
