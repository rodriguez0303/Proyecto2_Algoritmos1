package convitec.configuracion;

// Clase ArbolAVL.
// Permite crear el catalogo de productos.
import convitec.estructuras.ArbolAVL;

// Clase ExistenciaProducto.
// Permite registrar las existencias de los productos.
import convitec.inventario.ExistenciaProducto;

// Clase Producto.
// Permite crear los productos utilizados en las pruebas.
import convitec.modelo.Producto;

// Clase Sede.
// Permite crear y consultar las sedes de prueba.
import convitec.modelo.Sede;

// Clase GestorPedidos.
// Permite inicializar la gestion de pedidos.
import convitec.pedidos.GestorPedidos;

// Clase GestorArchivos.
// Permite guardar la informacion de cada sede.
import convitec.persistencia.GestorArchivos;

// Clase GestorMensajeria.
// Permite consultar y cerrar la conexion con RabbitMQ.
import convitec.mensajeria.GestorMensajeria;

// Clase InventarioGlobal.
// Permite validar la inicializacion del inventario global.
import convitec.inventario.InventarioGlobal;

// Clase ServicioWeb.
// Permite validar la inicializacion del servicio web.
import convitec.web.ServicioWeb;

// Clase BigDecimal.
// Permite establecer y comparar los precios de los productos.
import java.math.BigDecimal;

// Clase Files.
// Permite crear, modificar y eliminar archivos de prueba.
import java.nio.file.Files;

// Clase Path.
// Permite almacenar las rutas de los archivos.
import java.nio.file.Path;

// Clase IOException.
// Permite controlar errores relacionados con los archivos.
import java.io.IOException;


// Clase encargada de validar el funcionamiento de InicializadorSede,
// sus dependencias, el control de errores y la recuperacion
// de la informacion almacenada anteriormente.
public class PruebaInicializadorSede {

    //**********************************************************************
    // OBJETIVO DE LA PRUEBA
    //**********************************************************************
    // Verificar que InicializadorSede permita:
    //
    // 1. Validar las dependencias de ConfiguracionSede.
    // 2. Detectar errores durante la carga del catalogo.
    // 3. Detectar errores durante la carga del inventario.
    // 4. Detectar errores en los archivos de almacenamiento.
    // 5. Detectar errores durante la construccion del grafo.
    // 6. Detectar errores durante la conexion con RabbitMQ.
    // 7. Evitar operaciones cuando la sede no esta iniciada.
    // 8. Evitar que una sede sea inicializada nuevamente.
    // 9. Recuperar correctamente la informacion almacenada.
    // 10. Inicializar todos los componentes de la sede.
    //
    // Cada escenario utiliza una sede y carpeta independientes.


    //**********************************************************************
    // ATRIBUTOS DE LA CLASE
    //**********************************************************************

    // Almacena la cantidad de escenarios ejecutados.
    private static int totalEscenarios = 0;

    // Almacena la cantidad de escenarios exitosos.
    private static int escenariosExitosos = 0;

    // Almacena la cantidad de escenarios fallidos.
    private static int escenariosFallidos = 0;

    // Almacena la cantidad de validaciones ejecutadas.
    private static int totalPruebas = 0;

    // Almacena la cantidad de validaciones exitosas.
    private static int pruebasExitosas = 0;

    // Almacena la cantidad de validaciones fallidas.
    private static int pruebasFallidas = 0;

    // Permite identificar si el escenario actual presenta errores.
    private static int fallosAntesEscenario = 0;

    // Almacena el nombre utilizado para las sedes de prueba.
    private static final String NOMBRE_SEDE = "Sede Alajuela";

    // Almacena los parametros correctos de RabbitMQ.
    private static final String HOST = "localhost";
    private static final int PUERTO_RABBIT = 5672;
    private static final String USUARIO = "guest";
    private static final String CONTRASENA = "guest";

    // Almacena el puerto configurado para el servidor web.
    private static final int PUERTO_WEB = 8080;

    // Almacena la ruta del archivo JSON utilizado por el proyecto.
    private static final String RUTA_GRAFO =
            "src/main/resources/rutas.json";

    // Almacena el vertice de origen de la sede.
    private static final String VERTICE = "Alajuela";

    // Almacena las existencias originales de los cinco productos.
    private static final int[] CANTIDADES = {20, 15, 10, 25, 0};


    //**********************************************************************
    // METODO MAIN
    //**********************************************************************

    public static void main(String[] args) {

        System.out.println("==============================================");
        System.out.println(" PRUEBAS DE INICIALIZADOR SEDE");
        System.out.println("==============================================");

        System.out.println("Escenarios incorrectos y escenario exitoso.");
        System.out.println("Validacion de dependencias entre componentes.");

        try {

            // Clase Files, metodo isRegularFile().
            // Verifica que exista el archivo JSON original del proyecto.
            if (!Files.isRegularFile(Path.of(RUTA_GRAFO))) {

                throw new IllegalStateException(
                        "No se encontro el archivo rutas.json.");
            }

            // Clase PruebaInicializadorSede,
            // metodo verificarRabbitMQ().
            // Comprueba que RabbitMQ este funcionando antes
            // de ejecutar los escenarios de inicializacion.
            verificarRabbitMQ();


            //******************************************************
            // BLOQUE 1. VALIDACIONES DE CONFIGURACION
            //******************************************************

            probarConfiguracionNula();

            probarConfiguracionInvalida(
                    "Codigo de sede nulo",
                    null,
                    NOMBRE_SEDE
            );

            probarConfiguracionInvalida(
                    "Codigo de sede vacio",
                    "",
                    NOMBRE_SEDE
            );

            probarConfiguracionInvalida(
                    "Nombre de sede vacio",
                    "PRUEBA_ALAJUELA",
                    ""
            );

            probarFalloInicializacion(
                    "Codigo de sede reservado TODAS",
                    1
            );


            //******************************************************
            // BLOQUE 2. VALIDACIONES DE ALMACENAMIENTO
            //******************************************************

            probarFalloInicializacion(
                    "Archivo del catalogo inexistente",
                    2
            );

            probarFalloInicializacion(
                    "Archivo del catalogo corrupto",
                    3
            );

            probarFalloInicializacion(
                    "Catalogo con productos duplicados",
                    4
            );

            probarFalloInicializacion(
                    "Catalogo con precio negativo",
                    5
            );

            probarFalloInicializacion(
                    "Archivo del inventario corrupto",
                    6
            );

            probarFalloInicializacion(
                    "Archivo de pedidos corrupto",
                    7
            );

            probarFalloInicializacion(
                    "Archivo de reservas corrupto",
                    8
            );

            probarFalloInicializacion(
                    "Archivo de ventas corrupto",
                    9
            );

            probarFalloInicializacion(
                    "Ruta de almacenamiento invalida",
                    10
            );


            //******************************************************
            // BLOQUE 3. VALIDACIONES DEL GRAFO
            //******************************************************

            probarFalloInicializacion(
                    "Archivo JSON inexistente",
                    11
            );

            probarFalloInicializacion(
                    "Archivo JSON corrupto",
                    12
            );

            probarFalloInicializacion(
                    "Vertice de origen inexistente",
                    13
            );


            //******************************************************
            // BLOQUE 4. VALIDACIONES DE COMUNICACION
            //******************************************************

            probarFalloInicializacion(
                    "Host de RabbitMQ incorrecto",
                    14
            );

            probarFalloInicializacion(
                    "Puerto de RabbitMQ incorrecto",
                    15
            );

            probarFalloInicializacion(
                    "Usuario de RabbitMQ incorrecto",
                    16
            );

            probarFalloInicializacion(
                    "Contrasena de RabbitMQ incorrecta",
                    17
            );


            //******************************************************
            // BLOQUE 5. VALIDACIONES DE DEPENDENCIAS
            //******************************************************

            probarMetodoAntesDeIniciar(
                    "Recuperar datos antes de iniciar la sede",
                    1
            );

            probarMetodoAntesDeIniciar(
                    "Reconstruir estructuras antes de iniciar",
                    2
            );

            probarMetodoAntesDeIniciar(
                    "Sincronizar inventario antes de iniciar",
                    3
            );

            probarSincronizacionSinConexion();


            //******************************************************
            // BLOQUE 6. ESCENARIO DE INICIO DUPLICADO
            //******************************************************

            probarInicioDuplicado();


            //******************************************************
            // BLOQUE 7. ESCENARIO COMPLETO EXITOSO
            //******************************************************

            probarInicializacionCompleta();


        } catch (IOException | RuntimeException e) {

            // Se informa cualquier error que impida
            // continuar con la ejecucion de las pruebas.
            validar(
                    "Ejecucion general de las pruebas",
                    true,
                    false
            );

            System.out.println("Error: " + e.getMessage());

            // Clase Throwable, metodo printStackTrace().
            // Permite identificar la ubicacion del error.
            e.printStackTrace();

        } finally {

            // Clase PruebaInicializadorSede,
            // metodo mostrarResumen().
            // Presenta los resultados generales.
            mostrarResumen();
        }
    }


    //**********************************************************************
    // METODO VERIFICAR RABBITMQ
    //**********************************************************************

    // Clase PruebaInicializadorSede, metodo verificarRabbitMQ().
    // Comprueba que RabbitMQ este funcionando correctamente
    // antes de ejecutar las pruebas de InicializadorSede.
    private static void verificarRabbitMQ() {

        System.out.println("\nVERIFICACION PREVIA DE RABBITMQ");

        // Clase GestorMensajeria, constructor GestorMensajeria().
        // Crea un gestor independiente para verificar la conexion.
        GestorMensajeria gestor = new GestorMensajeria(
                "PRUEBA_CONEXION_" + System.nanoTime()
        );

        try {

            // Clase GestorMensajeria, metodo conectar().
            // Establece una conexion utilizando parametros correctos.
            gestor.conectar(
                    HOST,
                    PUERTO_RABBIT,
                    USUARIO,
                    CONTRASENA
            );

            // Clase GestorMensajeria, metodo estaConectado().
            // Comprueba que exista una conexion activa.
            if (!gestor.estaConectado()) {

                throw new IllegalStateException(
                        "RabbitMQ no se encuentra conectado.");
            }

            System.out.println("RabbitMQ disponible: SI");

        } catch (Exception e) {

            throw new IllegalStateException(
                    "No se pueden ejecutar las pruebas. "
                            + "Verifique la conexion con RabbitMQ.", e);

        } finally {

            // Clase GestorMensajeria, metodo cerrar().
            // Cierra la conexion utilizada en la verificacion.
            gestor.cerrar();
        }
    }


    //**********************************************************************
    // METODO CREAR PRODUCTOS
    //**********************************************************************

    // Clase PruebaInicializadorSede, metodo crearProductos().
    // Crea los mismos cinco productos para cada escenario,
    // permitiendo comparar los resultados bajo condiciones iguales.
    private static Producto[] crearProductos() {

        // Clase Producto, constructor Producto().
        // Clase BigDecimal, constructor BigDecimal().
        // Se establecen los atributos y precios de los productos.
        return new Producto[] {

                new Producto(
                        "P001",
                        "Computadora",
                        "Computadora portatil",
                        "Tecnologia",
                        new BigDecimal("350000")
                ),

                new Producto(
                        "P002",
                        "Teclado",
                        "Teclado USB",
                        "Tecnologia",
                        new BigDecimal("15000")
                ),

                new Producto(
                        "P003",
                        "Monitor",
                        "Monitor de 24 pulgadas",
                        "Tecnologia",
                        new BigDecimal("85000")
                ),

                new Producto(
                        "P004",
                        "Mouse",
                        "Mouse inalambrico",
                        "Tecnologia",
                        new BigDecimal("8500")
                ),

                new Producto(
                        "P005",
                        "Impresora",
                        "Impresora multifuncional",
                        "Tecnologia",
                        new BigDecimal("95000")
                )
        };
    }


    //**********************************************************************
    // METODO PREPARAR DATOS DE LA SEDE
    //**********************************************************************

    // Clase PruebaInicializadorSede, metodo prepararDatos().
    // Simula una sede que opero anteriormente y que guardo
    // su catalogo e inventario antes de cerrar el programa.
    private static Path prepararDatos(
            Path carpeta,
            String codigoSede) {

        // Clase Sede, constructor Sede().
        // Crea la sede que simula haber operado anteriormente.
        Sede sede = new Sede(codigoSede, NOMBRE_SEDE);

        // Clase ArbolAVL, constructor ArbolAVL().
        // Crea el catalogo original de la sede.
        ArbolAVL<Producto> catalogo = new ArbolAVL<>();

        // Clase PruebaInicializadorSede, metodo crearProductos().
        // Obtiene los cinco productos utilizados en las pruebas.
        Producto[] productos = crearProductos();

        // Se recorren los productos para incorporarlos
        // al catalogo y registrar sus existencias.
        for (int i = 0; i < productos.length; i++) {

            // Clase ArbolAVL, metodo insertar().
            // Incorpora el producto al catalogo.
            if (!catalogo.insertar(productos[i])) {

                throw new IllegalStateException(
                        "No se pudo preparar el catalogo.");
            }

            // Clase Sede, metodo getInventario().
            // Clase Inventario, metodo registrarProducto().
            // Clase ExistenciaProducto, constructor ExistenciaProducto().
            // Registra las existencias correspondientes al producto.
            if (!sede.getInventario().registrarProducto(
                    new ExistenciaProducto(
                            productos[i].getCodigo(),
                            CANTIDADES[i]
                    ))) {

                throw new IllegalStateException(
                        "No se pudo preparar el inventario.");
            }
        }

        // Clase GestorPedidos, constructor GestorPedidos().
        // Inicializa la gestion de pedidos de la sede.
        GestorPedidos gestorPedidos = new GestorPedidos(sede);

        // Clase GestorArchivos, constructor GestorArchivos().
        // Permite almacenar la informacion de la sede.
        GestorArchivos gestorArchivos = new GestorArchivos(
                carpeta.toString(),
                sede,
                gestorPedidos
        );

        // Clase GestorArchivos, metodo guardarCatalogo().
        // Guarda los cinco productos del catalogo.
        gestorArchivos.guardarCatalogo(catalogo);

        // Clase GestorArchivos, metodo guardarTodo().
        // Guarda el inventario, pedidos, reservas y ventas.
        gestorArchivos.guardarTodo();

        System.out.println("Catalogo preparado: 5 productos.");
        System.out.println("Inventario preparado: 70 unidades.");

        // Clase GestorArchivos, metodo getCarpetaSede().
        // Obtiene la ubicacion de los archivos guardados.
        return gestorArchivos.getCarpetaSede();
    }


    //**********************************************************************
    // METODO CREAR CONFIGURACION CORRECTA
    //**********************************************************************

    // Clase PruebaInicializadorSede,
    // metodo crearConfiguracionCorrecta().
    // Crea una configuracion con todos los parametros correctos.
    private static ConfiguracionSede crearConfiguracionCorrecta(
            String codigoSede,
            Path carpeta) {

        // Clase ConfiguracionSede, constructor ConfiguracionSede().
        // Establece los parametros necesarios para iniciar la sede.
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


    //**********************************************************************
    // METODO PROBAR CONFIGURACION NULA
    //**********************************************************************

    // Verifica que no se pueda crear InicializadorSede
    // cuando no se proporciona una configuracion.
    private static void probarConfiguracionNula() {

        iniciarEscenario("Configuracion de sede nula");

        boolean rechazado = false;

        try {

            // Clase InicializadorSede, constructor InicializadorSede().
            // Intenta crear el inicializador sin configuracion.
            new InicializadorSede(null);

        } catch (IllegalArgumentException e) {

            rechazado = true;

            System.out.println("Excepcion recibida: "
                    + e.getMessage());
        }

        validar(
                "Creacion del inicializador rechazada",
                true,
                rechazado
        );

        finalizarEscenario();
    }


    //**********************************************************************
    // METODO PROBAR CONFIGURACION INVALIDA
    //**********************************************************************

    // Verifica que una configuracion incorrecta impida
    // crear e iniciar la sede, aunque los demas parametros
    // sean correctos.
    private static void probarConfiguracionInvalida(
            String descripcion,
            String codigoSede,
            String nombreSede) throws IOException {

        iniciarEscenario(descripcion);

        // Clase Files, metodo createTempDirectory().
        // Crea una carpeta independiente para el escenario.
        Path carpeta = Files.createTempDirectory(
                "convitec_config_"
        );

        InicializadorSede inicializador = null;

        boolean rechazado = false;

        try {

            // Clase ConfiguracionSede, constructor ConfiguracionSede().
            // Intenta crear una configuracion utilizando
            // el codigo o nombre incorrecto.
            ConfiguracionSede config = new ConfiguracionSede(
                    codigoSede,
                    nombreSede,
                    HOST,
                    PUERTO_RABBIT,
                    USUARIO,
                    CONTRASENA,
                    PUERTO_WEB,
                    carpeta.toString(),
                    RUTA_GRAFO,
                    VERTICE
            );

            // Clase InicializadorSede, constructor InicializadorSede().
            // Solo se ejecuta si la configuracion fue aceptada.
            inicializador = new InicializadorSede(config);

        } catch (IllegalArgumentException e) {

            rechazado = true;

            System.out.println("Excepcion recibida: "
                    + e.getMessage());
        }

        validar(
                "Configuracion incorrecta rechazada",
                true,
                rechazado
        );

        validar(
                "Inicializador no creado",
                true,
                inicializador == null
        );

        finalizarEscenario();
    }


    //**********************************************************************
    // METODO PROBAR FALLO DE INICIALIZACION
    //**********************************************************************

    // Clase PruebaInicializadorSede,
    // metodo probarFalloInicializacion().
    // Prepara una sede con informacion correcta y modifica
    // solamente la condicion que se desea evaluar.
    private static void probarFalloInicializacion(
            String descripcion,
            int tipoError) throws IOException {

        iniciarEscenario(descripcion);

        // Clase Files, metodo createTempDirectory().
        // Crea una carpeta independiente para el escenario.
        Path carpeta = Files.createTempDirectory(
                "convitec_error_"
        );

        // Clase System, metodo nanoTime().
        // Genera un codigo independiente para cada escenario.
        String codigoSede = "PRUEBA_ALAJUELA_"
                + System.nanoTime();

        // Se modifica el codigo solamente cuando
        // se desea validar el identificador reservado TODAS.
        if (tipoError == 1) {

            codigoSede = "TODAS";
        }

        // Clase PruebaInicializadorSede, metodo prepararDatos().
        // Guarda la informacion correcta antes de provocar el error.
        Path carpetaSede = prepararDatos(
                carpeta,
                codigoSede
        );

        // Se inicializan todos los parametros con valores correctos.
        String host = HOST;
        int puerto = PUERTO_RABBIT;
        String usuario = USUARIO;
        String contrasena = CONTRASENA;
        String rutaDatos = carpeta.toString();
        String rutaGrafo = RUTA_GRAFO;
        String vertice = VERTICE;


        //******************************************************
        // MODIFICACION DE LA CONDICION QUE SE DESEA PROBAR
        //******************************************************

        // Se selecciona el error correspondiente al escenario.
        switch (tipoError) {

            case 1:

                // El codigo TODAS ya fue establecido anteriormente.
                System.out.println("Codigo utilizado: TODAS");
                break;

            case 2:

                // Clase Files, metodo delete().
                // Elimina el catalogo, pero conserva el inventario
                // y los demas archivos de la sede.
                Files.delete(
                        carpetaSede.resolve("catalogo.txt")
                );

                break;

            case 3:

                // Clase Files, metodo writeString().
                // Reemplaza el catalogo correcto por datos invalidos.
                Files.writeString(
                        carpetaSede.resolve("catalogo.txt"),
                        "ARCHIVO CORRUPTO"
                );

                break;

            case 4:

                // Se utiliza el formato real de los archivos
                // de ConviTEC para introducir un producto duplicado.
                Files.writeString(
                        carpetaSede.resolve("catalogo.txt"),

                        "CONVITEC|CATALOGO|1\n"
                                + "P|P001|Computadora|Portatil|Tecnologia|350000\n"
                                + "P|P001|Computadora|Portatil|Tecnologia|350000\n"
                                + "FIN|2\n"
                );

                break;

            case 5:

                // Se utiliza un precio negativo para comprobar
                // la validacion de los productos almacenados.
                Files.writeString(
                        carpetaSede.resolve("catalogo.txt"),

                        "CONVITEC|CATALOGO|1\n"
                                + "P|P001|Computadora|Portatil|Tecnologia|-350000\n"
                                + "FIN|1\n"
                );

                break;

            case 6:

                // Modifica solamente el archivo del inventario.
                Files.writeString(
                        carpetaSede.resolve("inventario.txt"),
                        "ARCHIVO CORRUPTO"
                );

                break;

            case 7:

                // Modifica solamente el archivo de pedidos.
                Files.writeString(
                        carpetaSede.resolve("pedidos.txt"),
                        "ARCHIVO CORRUPTO"
                );

                break;

            case 8:

                // Modifica solamente el archivo de reservas.
                Files.writeString(
                        carpetaSede.resolve("reservas.txt"),
                        "ARCHIVO CORRUPTO"
                );

                break;

            case 9:

                // Modifica solamente el archivo de ventas.
                Files.writeString(
                        carpetaSede.resolve("ventas.txt"),
                        "ARCHIVO CORRUPTO"
                );

                break;

            case 10:

                // Clase Files, metodo writeString().
                // Crea un archivo donde deberia existir
                // una carpeta de almacenamiento.
                Path rutaInvalida = carpeta.resolve("ruta_invalida");

                Files.writeString(
                        rutaInvalida,
                        "Esta ruta corresponde a un archivo."
                );

                rutaDatos = rutaInvalida.toString();

                break;

            case 11:

                // Establece la ruta de un archivo JSON inexistente.
                rutaGrafo = carpeta.resolve(
                        "grafo_inexistente.json"
                ).toString();

                break;

            case 12:

                // Crea un archivo JSON con contenido incorrecto.
                Path grafoCorrupto = carpeta.resolve(
                        "grafo_corrupto.json"
                );

                Files.writeString(
                        grafoCorrupto,
                        "{ contenido incorrecto"
                );

                rutaGrafo = grafoCorrupto.toString();

                break;

            case 13:

                // Establece un vertice que no existe en el grafo.
                vertice = "DESTINO_INEXISTENTE";

                break;

            case 14:

                // Establece un host inexistente.
                host = "rabbitmq-inexistente.invalid";

                break;

            case 15:

                // Establece un puerto donde no deberia
                // existir un servicio RabbitMQ.
                puerto = 1;

                break;

            case 16:

                // Establece un usuario incorrecto.
                usuario = "usuario_inexistente_prueba";

                break;

            case 17:

                // Establece una contrasena incorrecta.
                contrasena = "contrasena_incorrecta_prueba";

                break;

            default:

                throw new IllegalArgumentException(
                        "Tipo de prueba desconocido.");
        }


        //******************************************************
        // INTENTO DE INICIALIZACION
        //******************************************************

        // Clase ConfiguracionSede, constructor ConfiguracionSede().
        // Crea la configuracion con todos los valores correctos,
        // excepto el parametro seleccionado para la prueba.
        ConfiguracionSede config = new ConfiguracionSede(
                codigoSede,
                NOMBRE_SEDE,
                host,
                puerto,
                usuario,
                contrasena,
                PUERTO_WEB,
                rutaDatos,
                rutaGrafo,
                vertice
        );

        // Clase InicializadorSede, constructor InicializadorSede().
        // Crea una nueva instancia para ejecutar el escenario.
        InicializadorSede inicializador =
                new InicializadorSede(config);

        boolean errorDetectado = false;

        RuntimeException errorRecibido = null;

        try {

            // Clase InicializadorSede, metodo iniciarSede().
            // Intenta iniciar la sede con la condicion incorrecta.
            inicializador.iniciarSede();

        } catch (RuntimeException e) {

            errorDetectado = true;

            errorRecibido = e;

            System.out.println("\nEXCEPCION RECIBIDA");
            System.out.println("Tipo: "
                    + e.getClass().getSimpleName());

            System.out.println("Mensaje: " + e.getMessage());

            // Clase Throwable, metodo getCause().
            // Muestra la causa original cuando existe.
            if (e.getCause() != null) {

                System.out.println("Causa: "
                        + e.getCause().getMessage());
            }
        }

        try {

            //******************************************************
            // VALIDACION DEL RESULTADO
            //******************************************************

            validar(
                    "Error durante la inicializacion detectado",
                    true,
                    errorDetectado
            );

            // Clase PruebaInicializadorSede,
            // metodo validarTipoError().
            // Comprueba que el error corresponda al escenario.
            validarTipoError(tipoError, errorRecibido);

            // Clase InicializadorSede, metodo estaIniciada().
            // Verifica que la sede no se encuentre iniciada.
            validar(
                    "Estado de la sede despues del error",
                    false,
                    inicializador.estaIniciada()
            );

            // Clase InicializadorSede, metodo getServicioWeb().
            // Verifica que el servicio web no haya sido inicializado.
            validar(
                    "Servicio web no inicializado",
                    true,
                    inicializador.getServicioWeb() == null
            );

            // Clase InicializadorSede, metodo getGestorMensajeria().
            // Clase GestorMensajeria, metodo estaConectado().
            // Verifica que no permanezca una conexion activa.
            boolean conexionActiva =
                    inicializador.getGestorMensajeria() != null
                            && inicializador.getGestorMensajeria()
                            .estaConectado();

            validar(
                    "Conexion RabbitMQ no activa",
                    false,
                    conexionActiva
            );


            //******************************************************
            // VALIDACION DE LAS DEPENDENCIAS
            //******************************************************

            // Clase PruebaInicializadorSede,
            // metodo validarDependencias().
            // Verifica los componentes creados antes del error
            // y los componentes que no debieron inicializarse.
            validarDependencias(
                    inicializador,
                    tipoError
            );

            // Clase PruebaInicializadorSede,
            // metodo mostrarComponentes().
            // Presenta el estado de los componentes.
            mostrarComponentes(inicializador);

        } finally {

            // Cierra cualquier conexion que haya quedado activa,
            // incluso si el escenario obtuvo un resultado incorrecto.
            cerrarConexion(inicializador);

            finalizarEscenario();
        }
    }


    //**********************************************************************
    // METODO VALIDAR TIPO DE ERROR
    //**********************************************************************

    // Verifica que la excepcion recibida corresponda
    // al tipo de error provocado durante el escenario.
    private static void validarTipoError(
            int tipoError,
            RuntimeException error) {

        boolean errorCorrecto = false;

        if (error != null) {

            // Se obtiene el nombre de la excepcion recibida.
            String tipo = error.getClass().getSimpleName();

            switch (tipoError) {

                case 1:
                case 13:

                    // Codigo reservado o vertice inexistente.
                    errorCorrecto =
                            error instanceof IllegalArgumentException;

                    break;

                case 2:

                    // El catalogo es necesario cuando existen
                    // datos anteriores del inventario.
                    errorCorrecto =
                            error instanceof IllegalStateException
                                    || tipo.equals("ArchivoCorruptoException");

                    break;

                case 3:
                case 4:
                case 5:
                case 6:
                case 7:
                case 8:
                case 9:

                    // Errores relacionados con archivos corruptos.
                    errorCorrecto =
                            tipo.equals("ArchivoCorruptoException");

                    break;

                case 10:
                case 11:

                    // Errores relacionados con rutas o archivos.
                    errorCorrecto =
                            tipo.equals("UncheckedIOException")
                                    || error instanceof IllegalArgumentException
                                    || error instanceof IllegalStateException;

                    break;

                case 12:

                    // Error relacionado con el contenido del JSON.
                    errorCorrecto =
                            error instanceof IllegalArgumentException
                                    || tipo.equals("UncheckedIOException");

                    break;

                case 14:
                case 15:
                case 16:
                case 17:

                    // Errores relacionados con RabbitMQ.
                    errorCorrecto =
                            error instanceof IllegalStateException
                                    && error.getCause() != null;

                    break;
            }
        }

        validar(
                "Tipo de excepcion correspondiente al escenario",
                true,
                errorCorrecto
        );
    }


    //**********************************************************************
    // METODO VALIDAR DEPENDENCIAS
    //**********************************************************************

    // Verifica que los componentes anteriores al error
    // hayan sido creados y que los componentes posteriores
    // no hayan sido inicializados incorrectamente.
    private static void validarDependencias(
            InicializadorSede inicializador,
            int tipoError) {

        // Clase InicializadorSede, metodo getSede().
        // La sede se crea antes de cargar los archivos.
        validar(
                "Sede local creada antes del error",
                true,
                inicializador.getSede() != null
        );

        // Clase InicializadorSede, metodo getCatalogo().
        // El arbol AVL se crea antes de cargar sus productos.
        validar(
                "Estructura AVL creada antes del error",
                true,
                inicializador.getCatalogo() != null
        );

        // Clase InicializadorSede, metodo getGestorArchivos().
        // El gestor se crea antes de cargar la informacion.
        validar(
                "Gestor de archivos creado antes del error",
                true,
                inicializador.getGestorArchivos() != null
        );


        //******************************************************
        // ERRORES DURANTE LA CARGA DEL CATALOGO
        //******************************************************

        if (tipoError >= 2 && tipoError <= 5) {

            // Verifica que no se carguen productos parciales
            // cuando el archivo del catalogo es incorrecto.
            if (inicializador.getCatalogo() != null) {

                validar(
                        "Catalogo sin productos invalidos",
                        0,
                        inicializador.getCatalogo().getCantidad()
                );
            }
        }


        //******************************************************
        // ERRORES POSTERIORES A LA CARGA DEL CATALOGO
        //******************************************************

        if (tipoError == 1
                || (tipoError >= 6 && tipoError <= 9)
                || (tipoError >= 11 && tipoError <= 17)) {

            // Verifica que el catalogo haya sido recuperado
            // antes de producirse el error posterior.
            if (inicializador.getCatalogo() != null) {

                validar(
                        "Catalogo recuperado antes del error",
                        5,
                        inicializador.getCatalogo().getCantidad()
                );
            }
        }


        //******************************************************
        // ERRORES POSTERIORES A LA CARGA DEL INVENTARIO
        //******************************************************

        if (tipoError == 1
                || (tipoError >= 11 && tipoError <= 17)) {

            if (inicializador.getSede() != null) {

                // Clase Sede, metodo getInventario().
                // Clase Inventario, metodo getCantidadProductos().
                // Verifica que se haya recuperado el inventario.
                validar(
                        "Inventario recuperado antes del error",
                        5,
                        inicializador.getSede()
                                .getInventario()
                                .getCantidadProductos()
                );
            }
        }


        //******************************************************
        // ERRORES ANTERIORES A LA CONEXION CON RABBITMQ
        //******************************************************

        if (tipoError >= 1 && tipoError <= 13) {

            // Verifica que no se haya creado el gestor
            // de mensajeria antes de completar los pasos anteriores.
            validar(
                    "Gestor de mensajeria no inicializado",
                    true,
                    inicializador.getGestorMensajeria() == null
            );

            // Verifica que el inventario global no se haya creado.
            validar(
                    "Inventario global no inicializado",
                    true,
                    inicializador.getInventarioGlobal() == null
            );
        }


        //******************************************************
        // ERRORES DURANTE LA CONEXION CON RABBITMQ
        //******************************************************

        if (tipoError >= 14 && tipoError <= 17) {

            // El gestor de mensajeria debe existir,
            // aunque la conexion no se haya establecido.
            validar(
                    "Gestor de mensajeria creado",
                    true,
                    inicializador.getGestorMensajeria() != null
            );

            // El inventario global se crea antes
            // de intentar establecer la conexion.
            validar(
                    "Inventario global creado",
                    true,
                    inicializador.getInventarioGlobal() != null
            );
        }
    }


    //**********************************************************************
    // METODO PROBAR OPERACIONES ANTES DE INICIAR
    //**********************************************************************

    // Verifica que no se puedan ejecutar los metodos
    // que dependen de componentes aun no inicializados.
    private static void probarMetodoAntesDeIniciar(
            String descripcion,
            int metodo) throws IOException {

        iniciarEscenario(descripcion);

        Path carpeta = Files.createTempDirectory(
                "convitec_dependencias_"
        );

        String codigoSede = "PRUEBA_DEPENDENCIA_"
                + System.nanoTime();

        // Prepara todos los archivos correctamente.
        prepararDatos(carpeta, codigoSede);

        // Crea una configuracion con parametros correctos.
        ConfiguracionSede config =
                crearConfiguracionCorrecta(codigoSede, carpeta);

        // Clase InicializadorSede, constructor InicializadorSede().
        // Crea el inicializador sin ejecutar iniciarSede().
        InicializadorSede inicializador =
                new InicializadorSede(config);

        boolean rechazado = false;

        try {

            switch (metodo) {

                case 1:

                    // Clase InicializadorSede, metodo recuperarDatos().
                    inicializador.recuperarDatos();

                    break;

                case 2:

                    // Clase InicializadorSede,
                    // metodo reconstruirEstructuras().
                    inicializador.reconstruirEstructuras();

                    break;

                case 3:

                    // Clase InicializadorSede,
                    // metodo sincronizarInventarioGlobal().
                    inicializador.sincronizarInventarioGlobal();

                    break;

                default:

                    throw new IllegalArgumentException(
                            "Metodo de prueba desconocido.");
            }

        } catch (IllegalStateException e) {

            rechazado = true;

            System.out.println("Excepcion recibida: "
                    + e.getMessage());
        }

        validar(
                "Operacion rechazada",
                true,
                rechazado
        );

        validar(
                "Sede no iniciada",
                false,
                inicializador.estaIniciada()
        );

        validar(
                "Sede local no creada",
                true,
                inicializador.getSede() == null
        );

        validar(
                "Catalogo no creado",
                true,
                inicializador.getCatalogo() == null
        );

        validar(
                "Gestor de archivos no creado",
                true,
                inicializador.getGestorArchivos() == null
        );

        validar(
                "Gestor de mensajeria no creado",
                true,
                inicializador.getGestorMensajeria() == null
        );

        validar(
                "Inventario global no creado",
                true,
                inicializador.getInventarioGlobal() == null
        );

        validar(
                "Servicio web no creado",
                true,
                inicializador.getServicioWeb() == null
        );

        mostrarComponentes(inicializador);

        finalizarEscenario();
    }


    //**********************************************************************
    // METODO PROBAR SINCRONIZACION SIN CONEXION
    //**********************************************************************

    // Simula una sede que inicio correctamente,
    // pero posteriormente perdio la conexion con RabbitMQ.
    private static void probarSincronizacionSinConexion()
            throws IOException {

        iniciarEscenario(
                "Sincronizacion del inventario sin conexion"
        );

        Path carpeta = Files.createTempDirectory(
                "convitec_sin_conexion_"
        );

        String codigoSede = "PRUEBA_SIN_CONEXION_"
                + System.nanoTime();

        prepararDatos(carpeta, codigoSede);

        ConfiguracionSede config =
                crearConfiguracionCorrecta(codigoSede, carpeta);

        InicializadorSede inicializador =
                new InicializadorSede(config);

        try {

            // Clase InicializadorSede, metodo iniciarSede().
            // Inicia correctamente todos los componentes.
            inicializador.iniciarSede();

            validar(
                    "Sede iniciada correctamente",
                    true,
                    inicializador.estaIniciada()
            );

            validar(
                    "Conexion inicial con RabbitMQ",
                    true,
                    inicializador.getGestorMensajeria()
                            .estaConectado()
            );

            // Clase GestorMensajeria, metodo cerrar().
            // Simula la perdida de la conexion con RabbitMQ.
            inicializador.getGestorMensajeria().cerrar();

            validar(
                    "Conexion cerrada",
                    false,
                    inicializador.getGestorMensajeria()
                            .estaConectado()
            );

            boolean rechazado = false;

            try {

                // Clase InicializadorSede,
                // metodo sincronizarInventarioGlobal().
                // Intenta sincronizar el inventario sin conexion.
                inicializador.sincronizarInventarioGlobal();

            } catch (IllegalStateException e) {

                rechazado = true;

                System.out.println("Excepcion recibida: "
                        + e.getMessage());
            }

            validar(
                    "Sincronizacion sin conexion rechazada",
                    true,
                    rechazado
            );

            // La perdida de conexion no debe eliminar
            // la informacion local de la sede.
            validar(
                    "Catalogo local conservado",
                    5,
                    inicializador.getCatalogo().getCantidad()
            );

            validar(
                    "Inventario local conservado",
                    5,
                    inicializador.getSede()
                            .getInventario()
                            .getCantidadProductos()
            );

            // La sede ya fue inicializada anteriormente.
            // El estado iniciada no representa el estado
            // actual de la conexion con RabbitMQ.
            validar(
                    "Estado de inicializacion conservado",
                    true,
                    inicializador.estaIniciada()
            );

        } catch (RuntimeException e) {

            validar(
                    "Ejecucion del escenario sin errores inesperados",
                    true,
                    false
            );

            System.out.println(e.getMessage());

        } finally {

            cerrarConexion(inicializador);

            finalizarEscenario();
        }
    }


    //**********************************************************************
    // METODO PROBAR INICIO DUPLICADO
    //**********************************************************************

    // Verifica que no se pueda iniciar nuevamente una sede
    // que ya tiene todos sus componentes inicializados.
    private static void probarInicioDuplicado()
            throws IOException {

        iniciarEscenario("Intento de iniciar dos veces la sede");

        Path carpeta = Files.createTempDirectory(
                "convitec_inicio_duplicado_"
        );

        String codigoSede = "PRUEBA_DUPLICADO_"
                + System.nanoTime();

        prepararDatos(carpeta, codigoSede);

        ConfiguracionSede config =
                crearConfiguracionCorrecta(codigoSede, carpeta);

        InicializadorSede inicializador =
                new InicializadorSede(config);

        try {

            // Clase InicializadorSede, metodo iniciarSede().
            // Ejecuta la primera inicializacion.
            inicializador.iniciarSede();

            validar(
                    "Primer inicio de la sede",
                    true,
                    inicializador.estaIniciada()
            );


            //******************************************************
            // ALMACENAMIENTO DE LOS COMPONENTES ORIGINALES
            //******************************************************

            // Se conservan los objetos creados durante
            // la primera inicializacion para compararlos despues.
            Sede sedeOriginal = inicializador.getSede();

            ArbolAVL<Producto> catalogoOriginal =
                    inicializador.getCatalogo();

            GestorArchivos archivosOriginal =
                    inicializador.getGestorArchivos();

            GestorMensajeria mensajeriaOriginal =
                    inicializador.getGestorMensajeria();

            InventarioGlobal inventarioGlobalOriginal =
                    inicializador.getInventarioGlobal();

            ServicioWeb servicioWebOriginal =
                    inicializador.getServicioWeb();


            //******************************************************
            // SEGUNDO INTENTO DE INICIALIZACION
            //******************************************************

            boolean rechazado = false;

            try {

                // Clase InicializadorSede, metodo iniciarSede().
                // Intenta iniciar nuevamente la misma instancia.
                inicializador.iniciarSede();

            } catch (IllegalStateException e) {

                rechazado = true;

                System.out.println("Excepcion recibida: "
                        + e.getMessage());
            }

            validar(
                    "Segundo inicio rechazado",
                    true,
                    rechazado
            );


            //******************************************************
            // VALIDACION DE LOS COMPONENTES ORIGINALES
            //******************************************************

            // El operador == verifica que se conserve
            // exactamente el mismo objeto.
            validar(
                    "Sede original conservada",
                    true,
                    sedeOriginal == inicializador.getSede()
            );

            validar(
                    "Catalogo original conservado",
                    true,
                    catalogoOriginal == inicializador.getCatalogo()
            );

            validar(
                    "Gestor de archivos original conservado",
                    true,
                    archivosOriginal == inicializador.getGestorArchivos()
            );

            validar(
                    "Gestor de mensajeria original conservado",
                    true,
                    mensajeriaOriginal ==
                            inicializador.getGestorMensajeria()
            );

            validar(
                    "Inventario global original conservado",
                    true,
                    inventarioGlobalOriginal ==
                            inicializador.getInventarioGlobal()
            );

            validar(
                    "Servicio web original conservado",
                    true,
                    servicioWebOriginal ==
                            inicializador.getServicioWeb()
            );

            validar(
                    "Cantidad de productos conservada",
                    5,
                    inicializador.getCatalogo().getCantidad()
            );

            validar(
                    "Inventario local conservado",
                    5,
                    inicializador.getSede()
                            .getInventario()
                            .getCantidadProductos()
            );

            validar(
                    "Conexion RabbitMQ conservada",
                    true,
                    inicializador.getGestorMensajeria()
                            .estaConectado()
            );

            validar(
                    "Sede permanece iniciada",
                    true,
                    inicializador.estaIniciada()
            );

        } catch (RuntimeException e) {

            validar(
                    "Ejecucion del escenario sin errores inesperados",
                    true,
                    false
            );

            System.out.println(e.getMessage());

        } finally {

            cerrarConexion(inicializador);

            finalizarEscenario();
        }
    }


    //**********************************************************************
    // METODO PROBAR INICIALIZACION COMPLETA
    //**********************************************************************

    // Simula el inicio correcto de una sede que necesita
    // recuperar toda la informacion almacenada anteriormente.
    private static void probarInicializacionCompleta()
            throws IOException {

        iniciarEscenario(
                "Inicializacion completa con parametros correctos"
        );

        Path carpeta = Files.createTempDirectory(
                "convitec_inicio_correcto_"
        );

        String codigoSede = "PRUEBA_INICIO_CORRECTO_"
                + System.nanoTime();

        // Guarda la informacion antes de simular el reinicio.
        prepararDatos(carpeta, codigoSede);

        // Obtiene los productos originales para compararlos
        // con los productos recuperados.
        Producto[] productos = crearProductos();

        ConfiguracionSede config =
                crearConfiguracionCorrecta(codigoSede, carpeta);

        InicializadorSede inicializador =
                new InicializadorSede(config);

        try {

            //******************************************************
            // ETAPA 1. ESTADO ANTES DE INICIAR
            //******************************************************

            System.out.println("\nESTADO ANTES DE INICIAR");

            validar(
                    "Sede no iniciada",
                    false,
                    inicializador.estaIniciada()
            );

            validar(
                    "Sede local no creada",
                    true,
                    inicializador.getSede() == null
            );

            validar(
                    "Catalogo no creado",
                    true,
                    inicializador.getCatalogo() == null
            );

            validar(
                    "Gestor de archivos no creado",
                    true,
                    inicializador.getGestorArchivos() == null
            );

            validar(
                    "Gestor de mensajeria no creado",
                    true,
                    inicializador.getGestorMensajeria() == null
            );

            validar(
                    "Inventario global no creado",
                    true,
                    inicializador.getInventarioGlobal() == null
            );

            validar(
                    "Servicio web no creado",
                    true,
                    inicializador.getServicioWeb() == null
            );


            //******************************************************
            // ETAPA 2. INICIALIZACION DE LA SEDE
            //******************************************************

            System.out.println("\nINICIALIZACION DE LA SEDE");

            // Clase InicializadorSede, metodo iniciarSede().
            // Inicializa todos los componentes y carga
            // la informacion almacenada anteriormente.
            inicializador.iniciarSede();

            validar(
                    "Inicializacion sin excepciones",
                    true,
                    true
            );

            validar(
                    "Sede iniciada correctamente",
                    true,
                    inicializador.estaIniciada()
            );


            //******************************************************
            // ETAPA 3. VALIDACION DE LOS COMPONENTES
            //******************************************************

            System.out.println("\nVALIDACION DE COMPONENTES");

            Sede sede = inicializador.getSede();

            validar(
                    "Sede local inicializada",
                    true,
                    sede != null
            );

            validar(
                    "Codigo de la sede",
                    codigoSede,
                    sede.getCodigo()
            );

            validar(
                    "Nombre de la sede",
                    NOMBRE_SEDE,
                    sede.getNombre()
            );

            validar(
                    "Inventario local inicializado",
                    true,
                    sede.getInventario() != null
            );

            validar(
                    "Catalogo AVL inicializado",
                    true,
                    inicializador.getCatalogo() != null
            );

            validar(
                    "Gestor de archivos inicializado",
                    true,
                    inicializador.getGestorArchivos() != null
            );

            validar(
                    "Gestor de mensajeria inicializado",
                    true,
                    inicializador.getGestorMensajeria() != null
            );

            validar(
                    "Conexion activa con RabbitMQ",
                    true,
                    inicializador.getGestorMensajeria()
                            .estaConectado()
            );

            validar(
                    "Inventario global inicializado",
                    true,
                    inicializador.getInventarioGlobal() != null
            );

            validar(
                    "Servicio web inicializado",
                    true,
                    inicializador.getServicioWeb() != null
            );

            // Clase InventarioGlobal, metodo getSedeLocal().
            // Verifica que el inventario global utilice
            // la misma sede creada por InicializadorSede.
            validar(
                    "Inventario global utiliza la misma sede local",
                    true,
                    inicializador.getInventarioGlobal()
                            .getSedeLocal() == sede
            );


            //******************************************************
            // ETAPA 4. VALIDACION DE LA INFORMACION RECUPERADA
            //******************************************************

            System.out.println("\nVALIDACION DE DATOS RECUPERADOS");

            validar(
                    "Cantidad de productos del catalogo",
                    5,
                    inicializador.getCatalogo().getCantidad()
            );

            validar(
                    "Cantidad de productos del inventario",
                    5,
                    sede.getInventario().getCantidadProductos()
            );

            int totalUnidades = 0;

            // Se recorren los productos para comparar
            // la informacion original con la recuperada.
            for (int i = 0; i < productos.length; i++) {

                System.out.println("\n----------------------------------");
                System.out.println("PRODUCTO: "
                        + productos[i].getCodigo());

                System.out.println("Nombre: "
                        + productos[i].getNombre());

                System.out.println("----------------------------------");

                // Clase ArbolAVL, metodo buscar().
                // Busca el producto dentro del catalogo recuperado.
                Producto recuperado =
                        inicializador.getCatalogo().buscar(
                                productos[i].getCodigo()
                        );

                validar(
                        "Producto recuperado",
                        true,
                        recuperado != null
                );

                if (recuperado != null) {

                    validar(
                            "Codigo del producto",
                            productos[i].getCodigo(),
                            recuperado.getCodigo()
                    );

                    validar(
                            "Nombre del producto",
                            productos[i].getNombre(),
                            recuperado.getNombre()
                    );

                    validar(
                            "Descripcion del producto",
                            productos[i].getDescripcion(),
                            recuperado.getDescripcion()
                    );

                    validar(
                            "Categoria del producto",
                            productos[i].getCategoria(),
                            recuperado.getCategoria()
                    );

                    // Clase BigDecimal, metodo compareTo().
                    // Verifica que el precio recuperado
                    // sea igual al precio original.
                    validar(
                            "Precio del producto",
                            0,
                            productos[i].getPrecio().compareTo(
                                    recuperado.getPrecio()
                            )
                    );

                } else {

                    // Registra las validaciones que no se pudieron
                    // ejecutar porque el producto no fue recuperado.
                    validar("Codigo del producto", true, false);
                    validar("Nombre del producto", true, false);
                    validar("Descripcion del producto", true, false);
                    validar("Categoria del producto", true, false);
                    validar("Precio del producto", true, false);
                }

                // Clase Inventario, metodo contieneProducto().
                // Verifica que el producto exista en el inventario.
                validar(
                        "Producto registrado en inventario",
                        true,
                        sede.getInventario().contieneProducto(
                                productos[i].getCodigo()
                        )
                );

                // Clase Inventario, metodo consultarCantidadTotal().
                // Obtiene la cantidad de unidades recuperadas.
                int cantidad = sede.getInventario()
                        .consultarCantidadTotal(
                                productos[i].getCodigo()
                        );

                validar(
                        "Cantidad total recuperada",
                        CANTIDADES[i],
                        cantidad
                );

                // Clase Inventario, metodo consultarDisponibles().
                // Comprueba las unidades disponibles.
                validar(
                        "Cantidad disponible recuperada",
                        CANTIDADES[i],
                        sede.getInventario().consultarDisponibles(
                                productos[i].getCodigo()
                        )
                );

                // Clase Inventario, metodo consultarCantidadReservada().
                // Verifica que no existan reservas inesperadas.
                validar(
                        "Cantidad reservada recuperada",
                        0,
                        sede.getInventario().consultarCantidadReservada(
                                productos[i].getCodigo()
                        )
                );

                // Se acumulan las unidades recuperadas.
                totalUnidades += cantidad;
            }

            validar(
                    "Total de unidades recuperadas",
                    70,
                    totalUnidades
            );


            //******************************************************
            // ETAPA 5. SINCRONIZACION DEL INVENTARIO
            //******************************************************

            // Clase InicializadorSede,
            // metodo sincronizarInventarioGlobal().
            // Solicita nuevamente la sincronizacion utilizando
            // los componentes inicializados correctamente.
            inicializador.sincronizarInventarioGlobal();

            validar(
                    "Solicitud de sincronizacion sin excepciones",
                    true,
                    true
            );

            validar(
                    "Sede permanece iniciada",
                    true,
                    inicializador.estaIniciada()
            );

            mostrarComponentes(inicializador);

        } catch (RuntimeException e) {

            validar(
                    "Inicializacion completa sin errores inesperados",
                    true,
                    false
            );

            System.out.println(e.getMessage());

            e.printStackTrace();

        } finally {

            cerrarConexion(inicializador);

            finalizarEscenario();
        }
    }


    //**********************************************************************
    // METODO MOSTRAR COMPONENTES
    //**********************************************************************

    // Presenta los componentes que fueron creados
    // y permite identificar hasta que punto avanzo
    // la inicializacion de la sede.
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


    //**********************************************************************
    // METODO ESTADO COMPONENTE
    //**********************************************************************

    // Permite identificar si un componente fue creado
    // durante la inicializacion de la sede.
    private static String estadoComponente(Object componente) {

        if (componente == null) {

            return "NO CREADO";
        }

        return "CREADO";
    }


    //**********************************************************************
    // METODO CERRAR CONEXION
    //**********************************************************************

    // Permite cerrar los recursos utilizados por RabbitMQ
    // al finalizar cada escenario.
    private static void cerrarConexion(
            InicializadorSede inicializador) {

        if (inicializador != null
                && inicializador.getGestorMensajeria() != null) {

            try {

                // Clase GestorMensajeria, metodo estaConectado().
                // Verifica si existe una conexion activa.
                if (inicializador.getGestorMensajeria()
                        .estaConectado()) {

                    // Clase GestorMensajeria, metodo cerrar().
                    // Cierra la conexion utilizada en el escenario.
                    inicializador.getGestorMensajeria().cerrar();
                }

                validar(
                        "Conexion RabbitMQ cerrada",
                        false,
                        inicializador.getGestorMensajeria()
                                .estaConectado()
                );

            } catch (RuntimeException e) {

                validar(
                        "Cierre de la conexion RabbitMQ",
                        true,
                        false
                );

                System.out.println(e.getMessage());
            }
        }
    }


    //**********************************************************************
    // METODO INICIAR ESCENARIO
    //**********************************************************************

    // Incrementa la cantidad de escenarios y presenta
    // el encabezado correspondiente a la prueba.
    private static void iniciarEscenario(String descripcion) {

        totalEscenarios++;

        fallosAntesEscenario = pruebasFallidas;

        System.out.println("\n==============================================");

        System.out.println("ESCENARIO " + totalEscenarios);

        System.out.println(descripcion.toUpperCase());

        System.out.println("==============================================");
    }


    //**********************************************************************
    // METODO FINALIZAR ESCENARIO
    //**********************************************************************

    // Verifica si durante el escenario se presentaron
    // validaciones fallidas y registra su resultado general.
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


    //**********************************************************************
    // METODO VALIDAR
    //**********************************************************************

    // Compara el resultado esperado con el resultado obtenido
    // y registra si la validacion fue exitosa o fallida.
    private static void validar(
            String descripcion,
            Object esperado,
            Object obtenido) {

        totalPruebas++;

        System.out.println("\nPRUEBA " + totalPruebas
                + ": " + descripcion);

        System.out.println("Resultado esperado: " + esperado);

        System.out.println("Resultado obtenido: " + obtenido);

        // Clase Object, metodo equals().
        // Compara el resultado esperado con el obtenido.
        if (esperado.equals(obtenido)) {

            pruebasExitosas++;

            System.out.println("Estado: EXITOSA");

        } else {

            pruebasFallidas++;

            System.out.println("Estado: FALLIDA");
        }
    }


    //**********************************************************************
    // METODO MOSTRAR RESUMEN
    //**********************************************************************

    // Presenta los resultados generales de los escenarios
    // y de las validaciones ejecutadas.
    private static void mostrarResumen() {

        System.out.println("\n==============================================");
        System.out.println(" RESUMEN GENERAL DE RESULTADOS");
        System.out.println("==============================================");

        System.out.println("\nESCENARIOS");

        System.out.println("Escenarios esperados: 27");
        System.out.println("Escenarios ejecutados: " + totalEscenarios);
        System.out.println("Escenarios exitosos: " + escenariosExitosos);
        System.out.println("Escenarios fallidos: " + escenariosFallidos);

        System.out.println("\nVALIDACIONES");

        System.out.println("Pruebas ejecutadas: " + totalPruebas);
        System.out.println("Pruebas exitosas: " + pruebasExitosas);
        System.out.println("Pruebas fallidas: " + pruebasFallidas);

        if (totalEscenarios == 27
                && escenariosExitosos == 27
                && escenariosFallidos == 0
                && pruebasFallidas == 0) {

            System.out.println(
                    "\nRESULTADO GENERAL: PRUEBAS EXITOSAS");

        } else {

            System.out.println(
                    "\nRESULTADO GENERAL: SE REQUIERE REVISION");
        }

        System.out.println("==============================================");
    }
}