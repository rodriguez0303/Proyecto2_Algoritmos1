package convitec.coordinacion;

import convitec.estructuras.ListaEnlazada;
import convitec.inventario.InventarioGlobal;
import convitec.modelo.DetallePedido;
import convitec.modelo.Pedido;
import convitec.modelo.Reserva.EstadoReserva;

// Plan de abastecimiento de un pedido: qué sede aporta cuántas unidades de cada
// producto. Es la "información de las sedes que participan en el pedido" que pide
// el enunciado.
// calcularAsignacion() arma el plan con las réplicas del inventario global, pero no
// reserva nada; las reservas reales las hace CoordinadorAbastecimiento y la sede
// dueña puede rechazarlas si su réplica estaba vieja.
// El estado reutiliza Reserva.EstadoReserva: PENDIENTE (unidades apartadas),
// CONFIRMADA (trasladadas y pedido confirmado) o CANCELADA (con motivo). CONSUMIDA
// no se usa aquí porque la venta la registra GestorPedidos.

public class AsignacionInventario {

    // Pedido al que pertenece el plan.
    private final String idPedido;

    // Filas del plan. No es final porque calcularAsignacion() la reemplaza completa
    // (ListaEnlazada no tiene vaciar()).
    private ListaEnlazada<Asignacion> asignaciones;

    private EstadoReserva estado;

    // Explicación cuando el plan quedó incompleto o se canceló. Nunca null.
    private String motivo;

    // true si el último cálculo alcanzó para todos los productos.
    private boolean completa;


    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    public AsignacionInventario(String idPedido) {
        if (idPedido == null || idPedido.isBlank()) {
            throw new IllegalArgumentException("El id del pedido no es válido.");
        }
        this.idPedido = idPedido.trim();
        this.asignaciones = new ListaEnlazada<>();
        this.estado = EstadoReserva.PENDIENTE;
        this.motivo = "";
        this.completa = false;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Agrega cant unidades de prod aportadas por sede. Si la pareja producto-sede ya
    // existe se suman, para no tener filas repetidas. Como Asignacion es inmutable, la
    // fila se reemplaza por una nueva con la suma (addExact detecta desbordes).
    // O(n²) por obtener(i); n es productos x sedes, muy pequeño.
    public synchronized void agregarAsignacion(String prod, String sede, int cant) {

        exigirPendiente();

        Asignacion nueva = new Asignacion(prod, sede, cant);

        ListaEnlazada<Asignacion> resultado = new ListaEnlazada<>();
        boolean sumada = false;

        for (int i = 0; i < asignaciones.tamaño(); i++) {
            Asignacion actual = asignaciones.obtener(i);
            if (!sumada && actual.getCodigoProducto().equals(nueva.getCodigoProducto())
                    && actual.getSede().equals(nueva.getSede())) {
                resultado.agregar(new Asignacion(actual.getCodigoProducto(), actual.getSede(),
                        Math.addExact(actual.getCantidad(), nueva.getCantidad())));
                sumada = true;
            } else {
                resultado.agregar(actual);
            }
        }

        if (!sumada) {
            resultado.agregar(nueva);
        }
        asignaciones = resultado;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Copia de la lista (mismos objetos). Como Asignacion es inmutable, desde afuera
    // no se puede alterar el plan.
    public synchronized ListaEnlazada<Asignacion> obtenerAsignaciones() {
        ListaEnlazada<Asignacion> copia = new ListaEnlazada<>();
        for (int i = 0; i < asignaciones.tamaño(); i++) {
            copia.agregar(asignaciones.obtener(i));
        }
        return copia;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Algoritmo voraz. Por cada producto:
    // 1. Se toma todo lo posible de la sede local (no requiere mensajes ni traslado).
    // 2. Lo que falte se pide a las remotas de mayor a menor disponibilidad, así
    //    participan menos sedes y se envían menos mensajes.
    // 3. Si aun así no alcanza, el plan queda incompleto y se anota el motivo.
    // Complejidad O(d · s²), d = productos del pedido, s = sedes. El orden es un
    // insertion sort: con 4 sedes es lo más simple y además es estable.
    public synchronized void calcularAsignacion(Pedido p, InventarioGlobal invGlobal) {

        if (p == null || invGlobal == null) {
            throw new IllegalArgumentException("Se requieren el pedido y el inventario global.");
        }
        if (!p.getId().equals(idPedido)) {
            throw new IllegalArgumentException("El pedido " + p.getId()
                    + " no corresponde a esta asignación (" + idPedido + ").");
        }
        exigirPendiente();

        // Se descarta cualquier plan anterior.
        asignaciones = new ListaEnlazada<>();
        completa = true;
        StringBuilder faltantes = new StringBuilder();

        // La sede local siempre viene en la posición 0.
        String[] sedes = invGlobal.obtenerCodigosSedes();
        String sedeLocal = sedes[0];

        for (int i = 0; i < p.getCantidadDetalles(); i++) {

            DetallePedido detalle = p.getDetalle(i);
            String codigo = detalle.getCodigoProducto();
            int restante = detalle.getCantidad();

            int local = invGlobal.consultarDisponibles(sedeLocal, codigo);
            if (local > 0) {
                int tomar = Math.min(local, restante);
                agregarAsignacion(codigo, sedeLocal, tomar);
                restante -= tomar;
            }

            if (restante > 0 && sedes.length > 1) {

                int cantidadRemotas = sedes.length - 1;
                String[] remotas = new String[cantidadRemotas];
                int[] disponibles = new int[cantidadRemotas];
                for (int j = 0; j < cantidadRemotas; j++) {
                    remotas[j] = sedes[j + 1];
                    disponibles[j] = invGlobal.consultarDisponibles(remotas[j], codigo);
                }

                ordenarDescendente(remotas, disponibles);

                for (int j = 0; j < cantidadRemotas && restante > 0; j++) {
                    if (disponibles[j] <= 0) {
                        break; // Están ordenadas: las siguientes tampoco tienen.
                    }
                    int tomar = Math.min(disponibles[j], restante);
                    agregarAsignacion(codigo, remotas[j], tomar);
                    restante -= tomar;
                }
            }

            if (restante > 0) {
                completa = false;
                if (faltantes.length() > 0) {
                    faltantes.append(", ");
                }
                faltantes.append(codigo).append(" (faltan ").append(restante).append(")");
            }
        }

        motivo = completa ? "" : "Existencias insuficientes en todas las sedes: " + faltantes;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Insertion sort de mayor a menor disponibilidad, moviendo los dos arreglos en
    // paralelo. En un empate se respeta el orden de registro de las sedes.
    private static void ordenarDescendente(String[] sedes, int[] disponibles) {
        for (int i = 1; i < disponibles.length; i++) {
            int valor = disponibles[i];
            String sede = sedes[i];
            int j = i - 1;
            while (j >= 0 && disponibles[j] < valor) {
                disponibles[j + 1] = disponibles[j];
                sedes[j + 1] = sedes[j];
                j--;
            }
            disponibles[j + 1] = valor;
            sedes[j + 1] = sede;
        }
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Verifica que el plan cubra exactamente el pedido. Hace falta antes de confirmar
    // porque Pedido permite agregar detalles mientras está PENDIENTE, o sea, después
    // de calcular el plan. Si cada producto coincide y el total también, no sobra nada.
    public synchronized boolean cubrePedido(Pedido p) {
        if (p == null || !p.getId().equals(idPedido) || p.getCantidadDetalles() == 0) {
            return false;
        }
        int unidadesPedido = 0;
        for (int i = 0; i < p.getCantidadDetalles(); i++) {
            DetallePedido d = p.getDetalle(i);
            if (cantidadAsignada(d.getCodigoProducto()) != d.getCantidad()) {
                return false;
            }
            unidadesPedido += d.getCantidad();
        }
        return unidadesPedido == totalUnidades();
    }

    // Unidades asignadas de un producto sumando todas las sedes.
    public synchronized int cantidadAsignada(String codigoProducto) {
        int total = 0;
        for (int i = 0; i < asignaciones.tamaño(); i++) {
            Asignacion a = asignaciones.obtener(i);
            if (a.getCodigoProducto().equals(codigoProducto)) {
                total += a.getCantidad();
            }
        }
        return total;
    }

    private int totalUnidades() {
        int total = 0;
        for (int i = 0; i < asignaciones.tamaño(); i++) {
            total += asignaciones.obtener(i).getCantidad();
        }
        return total;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Transiciones de estado. Confirmar solo desde PENDIENTE.

    public synchronized void confirmar() {
        exigirPendiente();
        estado = EstadoReserva.CONFIRMADA;
    }

    // Se permite desde PENDIENTE o CONFIRMADA (el usuario puede cancelar un pedido ya
    // confirmado). Si ya estaba cancelada se conserva el primer motivo.
    public synchronized void cancelar(String motivoCancelacion) {
        if (estado == EstadoReserva.CANCELADA) {
            return;
        }
        estado = EstadoReserva.CANCELADA;
        motivo = (motivoCancelacion == null || motivoCancelacion.isBlank())
                ? "Cancelada" : motivoCancelacion;
    }

    private void exigirPendiente() {
        if (estado != EstadoReserva.PENDIENTE) {
            throw new IllegalStateException("La asignación del pedido " + idPedido
                    + " ya está " + estado + ".");
        }
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Getters.

    public String getIdPedido() {
        return idPedido;
    }

    public synchronized EstadoReserva getEstado() {
        return estado;
    }

    public synchronized String getMotivo() {
        return motivo;
    }

    public synchronized boolean estaCompleta() {
        return completa;
    }

    public synchronized int getCantidadAsignaciones() {
        return asignaciones.tamaño();
    }

    @Override
    public synchronized String toString() {
        StringBuilder sb = new StringBuilder("Asignación " + idPedido + " [" + estado + "]");
        for (int i = 0; i < asignaciones.tamaño(); i++) {
            sb.append("\n  - ").append(asignaciones.obtener(i));
        }
        if (!motivo.isEmpty()) {
            sb.append("\n  Motivo: ").append(motivo);
        }
        return sb.toString();
    }
}
