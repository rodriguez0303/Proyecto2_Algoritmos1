package convitec.estructuras;

// Se importa la interfaz compartida del equipo.
// Garantiza que todo dato guardado en el nodo tenga un código
// con el cual el árbol pueda ordenarlo.
import convitec.contratos.Identificable;

// Clase que representa un nodo del árbol AVL.
// <T extends Identificable> significa que el nodo es genérico:
// puede guardar cualquier tipo de objeto, siempre que implemente
// Identificable (por ejemplo, Producto).
public class NodoAVL<T extends Identificable> {

    ///////////////////////////////////////////////////////////////////////////////////

    // Elemento almacenado en el nodo (por ejemplo, un Producto).
    // No es final porque, al eliminar un nodo con dos hijos, el árbol
    // copia aquí el dato de su sucesor en orden.
    private T dato;

    // Referencia al hijo izquierdo.
    // Todos los códigos de ese subárbol son MENORES que el de este nodo.
    private NodoAVL<T> izquierdo;

    // Referencia al hijo derecho.
    // Todos los códigos de ese subárbol son MAYORES que el de este nodo.
    private NodoAVL<T> derecho;

    // Altura del subárbol que tiene a este nodo como raíz.
    // Se guarda en el nodo para calcular el factor de balance en O(1),
    // sin tener que recorrer el subárbol cada vez.
    private int altura;

    ///////////////////////////////////////////////////////////////////////////////////

    // Constructor del nodo.
    // Se deja sin public, igual que NodoLista, porque solo ArbolAVL
    // (que está en el mismo paquete) debe crear nodos.
    NodoAVL(T dato) {

        // Se verifica que el dato no sea null.
        // Un nodo sin dato no tendría código y rompería el ordenamiento.
        if (dato == null) {
            throw new IllegalArgumentException(
                    "El dato del nodo no puede ser null.");
        }

        // Se guarda el dato recibido.
        this.dato = dato;

        // Un nodo nuevo siempre entra como hoja: no tiene hijos.
        this.izquierdo = null;
        this.derecho = null;

        // Una hoja tiene altura 1.
        // Por convención, un subárbol vacío (null) tiene altura 0.
        this.altura = 1;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve el dato almacenado en el nodo.
    T getDato() {
        return dato;
    }

    // Reemplaza el dato del nodo.
    // Lo usa ArbolAVL al eliminar un nodo con dos hijos.
    void setDato(T dato) {

        // Se verifica que el nuevo dato no sea null.
        if (dato == null) {
            throw new IllegalArgumentException(
                    "El dato del nodo no puede ser null.");
        }

        this.dato = dato;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve el hijo izquierdo.
    NodoAVL<T> getIzquierdo() {
        return izquierdo;
    }

    // Conecta un nuevo hijo izquierdo. Puede ser null.
    // Lo usan la inserción, la eliminación y las rotaciones.
    void setIzquierdo(NodoAVL<T> izquierdo) {
        this.izquierdo = izquierdo;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve el hijo derecho.
    NodoAVL<T> getDerecho() {
        return derecho;
    }

    // Conecta un nuevo hijo derecho. Puede ser null.
    void setDerecho(NodoAVL<T> derecho) {
        this.derecho = derecho;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve la altura guardada del nodo.
    int getAltura() {
        return altura;
    }

    // Actualiza la altura del nodo.
    // ArbolAVL la recalcula después de insertar, eliminar o rotar.
    void setAltura(int altura) {
        this.altura = altura;
    }
}