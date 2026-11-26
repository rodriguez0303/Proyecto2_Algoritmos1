package convitec.rutas;

import convitec.estructuras.ListaEnlazada;

// Clase encargada de comprobar el funcionamiento del algoritmo
// de Dijkstra utilizando las rutas de distribución de ConviTEC.
// Reutiliza las clases GrafoDistribucion, Dijkstra,
// ResultadoDijkstra y ListaEnlazada.

public class PruebaDijkstra {

    // Almacenan la cantidad de verificaciones realizadas.
    private static int correctas = 0;
    private static int incorrectas = 0;

    //************************************************************
    // MÉTODO PRINCIPAL DE LAS PRUEBAS
    //************************************************************

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("PRUEBAS DEL ALGORITMO DE DIJKSTRA");
        System.out.println("========================================");

        //********************************************************
        // PRUEBA 1: REGISTRO DEL GRAFO DE DISTRIBUCIÓN
        //********************************************************

        encabezado("PRUEBA 1: REGISTRO DEL GRAFO");

        GrafoDistribucion grafo = crearGrafo();

        // Clase GrafoDistribucion, método obtenerCantidadVertices():
        // permite comprobar la cantidad de ubicaciones registradas.

        verificar(
                "Cantidad de ubicaciones registradas",
                13,
                grafo.obtenerCantidadVertices()
        );

        // Comprueba que las 15 conexiones sean bidireccionales.

        verificarConexiones(grafo);

        // Clase Dijkstra, constructor:
        // permite utilizar el grafo registrado para calcular las rutas.

        Dijkstra dijkstra = new Dijkstra(grafo);

        //********************************************************
        // PRUEBA 2: RUTA DIRECTA ENTRE DOS SEDES
        //********************************************************

        encabezado("PRUEBA 2: ALAJUELA - SAN JOSÉ");

        probarRuta(
                grafo, dijkstra,
                "Alajuela", "San José",
                35,
                new String[]{"Alajuela", "San José"}
        );

        //********************************************************
        // PRUEBA 3: RUTA EN SENTIDO CONTRARIO
        //********************************************************

        encabezado("PRUEBA 3: SAN JOSÉ - ALAJUELA");

        probarRuta(
                grafo, dijkstra,
                "San José", "Alajuela",
                35,
                new String[]{"San José", "Alajuela"}
        );

        //********************************************************
        // PRUEBA 4: RUTA CON VARIAS UBICACIONES INTERMEDIAS
        //********************************************************

        encabezado("PRUEBA 4: SAN JOSÉ - LIMÓN");

        probarRuta(
                grafo, dijkstra,
                "San José", "Limón",
                180,
                new String[]{
                        "San José",
                        "Cartago",
                        "Paraíso",
                        "Turrialba",
                        "Limón"
                }
        );

        //********************************************************
        // PRUEBA 5: RUTA DE ALAJUELA HACIA LIMÓN
        //********************************************************

        encabezado("PRUEBA 5: ALAJUELA - LIMÓN");

        probarRuta(
                grafo, dijkstra,
                "Alajuela", "Limón",
                215,
                new String[]{
                        "Alajuela",
                        "San José",
                        "Cartago",
                        "Paraíso",
                        "Turrialba",
                        "Limón"
                }
        );

        //********************************************************
        // PRUEBA 6: RECORRIDO EN SENTIDO CONTRARIO
        //********************************************************

        encabezado("PRUEBA 6: LIMÓN - ALAJUELA");

        probarRuta(
                grafo, dijkstra,
                "Limón", "Alajuela",
                215,
                new String[]{
                        "Limón",
                        "Turrialba",
                        "Paraíso",
                        "Cartago",
                        "San José",
                        "Alajuela"
                }
        );

        //********************************************************
        // PRUEBA 7: SELECCIÓN ENTRE DIFERENTES RUTAS
        //********************************************************

        encabezado("PRUEBA 7: PUNTARENAS - ALAJUELA");

        probarRuta(
                grafo, dijkstra,
                "Puntarenas", "Alajuela",
                80,
                new String[]{"Puntarenas", "Alajuela"}
        );

        //********************************************************
        // PRUEBA 8: ENTREGA DENTRO DE GUANACASTE
        //********************************************************

        encabezado("PRUEBA 8: LIBERIA - CAÑAS");

        probarRuta(
                grafo, dijkstra,
                "Liberia", "Cañas",
                65,
                new String[]{"Liberia", "Cañas"}
        );

        //********************************************************
        // PRUEBA 9: DESTINO INALCANZABLE DESDE LIBERIA
        //********************************************************

        encabezado("PRUEBA 9: LIBERIA - SAN JOSÉ");

        probarRuta(
                grafo, dijkstra,
                "Liberia", "San José",
                -1,
                new String[0]
        );

        //********************************************************
        // PRUEBA 10: DESTINO INALCANZABLE HACIA LIBERIA
        //********************************************************

        encabezado("PRUEBA 10: SAN JOSÉ - LIBERIA");

        probarRuta(
                grafo, dijkstra,
                "San José", "Liberia",
                -1,
                new String[0]
        );

        //********************************************************
        // PRUEBA 11: ORIGEN Y DESTINO IGUALES
        //********************************************************

        encabezado("PRUEBA 11: ALAJUELA - ALAJUELA");

        probarRuta(
                grafo, dijkstra,
                "Alajuela", "Alajuela",
                0,
                new String[]{"Alajuela"}
        );

        //********************************************************
        // PRUEBA 12: CONSULTA DEL TIEMPO MÍNIMO
        //********************************************************

        encabezado("PRUEBA 12: CONSULTA DEL TIEMPO MÍNIMO");

        // Clase GrafoDistribucion, método buscarIndiceVertice():
        // permite recuperar la posición de cada ubicación.

        int sanJose = grafo.buscarIndiceVertice("San José");
        int limon = grafo.buscarIndiceVertice("Limón");
        int liberia = grafo.buscarIndiceVertice("Liberia");

        // Clase Dijkstra, método obtenerTiempoMinimo():
        // permite consultar únicamente el menor tiempo de traslado.

        verificar(
                "Tiempo mínimo de San José a Limón",
                180,
                dijkstra.obtenerTiempoMinimo(sanJose, limon)
        );

        //********************************************************
        // PRUEBA 13: CONSULTA DE UN DESTINO INALCANZABLE
        //********************************************************

        encabezado("PRUEBA 13: TIEMPO DE RUTA INALCANZABLE");

        verificar(
                "Tiempo mínimo de Liberia a Limón",
                -1,
                dijkstra.obtenerTiempoMinimo(liberia, limon)
        );

        //********************************************************
        // PRUEBA 14: ORIGEN NO REGISTRADO
        //********************************************************

        encabezado("PRUEBA 14: ORIGEN INVÁLIDO");

        try {

            dijkstra.calcularCamino(-1, sanJose);

            verificar(
                    "Rechazo del origen inválido",
                    true,
                    false
            );

        } catch (IllegalArgumentException e) {

            verificar(
                    "Rechazo del origen inválido",
                    true,
                    true
            );

            System.out.println("Mensaje: " + e.getMessage());
        }

        //********************************************************
        // PRUEBA 15: DESTINO NO REGISTRADO
        //********************************************************

        encabezado("PRUEBA 15: DESTINO INVÁLIDO");

        try {

            dijkstra.calcularCamino(
                    sanJose,
                    grafo.obtenerCantidadVertices()
            );

            verificar(
                    "Rechazo del destino inválido",
                    true,
                    false
            );

        } catch (IllegalArgumentException e) {

            verificar(
                    "Rechazo del destino inválido",
                    true,
                    true
            );

            System.out.println("Mensaje: " + e.getMessage());
        }

        //********************************************************
        // PRUEBA 16: GRAFO SIN UBICACIONES
        //********************************************************

        encabezado("PRUEBA 16: GRAFO VACÍO");

        try {

            GrafoDistribucion grafoVacio =
                    new GrafoDistribucion();

            Dijkstra dijkstraVacio =
                    new Dijkstra(grafoVacio);

            dijkstraVacio.calcularCamino(0, 0);

            verificar(
                    "Rechazo del grafo vacío",
                    true,
                    false
            );

        } catch (IllegalArgumentException e) {

            verificar(
                    "Rechazo del grafo vacío",
                    true,
                    true
            );

            System.out.println("Mensaje: " + e.getMessage());
        }

        //********************************************************
        // PRUEBA 17: GRAFO NULO
        //********************************************************

        encabezado("PRUEBA 17: GRAFO NULO");

        try {

            new Dijkstra(null);

            verificar(
                    "Rechazo del grafo nulo",
                    true,
                    false
            );

        } catch (IllegalArgumentException e) {

            verificar(
                    "Rechazo del grafo nulo",
                    true,
                    true
            );

            System.out.println("Mensaje: " + e.getMessage());
        }

        //********************************************************
        // PRUEBA 18: NUEVO CÁLCULO DESPUÉS DE UNA ENTREGA
        //********************************************************

        encabezado("PRUEBA 18: RECÁLCULO DE RUTAS");

        // Se comprueba el recorrido desde la sede de Alajuela
        // hasta el primer destino ubicado en Heredia.

        probarRuta(
                grafo, dijkstra,
                "Alajuela", "Heredia",
                20,
                new String[]{"Alajuela", "Heredia"}
        );

        // Después de llegar a Heredia, se utiliza esta ubicación
        // como nuevo origen para calcular el siguiente recorrido.

        probarRuta(
                grafo, dijkstra,
                "Heredia", "San José",
                20,
                new String[]{"Heredia", "San José"}
        );

        // Después de llegar a San José, se vuelve a calcular
        // el recorrido hacia el siguiente destino.

        probarRuta(
                grafo, dijkstra,
                "San José", "Cartago",
                45,
                new String[]{"San José", "Cartago"}
        );

        //********************************************************
        // RESULTADOS GENERALES DE LAS PRUEBAS
        //********************************************************

        System.out.println();
        System.out.println("========================================");
        System.out.println("RESULTADOS GENERALES");
        System.out.println("========================================");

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
                            + "durante las pruebas de Dijkstra."
            );
        }
    }

    //************************************************************
    // MÉTODO CREAR GRAFO
    //************************************************************

    // Registra las ubicaciones y conexiones utilizadas
    // en la tabla de rutas del proyecto ConviTEC.

    private static GrafoDistribucion crearGrafo() {

        // Clase GrafoDistribucion, constructor:
        // permite crear un grafo sin ubicaciones ni conexiones.

        GrafoDistribucion grafo = new GrafoDistribucion();

        // Clase GrafoDistribucion, método agregarVertice():
        // permite registrar las ubicaciones de distribución.

        grafo.agregarVertice("Liberia");
        grafo.agregarVertice("Cañas");
        grafo.agregarVertice("Puntarenas");
        grafo.agregarVertice("Orotina");
        grafo.agregarVertice("Alajuela");
        grafo.agregarVertice("San José");
        grafo.agregarVertice("Heredia");
        grafo.agregarVertice("Cartago");
        grafo.agregarVertice("Paraíso");
        grafo.agregarVertice("Turrialba");
        grafo.agregarVertice("Guápiles");
        grafo.agregarVertice("Siquirres");
        grafo.agregarVertice("Limón");

        // Registra las conexiones y sus tiempos en minutos.

        conectar(grafo, "Liberia", "Cañas", 65);
        conectar(grafo, "Puntarenas", "Orotina", 45);
        conectar(grafo, "Puntarenas", "Alajuela", 80);
        conectar(grafo, "Orotina", "Alajuela", 55);
        conectar(grafo, "Alajuela", "San José", 35);
        conectar(grafo, "Alajuela", "Heredia", 20);
        conectar(grafo, "San José", "Heredia", 20);
        conectar(grafo, "San José", "Cartago", 45);
        conectar(grafo, "Cartago", "Paraíso", 15);
        conectar(grafo, "Paraíso", "Turrialba", 45);
        conectar(grafo, "San José", "Guápiles", 70);
        conectar(grafo, "Guápiles", "Siquirres", 55);
        conectar(grafo, "Siquirres", "Limón", 65);
        conectar(grafo, "Turrialba", "Limón", 75);
        conectar(grafo, "Guápiles", "Turrialba", 80);

        return grafo;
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
        // permite recuperar las posiciones de las ubicaciones.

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
    // MÉTODO VERIFICAR CONEXIONES
    //************************************************************

    // Comprueba la cantidad de conexiones registradas
    // y que tengan el mismo tiempo en ambos sentidos.

    private static void verificarConexiones(
            GrafoDistribucion grafo) {

        int cantidadConexiones = 0;

        int cantidadVertices = grafo.obtenerCantidadVertices();

        for (int i = 0; i < cantidadVertices; i++) {

            for (int j = i + 1; j < cantidadVertices; j++) {

                // Clase GrafoDistribucion, método obtenerTiempo():
                // permite consultar el tiempo de conexión directa.

                int tiempoIda = grafo.obtenerTiempo(i, j);
                int tiempoRegreso = grafo.obtenerTiempo(j, i);

                if (tiempoIda > 0 || tiempoRegreso > 0) {

                    cantidadConexiones++;

                    verificar(
                            "Conexión bidireccional: "
                                    + grafo.obtenerCodigoVertice(i)
                                    + " - "
                                    + grafo.obtenerCodigoVertice(j),
                            tiempoIda,
                            tiempoRegreso
                    );
                }
            }
        }

        verificar(
                "Cantidad de conexiones registradas",
                15,
                cantidadConexiones
        );
    }

    //************************************************************
    // MÉTODO PROBAR RUTA
    //************************************************************

    // Comprueba el resultado obtenido por Dijkstra comparándolo
    // con el tiempo y el recorrido esperados.

    private static void probarRuta(
            GrafoDistribucion grafo,
            Dijkstra dijkstra,
            String origen,
            String destino,
            int tiempoEsperado,
            String[] caminoEsperado) {

        System.out.println("Origen: " + origen);
        System.out.println("Destino: " + destino);

        // Clase GrafoDistribucion, método buscarIndiceVertice():
        // permite obtener la posición del origen y del destino.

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
                tiempoEsperado != -1,
                resultado.esAlcanzable()
        );

        // Clase ResultadoDijkstra, método getDistancia():
        // permite recuperar el menor tiempo de traslado calculado.

        verificar(
                "Tiempo de traslado en minutos",
                tiempoEsperado,
                resultado.getDistancia()
        );

        // Clase ResultadoDijkstra, método getCamino():
        // permite recuperar las ubicaciones del recorrido.

        ListaEnlazada<String> camino = resultado.getCamino();

        // Clase ListaEnlazada, método tamaño():
        // permite conocer la cantidad de ubicaciones del recorrido.

        verificar(
                "Cantidad de ubicaciones del recorrido",
                caminoEsperado.length,
                camino.tamaño()
        );

        System.out.println(
                "Recorrido esperado: "
                        + mostrarCaminoEsperado(caminoEsperado)
        );

        System.out.println(
                "Recorrido obtenido: "
                        + mostrarCaminoObtenido(camino)
        );

        // Se comprueba cada ubicación del recorrido.

        if (camino.tamaño() == caminoEsperado.length) {

            for (int i = 0; i < caminoEsperado.length; i++) {

                // Clase ListaEnlazada, método obtener():
                // permite recuperar la ubicación de cada posición.

                verificar(
                        "Ubicación en la posición " + i,
                        caminoEsperado[i],
                        camino.obtener(i)
                );
            }
        }

        // Si el destino es alcanzable, se comprueba que
        // todas las conexiones del recorrido existan en el grafo.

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

    // Comprueba que cada conexión del recorrido exista
    // y que la suma de sus tiempos coincida con el resultado.

    private static void verificarTiempoRecorrido(
            GrafoDistribucion grafo,
            ListaEnlazada<String> camino,
            int tiempoCalculado) {

        int tiempoAcumulado = 0;

        for (int i = 0; i < camino.tamaño() - 1; i++) {

            // Clase ListaEnlazada, método obtener():
            // recupera dos ubicaciones consecutivas del recorrido.

            String origen = camino.obtener(i);
            String destino = camino.obtener(i + 1);

            // Clase GrafoDistribucion, método buscarIndiceVertice():
            // recupera la posición de cada ubicación.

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
    // MÉTODO MOSTRAR CAMINO ESPERADO
    //************************************************************

    // Permite mostrar las ubicaciones del recorrido esperado
    // en el orden en que deben ser visitadas.

    private static String mostrarCaminoEsperado(
            String[] camino) {

        if (camino.length == 0) {
            return "Sin recorrido";
        }

        String recorrido = "";

        for (int i = 0; i < camino.length; i++) {

            if (i > 0) {
                recorrido += " -> ";
            }

            recorrido += camino[i];
        }

        return recorrido;
    }

    //************************************************************
    // MÉTODO MOSTRAR CAMINO OBTENIDO
    //************************************************************

    // Permite mostrar las ubicaciones almacenadas
    // en el resultado obtenido por Dijkstra.

    private static String mostrarCaminoObtenido(
            ListaEnlazada<String> camino) {

        // Clase ListaEnlazada, método estaVacia():
        // permite comprobar si se registraron ubicaciones.

        if (camino.estaVacia()) {
            return "Sin recorrido";
        }

        String recorrido = "";

        for (int i = 0; i < camino.tamaño(); i++) {

            if (i > 0) {
                recorrido += " -> ";
            }

            recorrido += camino.obtener(i);
        }

        return recorrido;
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
}