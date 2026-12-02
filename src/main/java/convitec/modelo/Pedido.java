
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

    // true solo si el pedido se reconstruyó desde archivo (Pedido.restaurar).
    // Permite vincularlo a su gestor aunque ya no esté PENDIENTE (ver vincularGestor).
    private boolean restaurado;

    /**
     * Crea un pedido pendiente, inicialmente sin productos.
     */
    public Pedido(String id, String destino) {
        this(id, destino, LocalDateTime.now());
    }

    ////////////////////
    // Constructor privado con fecha (agregado en Etapa 3 - Persistencia, José).
    // El público delega aquí con LocalDateTime.now(); restaurar() lo usa con la
    // fecha original leída del archivo.
    private Pedido(String id, String destino, LocalDateTime fechaCreacion) {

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

        if (fechaCreacion == null) {
            throw new IllegalArgumentException(
                    "La fecha de creacion no puede ser null"
            );
        }

        this.id = id.trim();
        this.destino = destino.trim();
        this.fechaCreacion = fechaCreacion;
        this.estado = EstadoPedido.PENDIENTE;
        this.detalles = new ListaEnlazada<>();
    }

    ////////////////////
    // RESTAURACIÓN DESDE ARCHIVO (agregado en Etapa 3 - Persistencia, José)
    // Al reiniciar la sede, el pedido debe volver con su fecha y estado
    // originales. No se repiten las transiciones (PENDIENTE -> CONFIRMADO ->
    // EN_ENTREGA -> ENTREGADO) porque eso cambiaría la fecha y, en el caso de
    // ENTREGADO, obligaría a pasar otra vez por la entrega (riesgo de doble venta).
    // Solo lo usa convitec.persistencia.PersistenciaPedidosVentas.
    public static Pedido restaurar(String id, String destino, LocalDateTime fechaCreacion,
                                   EstadoPedido estado, ListaEnlazada<DetallePedido> detallesGuardados) {

        if (fechaCreacion == null || estado == null || detallesGuardados == null) {
            throw new IllegalArgumentException("Datos incompletos para restaurar el pedido");
        }

        // El pedido nace PENDIENTE, así agregarDetalle() valida duplicados.
        Pedido pedido = new Pedido(id, destino, fechaCreacion);
        for (int i = 0; i < detallesGuardados.tamaño(); i++) {
            pedido.agregarDetalle(detallesGuardados.obtener(i));
        }

        // Misma regla que cambiarEstado: un pedido confirmado (o posterior) tiene productos.
        if (estado != EstadoPedido.PENDIENTE && estado != EstadoPedido.CANCELADO
                && pedido.detalles.estaVacia()) {
            throw new IllegalStateException("Un pedido " + estado + " debe tener productos");
        }

        pedido.estado = estado;
        pedido.restaurado = true;
        return pedido;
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
     * Excepción (Etapa 3): un pedido restaurado desde archivo puede vincularse
     * en cualquier estado, porque al reiniciar ya puede estar CONFIRMADO o
     * EN_ENTREGA y el gestor nuevo necesita el control para completar la entrega.
     */
    public final synchronized boolean vincularGestor(Object control) {
        if (control == null || controlEntrega != null
                || (estado != EstadoPedido.PENDIENTE && !restaurado)) {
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
     * Recupera una entrega interrumpida DESPUÉS de restaurar del disco.
     * Solo su GestorPedidos puede solicitarlo usando el control privado.
     * Se conserva la reserva existente y se reprograma como CONFIRMADO.
     */
    public synchronized boolean recuperarEntregaInterrumpida(Object control) {
        if (!restaurado || control == null || control != controlEntrega
                || estado != EstadoPedido.EN_ENTREGA) {
            return false;
        }
        estado = EstadoPedido.CONFIRMADO;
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
