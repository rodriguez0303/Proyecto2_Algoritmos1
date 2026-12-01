
package convitec.configuracion;

import convitec.mensajeria.GestorMensajeria;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;
import convitec.persistencia.GestorArchivos;
import convitec.rutas.CargadorGrafoJSON;
import convitec.rutas.GrafoDistribucion;

// Clase encargada de comprobar la integracion de ConfiguracionSede
// con las clases de mensajeria, almacenamiento y distribucion
// desarrolladas en las etapas anteriores.
public class PruebaIntegracionConfiguracionSede {

    // Contadores para almacenar los resultados de las pruebas.
    private static int exitosas = 0;
    private static int fallidas = 0;

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("PRUEBAS DE INTEGRACION DE CONFIGURACION");
        System.out.println("========================================");

        // Se ejecuta cada prueba de manera independiente.
        probarCodigosDuplicados();
        probarCodigoReservado();
        probarCarpetasCompartidas();
        probarCarpetasConCodigoDuplicado();
        probarArchivoJSONInexistente();
        probarVerticeExistente();
        probarVerticeInexistente();

        // Se muestra el resumen de las pruebas realizadas.
        System.out.println("\n========================================");
        System.out.println("RESUMEN FINAL");
        System.out.println("========================================");
        System.out.println("Total de pruebas: " + (exitosas + fallidas));
        System.out.println("Pruebas exitosas: " + exitosas);
        System.out.println("Pruebas fallidas: " + fallidas);
    }

    ////////////////////////////////////////////////////////////

    // Metodo auxiliar que permite crear diferentes configuraciones
    // utilizando datos ficticios para las pruebas.
    private static ConfiguracionSede crearConfiguracion(
            String codigo, String nombre, String rutaDatos,
            String rutaGrafo, String vertice) {

        return new ConfiguracionSede(
                codigo,
                nombre,
                "localhost",
                5672,
                "usuarioPrueba",
                "clavePrueba",
                8080,
                rutaDatos,
                rutaGrafo,
                vertice
        );
    }

    ////////////////////////////////////////////////////////////

    // Metodo encargado de registrar el resultado de cada prueba.
    private static void registrarResultado(boolean resultado) {

        // Si el resultado obtenido coincide con el esperado,
        // se incrementa el contador de pruebas exitosas.
        if (resultado) {
            exitosas++;
            System.out.println("Resultado: PRUEBA EXITOSA.");
        } else {
            fallidas++;
            System.out.println("Resultado: PRUEBA FALLIDA.");
        }
    }

    ////////////////////////////////////////////////////////////

    // PRUEBA 1: Comprueba que dos sedes con el mismo codigo
    // generan el mismo nombre de cola en RabbitMQ.
    private static void probarCodigosDuplicados() {

        System.out.println("\n========================================");
        System.out.println("PRUEBA 1: CODIGOS DUPLICADOS");
        System.out.println("========================================");

        try {

            // Se crean dos configuraciones con el mismo codigo,
            // pero con diferentes nombres y rutas de almacenamiento.
            ConfiguracionSede sede1 = crearConfiguracion(
                    "LIBERIA", "Sede Liberia",
                    "datos/liberia", "rutas.json", "LIBERIA");

            ConfiguracionSede sede2 = crearConfiguracion(
                    "LIBERIA", "Sede Alajuela",
                    "datos/alajuela", "rutas.json", "ALAJUELA");

            // Se utiliza el metodo nombreCola() desarrollado
            // en GestorMensajeria para obtener el nombre
            // que tendria la cola de cada sede en RabbitMQ.
            String cola1 = GestorMensajeria.nombreCola(
                    sede1.getCodigoSede());

            String cola2 = GestorMensajeria.nombreCola(
                    sede2.getCodigoSede());

            System.out.println("Codigo sede 1: " + sede1.getCodigoSede());
            System.out.println("Codigo sede 2: " + sede2.getCodigoSede());
            System.out.println("Cola sede 1: " + cola1);
            System.out.println("Cola sede 2: " + cola2);

            System.out.println("Resultado esperado: nombres de cola iguales.");

            // equals() compara el contenido de las cadenas.
            // Si ambas colas tienen el mismo nombre, se confirma
            // el riesgo de utilizar codigos de sede duplicados.
            registrarResultado(cola1.equals(cola2));

        } catch (Exception e) {

            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // PRUEBA 2: Comprueba que GestorMensajeria rechace
    // el codigo TODAS, reservado para la difusion de mensajes.
    private static void probarCodigoReservado() {

        System.out.println("\n========================================");
        System.out.println("PRUEBA 2: CODIGO RESERVADO TODAS");
        System.out.println("========================================");

        // ConfiguracionSede permite almacenar el codigo TODAS.
        ConfiguracionSede configuracion = crearConfiguracion(
                "TODAS", "Sede de prueba",
                "datos/prueba", "rutas.json", "LIBERIA");

        System.out.println("Codigo ingresado: "
                + configuracion.getCodigoSede());

        System.out.println("Resultado esperado: IllegalArgumentException.");

        try {

            // Se envia el codigo almacenado en ConfiguracionSede
            // al constructor de GestorMensajeria.
            new GestorMensajeria(configuracion.getCodigoSede());

            // Si el objeto se crea, significa que no se rechazo
            // el codigo reservado.
            System.out.println("El codigo reservado fue aceptado.");
            registrarResultado(false);

        } catch (IllegalArgumentException e) {

            // Se comprueba que la excepcion corresponda
            // especificamente al codigo reservado TODAS.
            System.out.println("Mensaje obtenido: " + e.getMessage());

            registrarResultado(
                    "El código TODAS está reservado."
                            .equals(e.getMessage()));

        } catch (Exception e) {

            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // PRUEBA 3: Comprueba si dos sedes pueden utilizar
    // la misma ruta base sin compartir la carpeta final.
    private static void probarCarpetasCompartidas() {

        System.out.println("\n========================================");
        System.out.println("PRUEBA 3: CARPETAS COMPARTIDAS");
        System.out.println("========================================");

        try {

            // Ambas sedes reciben la misma ruta de almacenamiento,
            // pero conservan diferentes codigos de identificacion.
            ConfiguracionSede configuracion1 = crearConfiguracion(
                    "LIBERIA", "Sede Liberia",
                    "datos/prueba_integracion",
                    "rutas.json", "LIBERIA");

            ConfiguracionSede configuracion2 = crearConfiguracion(
                    "ALAJUELA", "Sede Alajuela",
                    "datos/prueba_integracion",
                    "rutas.json", "ALAJUELA");

            // Se crean los objetos Sede utilizando los datos
            // almacenados en cada configuracion.
            Sede sede1 = new Sede(
                    configuracion1.getCodigoSede(),
                    configuracion1.getNombreSede());

            Sede sede2 = new Sede(
                    configuracion2.getCodigoSede(),
                    configuracion2.getNombreSede());

            // Cada sede necesita su propio gestor de pedidos.
            GestorPedidos pedidos1 = new GestorPedidos(sede1);
            GestorPedidos pedidos2 = new GestorPedidos(sede2);

            // Se utiliza GestorArchivos para determinar
            // la carpeta de almacenamiento de cada sede.
            GestorArchivos archivos1 = new GestorArchivos(
                    configuracion1.getRutaDatos(), sede1, pedidos1);

            GestorArchivos archivos2 = new GestorArchivos(
                    configuracion2.getRutaDatos(), sede2, pedidos2);

            System.out.println("Ruta base sede 1: "
                    + configuracion1.getRutaDatos());

            System.out.println("Ruta base sede 2: "
                    + configuracion2.getRutaDatos());

            System.out.println("Carpeta final sede 1: "
                    + archivos1.getCarpetaSede());

            System.out.println("Carpeta final sede 2: "
                    + archivos2.getCarpetaSede());

            System.out.println("Resultado esperado: carpetas diferentes.");

            // El operador ! invierte el resultado de equals().
            // La prueba es exitosa si las carpetas son diferentes.
            registrarResultado(
                    !archivos1.getCarpetaSede().equals(
                            archivos2.getCarpetaSede()));

            // No se llama a guardarTodo(), porque solamente
            // se necesita comprobar la separacion de las rutas.

        } catch (Exception e) {

            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // PRUEBA 4: Comprueba que dos sedes con el mismo codigo
    // y la misma ruta base generan la misma carpeta final.
    private static void probarCarpetasConCodigoDuplicado() {

        System.out.println("\n========================================");
        System.out.println("PRUEBA 4: CARPETAS Y CODIGOS DUPLICADOS");
        System.out.println("========================================");

        try {

            ConfiguracionSede configuracion1 = crearConfiguracion(
                    "LIBERIA", "Sede Liberia",
                    "datos/prueba_integracion",
                    "rutas.json", "LIBERIA");

            ConfiguracionSede configuracion2 = crearConfiguracion(
                    "LIBERIA", "Sede Alajuela",
                    "datos/prueba_integracion",
                    "rutas.json", "ALAJUELA");

            Sede sede1 = new Sede(
                    configuracion1.getCodigoSede(),
                    configuracion1.getNombreSede());

            Sede sede2 = new Sede(
                    configuracion2.getCodigoSede(),
                    configuracion2.getNombreSede());

            GestorPedidos pedidos1 = new GestorPedidos(sede1);
            GestorPedidos pedidos2 = new GestorPedidos(sede2);

            GestorArchivos archivos1 = new GestorArchivos(
                    configuracion1.getRutaDatos(), sede1, pedidos1);

            GestorArchivos archivos2 = new GestorArchivos(
                    configuracion2.getRutaDatos(), sede2, pedidos2);

            System.out.println("Carpeta sede 1: "
                    + archivos1.getCarpetaSede());

            System.out.println("Carpeta sede 2: "
                    + archivos2.getCarpetaSede());

            System.out.println("Resultado esperado: carpetas iguales.");

            // Si ambas carpetas son iguales, existe el riesgo
            // de que una sede sobrescriba los datos de la otra.
            registrarResultado(
                    archivos1.getCarpetaSede().equals(
                            archivos2.getCarpetaSede()));

            // No se guardan archivos para evitar sobrescribir datos.

        } catch (Exception e) {

            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // PRUEBA 5: Comprueba que CargadorGrafoJSON rechace
    // una ruta que no corresponde a un archivo existente.
    private static void probarArchivoJSONInexistente() {

        System.out.println("\n========================================");
        System.out.println("PRUEBA 5: ARCHIVO JSON INEXISTENTE");
        System.out.println("========================================");

        try {

            // Se proporciona una ruta ficticia de un archivo JSON.
            ConfiguracionSede configuracion = crearConfiguracion(
                    "LIBERIA", "Sede Liberia",
                    "datos/prueba",
                    "archivo_inexistente_prueba.json",
                    "LIBERIA");

            // Se crea el objeto encargado de validar y cargar
            // los archivos JSON de la red de distribucion.
            CargadorGrafoJSON cargador = new CargadorGrafoJSON();

            // validarArchivo() retorna true si el archivo
            // puede leerse y contiene una estructura valida.
            // Retorna false si el archivo no puede validarse.
            boolean archivoValido = cargador.validarArchivo(
                    configuracion.getRutaGrafo());

            System.out.println("Ruta ingresada: "
                    + configuracion.getRutaGrafo());

            System.out.println("Resultado esperado: false.");
            System.out.println("Resultado obtenido: " + archivoValido);

            registrarResultado(!archivoValido);

        } catch (Exception e) {

            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // PRUEBA 6: Comprueba que se pueda encontrar un vertice
    // existente dentro del grafo de distribucion.
    private static void probarVerticeExistente() {

        System.out.println("\n========================================");
        System.out.println("PRUEBA 6: VERTICE EXISTENTE");
        System.out.println("========================================");

        try {

            ConfiguracionSede configuracion = crearConfiguracion(
                    "LIBERIA", "Sede Liberia",
                    "datos/prueba", "rutas.json", "LIBERIA");

            // Se crea un grafo de prueba utilizando la clase
            // GrafoDistribucion desarrollada anteriormente.
            GrafoDistribucion grafo = new GrafoDistribucion();

            // Se agregan dos vertices conocidos para la prueba.
            grafo.agregarVertice("LIBERIA");
            grafo.agregarVertice("ALAJUELA");

            // buscarIndiceVertice() retorna la posicion
            // del vertice dentro del grafo.
            // Si no encuentra el vertice, retorna -1.
            int indice = grafo.buscarIndiceVertice(
                    configuracion.getVerticeOrigen());

            System.out.println("Vertice buscado: "
                    + configuracion.getVerticeOrigen());

            System.out.println("Resultado esperado: 0.");
            System.out.println("Resultado obtenido: " + indice);

            // LIBERIA fue el primer vertice agregado,
            // por lo que su posicion debe ser 0.
            registrarResultado(indice == 0);

        } catch (Exception e) {

            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // PRUEBA 7: Comprueba que el grafo permita identificar
    // cuando el vertice de origen configurado no existe.
    private static void probarVerticeInexistente() {

        System.out.println("\n========================================");
        System.out.println("PRUEBA 7: VERTICE INEXISTENTE");
        System.out.println("========================================");

        try {

            ConfiguracionSede configuracion = crearConfiguracion(
                    "LIBERIA", "Sede Liberia",
                    "datos/prueba", "rutas.json",
                    "VERTICE_INEXISTENTE");

            GrafoDistribucion grafo = new GrafoDistribucion();

            // Se agregan solamente dos vertices al grafo.
            grafo.agregarVertice("LIBERIA");
            grafo.agregarVertice("ALAJUELA");

            // Se busca un vertice que no fue agregado.
            int indice = grafo.buscarIndiceVertice(
                    configuracion.getVerticeOrigen());

            System.out.println("Vertice buscado: "
                    + configuracion.getVerticeOrigen());

            System.out.println("Resultado esperado: -1.");
            System.out.println("Resultado obtenido: " + indice);

            // El valor -1 indica que el vertice no existe.
            registrarResultado(indice == -1);

        } catch (Exception e) {

            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }
}

