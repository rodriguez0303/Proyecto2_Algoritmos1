package convitec.estructuras;

public class NodoLista<T> { // <T> significa que es una clase genérica, o sea puede guardar cualquier tipo de objeto

    private final T dato; // Almacena el elemento, se usa final porque no necesitamos reemplazar el dato
    private NodoLista<T> siguiente; // Guarda la referencia al siguiente nodo de la lista


    // Constructor del nodo
    NodoLista(T dato) { // Se dejó sin public porque será una clase auxiliar interna del paquete estructuras
        if (dato == null) {
            throw new IllegalArgumentException("Dato del nodo no puede ser null.");
        }
        this.dato = dato;
        this.siguiente = null;
    }

    T getDato() {
        return dato;
    }

    NodoLista<T> getSiguiente() {
        return siguiente;
    }

    void setSiguiente(NodoLista<T> siguiente) { // Nos permite conectar los nodos de ListaEnlazada
        this.siguiente = siguiente;
    }
    
}
