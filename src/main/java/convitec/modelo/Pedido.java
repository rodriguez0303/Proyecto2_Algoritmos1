
package convitec.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.function.Predicate;
import convitec.estructuras.ListaEnlazada;

/**
 * Representa un pedido registrado en ConviTEC.
 * Almacena sus datos y detalles mediante una lista propia.
 */
public class Pedido {

    private final String id;
    private final LocalDateTime fechaCreacion;
    private final String destino;
    private EstadoPedido estado;
    private Object controlEntrega;
    private final ListaEnlazada<DetallePedido> detalles;

    /**
     * Crea un pedido pendiente, inicialmente sin productos.
     */
    public Pedido(String id, String destino) {

        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                "El identificador no puede estar vacio"
            );
        }

        if (destino == null || destino.isBlank()) {
            throw new IllegalArgumentException(
                "El destino no puede estar vacio"
            );
        }

        this.id = id.trim();
        this.destino = destino.trim();
        this.fechaCreacion = LocalDateTime.now();
        this.estado = EstadoPedido.PENDIENTE;
        this.detalles = new ListaEnlazada<>();
    }

    public String getId() {
        return id;
    }

    public String getDestino() {
        return destino;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public synchronized EstadoPedido getEstado() {
        return estado;
    }

    /**
     * Agrega un producto al pedido.
     * Solo se permiten cambios cuando esta pendiente.
     */
    public synchronized void agregarDetalle(DetallePedido detalle) {

        if (estado != EstadoPedido.PENDIENTE) {
            throw new IllegalStateException(
                "Solo se pueden agregar productos a pedidos pendientes"
            );
        }

        if (detalle == null) {
            throw new IllegalArgumentException(
                "El detalle no puede ser null"
            );
        }

        // Evita registrar dos veces el mismo producto.
        for (int i = 0; i < detalles.tamaño(); i++) {

            DetallePedido actual = detalles.obtener(i);

            if (actual.getCodigoProducto().equals(
                    detalle.getCodigoProducto())) {

                throw new IllegalArgumentException(
                    "El producto ya existe en el pedido"
                );
            }
        }

        detalles.agregar(detalle);
    }

    /**
     * Devuelve la cantidad de productos diferentes.
     */
    public int getCantidadDetalles() {
        return detalles.tamaño();
    }

    /**
     * Obtiene un detalle segun su posicion.
     */
    public DetallePedido getDetalle(int indice) {
        return detalles.obtener(indice);
    }

    /**
     * Calcula el monto total del pedido.
     */
    public BigDecimal getTotal() {

        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i < detalles.tamaño(); i++) {

            DetallePedido detalle = detalles.obtener(i);

            total = total.add(detalle.getSubtotal());
        }

        return total;
    }

    /**
     * Vincula un pedido pendiente con el control privado de su gestor.
     */
    public final synchronized boolean vincularGestor(Object control) {
        if (control == null || controlEntrega != null || estado != EstadoPedido.PENDIENTE) {
            return false;
        }
        controlEntrega = control;
        return true;
    }

    /**
     * Prepara la venta y completa la transición cuando el gestor vinculado
     * confirma el descuento y el registro de la venta.
     */
    public final synchronized boolean completarEntregaConVenta(
            Object control, String idVenta, String codigoSede, Predicate<Venta> aplicarEntrega) {
        if (control == null || control != controlEntrega || estado != EstadoPedido.EN_ENTREGA) {
            return false;
        }
        Venta venta = Venta.prepararEntrega(idVenta, this, codigoSede);
        if (!aplicarEntrega.test(venta)) {
            return false;
        }
        estado = EstadoPedido.ENTREGADO;
        return true;
    }

    /**
     * Cambia el estado validando las transiciones.
     */
    public synchronized void cambiarEstado(EstadoPedido nuevoEstado) {

        if (nuevoEstado == null) {
            throw new IllegalArgumentException(
                "El estado no puede ser null"
            );
        }

        if (nuevoEstado == EstadoPedido.ENTREGADO && controlEntrega != null) {
            throw new IllegalStateException("La entrega debe completarla el gestor del pedido");
        }

        boolean permitido = false;

        switch (estado) {

            case PENDIENTE:
                permitido = nuevoEstado == EstadoPedido.CONFIRMADO
                         || nuevoEstado == EstadoPedido.CANCELADO;
                break;

            case CONFIRMADO:
                permitido = nuevoEstado == EstadoPedido.EN_ENTREGA
                         || nuevoEstado == EstadoPedido.CANCELADO;
                break;

            case EN_ENTREGA:
                permitido = nuevoEstado == EstadoPedido.ENTREGADO;
                break;

            case ENTREGADO:
            case CANCELADO:
                permitido = false;
                break;
        }

        if (!permitido) {
            throw new IllegalStateException(
                "Transicion de estado no permitida"
            );
        }

        if (nuevoEstado == EstadoPedido.CONFIRMADO
                && detalles.estaVacia()) {

            throw new IllegalStateException(
                "No se puede confirmar un pedido sin productos"
            );
        }

        this.estado = nuevoEstado;
    }
}
