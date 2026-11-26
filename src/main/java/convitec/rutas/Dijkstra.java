package convitec.rutas;

import convitec.estructuras.ListaEnlazada;

// Clase encargada de calcular el camino de menor tiempo
    // entre dos vértices del grafo de distribución.
        // reutiliza las clases GrafoDistribucion, ListaEnlazada y ResultadoDijkstra.

public class Dijkstra {

    // Almacena la referencia al grafo de distribución
        // que contiene las sedes, destinos y conexiones.
    private GrafoDistribucion grafo;


    //************************************************************
    // CONSTRUCTOR DE LA CLASE DIJKSTRA
    //************************************************************

    // Recibe el grafo sobre el cual se calcularán
        // los caminos y tiempos de traslado.
    public Dijkstra(GrafoDistribucion grafo) {

        // Valida que el grafo recibido no sea nulo.
        if (grafo == null) {

            throw new IllegalArgumentException(
                    "No es posible calcular la ruta de entrega porque "
                            + "no se ha cargado la información de las "
                            + "ubicaciones y sus conexiones.");
        }

        // Almacena la referencia al grafo existente.
        this.grafo = grafo;
    }


    //************************************************************
    // MÉTODO CALCULAR CAMINO
    //************************************************************

    // Calcula el camino de menor tiempo entre el vértice
        // de origen y el vértice de destino.
    public ResultadoDijkstra calcularCamino(int origen, int destino) {

        // Clase GrafoDistribucion, método obtenerCantidadVertices():
            // permite conocer la cantidad de vértices registrados.
        int cantidadVertices = grafo.obtenerCantidadVertices();

        // Se valida que el grafo tenga vértices registrados.
        if (cantidadVertices == 0) {

            throw new IllegalArgumentException(
                    "No es posible calcular la ruta de entrega porque "
                            + "no existen sucursales ni destinos registrados "
                            + "en el sistema de distribución.");
        }

        // Clase Dijkstra, método validarIndice():
            // verifica que los índices del origen y del destino
                // correspondan a vértices registrados en el grafo.
        validarIndice(origen, cantidadVertices);
        validarIndice(destino, cantidadVertices);

        //************************************************************
        // CREACIÓN DE LOS ARREGLOS
        //************************************************************

        // Se almacena el menor tiempo encontrado desde el origen hasta cada uno de los vértices.
        int[] distancias = new int[cantidadVertices];

        // Almacena los vértices que ya fueron procesados.
        boolean[] visitados = new boolean[cantidadVertices];

        // Almacena el vértice anterior de cada ubicación.
            // Permite reconstruir posteriormente el camino.
        int[] anteriores = new int[cantidadVertices];

        //************************************************************
        // INICIALIZACIÓN DE LOS ARREGLOS
        //************************************************************

        for (int i = 0; i < cantidadVertices; i++) {

            // Inicialmente se desconoce el tiempo de traslado
                // desde el vértice de origen hacia los demás vértices.
                    // Por esta razón, se utiliza Integer.MAX_VALUE, que representa
                         // el valor máximo que puede almacenar una variable de tipo int.
            distancias[i] = Integer.MAX_VALUE;

            // Indica que el vértice todavía no ha sido procesado.
            visitados[i] = false;

            // Se inicializa cada posición del arreglo anteriores con -1,
                // para indicar que todavía no se ha registrado un vértice
                    // anterior durante la búsqueda de la ruta.
            anteriores[i] = -1;
        }

        // El tiempo de traslado desde el origen hacia sí mismo es de cero minutos.
        distancias[origen] = 0;

        //************************************************************
        // EJECUCIÓN DEL ALGORITMO DE DIJKSTRA
        //************************************************************

        for (int i = 0; i < cantidadVertices; i++) {

            // Clase Dijkstra, método buscarVerticeMenorDistancia():
                // permite localizar el vértice no visitado que tenga el menor tiempo de traslado registrado.
            int verticeActual = buscarVerticeMenorDistancia(distancias, visitados);

            // Si el método buscarVerticeMenorDistancia() devuelve -1,
                // significa que no se encontraron más vértices pendientes de visitar
            if (verticeActual == -1) {

                break;
            }

            // Registra el vértice actual como procesado.
            visitados[verticeActual] = true;

            // Se compara la posición del vértice actual con la posición
                // del vértice de destino solicitado.
                    // Si son iguales, ya se determinó el menor tiempo de traslado
            if (verticeActual == destino) {
                break;
            }

            //********************************************************
            // REVISIÓN DE LAS CONEXIONES DEL VÉRTICE ACTUAL
            //********************************************************

            for (int vecino = 0; vecino < cantidadVertices; vecino++) {

                // Se verifica que el vértice vecino todavía no haya sido procesado.
                if (!visitados[vecino]) {

                    // Clase GrafoDistribucion, método obtenerTiempo():
                        // permite consultar el tiempo de traslado
                            // entre el vértice actual y el vértice vecino.
                    int tiempoConexion = grafo.obtenerTiempo(verticeActual, vecino);

                    // Un tiempo mayor que cero indica que existe una conexión directa entre ambos vértices.
                    if (tiempoConexion > 0) {

                        // Verifica que la suma de los tiempos de traslado
                            // no alcance ni supere la capacidad de almacenamiento de una variable de tipo int.
                        if (distancias[verticeActual] >= Integer.MAX_VALUE - tiempoConexion) {
                            continue;
                        }

                        // Se suma el tiempo acumulado hasta el vértice actual y el tiempo
                            // de traslado hacia el vértice vecino.
                        int nuevaDistancia = distancias[verticeActual] + tiempoConexion;

                        // Se compara el nuevo tiempo de traslado con el menor tiempo registrado
                            // anteriormente para el vértice vecino.
                        if (nuevaDistancia < distancias[vecino]) {

                            // Se actualiza el menor tiempo encontrado para llegar
                                // al vértice vecino.
                            distancias[vecino] = nuevaDistancia;

                            // Guarda la posición del vértice desde el cual se llegó
                                // al vecino con el menor tiempo de traslado encontrado.
                            anteriores[vecino] = verticeActual;
                        }
                    }
                }
            }
        }

        //************************************************************
        // COMPROBACIÓN DEL DESTINO NO VÁLIDO
        //************************************************************

        // Si la distancia del destino conserva su valor inicial,
         // significa que no se encontró una ruta desde el origen.
        if (distancias[destino] == Integer.MAX_VALUE) {

            // Clase ListaEnlazada, constructor:
                // permite crear una lista vacía, debido a que no existe un recorrido hacia el destino.
            ListaEnlazada<String> caminoVacio = new ListaEnlazada<>();

            // Clase ResultadoDijkstra:
                // almacena el resultado cuando no existe una ruta
                    // de entrega desde el origen hasta el destino.
                        // -1: indica que no fue posible calcular un tiempo de traslado.
                        // caminoVacio: indica que no se encontró un recorrido.
                        // false: indica que no es posible llegar al destino solicitado.
            return new ResultadoDijkstra(-1, caminoVacio, false);
        }

        //************************************************************
        // RECONSTRUCCIÓN DEL RECORRIDO DESDE EL ORIGEN HASTA EL DESTINO
        //************************************************************

        // Clase Dijkstra, método reconstruirCamino():
            // permite recuperar los códigos de los vértices
                // que forman el recorrido desde el origen hasta el destino.

        ListaEnlazada<String> camino = reconstruirCamino(anteriores, origen, destino);

        //************************************************************
        // REGISTRO DEL RESULTADO
        //************************************************************

        // Se obtiene del arreglo de distancias con el menor tiempo
        int tiempoMinimo = distancias[destino];

        // almacena y devuelve el resultado de la búsqueda.
        // tiempoMinimo: menor tiempo de traslado en minutos.
        // camino: recorrido desde el origen hasta el destino.
        // true: indica que es posible llegar al destino solicitado

        return new ResultadoDijkstra(tiempoMinimo, camino, true);
    }

    //************************************************************
    // MÉTODO OBTENER TIEMPO MÍNIMO
    //************************************************************

    // Permite consultar únicamente el menor tiempo
        // de traslado entre el origen y el destino.
    public int obtenerTiempoMinimo(int origen, int destino) {

        // Clase Dijkstra, método calcularCamino():
        // permite calcular el camino de menor tiempo entre el origen y el destino solicitado.
        ResultadoDijkstra resultado = calcularCamino(origen, destino);

        // Clase ResultadoDijkstra, método getDistancia():
            // permite recuperar el menor tiempo de traslado almacenado en el resultado.
                // Si el destino no es viable, devuelve -1.
        return resultado.getDistancia();
    }

    //************************************************************
    // MÉTODO BUSCAR VÉRTICE CON MENOR DISTANCIA
    //************************************************************

    //Método que compara los tiempos registrados de los vértices que todavía no han sido procesados
    private int buscarVerticeMenorDistancia(int[] distancias, boolean[] visitados) {

        // Se almacena la posición del vértice con el menor tiempo de traslado.
        // Inicialmente se asigna -1 para indicar que no se ha encontrado ningún vértice.
        int verticeMenor = -1;

        // Se almacena el menor tiempo de traslado encontrado.
        int menorDistancia = Integer.MAX_VALUE;

        // Se recorre todas las posiciones del arreglo que contiene los tiempos de traslado.
        for (int i = 0; i < distancias.length; i++) {

            // Se verifica que el vértice no haya sido procesado
            // y que su tiempo de traslado sea menor al encontrado anteriormente.
            if (!visitados[i] && distancias[i] < menorDistancia) {

                // Se actualiza el menor tiempo encontrado.
                menorDistancia = distancias[i];

                // Se almacena la posición del vértice que tiene el menor tiempo de traslado.
                verticeMenor = i;
            }
        }

        // Devuelve la posición del vértice con el menor tiempo de traslado.
        // Si no existen vértices alcanzables pendientes de procesar, devuelve -1
        return verticeMenor;
    }

    //************************************************************
    // MÉTODO RECONSTRUIR CAMINO
    //************************************************************

    // Recupera los vértices que forman el camino de menor tiempo desde el origen hasta el destino.
    private ListaEnlazada<String> reconstruirCamino(
            int[] anteriores, int origen, int destino) {

        // Almacena temporalmente las posiciones de los vértices
            // que forman el recorrido desde el destino hasta el origen.
                // Posteriormente, se invierte el orden para obtener
                    // la ruta de entrega desde el origen hasta el destino.
        int[] caminoInverso = new int[anteriores.length];

        // Se almacena la cantidad de vértices encontrados durante la reconstrucción.
        int cantidadCamino = 0;

        // La reconstrucción del recorrido comienza desde el vértice de destino.
        int verticeActual = destino;

        // Recorre los vértices anteriores hasta llegar al vértice de origen.
        while (verticeActual != -1) {

            // Almacena el índice del vértice actual dentro del arreglo temporal.
            caminoInverso[cantidadCamino] = verticeActual;

            // Incrementa la cantidad de vértices registrados en el recorrido.
            cantidadCamino++;

            // Si el vértice actual corresponde al origen,finaliza la reconstrucción del camino.
            if (verticeActual == origen) {

                break;
            }

            // Recupera el índice del vértice anterior para continuar reconstruyendo el camino.

            verticeActual = anteriores[verticeActual];
        }

        // Valida que la reconstrucción del recorrido haya llegado correctamente al vértice de origen.
        if (verticeActual != origen) {

            throw new IllegalStateException(
                    "No fue posible determinar la ruta de entrega "
                            + "porque el recorrido encontrado no conecta "
                            + "correctamente el destino con el punto de origen.");
        }

        // Clase ListaEnlazada:
            // permite crear una lista para almacenar los códigos de los vértices en el orden correcto.

        ListaEnlazada<String> camino = new ListaEnlazada<>();

        // Recorre el arreglo temporal desde la última posición utilizada hasta la primera.

        // Permite registrar primero el origen, después los vértices intermedios y finalmente el destino.

        for (int i = cantidadCamino - 1; i >= 0; i--) {

            // Clase GrafoDistribucion, método obtenerCodigoVertice():
            // permite recuperar el código del vértice mediante su posición dentro del grafo.
            String codigo = grafo.obtenerCodigoVertice(caminoInverso[i]);

            // Clase ListaEnlazada, método agregar():
                // permite almacenar el código del vértice dentro del recorrido.

            camino.agregar(codigo);
        }

        // Devuelve la lista con los códigos de los vértices ordenados desde el origen hasta el destino.

        return camino;
    }


    //************************************************************
    // MÉTODO VALIDAR ÍNDICE
    //************************************************************

    // Verifica que la posición recibida corresponda a un vértice registrado dentro del grafo.
    private void validarIndice(int indice, int cantidadVertices) {

        // El índice no puede ser negativo,
        // mayor o igual a la cantidad de vértices registrados.

        if (indice < 0 || indice >= cantidadVertices) {

            throw new IllegalArgumentException(
                    "La ubicación solicitada "
                            + "no existe dentro del grafo.");
        }
    }
}