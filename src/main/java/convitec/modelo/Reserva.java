
package convitec.modelo;

/**
 * Representa una reserva de productos asociada
 * a un pedido dentro del sistema ConviTEC.
 */
public class Reserva {

    public enum EstadoReserva {
        PENDIENTE,
        CONFIRMADA,
        CANCELADA,
        CONSUMIDA
    }

    private final String id;
    private final String idPedido;
    private final String codigoProducto;
    private final String sedeOrigen;
    private final String sedeDestino;
    private final int cantidad;

    private EstadoReserva estado;

    public Reserva(String id, String idPedido,
                   String codigoProducto,
                   String sedeOrigen, String sedeDestino,
                   int cantidad) {

        this.id = validarTexto(id, "ID de reserva");
        this.idPedido = validarTexto(idPedido, "ID de pedido");
        this.codigoProducto = validarTexto(
            codigoProducto, "Codigo de producto"
        );
        this.sedeOrigen = validarTexto(
            sedeOrigen, "Sede de origen"
        );
        this.sedeDestino = validarTexto(
            sedeDestino, "Sede de destino"
        );

        if (cantidad <= 0) {
            throw new IllegalArgumentException(
                "La cantidad debe ser mayor que cero"
            );
        }

        this.cantidad = cantidad;
        this.estado = EstadoReserva.PENDIENTE;
    }

    private static String validarTexto(
        String valor, String campo) {

        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(
                campo + " no puede estar vacio"
            );
        }

        return valor.trim();
    }

    public String getId() {
        return id;
    }

    public String getIdPedido() {
        return idPedido;
    }

    public String getCodigoProducto() {
        return codigoProducto;
    }

    public String getSedeOrigen() {
        return sedeOrigen;
    }

    public String getSedeDestino() {
        return sedeDestino;
    }

    public int getCantidad() {
        return cantidad;
    }

    public EstadoReserva getEstado() {
        return estado;
    }

    public void confirmar() {
        if (estado != EstadoReserva.PENDIENTE) {
            throw new IllegalStateException(
                "La reserva no puede confirmarse"
            );
        }

        estado = EstadoReserva.CONFIRMADA;
    }

    public void cancelar() {
        if (estado == EstadoReserva.CONSUMIDA) {
            throw new IllegalStateException(
                "Una reserva consumida no puede cancelarse"
            );
        }
        estado = EstadoReserva.CANCELADA;
    }

    public void consumir() {
        if (estado != EstadoReserva.CONFIRMADA) {
            throw new IllegalStateException(
                "Solo se puede consumir una reserva confirmada"
            );
        }
        estado = EstadoReserva.CONSUMIDA;
    }
}
