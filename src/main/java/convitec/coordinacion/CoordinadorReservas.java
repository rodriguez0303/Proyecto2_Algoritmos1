package convitec.coordinacion;

import convitec.estructuras.ListaEnlazada;
import convitec.inventario.Inventario;
import convitec.inventario.InventarioGlobal;
import convitec.mensajeria.GestorMensajeria;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Reserva;
import convitec.modelo.Reserva.EstadoReserva;
import convitec.pedidos.GestorPedidos;
import convitec.rutas.PlanificadorEntregas;

// Coordina las reservas distribuidas de un pedido. Responde al enunciado: si un
// pedido requiere productos de otra sede se reserva en esa sede y se verifica la
// ruta; si no se puede completar se cancela el pedido completo y se libera lo
// reservado; si se puede entregar se rebajan los inventarios de las sedes.
// Se hace en dos fases, parecido a un two-phase commit:
// Fase 1, procesarReserva(p): valida la ruta, calcula el plan y aparta las unidades
// en cada sede. Si algo falla devuelve todo y cancela el pedido con un motivo.
// Fase 2, confirmarReserva(id): trae las unidades a la sede local, confirma el pedido
// en GestorPedidos y ordena a las remotas rebajar lo que aportaron. O bien
// cancelarReserva(id) devuelve todo.
// Después de confirmar, el pedido sigue el flujo de las etapas anteriores
// (PlanificadorEntregas, entrega y Venta en GestorPedidos), así no se duplica esa
// lógica.
// Los métodos públicos son synchronized para que dos solicitudes sobre el mismo
// pedido no se mezclen. Orden de bloqueo: CoordinadorReservas, GestorPedidos,
// Inventario; es el mismo que ya usan GestorPedidos y PlanificadorEntregas.

public class CoordinadorReservas {

    // Distinto del "RES-" de GestorPedidos para no repetir identificadores.
    public static final String PREFIJO_RESERVA = "RC-";

    private final GestorPedidos gestorPedidos;
    private final InventarioGlobal inventarioGlobal;
    private final GestorMensajeria gestorMensajeria;
    private final CoordinadorAbastecimiento abastecimiento;

    // Historial de asignaciones, incluidas las canceladas, para poder explicar por qué
    // se canceló un pedido (composición 1 a 0..* del UML).
    private final ListaEnlazada<AsignacionInventario> asignaciones;

    // Una Reserva por fila del plan: guarda qué sede aporta qué producto.
    private final ListaEnlazada<Reserva> reservas;

    // Opcional. Si está configurado, se valida la ruta antes de reservar.
    private PlanificadorEntregas planificador;


    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    public CoordinadorReservas(GestorPedidos gestorPedidos, InventarioGlobal inventarioGlobal,
                               GestorMensajeria gestorMensajeria) {
        this(gestorPedidos, inventarioGlobal, gestorMensajeria,
                inventarioGlobal == null || gestorMensajeria == null ? null
                        : new CoordinadorAbastecimiento(inventarioGlobal, gestorMensajeria));
    }

    // Del paquete, para que las pruebas usen un abastecimiento que simula la conexión.
    // Las tres piezas deben ser de la misma sede; si no, se reservaría en un inventario
    // y se confirmaría en otro.
    CoordinadorReservas(GestorPedidos gestorPedidos, InventarioGlobal inventarioGlobal,
                        GestorMensajeria gestorMensajeria, CoordinadorAbastecimiento abastecimiento) {

        if (gestorPedidos == null || inventarioGlobal == null
                || gestorMensajeria == null || abastecimiento == null) {
            throw new IllegalArgumentException(
                    "Se requieren el gestor de pedidos, el inventario global y la mensajería.");
        }

        String codigo = inventarioGlobal.getSedeLocal().getCodigo();
        if (!codigo.equals(gestorPedidos.getCodigoSedeLocal())
                || !codigo.equals(gestorMensajeria.getCodigoSede())) {
            throw new IllegalArgumentException("Los gestores pertenecen a sedes distintas.");
        }

        this.gestorPedidos = gestorPedidos;
        this.inventarioGlobal = inventarioGlobal;
        this.gestorMensajeria = gestorMensajeria;
        this.abastecimiento = abastecimiento;
        this.asignaciones = new ListaEnlazada<>();
        this.reservas = new ListaEnlazada<>();
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Lo llama quien arma la sede (InicializadorSede / AplicacionConviTEC).
    public synchronized void configurarValidacionRuta(PlanificadorEntregas planificador) {
        this.planificador = planificador;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Fase 1. El pedido debe estar registrado en GestorPedidos y PENDIENTE.
    // true: todas las unidades quedaron apartadas y la reserva queda PENDIENTE.
    // false: el pedido no es válido (no se toca nada) o no se pudo completar (se cancela
    // y el motivo se consulta con consultarMotivo()).
    public synchronized boolean procesarReserva(Pedido p) {

        if (p == null || gestorPedidos.buscarPedido(p.getId()) != p
                || p.getEstado() != EstadoPedido.PENDIENTE
                || p.getCantidadDetalles() == 0) {
            return false;
        }

        // Solo una asignación activa por pedido.
        AsignacionInventario anterior = buscarAsignacion(p.getId());
        if (anterior != null && anterior.getEstado() != EstadoReserva.CANCELADA) {
            return false;
        }

        AsignacionInventario asig = new AsignacionInventario(p.getId());
        asignaciones.agregar(asig);

        // La ruta va primero: el resultado es el mismo que reservar y después verificar,
        // pero sin enviar mensajes para un pedido que se va a cancelar.
        if (planificador != null && !planificador.validarDestino(p.getDestino())) {
            return fallar(asig, "Destino inalcanzable desde la sede "
                    + gestorPedidos.getCodigoSedeLocal() + ": " + p.getDestino());
        }

        asig.calcularAsignacion(p, inventarioGlobal);
        if (!asig.estaCompleta()) {
            return fallar(asig, asig.getMotivo());
        }

        String motivo = abastecimiento.reservarExistencias(asig);
        if (motivo != null) {
            return fallar(asig, motivo);
        }

        // Se guarda una Reserva por fila: sedeOrigen es quien aporta y sedeDestino la
        // sede donde se registró el pedido.
        ListaEnlazada<Asignacion> plan = asig.obtenerAsignaciones();
        String sedeLocal = gestorPedidos.getCodigoSedeLocal();
        for (int i = 0; i < plan.tamaño(); i++) {
            Asignacion a = plan.obtener(i);
            reservas.agregar(new Reserva(PREFIJO_RESERVA + p.getId() + "-" + (i + 1),
                    p.getId(), a.getCodigoProducto(), a.getSede(), sedeLocal, a.getCantidad()));
        }
        return true;
    }

    // Cancela la asignación y el pedido completo, como pide el enunciado.
    private boolean fallar(AsignacionInventario asig, String motivo) {
        asig.cancelar(motivo);
        gestorPedidos.cancelarPedido(asig.getIdPedido());
        return false;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Fase 2. Con GestorPedidos e Inventario bloqueados se trasladan las unidades y se
    // confirma el pedido; ya sin esos bloqueos se envían los DESCUENTO a las remotas.
    // IllegalArgumentException si el pedido no tiene reserva. IllegalStateException si
    // ya no se puede confirmar; en ese caso la reserva se cancela y se devuelve todo.
    public synchronized void confirmarReserva(String idPedido) {

        AsignacionInventario asig = exigirAsignacion(idPedido);
        if (asig.getEstado() != EstadoReserva.PENDIENTE) {
            throw new IllegalStateException("La reserva del pedido " + idPedido
                    + " ya está " + asig.getEstado() + ".");
        }

        Inventario inventario = inventarioGlobal.getSedeLocal().getInventario();

        synchronized (gestorPedidos) {

            // Entre las dos fases alguien pudo cancelar el pedido o agregarle un producto.
            Pedido p = gestorPedidos.buscarPedido(asig.getIdPedido());
            if (p == null || p.getEstado() != EstadoPedido.PENDIENTE || !asig.cubrePedido(p)) {
                cancelarPendiente(asig, "El pedido cambió antes de confirmarse.");
                throw new IllegalStateException("El pedido " + idPedido
                        + " cambió antes de confirmarse; la reserva se canceló.");
            }

            // Mismo bloque: nadie puede tomar las unidades entre el traslado y la
            // confirmación. Si GestorPedidos falla, se deshace el traslado aquí y la
            // devolución se hace afuera, porque usa InventarioGlobal.
            synchronized (inventario) {
                abastecimiento.confirmarAbastecimiento(asig.getIdPedido());
                if (!gestorPedidos.confirmarPedido(asig.getIdPedido())) {
                    abastecimiento.revertirConfirmacion(asig.getIdPedido());
                    asig.cancelar("GestorPedidos no pudo confirmar el pedido.");
                }
            }

            if (asig.getEstado() == EstadoReserva.CANCELADA) {
                abastecimiento.liberarAbastecimiento(asig.getIdPedido());
                cancelarReservasDe(asig.getIdPedido());
                gestorPedidos.cancelarPedido(asig.getIdPedido());
                throw new IllegalStateException("No se pudo confirmar el pedido " + idPedido + ".");
            }

            asig.confirmar();
            confirmarReservasDe(asig.getIdPedido());
        }

        abastecimiento.descontarExistencias(asig);
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // PENDIENTE: se devuelve lo apartado en cada sede y se cancela el pedido.
    // CONFIRMADA: GestorPedidos cancela el pedido y libera sus reservas locales; las
    // unidades remotas ya se trasladaron y quedan disponibles en esta sede.
    // CANCELADA: no hace nada.
    // IllegalStateException si el pedido ya salió a entrega.
    public synchronized void cancelarReserva(String idPedido) {

        AsignacionInventario asig = exigirAsignacion(idPedido);

        if (asig.getEstado() == EstadoReserva.CANCELADA) {
            return;
        }

        if (asig.getEstado() == EstadoReserva.PENDIENTE) {
            cancelarPendiente(asig, "Cancelada por el usuario.");
            return;
        }

        if (!gestorPedidos.cancelarPedido(asig.getIdPedido())) {
            throw new IllegalStateException("El pedido " + idPedido
                    + " ya está en entrega o entregado; no se puede cancelar.");
        }
        asig.cancelar("Cancelada por el usuario después de confirmar.");
        cancelarReservasDe(asig.getIdPedido());
    }

    private void cancelarPendiente(AsignacionInventario asig, String motivo) {
        abastecimiento.liberarAbastecimiento(asig.getIdPedido());
        asig.cancelar(motivo);
        cancelarReservasDe(asig.getIdPedido());
        gestorPedidos.cancelarPedido(asig.getIdPedido());
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Se llama al apagar la sede, antes de guardar los archivos, para no dejar unidades
    // apartadas sin dueño en esta ni en otras sedes. Devuelve cuántas canceló.
    public synchronized int cancelarPendientes() {
        int canceladas = 0;
        for (int i = 0; i < asignaciones.tamaño(); i++) {
            AsignacionInventario asig = asignaciones.obtener(i);
            if (asig.getEstado() == EstadoReserva.PENDIENTE) {
                cancelarPendiente(asig, "Cancelada al apagar la sede.");
                canceladas++;
            }
        }
        return canceladas;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Consultas.

    // Método del UML. Todas las reservas de un pedido cambian de estado juntas, así que
    // la primera representa al pedido. null si el pedido no llegó a reservar nada.
    public synchronized Reserva consultarEstadoReserva(String idPedido) {
        String id = normalizar(idPedido);
        for (int i = 0; i < reservas.tamaño(); i++) {
            if (reservas.obtener(i).getIdPedido().equals(id)) {
                return reservas.obtener(i);
            }
        }
        return null;
    }

    // Todas las reservas del pedido, una por sede y producto.
    public synchronized ListaEnlazada<Reserva> obtenerReservas(String idPedido) {
        String id = normalizar(idPedido);
        ListaEnlazada<Reserva> resultado = new ListaEnlazada<>();
        for (int i = 0; i < reservas.tamaño(); i++) {
            if (reservas.obtener(i).getIdPedido().equals(id)) {
                resultado.agregar(reservas.obtener(i));
            }
        }
        return resultado;
    }

    public synchronized AsignacionInventario consultarAsignacion(String idPedido) {
        return buscarAsignacion(idPedido);
    }

    // A diferencia de consultarEstadoReserva, también sirve cuando el pedido se canceló
    // antes de reservar (por ejemplo, por ruta). null si nunca se procesó.
    public synchronized EstadoReserva consultarEstado(String idPedido) {
        AsignacionInventario asig = buscarAsignacion(idPedido);
        return asig == null ? null : asig.getEstado();
    }

    // "" si no hay motivo, null si el pedido nunca se procesó.
    public synchronized String consultarMotivo(String idPedido) {
        AsignacionInventario asig = buscarAsignacion(idPedido);
        return asig == null ? null : asig.getMotivo();
    }

    public synchronized int getCantidadAsignaciones() {
        return asignaciones.tamaño();
    }

    public CoordinadorAbastecimiento getAbastecimiento() {
        return abastecimiento;
    }

    public GestorMensajeria getGestorMensajeria() {
        return gestorMensajeria;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Auxiliares.

    // Se busca desde el final para obtener la asignación más reciente del pedido.
    private AsignacionInventario buscarAsignacion(String idPedido) {
        String id = normalizar(idPedido);
        if (id == null) {
            return null;
        }
        for (int i = asignaciones.tamaño() - 1; i >= 0; i--) {
            if (asignaciones.obtener(i).getIdPedido().equals(id)) {
                return asignaciones.obtener(i);
            }
        }
        return null;
    }

    private AsignacionInventario exigirAsignacion(String idPedido) {
        AsignacionInventario asig = buscarAsignacion(idPedido);
        if (asig == null) {
            throw new IllegalArgumentException("El pedido " + idPedido + " no tiene reserva.");
        }
        return asig;
    }

    private void confirmarReservasDe(String idPedido) {
        for (int i = 0; i < reservas.tamaño(); i++) {
            Reserva r = reservas.obtener(i);
            if (r.getIdPedido().equals(idPedido) && r.getEstado() == EstadoReserva.PENDIENTE) {
                r.confirmar();
            }
        }
    }

    private void cancelarReservasDe(String idPedido) {
        for (int i = 0; i < reservas.tamaño(); i++) {
            Reserva r = reservas.obtener(i);
            if (r.getIdPedido().equals(idPedido)
                    && (r.getEstado() == EstadoReserva.PENDIENTE
                    || r.getEstado() == EstadoReserva.CONFIRMADA)) {
                r.cancelar();
            }
        }
    }

    private static String normalizar(String id) {
        return (id == null || id.isBlank()) ? null : id.trim();
    }
}
