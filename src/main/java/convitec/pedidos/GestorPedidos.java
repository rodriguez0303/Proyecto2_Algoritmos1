
package convitec.pedidos;

import convitec.modelo.DetallePedido;
import convitec.inventario.Inventario;
import convitec.estructuras.ListaEnlazada;
import convitec.modelo.Pedido;
import convitec.modelo.Reserva;
import convitec.modelo.Sede;
import convitec.modelo.EstadoPedido;

/**
 * Administra los pedidos y reservas de una sede.
 */
public class GestorPedidos {

    // Sede donde se registran los pedidos.
    private final Sede sedeLocal;

    // Almacena los pedidos registrados.
    private final ListaEnlazada<Pedido> pedidos;

    // Almacena las reservas asociadas a pedidos.
    private final ListaEnlazada<Reserva> reservas;

    /**
     * Constructor del gestor de pedidos.
     */
    public GestorPedidos(Sede sedeLocal) {

        if (sedeLocal == null) {
            throw new IllegalArgumentException(
                "La sede local no puede ser null"
            );
        }

        this.sedeLocal = sedeLocal;
        this.pedidos = new ListaEnlazada<>();
        this.reservas = new ListaEnlazada<>();
    }

    /**
     * Registra un pedido pendiente.
     * No permite identificadores duplicados.
     */
    public boolean registrarPedido(Pedido pedido) {

        if (pedido == null) {
            return false;
        }

        if (pedido.getEstado() != EstadoPedido.PENDIENTE) {
            return false;
        }

        if (buscarPedido(pedido.getId()) != null) {
            return false;
        }

        pedidos.agregar(pedido);
        return true;
    }

    /**
     * Busca un pedido por su identificador.
     */
    public Pedido buscarPedido(String id) {

        if (id == null || id.isBlank()) {
            return null;
        }

        String codigo = id.trim();

        for (int i = 0; i < pedidos.tamaño(); i++) {

            Pedido actual = pedidos.obtener(i);

            if (actual.getId().equals(codigo)) {
                return actual;
            }
        }

        return null;
    }

    public String getCodigoSedeLocal() {
        return sedeLocal.getCodigo();
    }

    public int getCantidadPedidos() {
        return pedidos.tamaño();
    }


    /**
     * Confirma un pedido reservando todos sus productos
     * en el inventario de la sede local.
     *
     * Si alguna reserva falla, libera las anteriores.
     */
    public synchronized boolean confirmarPedido(String idPedido) {

        Pedido pedido = buscarPedido(idPedido);

        // Verificar que el pedido exista y pueda confirmarse.
        if (pedido == null
                || pedido.getEstado() != EstadoPedido.PENDIENTE
                || pedido.getCantidadDetalles() == 0) {
            return false;
        }

        Inventario inventario = sedeLocal.getInventario();

        // Guardar temporalmente las reservas exitosas.
        ListaEnlazada<Reserva> temporales = new ListaEnlazada<>();

        for (int i = 0; i < pedido.getCantidadDetalles(); i++) {

            DetallePedido detalle = pedido.getDetalle(i);

            String codigo = detalle.getCodigoProducto();
            int cantidad = detalle.getCantidad();

            // Intentar reservar las unidades.
            boolean reservado = inventario.reservarProducto(
                codigo, cantidad
            );

            if (!reservado) {

                // Devolver todas las unidades reservadas antes.
                revertirReservas(inventario, temporales);

                return false;
            }

            // Registrar la reserva realizada.
            Reserva reserva = new Reserva(
                "RES-" + pedido.getId() + "-" + (i + 1),
                pedido.getId(),
                codigo,
                sedeLocal.getCodigo(),
                sedeLocal.getCodigo(),
                cantidad
            );

            temporales.agregar(reserva);
        }

        // Confirmar el pedido solamente si todo salió bien.
        try {
            pedido.cambiarEstado(EstadoPedido.CONFIRMADO);
        } catch (IllegalStateException e) {
            revertirReservas(inventario, temporales);
            return false;
        }

        // Guardar las reservas confirmadas.
        for (int i = 0; i < temporales.tamaño(); i++) {

            Reserva reserva = temporales.obtener(i);

            reserva.confirmar();
            reservas.agregar(reserva);
        }

        return true;
    }

    /**
     * Cancela un pedido pendiente o confirmado y devuelve sus reservas.
     */
    public synchronized boolean cancelarPedido(String idPedido) {
        Pedido pedido = buscarPedido(idPedido);

        if (pedido == null
                || (pedido.getEstado() != EstadoPedido.PENDIENTE
                    && pedido.getEstado() != EstadoPedido.CONFIRMADO)) {
            return false;
        }

        liberarReservas(pedido.getId());
        pedido.cambiarEstado(EstadoPedido.CANCELADO);
        return true;
    }

    private void liberarReservas(String idPedido) {
        Inventario inventario = sedeLocal.getInventario();

        for (int i = 0; i < reservas.tamaño(); i++) {
            Reserva reserva = reservas.obtener(i);
            if (reserva.getIdPedido().equals(idPedido)
                    && reserva.getEstado() == Reserva.EstadoReserva.CONFIRMADA) {
                inventario.liberarReserva(
                    reserva.getCodigoProducto(), reserva.getCantidad()
                );
                reserva.cancelar();
            }
        }
    }

    /**
     * Libera las reservas temporales cuando
     * no se puede confirmar un pedido.
     */
    private void revertirReservas(
            Inventario inventario,
            ListaEnlazada<Reserva> temporales) {

        for (int i = 0; i < temporales.tamaño(); i++) {

            Reserva reserva = temporales.obtener(i);

            inventario.liberarReserva(
                reserva.getCodigoProducto(),
                reserva.getCantidad()
            );

            reserva.cancelar();
        }
    }
}
