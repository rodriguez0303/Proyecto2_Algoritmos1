package convitec.rutas;

import convitec.estructuras.ListaEnlazada;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.pedidos.GestorPedidos;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

/** Planifica y ejecuta los recorridos de una sede sobre un grafo configurado. */
public class PlanificadorEntregas {

    private static final LocalTime SALIDA_MANANA = LocalTime.of(11, 0);
    private static final LocalTime SALIDA_TARDE = LocalTime.of(15, 0);

    private final GrafoDistribucion grafo;
    private final Dijkstra dijkstra;
    // No es final: retirarPedido() la reemplaza al cancelar un pedido.
    private ListaEnlazada<Pedido> pedidosPendientes = new ListaEnlazada<>();
    private final ListaEnlazada<Pedido> iniciados = new ListaEnlazada<>();
    private final GestorPedidos gestor;
    private final String verticeOrigen;
    private final Clock reloj;
    private LocalDateTime ultimaSalida;
    private ListaEnlazada<String> incidencias = new ListaEnlazada<>();
    // Modo demo: permite ejecutar una entrega solicitada desde la web en
    // cualquier momento, sin esperar las 11:00 o las 15:00. Las salidas
    // automáticas siguen ocurriendo solo en los horarios reales.
    private boolean salidaInmediata;

    /** Activa o desactiva el modo demo de salida inmediata. */
    public synchronized void setSalidaInmediata(boolean activa) {
        this.salidaInmediata = activa;
    }

    public synchronized boolean isSalidaInmediata() {
        return salidaInmediata;
    }

    /** Minuto que usará la salida inmediata (nunca repite una salida anterior). */
    private LocalDateTime minutoSalidaInmediata() {
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MINUTES);
        return ultimaSalida != null && !ahora.isAfter(ultimaSalida)
                ? ultimaSalida.plusMinutes(1) : ahora;
    }

    public PlanificadorEntregas(GrafoDistribucion grafo, GestorPedidos gestor, String verticeOrigen) {
        this(grafo, gestor, verticeOrigen, Clock.system(ZoneId.of("America/Costa_Rica")));
    }

    /**
     * Vincula la sede del gestor con el código exacto del vértice de salida.
     * El reloj determina la fecha y hora locales de las salidas.
     */
    public PlanificadorEntregas(GrafoDistribucion grafo, GestorPedidos gestor, String verticeOrigen, Clock reloj) {
        if (grafo == null || gestor == null || reloj == null || verticeOrigen == null || verticeOrigen.isBlank()) {
            throw new IllegalArgumentException("Se requieren grafo, gestor, vértice de origen y reloj.");
        }
        this.grafo = grafo;
        this.dijkstra = new Dijkstra(grafo);
        this.gestor = gestor;
        this.verticeOrigen = verticeOrigen;
        this.reloj = reloj;
    }
    // Permite verificar si existe una ruta entre la sede de origen
    // y el destino solicitado por el cliente
    // antes de confirmar el pedido y reservar los productos.
    public synchronized boolean validarDestino(String destino) {

        // Verifica que el destino recibido no sea nulo ni se encuentre vacío.
        if (destino == null || destino.isBlank()) {
            return false;
        }

        // Clase GrafoDistribucion, método buscarIndiceVertice():
        // obtiene la posición del vértice correspondiente a la sede de origen.
        int origen = grafo.buscarIndiceVertice(verticeOrigen);

        // Clase GrafoDistribucion, método buscarIndiceVertice():
        // obtiene la posición del vértice correspondiente al destino solicitado por el cliente.
        int indiceDestino = grafo.buscarIndiceVertice(destino);

        // Verifica que la sede de origen y el destino solicitado están en el grafo
        if (origen < 0 || indiceDestino < 0) {
            return false;
        }

        // Clase Dijkstra, método calcularCamino():
        // calcula la ruta de menor tiempo de traslado entre el origen y destino
        ResultadoDijkstra resultado = dijkstra.calcularCamino(origen, indiceDestino);

        // Clase ResultadoDijkstra, método esAlcanzable():
        // retorna true si existe una ruta hacia el destino
        return resultado.esAlcanzable();
    }

    /** Incorpora un pedido registrado en el gestor de esta sede. */
    public synchronized void agregarPedido(Pedido pedido) {
        if (pedido == null || gestor.buscarPedido(pedido.getId()) != pedido) {
            throw new IllegalArgumentException("Se requiere un pedido registrado en el gestor de la sede.");
        }
        if (contiene(pedidosPendientes, pedido)) {
            throw new IllegalArgumentException("Pedido duplicado: " + pedido.getId());
        }
        pedidosPendientes.agregar(pedido);
    }

    /**
     * Quita de la planificación un pedido cancelado por el usuario, para que
     * no siga apareciendo en los recorridos ni en las incidencias.
     * Retorna true si el pedido estaba en la lista de pendientes.
     */
    public synchronized boolean retirarPedido(String idPedido) {
        if (idPedido == null) {
            return false;
        }
        // ListaEnlazada no tiene eliminación: se reconstruye sin el pedido.
        boolean encontrado = false;
        ListaEnlazada<Pedido> restantes = new ListaEnlazada<>();
        for (int i = 0; i < pedidosPendientes.tamaño(); i++) {
            Pedido pedido = pedidosPendientes.obtener(i);
            if (pedido.getId().equals(idPedido)) {
                encontrado = true;
            } else {
                restantes.agregar(pedido);
            }
        }
        if (!encontrado) {
            return false;
        }
        pedidosPendientes = restantes;
        return true;
    }

    /**
     * Recupera una entrega que había comenzado antes de un reinicio.
     * GestorPedidos ya restauró el estado EN_ENTREGA y las reservas;
     * únicamente reconstruimos la marca de reintento en memoria.
     */
    public synchronized void restaurarEnEntrega(Pedido pedido) {
        if (pedido == null || gestor.buscarPedido(pedido.getId()) != pedido
                || pedido.getEstado() != EstadoPedido.EN_ENTREGA) {
            throw new IllegalArgumentException("Se requiere un pedido en entrega del gestor local");
        }
        if (contiene(pedidosPendientes, pedido) || contiene(iniciados, pedido)) {
            throw new IllegalArgumentException("Pedido restaurado dos veces: " + pedido.getId());
        }
        pedidosPendientes.agregar(pedido);
        iniciados.agregar(pedido);
    }

    /** Proyecta cero o un recorrido completo para la próxima salida disponible. */
    public synchronized ListaEnlazada<Entrega> generarRecorrido() {
        if (salidaInmediata) {
            return planificar(minutoSalidaInmediata());
        }
        LocalDateTime ahora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime desde = ultimaSalida != null && !ahora.isAfter(ultimaSalida)
                ? ultimaSalida.plusMinutes(1) : ahora;
        LocalDateTime manana = desde.toLocalDate().atTime(SALIDA_MANANA);
        LocalDateTime tarde = desde.toLocalDate().atTime(SALIDA_TARDE);
        if (!desde.isAfter(manana)) {
            return planificar(manana);
        }
        if (!desde.isAfter(tarde)) {
            return planificar(tarde);
        }
        return planificar(manana.plusDays(1));
    }

    /** Consulta el primer destino alcanzable desde la sede, o devuelve null. */
    public synchronized Pedido seleccionarSiguienteDestino() {
        incidencias = new ListaEnlazada<>();
        int origen = grafo.buscarIndiceVertice(verticeOrigen);
        ListaEnlazada<Pedido>[] candidatos = obtenerCandidatos(origen);
        Parada parada = elegirParada(origen, candidatos, true);
        return parada == null ? null : candidatos[parada.vertice()].obtener(0);
    }

    /** Hora de salida según el reloj inyectado; permite activar un planificador externo. */
    public synchronized boolean esMinutoDeSalida() {
        LocalTime hora = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MINUTES).toLocalTime();
        return hora.equals(SALIDA_MANANA) || hora.equals(SALIDA_TARDE);
    }

    /** Ejecuta una vez la salida correspondiente al minuto local actual. */
    public synchronized void ejecutarEntregas() {
        LocalDateTime salida = LocalDateTime.now(reloj).truncatedTo(ChronoUnit.MINUTES);
        LocalTime hora = salida.toLocalTime();
        boolean esHorario = hora.equals(SALIDA_MANANA) || hora.equals(SALIDA_TARDE);
        if (salidaInmediata) {
            // Mismo minuto que generarRecorrido(), así el id coincide.
            salida = minutoSalidaInmediata();
        } else if (!esHorario
                || (ultimaSalida != null && !salida.isAfter(ultimaSalida))) {
            return;
        }

        ListaEnlazada<Entrega> recorrido = planificar(salida);
        ultimaSalida = salida;
        if (recorrido.estaVacia()) {
            return;
        }
        ListaEnlazada<Pedido> pedidos = recorrido.obtener(0).getPedidos();
        for (int i = 0; i < pedidos.tamaño(); i++) {
            ejecutarPedido(pedidos.obtener(i));
        }
    }

    /** Copia de las incidencias de la última planificación, selección o ejecución. */
    public synchronized ListaEnlazada<String> obtenerIncidencias() {
        ListaEnlazada<String> copia = new ListaEnlazada<>();
        for (int i = 0; i < incidencias.tamaño(); i++) {
            copia.agregar(incidencias.obtener(i));
        }
        return copia;
    }

    private ListaEnlazada<Entrega> planificar(LocalDateTime salida) {
        incidencias = new ListaEnlazada<>();
        int ubicacion = grafo.buscarIndiceVertice(verticeOrigen);
        ListaEnlazada<Pedido>[] candidatos = obtenerCandidatos(ubicacion);
        ListaEnlazada<Entrega> recorridos = new ListaEnlazada<>();
        if (ubicacion < 0) {
            return recorridos;
        }

        ListaEnlazada<String> ruta = new ListaEnlazada<>();
        ruta.agregar(verticeOrigen);
        ListaEnlazada<Pedido> pedidosDelRecorrido = new ListaEnlazada<>();
        int minutos = 0;
        Parada parada;
        while ((parada = elegirParada(ubicacion, candidatos, false)) != null) {
            int tramo = parada.camino().getDistancia();
            if (tramo > Integer.MAX_VALUE - minutos) {
                informarRestantes(candidatos, ubicacion);
                break;
            }
            minutos += tramo;
            ubicacion = parada.vertice();
            ListaEnlazada<String> camino = parada.camino().getCamino();
            for (int i = 1; i < camino.tamaño(); i++) {
                ruta.agregar(camino.obtener(i));
            }
            ListaEnlazada<Pedido> grupo = candidatos[ubicacion];
            for (int i = 0; i < grupo.tamaño(); i++) {
                pedidosDelRecorrido.agregar(grupo.obtener(i));
            }
            candidatos[ubicacion] = null;
        }
        if (parada == null) {
            informarSinRuta(candidatos);
        }
        if (!pedidosDelRecorrido.estaVacia()) {
            String id = "ENT-" + gestor.getCodigoSedeLocal() + "-" + salida;
            Entrega entrega = new Entrega(id, ruta, salida.toLocalTime(), minutos);
            for (int i = 0; i < pedidosDelRecorrido.tamaño(); i++) {
                entrega.agregarPedido(pedidosDelRecorrido.obtener(i));
            }
            recorridos.agregar(entrega);
        }
        return recorridos;
    }

    @SuppressWarnings("unchecked")
    private ListaEnlazada<Pedido>[] obtenerCandidatos(int origen) {
        ListaEnlazada<Pedido>[] candidatos = (ListaEnlazada<Pedido>[]) new ListaEnlazada<?>[grafo.obtenerCantidadVertices()];
        if (origen < 0) {
            incidencias.agregar("Vértice de origen desconocido para la sede "
                    + gestor.getCodigoSedeLocal() + ": " + verticeOrigen);
            return candidatos;
        }
        for (int i = 0; i < pedidosPendientes.tamaño(); i++) {
            Pedido pedido = pedidosPendientes.obtener(i);
            EstadoPedido estado = pedido.getEstado();
            if (estado == EstadoPedido.ENTREGADO) {
                continue;
            }
            if (estado != EstadoPedido.CONFIRMADO
                    && !(estado == EstadoPedido.EN_ENTREGA && contiene(iniciados, pedido))) {
                informar(pedido, "Estado no planificable: " + estado);
                continue;
            }
            int destino = grafo.buscarIndiceVertice(pedido.getDestino());
            if (destino < 0) {
                informar(pedido, "Destino desconocido: " + pedido.getDestino());
                continue;
            }
            if (candidatos[destino] == null) {
                candidatos[destino] = new ListaEnlazada<>();
            }
            candidatos[destino].agregar(pedido);
        }
        return candidatos;
    }

    private Parada elegirParada(int origen, ListaEnlazada<Pedido>[] candidatos, boolean informarInalcanzables) {
        Parada mejor = null;
        for (int destino = 0; destino < candidatos.length; destino++) {
            if (candidatos[destino] == null) {
                continue;
            }
            ResultadoDijkstra camino = dijkstra.calcularCamino(origen, destino);
            if (!camino.esAlcanzable()) {
                if (informarInalcanzables) {
                    informarGrupo(candidatos[destino], "Destino inalcanzable con un tiempo representable.");
                }
                continue;
            }
            // El primer índice gana el empate y el cargador conserva el orden de aparición.
            if (mejor == null || camino.getDistancia() < mejor.camino().getDistancia()) {
                mejor = new Parada(destino, camino);
            }
        }
        return mejor;
    }

    private void ejecutarPedido(Pedido pedido) {
        synchronized (gestor) {
            EstadoPedido estado = pedido.getEstado();
            if (estado == EstadoPedido.ENTREGADO) {
                return;
            }
            if (estado == EstadoPedido.CONFIRMADO) {
                if (!gestor.iniciarEntrega(pedido.getId())) {
                    informar(pedido, "El gestor rechazó el inicio de la entrega.");
                    return;
                }
                iniciados.agregar(pedido);
            } else if (estado != EstadoPedido.EN_ENTREGA || !contiene(iniciados, pedido)) {
                informar(pedido, "Estado no ejecutable: " + estado);
                return;
            }

            if (!gestor.completarEntrega(pedido.getId(), siguienteIdVenta())) {
                informar(pedido, "El gestor rechazó completar la entrega. Se reintentará en otra salida.");
            }
        }
    }

    private String siguienteIdVenta() {
        String prefijo = "V-RUTA-" + gestor.getCodigoSedeLocal().trim() + "-";
        long numero = (long) gestor.getCantidadVentas() + 1;
        while (gestor.buscarVenta(prefijo + numero) != null) {
            numero++;
        }
        return prefijo + numero;
    }

    private void informarSinRuta(ListaEnlazada<Pedido>[] candidatos) {
        informarRestantes(candidatos, -1);
    }

    private void informarRestantes(ListaEnlazada<Pedido>[] candidatos, int ubicacion) {
        for (int destino = 0; destino < candidatos.length; destino++) {
            ListaEnlazada<Pedido> grupo = candidatos[destino];
            if (grupo == null) {
                continue;
            }
            String motivo = ubicacion >= 0 && dijkstra.calcularCamino(ubicacion, destino).esAlcanzable()
                    ? "El tiempo acumulado excede el rango admitido."
                    : "Destino inalcanzable con un tiempo representable.";
            informarGrupo(grupo, motivo);
        }
    }

    private void informarGrupo(ListaEnlazada<Pedido> grupo, String motivo) {
        for (int i = 0; i < grupo.tamaño(); i++) {
            Pedido pedido = grupo.obtener(i);
            informar(pedido, motivo + " Destino: " + pedido.getDestino());
        }
    }

    private void informar(Pedido pedido, String motivo) {
        incidencias.agregar(pedido.getId() + ": " + motivo);
    }

    private static boolean contiene(ListaEnlazada<Pedido> pedidos, Pedido pedido) {
        for (int i = 0; i < pedidos.tamaño(); i++) {
            if (pedidos.obtener(i).getId().equals(pedido.getId())) {
                return true;
            }
        }
        return false;
    }

    private record Parada(int vertice, ResultadoDijkstra camino) {
    }
}
