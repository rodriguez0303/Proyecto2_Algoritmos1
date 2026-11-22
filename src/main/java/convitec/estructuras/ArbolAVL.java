package convitec.estructuras;

// Se importa la interfaz compartida del equipo.
// El árbol solo necesita saber que cada elemento tiene un código.
import convitec.contratos.Identificable;

// Árbol AVL genérico: un árbol binario de búsqueda autobalanceado.
// Los elementos se ordenan por su código (comparación lexicográfica).
// En cada nodo, la diferencia de alturas entre el subárbol izquierdo
// y el derecho (factor de balance) siempre está entre -1 y 1.
// Esto garantiza una altura O(log n) y, por lo tanto, búsqueda,
// inserción y eliminación en O(log n) en el peor caso.
public class ArbolAVL<T extends Identificable> {

    ///////////////////////////////////////////////////////////////////////////////////

    // Raíz del árbol. Es null cuando el árbol está vacío.
    private NodoAVL<T> raiz;

    // Cantidad de elementos almacenados.
    // Se lleva en un contador para consultarla en O(1).
    private int cantidad;

    // Bandera auxiliar que usan los métodos recursivos de inserción y
    // eliminación para avisar si la operación realmente modificó el árbol
    // (por ejemplo, insertar un código repetido NO lo modifica).
    private boolean modificado;

    ///////////////////////////////////////////////////////////////////////////////////

    // Constructor: crea un árbol vacío.
    public ArbolAVL() {
        this.raiz = null;
        this.cantidad = 0;
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  OPERACIONES PÚBLICAS (CONTRATO DEL EQUIPO)
    ///////////////////////////////////////////////////////////////////////////////////

    // Inserta un elemento en el árbol.
    // Devuelve true si se insertó y false si es null, su código es
    // inválido o ya existe un elemento con el mismo código.
    // Complejidad: O(log n) tiempo, O(log n) espacio por la recursión.
    public boolean insertar(T elemento) {

        // Se rechazan elementos nulos o con código inválido.
        if (elemento == null || !codigoValido(elemento.getCodigo())) {
            return false;
        }

        // Se reinicia la bandera antes de iniciar la recursión.
        modificado = false;

        // Se inserta desde la raíz. El método devuelve la nueva raíz,
        // porque las rotaciones pueden cambiar qué nodo queda arriba.
        raiz = insertarRecursivo(raiz, elemento);

        // Si realmente se insertó, se incrementa el contador.
        if (modificado) {
            cantidad++;
        }

        return modificado;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Busca un elemento por su código.
    // Devuelve el elemento o null si no existe.
    // Se hace de forma ITERATIVA: no usa pila de recursión,
    // así que ocupa O(1) de espacio. Tiempo: O(log n).
    public T buscar(String codigo) {

        // Un código inválido nunca puede estar en el árbol.
        if (!codigoValido(codigo)) {
            return null;
        }

        // Se quitan espacios, igual que hace Producto al guardarlo.
        String clave = codigo.trim();

        // Se empieza a bajar desde la raíz.
        NodoAVL<T> actual = raiz;

        while (actual != null) {

            // compareTo devuelve:
            //   negativo -> clave es menor (ir a la izquierda)
            //   positivo -> clave es mayor (ir a la derecha)
            //   cero     -> son iguales (encontrado)
            int comparacion = clave.compareTo(actual.getDato().getCodigo());

            if (comparacion == 0) {
                return actual.getDato();
            } else if (comparacion < 0) {
                actual = actual.getIzquierdo();
            } else {
                actual = actual.getDerecho();
            }
        }

        // Se llegó a null: el código no está en el árbol.
        return null;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Elimina el elemento con el código indicado.
    // Devuelve true si lo eliminó y false si no lo encontró.
    // Complejidad: O(log n) tiempo, O(log n) espacio por la recursión.
    public boolean eliminar(String codigo) {

        // Un código inválido no puede eliminarse.
        if (!codigoValido(codigo)) {
            return false;
        }

        // Se reinicia la bandera antes de la recursión.
        modificado = false;

        // Se elimina desde la raíz; la raíz puede cambiar por rotaciones.
        raiz = eliminarRecursivo(raiz, codigo.trim());

        // Si se eliminó, se reduce el contador.
        if (modificado) {
            cantidad--;
        }

        return modificado;
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  OPERACIONES PÚBLICAS AUXILIARES
    ///////////////////////////////////////////////////////////////////////////////////

    // Indica si existe un elemento con el código dado. O(log n).
    public boolean contiene(String codigo) {
        return buscar(codigo) != null;
    }

    // Devuelve la cantidad de elementos. O(1).
    public int getCantidad() {
        return cantidad;
    }

    // Indica si el árbol no tiene elementos. O(1).
    public boolean estaVacio() {
        return raiz == null;
    }

    // Devuelve la altura del árbol (0 si está vacío). O(1).
    // Útil en las pruebas para demostrar que el árbol está balanceado.
    public int getAltura() {
        return altura(raiz);
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve todos los elementos ordenados por código (recorrido en orden).
    // Usa la ListaEnlazada de Miguel, así no se usa ninguna colección nativa.
    // Sirve para mostrar el catálogo y para guardarlo en archivos.
    // Complejidad: O(n) tiempo, O(n) espacio para la lista.
    public ListaEnlazada<T> enOrden() {

        ListaEnlazada<T> resultado = new ListaEnlazada<>();

        enOrdenRecursivo(raiz, resultado);

        return resultado;
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  MÉTODOS PRIVADOS: INSERCIÓN Y ELIMINACIÓN
    ///////////////////////////////////////////////////////////////////////////////////

    // Inserta el elemento en el subárbol cuya raíz es "nodo"
    // y devuelve la nueva raíz de ese subárbol ya balanceada.
    private NodoAVL<T> insertarRecursivo(NodoAVL<T> nodo, T elemento) {

        // Caso base: se llegó a un espacio vacío.
        // Aquí se crea el nuevo nodo como hoja.
        if (nodo == null) {
            modificado = true;
            return new NodoAVL<>(elemento);
        }

        // Se compara el código nuevo con el código del nodo actual.
        int comparacion = elemento.getCodigo()
                .compareTo(nodo.getDato().getCodigo());

        if (comparacion < 0) {
            // Es menor: se inserta en el subárbol izquierdo.
            nodo.setIzquierdo(insertarRecursivo(nodo.getIzquierdo(), elemento));
        } else if (comparacion > 0) {
            // Es mayor: se inserta en el subárbol derecho.
            nodo.setDerecho(insertarRecursivo(nodo.getDerecho(), elemento));
        } else {
            // Es igual: código duplicado. No se inserta
            // y el árbol queda igual, así que no hace falta balancear.
            return nodo;
        }

        // Al regresar de la recursión, se rebalancea cada ancestro.
        return balancear(nodo);
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Elimina el código del subárbol cuya raíz es "nodo"
    // y devuelve la nueva raíz de ese subárbol ya balanceada.
    private NodoAVL<T> eliminarRecursivo(NodoAVL<T> nodo, String codigo) {

        // Caso base: se llegó a null, el código no existe.
        if (nodo == null) {
            return null;
        }

        int comparacion = codigo.compareTo(nodo.getDato().getCodigo());

        if (comparacion < 0) {
            // El código está a la izquierda.
            nodo.setIzquierdo(eliminarRecursivo(nodo.getIzquierdo(), codigo));
        } else if (comparacion > 0) {
            // El código está a la derecha.
            nodo.setDerecho(eliminarRecursivo(nodo.getDerecho(), codigo));
        } else {

            // Se encontró el nodo a eliminar.
            modificado = true;

            // Caso 1 y 2: el nodo tiene 0 o 1 hijo.
            // Se reemplaza directamente por su único hijo (o por null).
            if (nodo.getIzquierdo() == null) {
                return nodo.getDerecho();
            }
            if (nodo.getDerecho() == null) {
                return nodo.getIzquierdo();
            }

            // Caso 3: el nodo tiene dos hijos.
            // Se busca el SUCESOR en orden: el menor del subárbol derecho.
            // Es el único valor que puede ocupar este lugar manteniendo
            // el orden (mayor que todo lo de la izquierda, menor que el resto
            // de la derecha).
            NodoAVL<T> sucesor = minimo(nodo.getDerecho());

            // Se copia el dato del sucesor en este nodo.
            nodo.setDato(sucesor.getDato());

            // Se elimina el sucesor de su posición original.
            // Ese sucesor tiene a lo sumo un hijo (derecho), así que
            // cae en el caso 1 o 2.
            nodo.setDerecho(eliminarRecursivo(nodo.getDerecho(),
                    sucesor.getDato().getCodigo()));
        }

        // Al regresar, se rebalancea el nodo.
        return balancear(nodo);
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  MÉTODOS PRIVADOS: BALANCEO Y ROTACIONES
    ///////////////////////////////////////////////////////////////////////////////////

    // Revisa el factor de balance del nodo y aplica la rotación necesaria.
    // Devuelve la raíz del subárbol después de balancear. O(1).
    private NodoAVL<T> balancear(NodoAVL<T> nodo) {

        // Primero se actualiza la altura, porque un hijo pudo cambiar.
        actualizarAltura(nodo);

        int balance = factorBalance(nodo);

        // balance > 1: el lado IZQUIERDO está más alto.
        if (balance > 1) {

            // Caso Izquierda-Derecha (LR): el hijo izquierdo está
            // cargado a la derecha. Primero se rota ese hijo a la
            // izquierda para convertirlo en el caso LL.
            if (factorBalance(nodo.getIzquierdo()) < 0) {
                nodo.setIzquierdo(rotarIzquierda(nodo.getIzquierdo()));
            }

            // Caso Izquierda-Izquierda (LL): una rotación a la derecha.
            return rotarDerecha(nodo);
        }

        // balance < -1: el lado DERECHO está más alto.
        if (balance < -1) {

            // Caso Derecha-Izquierda (RL): el hijo derecho está
            // cargado a la izquierda. Se rota ese hijo a la derecha
            // para convertirlo en el caso RR.
            if (factorBalance(nodo.getDerecho()) > 0) {
                nodo.setDerecho(rotarDerecha(nodo.getDerecho()));
            }

            // Caso Derecha-Derecha (RR): una rotación a la izquierda.
            return rotarIzquierda(nodo);
        }

        // El nodo ya está balanceado.
        return nodo;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Rotación simple a la derecha.
    //
    //         y                x
    //        / \              / \
    //       x   C    -->     A   y
    //      / \                  / \
    //     A   B                B   C
    //
    // El hijo izquierdo (x) sube y el nodo (y) baja a la derecha.
    // B cambia de padre y se mantiene el orden A < x < B < y < C. O(1).
    private NodoAVL<T> rotarDerecha(NodoAVL<T> y) {

        NodoAVL<T> x = y.getIzquierdo();
        NodoAVL<T> b = x.getDerecho();

        // Se hace la rotación.
        x.setDerecho(y);
        y.setIzquierdo(b);

        // Se actualizan alturas: primero y (que ahora está abajo),
        // luego x (que depende de la altura de y).
        actualizarAltura(y);
        actualizarAltura(x);

        // x es la nueva raíz del subárbol.
        return x;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Rotación simple a la izquierda (espejo de la anterior).
    //
    //       x                    y
    //      / \                  / \
    //     A   y      -->       x   C
    //        / \              / \
    //       B   C            A   B
    //
    // O(1).
    private NodoAVL<T> rotarIzquierda(NodoAVL<T> x) {

        NodoAVL<T> y = x.getDerecho();
        NodoAVL<T> b = y.getIzquierdo();

        // Se hace la rotación.
        y.setIzquierdo(x);
        x.setDerecho(b);

        // Se actualizan alturas: primero x, luego y.
        actualizarAltura(x);
        actualizarAltura(y);

        // y es la nueva raíz del subárbol.
        return y;
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  MÉTODOS PRIVADOS: UTILIDADES
    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve la altura de un nodo; un subárbol vacío mide 0. O(1).
    private int altura(NodoAVL<T> nodo) {
        return (nodo == null) ? 0 : nodo.getAltura();
    }

    // Recalcula la altura: 1 + la mayor altura de sus hijos. O(1).
    // Se compara manualmente en vez de usar Math.max para dejar
    // explícito el cálculo.
    private void actualizarAltura(NodoAVL<T> nodo) {
        int alturaIzquierda = altura(nodo.getIzquierdo());
        int alturaDerecha = altura(nodo.getDerecho());

        int mayor = (alturaIzquierda > alturaDerecha)
                ? alturaIzquierda : alturaDerecha;

        nodo.setAltura(1 + mayor);
    }

    // Factor de balance = altura izquierda - altura derecha. O(1).
    // Positivo: cargado a la izquierda. Negativo: cargado a la derecha.
    private int factorBalance(NodoAVL<T> nodo) {
        if (nodo == null) {
            return 0;
        }
        return altura(nodo.getIzquierdo()) - altura(nodo.getDerecho());
    }

    // Devuelve el nodo con el menor código de un subárbol:
    // siempre se baja por la izquierda hasta el final. O(log n).
    private NodoAVL<T> minimo(NodoAVL<T> nodo) {
        NodoAVL<T> actual = nodo;
        while (actual.getIzquierdo() != null) {
            actual = actual.getIzquierdo();
        }
        return actual;
    }

    // Recorrido en orden: izquierda, nodo, derecha.
    // En un árbol de búsqueda esto produce los códigos ordenados.
    private void enOrdenRecursivo(NodoAVL<T> nodo, ListaEnlazada<T> lista) {
        if (nodo == null) {
            return;
        }
        enOrdenRecursivo(nodo.getIzquierdo(), lista);
        lista.agregar(nodo.getDato());
        enOrdenRecursivo(nodo.getDerecho(), lista);
    }

    // Verifica que un código no sea null ni esté vacío.
    private boolean codigoValido(String codigo) {
        return codigo != null && !codigo.isBlank();
    }
}
