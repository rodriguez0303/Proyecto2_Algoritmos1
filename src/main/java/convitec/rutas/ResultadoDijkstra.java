package convitec.rutas;

import convitec.estructuras.ListaEnlazada;

// Clase encargada de almacenar el resultado obtenido
    // después de ejecutar el algoritmo de Dijkstra.
        // Almacena el tiempo mínimo de traslado, el camino
            // encontrado y si es posible llegar al destino.

public class ResultadoDijkstra {

    // Almacena el tiempo mínimo de traslado en minutos.
        // Si el destino es inalcanzable, almacena -1.
    private int distancia;

    // Utiliza la clase ListaEnlazada<T>.
        // Almacena los códigos de los vértices que conforman
            // el camino desde el origen hasta el destino.
                // Ejemplo: ["S001", "S002", "S003"].
    private ListaEnlazada<String> camino;

    // Variable que almacena si el destino es alcanzable o no.
        // true: el destino es alcanzable.
        // false: el destino es inalcanzable.
    private boolean alcanzable;


    //************************************************************
    // CONSTRUCTOR
    //************************************************************

    // Recibe los resultados que serán generados
        // por el método calcularCamino() de la clase Dijkstra.
    public ResultadoDijkstra(int distancia, ListaEnlazada<String> camino, boolean alcanzable) {

        // Se verifica que la lista recibida no sea null.
        if (camino == null) {

            throw new IllegalArgumentException("El camino no puede ser null.");
        }

        // Se verifica si el destino es alcanzable.
        if (alcanzable) {

            // Se valida que el destino pueda ser seleccionado para realizar una entrega.
                // El tiempo de traslado no puede ser negativo.
            if (distancia < 0) {

                throw new IllegalArgumentException(
                        "No es posible realizar la entrega porque el destino no es alcanzable desde la sucursal de origen.");
            }

            // Se utiliza el método estaVacia()
            // de la clase ListaEnlazada para verificar que el camino contenga al menos un vértice.
            if (camino.estaVacia()) {

                throw new IllegalArgumentException(
                        "No se puede realizar la entrega porque la ruta no tiene un origen ni un destino registrado.");
            }

        } else {

            // Si el destino es inalcanzable, la distancia debe ser igual a -1.
            if (distancia != -1) {

                throw new IllegalArgumentException(
                        "No es posible calcular el tiempo de entrega porque no existe una ruta disponible.");
            }

            // Se utiliza el método estaVacia()
                // de la clase ListaEnlazada para verificar que no exista un camino registrado.
            if (!camino.estaVacia()) {

                throw new IllegalArgumentException(
                        "No es posible registrar la ruta porque el destino no es alcanzable desde el origen");
            }
        }

        // Se almacena el tiempo mínimo de traslado.
        this.distancia = distancia;

        // Se almacena el camino mediante la lista enlazada.
        this.camino = camino;

        // Se almacena si el destino es alcanzable.
        this.alcanzable = alcanzable;
    }


    //************************************************************
    // MÉTODO OBTENER DISTANCIA
    //************************************************************

    // Devuelve el tiempo mínimo de traslado en minutos.
        // Devuelve -1 si el destino es inalcanzable.
    public int getDistancia() {

        return distancia;
    }

    //************************************************************
    // MÉTODO OBTENER CAMINO
    //************************************************************

    // Utiliza la clase ListaEnlazada<T> como tipo de retorno.
        // Devuelve los códigos de los vértices que conforman el camino encontrado.
             // Ejemplo: ["S001", "S002", "S003"].
    public ListaEnlazada<String> getCamino() {

        return camino;
    }

    //************************************************************
    // MÉTODO VERIFICAR SI EL DESTINO ES ALCANZABLE
    //************************************************************

    // Devuelve true si existe un camino directo o indirecto
        // desde el origen hasta el destino.
            // Devuelve false si no existe un camino.
    public boolean esAlcanzable() {

        return alcanzable;
    }
}
