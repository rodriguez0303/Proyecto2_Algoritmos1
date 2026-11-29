
package convitec.rutas;

import convitec.estructuras.ListaEnlazada;

// Clase que genera la red de distribución de ConviTEC.
    // Almacena las sedes y los destinos mediante una lista enlazada
        // y sus conexiones mediante una matriz de adyacencia.
    // Cada conexión representa el tiempo de traslado entre dos vértices.
    // El grafo es no dirigido, por lo que las conexiones se registran en ambos sentidos.

public class GrafoDistribucion {

    // Utiliza la clase ListaEnlazada<T>
        // Esta lista almacena los códigos de las sedes y destinos.
            // Ejemplo: ["LIBERIA", "ALAJUELA", "SAN JOSE", "LIMON"].
    private ListaEnlazada<String> vertices;

    // Matriz de adyacencia que almacena los tiempos de traslado.
        // El valor 0 indica que no existe una conexión directa.
            // Ejemplo:
                // Posición 0: LIBERIA
                // Posición 1: ALAJUELA
                // Posición 2: SAN JOSE
                // Posición 3: LIMON
                // matriz[1][2] almacena el tiempo de traslado entre ALAJUELA y SAN JOSE.
    private int[][] matriz;


    //************************************************************
    //************************************************************

    // Se inicializa el grafo sin vértices ni conexiones.
    public GrafoDistribucion() {

        // Se utiliza el constructor de la clase ListaEnlazada
            // para crear una lista vacía de códigos de vértices.
        this.vertices = new ListaEnlazada<>();

        // Se inicializa una matriz de adyacencia vacía.
        this.matriz = new int[0][0];
    }


    //************************************************************
    // MÉTODO AGREGAR VÉRTICE
    //************************************************************

    // Se agrega una sede o destino al grafo.
        // No se permite códigos vacíos, nulos o duplicados.
    public void agregarVertice(String codigo) {

        // Se valida que el código recibido no sea nulo o vacío.
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("El código del vértice no debe ser nulo ni vacío.");
        }

        // Se utiliza el método buscarIndiceVertice(String codigo)
            // para verificar que el código no se encuentre registrado.
        if (buscarIndiceVertice(codigo) != -1) {

            throw new IllegalArgumentException("El vértice ya existe.");
        }

        // Se utiliza el método agregar(T elemento)
            // de la clase ListaEnlazada para almacenar el código de la nueva sede o destino.
        vertices.agregar(codigo);

        // Se utiliza el método ampliarMatriz()
            // para ampliar la matriz y almacenar el nuevo vértice.
        ampliarMatriz();
    }

    //************************************************************
    // MÉTODO AMPLIAR MATRIZ
    //************************************************************

    // Se amplia el tamaño de la matriz y conserva las conexiones que ya estaban registradas.
    private void ampliarMatriz() {

        // Se utiliza el método tamaño() de la clase ListaEnlazada
            // para obtener la cantidad de vértices registrados.
        int cantidadVertices = vertices.tamaño();

        // Se crea una nueva matriz cuadrada utilizando
            // la cantidad actual de vértices.
        int[][] nuevaMatriz =
                new int[cantidadVertices][cantidadVertices];

        // Se recorren las filas de la matriz anterior.
        for (int i = 0; i < matriz.length; i++) {

            // Se recorren las columnas de la matriz anterior.
            for (int j = 0; j < matriz.length; j++) {

                // Se copian los tiempos de traslado existentes
                    // para evitar perder las conexiones registradas.
                nuevaMatriz[i][j] = matriz[i][j];
            }
        }

        // Se reemplaza la matriz anterior por la nueva matriz.
        matriz = nuevaMatriz;
    }

    //************************************************************
    // MÉTODO AGREGAR CONEXIÓN
    //************************************************************

    // Registra una conexión entre dos vértices.
        // Como el grafo es no dirigido, el tiempo de traslado
            // se almacena en ambos sentidos.
    public void agregarConexion(int origen, int destino, int tiempo) {

        // Se utiliza el método validarIndice(int indice)
            // para verificar que el vértice de origen exista.
        validarIndice(origen);

        // Se utiliza el método validarIndice(int indice)
        // para verificar que el vértice de destino exista.
        validarIndice(destino);

        // Se valida que No se permite conectar un vértice consigo mismo.
        if (origen == destino) {

            throw new IllegalArgumentException("El origen y el destino deben ser diferentes.");
        }

        // Se valida que el tiempo de traslado sea mayor que cero.
        if (tiempo <= 0) {

            throw new IllegalArgumentException("El tiempo debe ser mayor que cero.");
        }

        // Se registra el tiempo de traslado desde el vértice de origen hacia el vértice de destino.
        matriz[origen][destino] = tiempo;

        // Se registra el mismo tiempo de traslado desde
            // el vértice de destino hacia el vértice de origen.
             // Esto permite representar un grafo no dirigido.
        matriz[destino][origen] = tiempo;
    }

    //************************************************************
    // MÉTODO OBTENER TIEMPO
    //************************************************************

    // Devuelve el tiempo de traslado directo entre dos vértices.
        // Si no existe una conexión directa, devuelve 0.
    public int obtenerTiempo(int origen, int destino) {

        // Se utiliza el método validarIndice(int indice)
            // para verificar que el vértice de origen exista.
        validarIndice(origen);

        // Se utiliza el método validarIndice(int indice)
            // para verificar que el vértice de destino exista.
        validarIndice(destino);

        // Se devuelve el tiempo almacenado en la posición
            // correspondiente de la matriz de adyacencia.
        return matriz[origen][destino];
    }

    //************************************************************
    // MÉTODO VERIFICAR CONEXIÓN DIRECTA
    //************************************************************

    // Verifica si existe una conexión directa entre dos vértices.
        // No verifica rutas que requieren pasar por otros vértices.
    public boolean esAlcanzable(int origen, int destino) {

        // Se utiliza el método obtenerTiempo(int origen, int destino)
            // consulta el tiempo de traslado entre ambos vértices.
                // Si el tiempo es mayor que cero, devuelve true.
                    // Si no existe una conexión directa, devuelve false.
        return obtenerTiempo(origen, destino) > 0;
    }

    //************************************************************
    // MÉTODO OBTENER VECINOS
    //************************************************************

    // Devuelve una lista con los índices de los vértices
        // que tienen una conexión directa con el vértice recibido.
    public ListaEnlazada<Integer> obtenerVecinos(int vertice) {

        // Se utiliza el método validarIndice(int indice)
            // para verificar que el vértice recibido exista.
        validarIndice(vertice);

        // Se utiliza el constructor de la clase ListaEnlazada (estructuras)
            // para crear una lista que almacene los índices de los vértices vecinos.
        ListaEnlazada<Integer> vecinos = new ListaEnlazada<>();

        // Se utiliza el método tamaño() de la clase ListaEnlazada
            // para determinar la cantidad de vértices registrados
                // y recorrer la fila correspondiente de la matriz.
        for (int i = 0; i < vertices.tamaño(); i++) {

            // Si el tiempo de traslado es mayor que cero, existe una conexión directa entre los vértices.
            if (matriz[vertice][i] > 0) {

                // Se utiliza el método agregar(T elemento)
                // de la clase ListaEnlazada para almacenar el índice del vértice vecino.
                vecinos.agregar(i);
            }
        }

        // Se devuelve la lista con los índices de los vecinos.
        return vecinos;
    }


    //************************************************************
    // MÉTODO OBTENER CÓDIGO DEL VÉRTICE
    //************************************************************

    // Devuelve el código de una sede o destino
        // según su posición dentro de la lista de vértices.
    public String obtenerCodigoVertice(int vertice) {

        // Se utiliza el método validarIndice(int indice)
        //  para verificar que la posición recibida sea válida.
        validarIndice(vertice);

        // Se utiliza el método obtener(int indice)
            // de la clase ListaEnlazada para recuperar
                // el código almacenado en la posición indicada.
        return vertices.obtener(vertice);
    }

    //************************************************************
    // MÉTODO BUSCAR ÍNDICE DEL VÉRTICE
    //************************************************************

    // Busca la posición de una sede o destino mediante su código.
        // Devuelve -1 si el vértice no existe.
    public int buscarIndiceVertice(String codigo) {

        // Se valida que el código recibido no sea nulo o vacío.
        if (codigo == null || codigo.isBlank()) {

            return -1;
        }

        // Se utiliza el método tamaño() de la clase ListaEnlazada
            // para determinar la cantidad de vértices que se deben
                // recorrer durante la búsqueda.
        for (int i = 0; i < vertices.tamaño(); i++) {

            // Se utiliza el método obtener(int indice)
                // de la clase ListaEnlazada para recuperar
                    // el código almacenado en la posición actual.

            // Se utiliza equals() para comparar el código almacenado con el recibido.
            if (vertices.obtener(i).equals(codigo)) {

                // Se devuelve la posición del vértice encontrado.
                return i;
            }
        }

        // Si el código no se encuentra registrado, se devuelve -1.
        return -1;
    }


    //************************************************************
    // MÉTODO OBTENER CANTIDAD DE VÉRTICES
    //************************************************************

    // Devuelve la cantidad de vértices registrados en el grafo.
        // Este método será utilizado por la clase Dijkstra
            // para determinar la cantidad de vértices que debe procesar.
    public int obtenerCantidadVertices() {

        // Se utiliza el método tamaño() de la clase ListaEnlazada
            // para obtener la cantidad de sedes y destinos registrados.
        return vertices.tamaño();
    }

    //************************************************************
    // MÉTODO VALIDAR ÍNDICE
    //************************************************************

    // Verifica que la posición recibida corresponda a un vértice registrado en el grafo.
    private void validarIndice(int indice) {

        // Se utiliza el método tamaño() de la clase ListaEnlazada
        // para determinar el límite de posiciones válidas.

        // El índice no puede ser negativo ni mayor o igual a la cantidad de vértices registrados.
        if (indice < 0 || indice >= vertices.tamaño()) {

            throw new IllegalArgumentException(
                    "El índice del vértice no es válido.");
        }
    }
}
