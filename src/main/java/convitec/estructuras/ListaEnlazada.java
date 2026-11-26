package convitec.estructuras;

import java.util.function.BooleanSupplier;

public class ListaEnlazada<T> {

    private NodoLista<T> cabeza;
    private NodoLista<T> cola;
    private int tamaño;

    public ListaEnlazada() {
        this.cabeza = null;
        this.cola = null;
        this.tamaño = 0;
    }

    public void agregar(T elemento) {
        if (elemento == null) {
            throw new IllegalArgumentException("No se permiten elementos null.");
        }

        enlazar(new NodoLista<>(elemento));
    }

    /**
     * Prepara el nodo antes de ejecutar la operación y lo enlaza si esta tiene éxito.
     */
    public boolean agregarSi(T elemento, BooleanSupplier operacion) {
        NodoLista<T> nuevo = new NodoLista<>(elemento);
        if (!operacion.getAsBoolean()) {
            return false;
        }
        enlazar(nuevo);
        return true;
    }

    private void enlazar(NodoLista<T> nuevo) {
        if (estaVacia()) {
            cabeza = nuevo;
            cola = nuevo;
        } else {
            cola.setSiguiente(nuevo);
            cola = nuevo;
        }

        tamaño++;
    }

    public T obtener(int indice) {
        if (indice < 0 || indice >= tamaño) {
            throw new IndexOutOfBoundsException("Índice fuera de rango: " + indice);
        }

        NodoLista<T> actual = cabeza;

        for (int i = 0; i < indice; i++) {
            actual = actual.getSiguiente();
        }

        return actual.getDato();
    }

    public int tamaño() {
        return tamaño;
    }

    public boolean estaVacia() {
        return tamaño == 0;
    }
}
