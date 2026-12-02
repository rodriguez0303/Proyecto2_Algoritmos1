
package convitec.pedidos;

import convitec.modelo.DetallePedido;
import convitec.inventario.Inventario;
import convitec.estructuras.ListaEnlazada;
import convitec.modelo.Pedido;
import convitec.modelo.Reserva;
import convitec.modelo.Sede;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Venta;

/**
 * Administra los pedidos, reservas y ventas de una sede.
 * Cada instancia sincroniza sus propias operaciones y mantiene su propio
 * registro de ventas. Debe usarse un único gestor por inventario local para
 * compartir la titularidad de las reservas y la unicidad de las ventas.
 * El inventario coordina los descuentos de lotes y las escrituras concurrentes.
 */
public class GestorPedidos {

    // Sede donde se registran los pedidos.
    private final Sede sedeLocal;

    // Almacena los pedidos registrados.
    private final ListaEnlazada<Pedido> pedidos;

    // Almacena las reservas asociadas a pedidos.
    private final ListaEnlazada<Reserva> reservas;

    private final ListaEnlazada<Venta> ventas;
    private final Object controlEntrega = new Object();
    private boolean entregaEnCurso;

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
        this.ventas = new ListaEnlazada<>();
    }

    /**
     * Registra un pedido pendiente.
     * No permite identificadores duplicados.
     */
    public synchronized boolean registrarPedido(Pedido pedido) {

        if (entregaEnCurso || pedido == null) {
            return false;
        }

        if (pedido.getEstado() != EstadoPedido.PENDIENTE) {
            return false;
        }

        if (buscarPedido(pedido.getId()) != null || !pedido.vincularGestor(controlEntrega)) {
            return false;
        }

        pedidos.agregar(pedido);
        return true;
    }

    /**
     * Busca un pedido por su identificador.
     */
    public synchronized Pedido buscarPedido(String id) {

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

    public synchronized int getCantidadPedidos() {
        return pedidos.tamaño();
    }

    // Permite consultar un pedido mediante su posicion,utilizando la lista enlazada de pedidos
    public synchronized Pedido obtenerPedido(int indice) {

        // Clase ListaEnlazada, metodo obtener(int indice).
        return pedidos.obtener(indice);
    }

    public synchronized int getCantidadVentas() {
        return ventas.tamaño();
    }

    // Método que permite consultar una venta registrada en la sede local,
        // utilizando la posición que ocupa dentro de la lista de ventas.
    public synchronized Venta obtenerVenta(int indice) {

        // Clase ListaEnlazada, método obtener(int indice).
            // Busca la venta en la posición indicada y retorna el objeto Venta.
        return ventas.obtener(indice);
    }

    public synchronized Venta buscarVenta(String idVenta) {
        if (idVenta == null || idVenta.isBlank()) {
            return null;
        }

        String codigo = idVenta.trim();
        for (int i = 0; i < ventas.tamaño(); i++) {
            Venta venta = ventas.obtener(i);
            if (venta.getId().equals(codigo)) {
                return venta;
            }
        }
        return null;
    }


    ////////////////////
    // PERSISTENCIA (agregado en Etapa 3 - Persistencia, José)
    // GestorArchivos necesita LEER los pedidos, reservas y ventas para guardarlos
    // y REINYECTARLOS al reiniciar la sede. Las listas internas son privadas, así
    // que se exponen COPIAS (nadie de afuera puede agregar o quitar elementos) y
    // métodos de restauración que solo funcionan con el gestor vacío.
    ////////////////////

    // Copia de la lista de pedidos (mismos objetos, lista nueva). O(n²) por obtener(i).
    public synchronized ListaEnlazada<Pedido> obtenerPedidos() {
        return copiar(pedidos);
    }

    // Copia de la lista de reservas.
    public synchronized ListaEnlazada<Reserva> obtenerReservas() {
        return copiar(reservas);
    }

    // Copia de la lista de ventas.
    public synchronized ListaEnlazada<Venta> obtenerVentas() {
        return copiar(ventas);
    }

    private static <T> ListaEnlazada<T> copiar(ListaEnlazada<T> origen) {
        ListaEnlazada<T> copia = new ListaEnlazada<>();
        for (int i = 0; i < origen.tamaño(); i++) {
            copia.agregar(origen.obtener(i));
        }
        return copia;
    }

    /**
     * Reinyecta pedidos y reservas leídos de archivo (reconstrucción al iniciar).
     * Solo se permite con el gestor vacío. Primero valida todo y después agrega,
     * para no dejar el gestor a medias si los datos vienen mal.
     */
    public synchronized void restaurarPedidos(ListaEnlazada<Pedido> pedidosGuardados,
                                              ListaEnlazada<Reserva> reservasGuardadas) {
        if (pedidosGuardados == null || reservasGuardadas == null) {
            throw new IllegalArgumentException("Las listas a restaurar no pueden ser null");
        }
        if (!pedidos.estaVacia() || !reservas.estaVacia() || !ventas.estaVacia()) {
            throw new IllegalStateException("Solo se puede restaurar un gestor vacío");
        }

        // Validación: ids de pedido únicos.
        for (int i = 0; i < pedidosGuardados.tamaño(); i++) {
            String id = pedidosGuardados.obtener(i).getId();
            for (int j = i + 1; j < pedidosGuardados.tamaño(); j++) {
                if (pedidosGuardados.obtener(j).getId().equals(id)) {
                    throw new IllegalArgumentException("Pedido repetido: " + id);
                }
            }
        }

        // Validación: cada reserva tiene id único y su pedido existe.
        for (int i = 0; i < reservasGuardadas.tamaño(); i++) {
            Reserva r = reservasGuardadas.obtener(i);
            if (buscarEn(pedidosGuardados, r.getIdPedido()) == null) {
                throw new IllegalArgumentException("La reserva " + r.getId() + " no tiene pedido");
            }
            for (int j = i + 1; j < reservasGuardadas.tamaño(); j++) {
                if (reservasGuardadas.obtener(j).getId().equals(r.getId())) {
                    throw new IllegalArgumentException("Reserva repetida: " + r.getId());
                }
            }
        }

        // Inserción: se vincula cada pedido a este gestor igual que en registrarPedido.
        for (int i = 0; i < pedidosGuardados.tamaño(); i++) {
            Pedido pedido = pedidosGuardados.obtener(i);
            if (!pedido.vincularGestor(controlEntrega)) {
                throw new IllegalStateException("El pedido " + pedido.getId() + " ya pertenece a otro gestor");
            }
            pedidos.agregar(pedido);
        }
        for (int i = 0; i < reservasGuardadas.tamaño(); i++) {
            reservas.agregar(reservasGuardadas.obtener(i));
        }
    }

    /**
     * Reinyecta el historial de ventas. Debe llamarse después de restaurarPedidos.
     * Mantiene la regla de una sola venta por pedido (no hay doble venta al reiniciar).
     */
    public synchronized void restaurarVentas(ListaEnlazada<Venta> ventasGuardadas) {
        if (ventasGuardadas == null) {
            throw new IllegalArgumentException("La lista de ventas no puede ser null");
        }
        if (!ventas.estaVacia()) {
            throw new IllegalStateException("Las ventas ya fueron restauradas");
        }

        for (int i = 0; i < ventasGuardadas.tamaño(); i++) {
            Venta v = ventasGuardadas.obtener(i);
            if (buscarPedido(v.getIdPedido()) == null) {
                throw new IllegalArgumentException("La venta " + v.getId() + " no tiene pedido");
            }
            for (int j = i + 1; j < ventasGuardadas.tamaño(); j++) {
                Venta otra = ventasGuardadas.obtener(j);
                if (otra.getId().equals(v.getId()) || otra.getIdPedido().equals(v.getIdPedido())) {
                    throw new IllegalArgumentException("Venta duplicada: " + v.getId());
                }
            }
        }

        for (int i = 0; i < ventasGuardadas.tamaño(); i++) {
            ventas.agregar(ventasGuardadas.obtener(i));
        }
    }

    private static Pedido buscarEn(ListaEnlazada<Pedido> lista, String id) {
        for (int i = 0; i < lista.tamaño(); i++) {
            if (lista.obtener(i).getId().equals(id)) {
                return lista.obtener(i);
            }
        }
        return null;
    }

    /**
     * Confirma un pedido reservando todos sus productos
     * en el inventario de la sede local.
     *
     * Si alguna reserva falla, libera las anteriores.
     */
    public synchronized boolean confirmarPedido(String idPedido) {
        if (entregaEnCurso) {
            return false;
        }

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
     * Recuperación segura tras un cierre interrumpido: los pedidos EN_ENTREGA
     * sin venta asociada se reprograman. Nunca se descuentan ni venden dos veces.
     */
    public synchronized int recuperarEntregasInterrumpidas() {
        int recuperadas = 0;
        for (int i = 0; i < pedidos.tamaño(); i++) {
            Pedido p = pedidos.obtener(i);
            if (p.getEstado() != EstadoPedido.EN_ENTREGA) {
                continue;
            }
            for (int j = 0; j < ventas.tamaño(); j++) {
                if (ventas.obtener(j).getIdPedido().equals(p.getId())) {
                    throw new IllegalStateException(
                            "Pedido en entrega con venta registrada; datos inconsistentes: " + p.getId());
                }
            }
            if (validarReservasEntrega(p, sedeLocal.getInventario()) == null
                    || !p.recuperarEntregaInterrumpida(controlEntrega)) {
                throw new IllegalStateException(
                        "No se puede restaurar la entrega interrumpida " + p.getId());
            }
            recuperadas++;
        }
        return recuperadas;
    }

    /**
     * Cancela un pedido pendiente o confirmado y devuelve sus reservas.
     */
    public synchronized boolean cancelarPedido(String idPedido) {
        if (entregaEnCurso) {
            return false;
        }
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

    /**
     * Inicia la entrega de un pedido confirmado con reservas locales vigentes.
     */
    public synchronized boolean iniciarEntrega(String idPedido) {
        if (entregaEnCurso) {
            return false;
        }
        Pedido pedido = buscarPedido(idPedido);
        if (pedido == null || pedido.getEstado() != EstadoPedido.CONFIRMADO
                || validarReservasEntrega(pedido, sedeLocal.getInventario()) == null) {
            return false;
        }

        try {
            pedido.cambiarEstado(EstadoPedido.EN_ENTREGA);
        } catch (IllegalStateException e) {
            return false;
        }
        return true;
    }

    /**
     * Completa la entrega y registra una venta con un identificador único
     * dentro de este gestor.
     */
    public synchronized boolean completarEntrega(String idPedido, String idVenta) {
        if (entregaEnCurso) {
            return false;
        }

        entregaEnCurso = true;
        try {
            return completarEntregaLocal(idPedido, idVenta);
        } catch (IllegalArgumentException | IllegalStateException | ArithmeticException e) {
            return false;
        } finally {
            entregaEnCurso = false;
        }
    }

    private boolean completarEntregaLocal(String idPedido, String idVenta) {
        Pedido pedido = buscarPedido(idPedido);
        if (pedido == null || pedido.getEstado() != EstadoPedido.EN_ENTREGA
                || idVenta == null || idVenta.isBlank()) {
            return false;
        }

        String codigoVenta = idVenta.trim();
        if (codigoVenta.isBlank() || !ventaDisponible(codigoVenta, pedido.getId())) {
            return false;
        }

        Inventario inventario = sedeLocal.getInventario();
        synchronized (inventario) {
            if (validarReservasEntrega(pedido, inventario) == null) {
                return false;
            }
            return pedido.completarEntregaConVenta(controlEntrega, codigoVenta, sedeLocal.getCodigo(),
                    venta -> ventas.agregarSi(venta, () -> descontarEntrega(inventario, pedido, venta)));
        }
    }

    private boolean ventaDisponible(String idVenta, String idPedido) {
        for (int i = 0; i < ventas.tamaño(); i++) {
            Venta existente = ventas.obtener(i);
            if (existente.getId().equals(idVenta) || existente.getIdPedido().equals(idPedido)) {
                return false;
            }
        }
        return true;
    }

    private boolean descontarEntrega(Inventario inventario, Pedido pedido, Venta venta) {
        if (pedido.getEstado() != EstadoPedido.EN_ENTREGA
                || !venta.getIdPedido().equals(pedido.getId())
                || !ventaDisponible(venta.getId(), venta.getIdPedido())) {
            return false;
        }
        ListaEnlazada<Reserva> paraEntregar = validarReservasEntrega(pedido, inventario);
        if (paraEntregar == null || paraEntregar.tamaño() != venta.getCantidadDetalles()) {
            return false;
        }

        int cantidadDetalles = paraEntregar.tamaño();
        String[] codigos = new String[cantidadDetalles];
        int[] cantidades = new int[cantidadDetalles];
        long[] minimos = new long[cantidadDetalles];
        for (int i = 0; i < cantidadDetalles; i++) {
            Reserva reserva = paraEntregar.obtener(i);
            DetallePedido detalleVendido = venta.getDetalle(i);
            if (!reserva.getCodigoProducto().equals(detalleVendido.getCodigoProducto())
                    || reserva.getCantidad() != detalleVendido.getCantidad()) {
                return false;
            }
            codigos[i] = reserva.getCodigoProducto();
            cantidades[i] = reserva.getCantidad();
            minimos[i] = saldoRequerido(codigos[i]);
        }
        if (!inventario.descontarReservas(codigos, cantidades, minimos)) {
            return false;
        }
        for (int i = 0; i < cantidadDetalles; i++) {
            paraEntregar.obtener(i).consumir();
        }
        return true;
    }

    /**
     * Comprueba que cada detalle tenga su reserva confirmada en la sede local.
     */
    private ListaEnlazada<Reserva> validarReservasEntrega(Pedido pedido, Inventario inventario) {
        String codigoSede = sedeLocal.getCodigo().trim();
        int cantidadDetalles = pedido.getCantidadDetalles();
        ListaEnlazada<Reserva> locales = new ListaEnlazada<>();

        // Las reservas se registran en el mismo orden que los detalles.
        for (int i = 0; i < reservas.tamaño(); i++) {
            Reserva reserva = reservas.obtener(i);
            if (!reserva.getIdPedido().equals(pedido.getId())) {
                continue;
            }
            if (locales.tamaño() == cantidadDetalles
                    || reserva.getEstado() != Reserva.EstadoReserva.CONFIRMADA
                    || !reserva.getSedeOrigen().equals(codigoSede)
                    || !reserva.getSedeDestino().equals(codigoSede)) {
                return null;
            }

            DetallePedido detalle = pedido.getDetalle(locales.tamaño());
            if (!reserva.getCodigoProducto().equals(detalle.getCodigoProducto())
                    || reserva.getCantidad() != detalle.getCantidad()
                    || !haySaldoReservado(inventario, reserva.getCodigoProducto())) {
                return null;
            }
            locales.agregar(reserva);
        }

        return !locales.estaVacia() && locales.tamaño() == cantidadDetalles ? locales : null;
    }

    private boolean haySaldoReservado(Inventario inventario, String codigoProducto) {
        int reservadas = inventario.consultarCantidadReservada(codigoProducto);
        return saldoRequerido(codigoProducto) <= reservadas
                && reservadas <= inventario.consultarCantidadTotal(codigoProducto);
    }

    private long saldoRequerido(String codigoProducto) {
        long requeridas = 0;
        for (int i = 0; i < reservas.tamaño(); i++) {
            Reserva reserva = reservas.obtener(i);
            if (reserva.getEstado() == Reserva.EstadoReserva.CONFIRMADA
                    && reserva.getCodigoProducto().equals(codigoProducto)) {
                requeridas += reserva.getCantidad();
            }
        }
        return requeridas;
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
