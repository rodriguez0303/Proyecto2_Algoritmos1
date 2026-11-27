package convitec.rutas;

import convitec.estructuras.ListaEnlazada;
import convitec.modelo.Pedido;

import java.time.LocalTime;

/**
 * Representa un recorrido programado y los pedidos asociados.
 */
public class Entrega {

    private final String id;
    private final ListaEnlazada<String> ruta;
    private final LocalTime horaSalida;
    private final LocalTime horaLlegada;
    private final int tiempoTraslado;
    private final ListaEnlazada<Pedido> pedidos;

    /**
     * Crea un recorrido con una duración en minutos. La hora de llegada
     * expresa la hora del día, incluso cuando el recorrido cruza medianoche.
     */
    public Entrega(String id, ListaEnlazada<String> ruta, LocalTime horaSalida, int tiempoTraslado) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("El identificador de la entrega es obligatorio.");
        }
        if (ruta == null || ruta.estaVacia()) {
            throw new IllegalArgumentException("La ruta debe contener al menos una ubicación.");
        }
        if (horaSalida == null) {
            throw new IllegalArgumentException("La hora de salida es obligatoria.");
        }
        if (tiempoTraslado < 0) {
            throw new IllegalArgumentException("El tiempo de traslado no puede ser negativo.");
        }

        this.id = id.trim();
        this.ruta = copiarLista(ruta);
        for (int i = 0; i < this.ruta.tamaño(); i++) {
            if (this.ruta.obtener(i).isBlank()) {
                throw new IllegalArgumentException("Los códigos de la ruta no pueden estar vacíos.");
            }
        }
        this.horaSalida = horaSalida;
        this.horaLlegada = horaSalida.plusMinutes(tiempoTraslado);
        this.tiempoTraslado = tiempoTraslado;
        this.pedidos = new ListaEnlazada<>();
    }

    public String getId() {
        return id;
    }

    public LocalTime getHoraSalida() {
        return horaSalida;
    }

    public LocalTime getHoraLlegada() {
        return horaLlegada;
    }

    public int getTiempoTraslado() {
        return tiempoTraslado;
    }

    /**
     * Asocia un pedido al recorrido. El planificador determina qué destinos atender.
     */
    public synchronized void agregarPedido(Pedido pedido) {
        if (pedido == null) {
            throw new IllegalArgumentException("El pedido es obligatorio.");
        }
        for (int i = 0; i < pedidos.tamaño(); i++) {
            if (pedidos.obtener(i).getId().equals(pedido.getId())) {
                throw new IllegalArgumentException("El pedido ya está asociado a la entrega.");
            }
        }
        pedidos.agregar(pedido);
    }

    /**
     * Devuelve la duración total del recorrido en minutos.
     */
    public int calcularTiempoTotal() {
        return tiempoTraslado;
    }

    public ListaEnlazada<String> obtenerRuta() {
        return copiarLista(ruta);
    }

    /**
     * Devuelve una copia de la lista con las referencias a los pedidos originales.
     */
    public synchronized ListaEnlazada<Pedido> getPedidos() {
        return copiarLista(pedidos);
    }

    private static <T> ListaEnlazada<T> copiarLista(ListaEnlazada<T> lista) {
        ListaEnlazada<T> copia = new ListaEnlazada<>();
        for (int i = 0; i < lista.tamaño(); i++) {
            copia.agregar(lista.obtener(i));
        }
        return copia;
    }
}
