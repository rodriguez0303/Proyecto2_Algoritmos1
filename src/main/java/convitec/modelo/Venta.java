package convitec.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import convitec.estructuras.ListaEnlazada;

/**
 * Conserva los datos de una venta de una sede al registrar un pedido entregado.
 * Un gestor o registro de ventas posterior controlará las ventas duplicadas
 * por pedido.
 */
public final class Venta {

    private final String id;
    private final String idPedido;
    private final String codigoSede;
    private final LocalDateTime fecha;
    private final ListaEnlazada<DetallePedido> detalles;
    private final BigDecimal total;

    public Venta(String id, Pedido pedido, String codigoSede) {
        this.id = validarTexto(id, "El identificador de venta");
        this.codigoSede = validarTexto(codigoSede, "El código de sede");

        if (pedido == null || pedido.getEstado() != EstadoPedido.ENTREGADO) {
            throw new IllegalArgumentException("Se requiere un pedido entregado");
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
