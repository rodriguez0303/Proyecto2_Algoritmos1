package convitec.configuracion;

// Clase ArbolAVL.
// Permite crear la estructura del catalogo de productos.
import convitec.estructuras.ArbolAVL;

// Clase ExistenciaProducto.
// Permite registrar las existencias de los productos.
import convitec.inventario.ExistenciaProducto;

// Clase Producto.
// Permite crear los productos utilizados en las pruebas.
import convitec.modelo.Producto;

// Clase Sede.
// Permite crear la sede local utilizada en las pruebas.
import convitec.modelo.Sede;

// Clase GestorPedidos.
// Permite inicializar el gestor de pedidos de la sede.
import convitec.pedidos.GestorPedidos;

// Clase GestorArchivos.
// Permite almacenar la informacion de la sede.
import convitec.persistencia.GestorArchivos;

// Clase GestorMensajeria.
// Permite verificar la conexion con RabbitMQ.
import convitec.mensajeria.GestorMensajeria;

// Clase BigDecimal.
// Permite representar los precios de los productos.
import java.math.BigDecimal;

// Clase Files.
// Permite crear, consultar y eliminar archivos de prueba.
import java.nio.file.Files;

// Clase Path.
// Permite representar las rutas de almacenamiento.
import java.nio.file.Path;

// Clase IOException.
// Permite controlar los errores de entrada y salida.
import java.io.IOException;


// Clase encargada de verificar el comportamiento del
// inicializador cuando no existen los archivos de
// almacenamiento correspondientes a una sede.
public class PruebaPersistenciaInicializadorSede {

    //******************************************************************
    // CONTADORES DE LOS ESCENARIOS Y VALIDACIONES
    //******************************************************************

    private static int totalEscenarios = 0;
    private static int escenariosExitosos = 0;
    private static int escenariosFallidos = 0;

    private static int totalPruebas = 0;
    private static int pruebasExitosas = 0;
    private static int pruebasFallidas = 0;

    private static int fallosAntesEscenario = 0;


    //******************************************************************
    // PARAMETROS DE CONFIGURACION
    //******************************************************************

    private static final String NOMBRE_SEDE = "Sede Alajuela";

    private static final String HOST = "localhost";

    private static final int PUERTO_RABBIT = 5672;

    private static final String USUARIO = "guest";

    private static final String CONTRASENA = "guest";

    private static final int PUERTO_WEB = 8080;

    private static final String RUTA_GRAFO =
            "src/main/resources/rutas.json";

    private static final String VERTICE = "Alajuela";


    // Cantidades iniciales de los cinco productos.
    private static final int[] CANTIDADES = {
            20, 15, 10, 25, 0
    };


    // Archivos utilizados para almacenar la informacion.
    private static final String[] ARCHIVOS = {
            "catalogo.txt",
            "inventario.txt",
            "pedidos.txt",
            "reservas.txt",
            "ventas.txt"
    };


    //******************************************************************
    // METODO MAIN
    //******************************************************************

    public static void main(String[] args) {

        System.out.println("==============================================");
        System.out.println(" PRUEBAS DE PERSISTENCIA DEL INICIALIZADOR");
        System.out.println("==============================================");

        System.out.println("Inicializacion de una sede nueva.");
        System.out.println("Validacion de archivos inexistentes.");


        try {

            // 1. VERIFICACION DEL ARCHIVO DE RUTAS

            if (!Files.isRegularFile(Path.of(RUTA_GRAFO))) {

                throw new IllegalStateException(
                        "No se encuentra el archivo de rutas JSON.");
            }


            // 2. VERIFICACION DE RABBITMQ

            verificarRabbitMQ();


            // 3. EJECUCION DE LOS ESCENARIOS

            // ESCENARIO 1
            probarSedeNuevaSinArchivos();


            // ESCENARIO 2
            probarArchivoInexistente(
                    "ARCHIVO DEL INVENTARIO INEXISTENTE",
                    "inventario.txt");


            // ESCENARIO 3
            probarArchivoInexistente(
                    "ARCHIVO DE PEDIDOS INEXISTENTE",
                    "pedidos.txt");


            // ESCENARIO 4
            probarArchivoInexistente(
                    "ARCHIVO DE RESERVAS INEXISTENTE",
                    "reservas.txt");


            // ESCENARIO 5
            probarArchivoInexistente(
                    "ARCHIVO DE VENTAS INEXISTENTE",
                    "ventas.txt");


        } catch (RuntimeException e) {

            System.out.println("\nERROR GENERAL DE LAS PRUEBAS");

            System.out.println("Mensaje: " + e.getMessage());

            validar("Ejecucion general de las pruebas",
                    true, false);

        } finally {

            // 4. PRESENTACION DEL RESUMEN

            mostrarResumen();
        }
    }


    //******************************************************************
    // METODO VERIFICAR RABBITMQ
    //******************************************************************

    // Verifica que RabbitMQ se encuentre disponible
    // antes de ejecutar los escenarios de prueba.
    private static void verificarRabbitMQ() {

        System.out.println("\nVERIFICACION PREVIA DE RABBITMQ");

        // Clase GestorMensajeria, constructor GestorMensajeria().
        GestorMensajeria gestor = new GestorMensajeria(
                "PRUEBA_PERSISTENCIA_" + System.nanoTime());


        try {

            // Clase GestorMensajeria, metodo conectar().
            gestor.conectar(
                    HOST,
                    PUERTO_RABBIT,
                    USUARIO,
                    CONTRASENA
            );


            // Clase GestorMensajeria, metodo estaConectado().
            if (!gestor.estaConectado()) {

                throw new IllegalStateException(
                        "RabbitMQ no se encuentra disponible.");
            }

            System.out.println("RabbitMQ disponible: SI");


        } catch (Exception e) {

            throw new IllegalStateException(
                    "No se pueden ejecutar las pruebas. "
                            + "Verifique la conexion con RabbitMQ.", e);

        } finally {

            // Clase GestorMensajeria, metodo cerrar().
            gestor.cerrar();
        }
    }


    //******************************************************************
    // METODO CREAR PRODUCTOS
    //******************************************************************

    // Permite crear los cinco productos utilizados
    // para preparar el catalogo y el inventario.
    private static Producto[] crearProductos() {

        return new Producto[] {

                new Producto(
                        "P001",
                        "Computadora",
                        "Computadora portatil",
                        "Tecnologia",
                        new BigDecimal("350000")),

                new Producto(
                        "P002",
                        "Teclado",
                        "Teclado USB",
                        "Tecnologia",
                        new BigDecimal("15000")),

                new Producto(
                        "P003",
                        "Monitor",
                        "Monitor de 24 pulgadas",
                        "Tecnologia",
                        new BigDecimal("85000")),

                new Producto(
                        "P004",
                        "Mouse",
                        "Mouse inalambrico",
                        "Tecnologia",
                        new BigDecimal("8500")),

                new Producto(
                        "P005",
                        "Impresora",
                        "Impresora multifuncional",
                        "Tecnologia",
                        new BigDecimal("95000"))
        };
    }


    //******************************************************************
    // METODO PREPARAR DATOS
    //******************************************************************

    // Permite generar la informacion inicial de una sede
    // y almacenarla en los cinco archivos TXT.
    private static Path prepararDatos(
            Path carpeta,
            String codigoSede) {

        // 1. CREACION DE LA SEDE

        // Clase Sede, constructor Sede().
        Sede sede = new Sede(codigoSede, NOMBRE_SEDE);


        // 2. CREACION DEL CATALOGO

        // Clase ArbolAVL, constructor ArbolAVL().
        ArbolAVL<Producto> catalogo = new ArbolAVL<>();


        // 3. CREACION DE LOS PRODUCTOS

        Producto[] productos = crearProductos();


        // 4. REGISTRO DEL CATALOGO Y DEL INVENTARIO

        for (int i = 0; i < productos.length; i++) {

            // Clase ArbolAVL, metodo insertar().
            if (!catalogo.insertar(productos[i])) {

                throw new IllegalStateException(
                        "No se pudo registrar el producto "
                                + productos[i].getCodigo());
            }


            // Clase ExistenciaProducto, constructor ExistenciaProducto().
            ExistenciaProducto existencia = new ExistenciaProducto(
                    productos[i].getCodigo(),
                    CANTIDADES[i]
            );


            // Clase Inventario, metodo registrarProducto().
            if (!sede.getInventario().registrarProducto(existencia)) {

                throw new IllegalStateException(
                        "No se pudo registrar la existencia del producto "
                                + productos[i].getCodigo());
            }
        }


        // 5. CREACION DEL GESTOR DE PEDIDOS

        // Clase GestorPedidos, constructor GestorPedidos().
        GestorPedidos gestorPedidos = new GestorPedidos(sede);


        // 6. CREACION DEL GESTOR DE ARCHIVOS

        // Clase GestorArchivos, constructor GestorArchivos().
        GestorArchivos gestorArchivos = new GestorArchivos(
                carpeta.toString(),
                sede,
                gestorPedidos
        );


        // 7. ALMACENAMIENTO DE LA INFORMACION

        // Clase GestorArchivos, metodo guardarCatalogo().
        gestorArchivos.guardarCatalogo(catalogo);

        // Clase GestorArchivos, metodo guardarTodo().
        gestorArchivos.guardarTodo();


        // 8. PRESENTACION DE LA INFORMACION ALMACENADA

        System.out.println("Catalogo preparado: 5 productos.");

        System.out.println("Inventario preparado: 70 unidades.");

        System.out.println("Carpeta de prueba: "
                + gestorArchivos.getCarpetaSede());


        // 9. RETORNO DE LA CARPETA DE ALMACENAMIENTO

        // Clase GestorArchivos, metodo getCarpetaSede().
        return gestorArchivos.getCarpetaSede();
    }


    //******************************************************************
    // METODO CREAR CONFIGURACION CORRECTA
    //******************************************************************

    // Permite generar una configuracion valida para
    // inicializar la sede correspondiente a cada escenario.
    private static ConfiguracionSede crearConfiguracionCorrecta(
            String codigoSede,
            Path carpeta) {

        return new ConfiguracionSede(
                codigoSede,
                NOMBRE_SEDE,
                HOST,
                PUERTO_RABBIT,
                USUARIO,
                CONTRASENA,
                PUERTO_WEB,
                carpeta.toString(),
                RUTA_GRAFO,
                VERTICE
        );
    }


    //******************************************************************
    // ESCENARIO 1
    // INICIALIZACION DE UNA SEDE NUEVA SIN ARCHIVOS TXT
    //******************************************************************

    private static void probarSedeNuevaSinArchivos() {

        iniciarEscenario("SEDE NUEVA SIN ARCHIVOS TXT");

        InicializadorSede inicializador = null;


        try {

            // 1. CREACION DE LA CARPETA TEMPORAL

            Path carpeta = Files.createTempDirectory(
                    "convitec_sede_nueva_");

            String codigoSede =
                    "PRUEBA_NUEVA_" + System.nanoTime();

            Path carpetaSede = carpeta.resolve(codigoSede);


            // 2. VERIFICACION DE LAS CONDICIONES INICIALES

            validar("Carpeta de la sede inexistente",
                    false, Files.exists(carpetaSede));


            for (int i = 0; i < ARCHIVOS.length; i++) {

                validar("Archivo inicialmente inexistente: "
                                + ARCHIVOS[i],
                        false,
                        Files.exists(
                                carpetaSede.resolve(ARCHIVOS[i])));
            }


            // 3. CREACION DE LA CONFIGURACION

            ConfiguracionSede config =
                    crearConfiguracionCorrecta(codigoSede, carpeta);


            // 4. CREACION DEL INICIALIZADOR

            inicializador = new InicializadorSede(config);

            validar("Sede no iniciada antes de la operacion",
                    false, inicializador.estaIniciada());


            // 5. INICIALIZACION DE LA SEDE

            // Clase InicializadorSede, metodo iniciarSede().
            inicializador.iniciarSede();

            validar("Sede iniciada correctamente",
                    true, inicializador.estaIniciada());


            // 6. VERIFICACION DE LA CARPETA CREADA

            validar("Carpeta de almacenamiento creada",
                    true, Files.isDirectory(carpetaSede));

            validar("Ruta de almacenamiento correcta",
                    carpetaSede,
                    inicializador.getGestorArchivos()
                            .getCarpetaSede());


            // 7. VERIFICACION DE LOS COMPONENTES

            validar("Sede local creada",
                    true, inicializador.getSede() != null);

            validar("Catalogo AVL creado",
                    true, inicializador.getCatalogo() != null);

            validar("Gestor de archivos creado",
                    true, inicializador.getGestorArchivos() != null);

            validar("Gestor de mensajeria creado",
                    true, inicializador.getGestorMensajeria() != null);

            validar("Inventario global creado",
                    true, inicializador.getInventarioGlobal() != null);

            validar("Servicio web creado",
                    true, inicializador.getServicioWeb() != null);


            // 8. VERIFICACION DEL CATALOGO Y DEL INVENTARIO

            validar("Catalogo inicialmente vacio",
                    0, inicializador.getCatalogo().getCantidad());

            validar("Inventario inicialmente vacio",
                    0, inicializador.getSede()
                            .getInventario().getCantidadProductos());


            // 9. VERIFICACION DE LA CONEXION

            validar("Conexion RabbitMQ activa",
                    true, inicializador.getGestorMensajeria()
                            .estaConectado());


            // 10. PRESENTACION DEL ESTADO DE LOS COMPONENTES

            mostrarComponentes(inicializador);


        } catch (RuntimeException | IOException e) {

            System.out.println("Excepcion recibida: "
                    + e.getMessage());

            validar("Inicializacion de una sede nueva",
                    true, false);

        } finally {

            // 11. CIERRE DE LA CONEXION

            cerrarConexion(inicializador);

            finalizarEscenario();
        }
    }


    //******************************************************************
    // ESCENARIOS 2, 3, 4 Y 5
    // ARCHIVOS DE ALMACENAMIENTO INEXISTENTES
    //******************************************************************

    // Permite verificar el comportamiento del inicializador
    // cuando uno de los archivos almacenados anteriormente
    // es eliminado de la carpeta de la sede.
    private static void probarArchivoInexistente(
            String descripcion,
            String nombreArchivo) {

        iniciarEscenario(descripcion);

        InicializadorSede inicializador = null;


        try {

            // 1. CREACION DE LA CARPETA TEMPORAL

            Path carpeta = Files.createTempDirectory(
                    "convitec_archivo_inexistente_");

            String codigoSede =
                    "PRUEBA_ALAJUELA_" + System.nanoTime();


            // 2. PREPARACION DE LA INFORMACION

            Path carpetaSede = prepararDatos(carpeta, codigoSede);


            // 3. VERIFICACION DE LOS ARCHIVOS ORIGINALES

            System.out.println("\nARCHIVOS ANTES DE LA ELIMINACION");

            for (int i = 0; i < ARCHIVOS.length; i++) {

                validar("Archivo existente: " + ARCHIVOS[i],
                        true,
                        Files.isRegularFile(
                                carpetaSede.resolve(ARCHIVOS[i])));
            }


            // 4. ELIMINACION DEL ARCHIVO SELECCIONADO

            Path archivoEliminar =
                    carpetaSede.resolve(nombreArchivo);

            // Clase Files, metodo delete().
            // Elimina exclusivamente el archivo de prueba.
            Files.delete(archivoEliminar);

            System.out.println("\nArchivo eliminado: "
                    + nombreArchivo);

            validar("Archivo eliminado correctamente",
                    false, Files.exists(archivoEliminar));


            // 5. VERIFICACION DE LOS ARCHIVOS RESTANTES

            System.out.println("\nARCHIVOS DESPUES DE LA ELIMINACION");

            for (int i = 0; i < ARCHIVOS.length; i++) {

                if (!ARCHIVOS[i].equals(nombreArchivo)) {

                    validar("Archivo conservado: " + ARCHIVOS[i],
                            true,
                            Files.isRegularFile(
                                    carpetaSede.resolve(ARCHIVOS[i])));
                }
            }


            // 6. CREACION DE LA CONFIGURACION

            ConfiguracionSede config =
                    crearConfiguracionCorrecta(codigoSede, carpeta);


            // 7. CREACION DEL INICIALIZADOR

            inicializador = new InicializadorSede(config);


            // 8. INTENTO DE INICIALIZACION

            boolean errorDetectado = false;

            RuntimeException errorRecibido = null;


            try {

                // Clase InicializadorSede, metodo iniciarSede().
                inicializador.iniciarSede();

            } catch (RuntimeException e) {

                errorDetectado = true;

                errorRecibido = e;

                System.out.println("\nEXCEPCION RECIBIDA");

                System.out.println("Tipo: "
                        + e.getClass().getSimpleName());

                System.out.println("Mensaje: "
                        + e.getMessage());

                if (e.getCause() != null) {

                    System.out.println("Causa: "
                            + e.getCause().getMessage());
                }
            }


            // 9. VERIFICACION DEL ERROR

            validar("Error durante la inicializacion detectado",
                    true, errorDetectado);

            validar("Excepcion generada",
                    true, errorRecibido != null);

            validar("Estado de la sede despues del error",
                    false, inicializador.estaIniciada());


            // 10. VERIFICACION DE LOS COMPONENTES CREADOS

            validar("Sede local creada antes del error",
                    true, inicializador.getSede() != null);

            validar("Catalogo AVL creado antes del error",
                    true, inicializador.getCatalogo() != null);

            validar("Gestor de archivos creado antes del error",
                    true, inicializador.getGestorArchivos() != null);


            // 11. VERIFICACION DE LOS COMPONENTES NO INICIALIZADOS

            validar("Gestor de mensajeria no inicializado",
                    true, inicializador.getGestorMensajeria() == null);

            validar("Inventario global no inicializado",
                    true, inicializador.getInventarioGlobal() == null);

            validar("Servicio web no inicializado",
                    true, inicializador.getServicioWeb() == null);


            // 12. VERIFICACION DE LA CONEXION

            boolean conexionActiva =
                    inicializador.getGestorMensajeria() != null
                            && inicializador.getGestorMensajeria()
                            .estaConectado();

            validar("Conexion RabbitMQ no activa",
                    false, conexionActiva);


            // 13. PRESENTACION DE LA INFORMACION RECUPERADA

            System.out.println("\nINFORMACION RECUPERADA");

            if (inicializador.getCatalogo() != null) {

                System.out.println("Productos del catalogo: "
                        + inicializador.getCatalogo().getCantidad());
            }

            if (inicializador.getSede() != null) {

                System.out.println("Productos del inventario: "
                        + inicializador.getSede()
                        .getInventario().getCantidadProductos());
            }


            // 14. PRESENTACION DEL ESTADO DE LOS COMPONENTES

            mostrarComponentes(inicializador);


        } catch (RuntimeException | IOException e) {

            System.out.println("Error durante la prueba: "
                    + e.getMessage());

            validar("Ejecucion del escenario",
                    true, false);

        } finally {

            // 15. CIERRE DE LA CONEXION

            cerrarConexion(inicializador);

            finalizarEscenario();
        }
    }


    //******************************************************************
    // METODO MOSTRAR COMPONENTES
    //******************************************************************

    // Permite presentar los componentes que fueron creados
    // durante el proceso de inicializacion de la sede.
    private static void mostrarComponentes(
            InicializadorSede inicializador) {

        System.out.println("\nESTADO DE LOS COMPONENTES");
        System.out.println("----------------------------------------------");

        System.out.println("Sede local: "
                + estadoComponente(inicializador.getSede()));

        System.out.println("Catalogo AVL: "
                + estadoComponente(inicializador.getCatalogo()));

        System.out.println("Gestor de archivos: "
                + estadoComponente(inicializador.getGestorArchivos()));

        System.out.println("Gestor de mensajeria: "
                + estadoComponente(inicializador.getGestorMensajeria()));

        System.out.println("Inventario global: "
                + estadoComponente(inicializador.getInventarioGlobal()));

        System.out.println("Servicio web: "
                + estadoComponente(inicializador.getServicioWeb()));

        System.out.println("Sede iniciada: "
                + inicializador.estaIniciada());


        boolean conexionActiva =
                inicializador.getGestorMensajeria() != null
                        && inicializador.getGestorMensajeria()
                        .estaConectado();

        System.out.println("Conexion RabbitMQ: "
                + conexionActiva);
    }


    //******************************************************************
    // METODO ESTADO COMPONENTE
    //******************************************************************

    // Identifica si un componente fue creado.
    private static String estadoComponente(Object componente) {

        if (componente == null) {

            return "NO CREADO";
        }

        return "CREADO";
    }


    //******************************************************************
    // METODO CERRAR CONEXION
    //******************************************************************

    // Permite cerrar la conexion con RabbitMQ
    // al finalizar cada escenario.
    private static void cerrarConexion(
            InicializadorSede inicializador) {

        if (inicializador == null
                || inicializador.getGestorMensajeria() == null) {

            return;
        }


        try {

            // Clase GestorMensajeria, metodo estaConectado().
            if (inicializador.getGestorMensajeria().estaConectado()) {

                // Clase GestorMensajeria, metodo cerrar().
                inicializador.getGestorMensajeria().cerrar();
            }


            validar("Conexion RabbitMQ cerrada",
                    false,
                    inicializador.getGestorMensajeria()
                            .estaConectado());


        } catch (RuntimeException e) {

            System.out.println("Error al cerrar la conexion: "
                    + e.getMessage());

            validar("Cierre correcto de RabbitMQ",
                    true, false);
        }
    }


    //******************************************************************
    // METODO INICIAR ESCENARIO
    //******************************************************************

    // Permite contabilizar y presentar cada escenario.
    private static void iniciarEscenario(String descripcion) {

        totalEscenarios++;

        fallosAntesEscenario = pruebasFallidas;

        System.out.println("\n==============================================");

        System.out.println("ESCENARIO " + totalEscenarios);

        System.out.println(descripcion);

        System.out.println("==============================================");
    }


    //******************************************************************
    // METODO FINALIZAR ESCENARIO
    //******************************************************************

    // Determina si todas las validaciones correspondientes
    // al escenario fueron ejecutadas correctamente.
    private static void finalizarEscenario() {

        System.out.println("\n----------------------------------------------");

        if (pruebasFallidas == fallosAntesEscenario) {

            escenariosExitosos++;

            System.out.println(
                    "RESULTADO DEL ESCENARIO: EXITOSO");

        } else {

            escenariosFallidos++;

            System.out.println(
                    "RESULTADO DEL ESCENARIO: FALLIDO");
        }

        System.out.println("----------------------------------------------");
    }


    //******************************************************************
    // METODO VALIDAR
    //******************************************************************

    // Compara el resultado esperado con el resultado obtenido
    // y contabiliza las validaciones exitosas y fallidas.
    private static void validar(
            String descripcion,
            Object esperado,
            Object obtenido) {

        totalPruebas++;

        System.out.println("\nPRUEBA "
                + totalPruebas + ": " + descripcion);

        System.out.println("Resultado esperado: " + esperado);

        System.out.println("Resultado obtenido: " + obtenido);


        if (esperado.equals(obtenido)) {

            pruebasExitosas++;

            System.out.println("Estado: EXITOSA");

        } else {

            pruebasFallidas++;

            System.out.println("Estado: FALLIDA");
        }
    }


    //******************************************************************
    // METODO MOSTRAR RESUMEN
    //******************************************************************

    // Presenta los resultados obtenidos durante
    // la ejecucion de los cinco escenarios.
    private static void mostrarResumen() {

        System.out.println("\n==============================================");

        System.out.println(" RESUMEN FINAL DE LAS PRUEBAS");

        System.out.println("==============================================");

        System.out.println("Escenarios esperados: 5");

        System.out.println("Escenarios ejecutados: "
                + totalEscenarios);

        System.out.println("Escenarios exitosos: "
                + escenariosExitosos);

        System.out.println("Escenarios fallidos: "
                + escenariosFallidos);

        System.out.println("----------------------------------------------");

        System.out.println("Validaciones ejecutadas: "
                + totalPruebas);

        System.out.println("Validaciones exitosas: "
                + pruebasExitosas);

        System.out.println("Validaciones fallidas: "
                + pruebasFallidas);


        if (totalPruebas > 0) {

            double porcentaje =
                    (pruebasExitosas * 100.0) / totalPruebas;

            System.out.printf(
                    "Porcentaje de exito: %.2f%%%n",
                    porcentaje);
        }


        System.out.println("----------------------------------------------");


        if (totalEscenarios == 5
                && escenariosExitosos == 5
                && escenariosFallidos == 0
                && pruebasFallidas == 0) {

            System.out.println(
                    "TODAS LAS PRUEBAS FUERON EXITOSAS");

        } else {

            System.out.println(
                    "EXISTEN PRUEBAS FALLIDAS O NO EJECUTADAS");
        }

        System.out.println("==============================================");
    }
}