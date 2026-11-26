package convitec.rutas;

import convitec.estructuras.ListaEnlazada;

// Clase encargada de comprobar el comportamiento del algoritmo
// de Dijkstra cuando existen diferentes rutas con el mismo
// tiempo de traslado.
// Reutiliza las clases GrafoDistribucion, Dijkstra,
// ResultadoDijkstra y ListaEnlazada.

public class PruebaDijkstraDesempate {

    // Almacenan la cantidad de verificaciones realizadas.
    private static int correctas = 0;
    private static int incorrectas = 0;

    //************************************************************
    // MÉTODO PRINCIPAL DE LAS PRUEBAS
    //************************************************************

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("PRUEBAS DE DESEMPATE DE DIJKSTRA");
        System.out.println("========================================");

        pruebaRutasMismoTiempo();

        pruebaDiferenteCantidadConexiones();

        pruebaMismoTiempoAcumulado();

        pruebaCambioOrdenVertices();

        mostrarResultados();
    }

    //************************************************************
    // PRUEBA 1: DOS RUTAS CON EL MISMO TIEMPO
    //************************************************************

    // Comprueba que Dijkstra conserve la primera ruta
    // de menor tiempo encontrada cuando existe otra
    // con el mismo tiempo de traslado.

    private static void pruebaRutasMismoTiempo() {

        encabezado("PRUEBA 1: DOS RUTAS CON EL MISMO TIEMPO");

        // Clase GrafoDistribucion, constructor:
        // permite crear un grafo independiente para esta prueba.

        GrafoDistribucion grafo = new GrafoDistribucion();

        // Clase GrafoDistribucion, método agregarVertice():
        // permite registrar las ubicaciones.

        grafo.agregarVertice("Alajuela");
        grafo.agregarVertice("Heredia");
        grafo.agregarVertice("Orotina");
        grafo.agregarVertice("San José");

        // Primera ruta: Alajuela - Heredia - San José.
        // Tiempo total: 50 minutos.

        conectar(grafo, "Alajuela", "Heredia", 20);
        conectar(grafo, "Heredia", "San José", 30);

        // Segunda ruta: Alajuela - Orotina - San José.
        // Tiempo total: 50 minutos.

        conectar(grafo, "Alajuela", "Orotina", 30);
        conectar(grafo, "Orotina", "San José", 20);

        System.out.println(
                "Ruta 1: Alajuela -> Heredia -> San José"
        );

        System.out.println("Tiempo: 20 + 30 = 50 minutos");

        System.out.println(
                "Ruta 2: Alajuela -> Orotina -> San José"
        );

        System.out.println("Tiempo: 30 + 20 = 50 minutos");

        // Se espera que Dijkstra conserve la ruta por Heredia.

        probarRuta(
                grafo,
                "Alajuela",
                "San José",
                50,
                new String[]{
                        "Alajuela",
                        "Heredia",
                        "San José"
                }
        );
    }

    //************************************************************
    // PRUEBA 2: DIFERENTE CANTIDAD DE CONEXIONES
    //************************************************************

    // Comprueba si Dijkstra selecciona una ruta de menor
    // cantidad de conexiones cuando ambas tienen
    // el mismo tiempo de traslado.

    private static void pruebaDiferenteCantidadConexiones() {

        encabezado("PRUEBA 2: DIFERENTE CANTIDAD DE CONEXIONES");

        GrafoDistribucion grafo = new GrafoDistribucion();

        grafo.agregarVertice("Alajuela");
        grafo.agregarVertice("Heredia");
        grafo.agregarVertice("Cartago");
        grafo.agregarVertice("Orotina");
        grafo.agregarVertice("San José");

        // Primera ruta: contiene tres conexiones.
        // Tiempo total: 50 minutos.

        conectar(grafo, "Alajuela", "Heredia", 10);
        conectar(grafo, "Heredia", "Cartago", 10);
        conectar(grafo, "Cartago", "San José", 30);

        // Segunda ruta: contiene dos conexiones.
        // Tiempo total: 50 minutos.

        conectar(grafo, "Alajuela", "Orotina", 30);
        conectar(grafo, "Orotina", "San José", 20);

        System.out.println(
                "Ruta 1: Alajuela -> Heredia -> Cartago -> San José"
        );

        System.out.println("Tiempo: 10 + 10 + 30 = 50 minutos");
        System.out.println("Cantidad de conexiones: 3");

        System.out.println(
                "Ruta 2: Alajuela -> Orotina -> San José"
        );

        System.out.println("Tiempo: 30 + 20 = 50 minutos");
        System.out.println("Cantidad de conexiones: 2");

        // Se espera que Dijkstra conserve la primera ruta,
        // aunque contenga una mayor cantidad de conexiones.

        probarRuta(
                grafo,
                "Alajuela",
                "San José",
                50,
                new String[]{
                        "Alajuela",
                        "Heredia",
                        "Cartago",
                        "San José"
                }
        );
    }

    //************************************************************
    // PRUEBA 3: VÉRTICES CON EL MISMO TIEMPO ACUMULADO
    //************************************************************

    // Comprueba el comportamiento de Dijkstra cuando dos
    // vértices pendientes de procesar tienen el mismo
    // tiempo acumulado desde el origen.

    private static void pruebaMismoTiempoAcumulado() {

        encabezado("PRUEBA 3: MISMO TIEMPO ACUMULADO");

        GrafoDistribucion grafo = new GrafoDistribucion();

        // Heredia se registra antes que Orotina.

        grafo.agregarVertice("Alajuela");
        grafo.agregarVertice("Heredia");
        grafo.agregarVertice("Orotina");
        grafo.agregarVertice("San José");

        // Ambas ubicaciones se encuentran a 20 minutos
        // desde el vértice de origen.

        conectar(grafo, "Alajuela", "Heredia", 20);
        conectar(grafo, "Alajuela", "Orotina", 20);

        // Ambas rutas tienen un tiempo total de 50 minutos.

        conectar(grafo, "Heredia", "San José", 30);
        conectar(grafo, "Orotina", "San José", 30);

        // Clase GrafoDistribucion, método buscarIndiceVertice():
        // permite comprobar las posiciones de las ubicaciones.

        verificar(
                "Posición de Heredia",
                1,
                grafo.buscarIndiceVertice("Heredia")
        );

        verificar(
                "Posición de Orotina",
                2,
                grafo.buscarIndiceVertice("Orotina")
        );

        // Se espera que Heredia tenga prioridad porque
        // se encuentra en una posición menor del arreglo.

        probarRuta(
                grafo,
                "Alajuela",
                "San José",
                50,
                new String[]{
                        "Alajuela",
                        "Heredia",
                        "San José"
                }
        );
    }

    //************************************************************
    // PRUEBA 4: CAMBIO DEL ORDEN DE REGISTRO
    //************************************************************

    // Comprueba si al modificar el orden de registro
    // de los vértices cambia la ruta seleccionada
    // sin modificar el menor tiempo de traslado.

    private static void pruebaCambioOrdenVertices() {

        encabezado("PRUEBA 4: CAMBIO DEL ORDEN DE REGISTRO");

        GrafoDistribucion grafo = new GrafoDistribucion();

        // A diferencia de la prueba anterior,
        // Orotina se registra antes que Heredia.

        grafo.agregarVertice("Alajuela");
        grafo.agregarVertice("Orotina");
        grafo.agregarVertice("Heredia");
        grafo.agregarVertice("San José");

        // Se mantienen las mismas conexiones y tiempos
        // utilizados en la prueba anterior.

        conectar(grafo, "Alajuela", "Heredia", 20);
        conectar(grafo, "Alajuela", "Orotina", 20);

        conectar(grafo, "Heredia", "San José", 30);
        conectar(grafo, "Orotina", "San José", 30);

        verificar(
                "Posición de Orotina",
                1,
                grafo.buscarIndiceVertice("Orotina")
        );

        verificar(
                "Posición de Heredia",
                2,
                grafo.buscarIndiceVertice("Heredia")
        );

        // Se espera que Orotina tenga prioridad porque
        // ahora se encuentra en una posición menor.

        probarRuta(
                grafo,
                "Alajuela",
                "San José",
                50,
                new String[]{
                        "Alajuela",
                        "Orotina",
                        "San José"
                }
        );
    }

    //************************************************************
    // MÉTODO CONECTAR UBICACIONES
    //************************************************************

    // Permite registrar una conexión entre dos ubicaciones
    // utilizando sus nombres y el tiempo de traslado.

    private static void conectar(
            GrafoDistribucion grafo,
            String origen,
            String destino,
            int tiempo) {

        // Clase GrafoDistribucion, método buscarIndiceVertice():
        // permite recuperar la posición de cada ubicación.

        int indiceOrigen = grafo.buscarIndiceVertice(origen);

        int indiceDestino = grafo.buscarIndiceVertice(destino);

        // Clase GrafoDistribucion, método agregarConexion():
        // permite registrar una conexión bidireccional
        // con su respectivo tiempo de traslado.

        grafo.agregarConexion(
                indiceOrigen,
                indiceDestino,
                tiempo
        );
    }

    //************************************************************
    // MÉTODO PROBAR RUTA
    //************************************************************

    // Compara el tiempo y el recorrido obtenido por Dijkstra
    // con los resultados esperados de cada prueba.

    private static void probarRuta(
            GrafoDistribucion grafo,
            String origen,
            String destino,
            int tiempoEsperado,
            String[] caminoEsperado) {

        // Clase Dijkstra, constructor:
        // permite utilizar el grafo registrado
        // para calcular el menor tiempo de traslado.

        Dijkstra dijkstra = new Dijkstra(grafo);

        // Clase GrafoDistribucion, método buscarIndiceVertice():
        // permite recuperar las posiciones del origen y destino.

        int indiceOrigen = grafo.buscarIndiceVertice(origen);

        int indiceDestino = grafo.buscarIndiceVertice(destino);

        // Clase Dijkstra, método calcularCamino():
        // permite calcular el recorrido de menor tiempo.

        ResultadoDijkstra resultado = dijkstra.calcularCamino(
                indiceOrigen,
                indiceDestino
        );

        // Clase ResultadoDijkstra, método esAlcanzable():
        // permite comprobar si existe una ruta hacia el destino.

        verificar(
                "Destino alcanzable",
                true,
                resultado.esAlcanzable()
        );

        // Clase ResultadoDijkstra, método getDistancia():
        // permite recuperar el menor tiempo calculado.

        verificar(
                "Tiempo de traslado en minutos",
                tiempoEsperado,
                resultado.getDistancia()
        );

        // Clase ResultadoDijkstra, método getCamino():
        // permite recuperar el recorrido seleccionado.

        ListaEnlazada<String> camino = resultado.getCamino();

        // Clase ListaEnlazada, método tamaño():
        // permite conocer la cantidad de ubicaciones registradas.

        verificar(
                "Cantidad de ubicaciones del recorrido",
                caminoEsperado.length,
                camino.tamaño()
        );

        verificar(
                "Cantidad de conexiones del recorrido",
                caminoEsperado.length - 1,
                Math.max(0, camino.tamaño() - 1)
        );

        // Se muestra el recorrido esperado.

        String recorridoEsperado = "";

        for (int i = 0; i < caminoEsperado.length; i++) {

            if (i > 0) {
                recorridoEsperado += " -> ";
            }

            recorridoEsperado += caminoEsperado[i];
        }

        // Se muestra el recorrido obtenido por Dijkstra.

        String recorridoObtenido = "";

        for (int i = 0; i < camino.tamaño(); i++) {

            if (i > 0) {
                recorridoObtenido += " -> ";
            }

            // Clase ListaEnlazada, método obtener():
            // permite recuperar la ubicación de cada posición.

            recorridoObtenido += camino.obtener(i);
        }

        verificar(
                "Recorrido seleccionado",
                recorridoEsperado,
                recorridoObtenido
        );

        // Se comprueba cada ubicación del recorrido.

        if (camino.tamaño() == caminoEsperado.length) {

            for (int i = 0; i < caminoEsperado.length; i++) {

                verificar(
                        "Ubicación en la posición " + i,
                        caminoEsperado[i],
                        camino.obtener(i)
                );
            }
        }

        // Se comprueba que las conexiones del recorrido
        // existan y que sus tiempos coincidan con el resultado.

        if (resultado.esAlcanzable()) {

            verificarTiempoRecorrido(
                    grafo,
                    camino,
                    resultado.getDistancia()
            );
        }
    }

    //************************************************************
    // MÉTODO VERIFICAR TIEMPO DEL RECORRIDO
    //************************************************************

    // Comprueba que las conexiones del recorrido existan
    // y que la suma de sus tiempos coincida con el tiempo
    // calculado por Dijkstra.

    private static void verificarTiempoRecorrido(
            GrafoDistribucion grafo,
            ListaEnlazada<String> camino,
            int tiempoCalculado) {

        int tiempoAcumulado = 0;

        for (int i = 0; i < camino.tamaño() - 1; i++) {

            // Clase ListaEnlazada, método obtener():
            // permite recuperar dos ubicaciones consecutivas.

            String origen = camino.obtener(i);

            String destino = camino.obtener(i + 1);

            // Clase GrafoDistribucion, método buscarIndiceVertice():
            // permite recuperar la posición de cada ubicación.

            int indiceOrigen = grafo.buscarIndiceVertice(origen);

            int indiceDestino = grafo.buscarIndiceVertice(destino);

            // Clase GrafoDistribucion, método obtenerTiempo():
            // permite consultar el tiempo de conexión directa.

            int tiempoConexion = grafo.obtenerTiempo(
                    indiceOrigen,
                    indiceDestino
            );

            verificar(
                    "Existe conexión: " + origen + " - " + destino,
                    true,
                    tiempoConexion > 0
            );

            tiempoAcumulado += tiempoConexion;
        }

        verificar(
                "Suma de los tiempos del recorrido",
                tiempoCalculado,
                tiempoAcumulado
        );
    }

    //************************************************************
    // MÉTODO ENCABEZADO
    //************************************************************

    // Permite separar e identificar cada prueba en la consola.

    private static void encabezado(String titulo) {

        System.out.println();
        System.out.println("========================================");
        System.out.println(titulo);
        System.out.println("========================================");
    }

    //************************************************************
    // MÉTODO VERIFICAR
    //************************************************************

    // Compara el resultado esperado con el resultado obtenido
    // y registra si la verificación fue correcta o incorrecta.

    private static void verificar(
            String descripcion,
            Object esperado,
            Object obtenido) {

        boolean correcto = esperado.equals(obtenido);

        System.out.println();
        System.out.println(descripcion);
        System.out.println("Esperado: " + esperado);
        System.out.println("Obtenido: " + obtenido);

        if (correcto) {

            correctas++;

            System.out.println("Resultado: CORRECTO");

        } else {

            incorrectas++;

            System.out.println("Resultado: INCORRECTO");
        }
    }

    //************************************************************
    // MÉTODO MOSTRAR RESULTADOS
    //************************************************************

    // Permite mostrar la cantidad total de verificaciones
    // correctas e incorrectas realizadas.

    private static void mostrarResultados() {

        encabezado("RESULTADOS GENERALES");

        System.out.println(
                "Total de verificaciones: "
                        + (correctas + incorrectas)
        );

        System.out.println(
                "Verificaciones correctas: " + correctas
        );

        System.out.println(
                "Verificaciones incorrectas: " + incorrectas
        );

        if (incorrectas == 0) {

            System.out.println(
                    "Todas las verificaciones fueron satisfactorias."
            );

        } else {

            throw new AssertionError(
                    "Se encontraron verificaciones incorrectas "
                            + "durante las pruebas de desempate."
            );
        }
    }
}
