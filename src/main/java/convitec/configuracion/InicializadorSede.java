package convitec.configuracion;

// Clase ArbolAVL.
    // Permite organizar los productos del catalogo mediante un arbol AVL.
import convitec.estructuras.ArbolAVL;

// Clase InventarioGlobal.
    // Permite consultar y sincronizar la disponibilidad de productos entre sedes.
import convitec.inventario.InventarioGlobal;

// Clase GestorMensajeria.
    // Permite establecer la comunicacion entre sedes mediante RabbitMQ.
import convitec.mensajeria.GestorMensajeria;

// Clase Producto.
    // Permite almacenar la informacion de los productos del catalogo.
import convitec.modelo.Producto;

// Clase Sede.
    // Permite crear la sede local y acceder a su inventario.
import convitec.modelo.Sede;

// Clase Pedido.
    // Permite acceder a los pedidos almacenados anteriormente.
import convitec.modelo.Pedido;

// Enumeración EstadoPedido.
    // Permite identificar los diferentes estados de los pedidos.
import convitec.modelo.EstadoPedido;

// Clase GestorPedidos.
    // Permite gestionar los pedidos y reservas de la sede.
import convitec.pedidos.GestorPedidos;

// Clase GestorArchivos.
    // Permite guardar y cargar la informacion almacenada de la sede.
import convitec.persistencia.GestorArchivos;
import convitec.persistencia.PersistenciaEntregas;

// Clase CargadorGrafoJSON.
    // Permite cargar las rutas almacenadas en el archivo JSON.
import convitec.rutas.CargadorGrafoJSON;

// Clase GrafoDistribucion.
    // Permite representar las rutas de distribución mediante un grafo.
import convitec.rutas.GrafoDistribucion;

// Clase PlanificadorEntregas.
    // Permite planificar las rutas de entrega de los pedidos.
import convitec.rutas.PlanificadorEntregas;

// Clase GestorVentas.
    // Permite acceder a las ventas realizadas en la sede.
import convitec.ventas.GestorVentas;

// Clase EstadisticasVentas.
    // Permite generar las estadísticas de ventas de la sede.
import convitec.ventas.EstadisticasVentas;

// Clase ServicioWeb.
    // Permite comunicar la interfaz web con los servicios de la sede.
import convitec.web.ServicioWeb;

// Clase IOException.
    // Permite controlar errores de entrada y salida con la comunicación con RabbitMQ.
import java.io.IOException;

// Clase TimeoutException.
    // Permite controlar errores cuando se supera el tiempo de espera con RabbitMQ.
import java.util.concurrent.TimeoutException;

// Clase Files.
    // Permite verificar la existencia de los archivos almacenados.
import java.nio.file.Files;

// Clase Path.
    // Permite obtener la ruta de los archivos de la sede.
import java.nio.file.Path;

// Clase CoordinadorReservas.
    // Permite coordinar las reservas de productos entre las diferentes sedes de ConviTEC.
import convitec.coordinacion.CoordinadorReservas;

// Clase encargada de inicializar los componentes de la sede,
    // cargar la informacion almacenada de transacciones anteriores
        // y preparar los servicios necesarios para su funcionamiento.
public class InicializadorSede {

    //**********************************************************************
    // ATRIBUTOS DE LA CLASE
    //**********************************************************************

    // Almacena la referencia al objeto que contiene los parametros de configuracion de la sede.
    private final ConfiguracionSede config;

    // Almacena la referencia a la sede local, permitiendo acceder a su informacion e inventario.
    private Sede sede;

    // Clase ArbolAVL y clase Producto.
        // Almacena el catalogo de productos de la sede mediante la estructura jerárquica
    private ArbolAVL<Producto> catalogo;

    // Clase GestorArchivos.
        // Utilizar los métodos de almacenamiento y carga del catalogo, inventario, pedidos, reservas y ventas
    private GestorArchivos gestorArchivos;

    // Clase GestorPedidos.
        // Gestiona los pedidos y reservas de la sede.
    private GestorPedidos gestorPedidos;

    // Clase GestorVentas.
    // Almacena la consulta de las ventas realizadas en la sede.
    private GestorVentas gestorVentas;

    // Clase EstadisticasVentas.
        // Almacena las estadísticas de ventas de la sede.
    private EstadisticasVentas estadisticasVentas;

    // Clase GrafoDistribucion.
    // Almacena el grafo de las rutas y tiempos de traslado entre destinos.
    private GrafoDistribucion grafo;

    // Clase PlanificadorEntregas.
    // Almacena el planificador de las rutas de entrega de los pedidos.
    private PlanificadorEntregas planificador;

    // Clase GestorMensajeria.
        // Establece la comunicación mediante RabbitMQ.
    private GestorMensajeria gestorMensajeria;

    // Clase InventarioGlobal.
        // Encargado de consultar y sincronizar la disponibilidad de productos entre sedes.
    private InventarioGlobal inventarioGlobal;

    // Clase CoordinadorReservas.
        // Permite gestionar la coordinación de las reservas de productos entre las diferentes sedes.
    private CoordinadorReservas coordinadorReservas;

    // Clase ServicioWeb.
        // Almacena la  comunicación de la interfaz web con los servicios de la sede.
    private ServicioWeb servicioWeb;

    // Identifica si la sede se encuentra inicializada correctamente.
    private boolean iniciada;


    //**********************************************************************
    // CONSTRUCTOR DE INICIALIZADOR SEDE
    //**********************************************************************

    // Recibe el objeto ConfiguracionSede que contiene
        // los parametros necesarios para inicializar la sede.
    public InicializadorSede(ConfiguracionSede config) {

        // Se verifica que el objeto ConfiguracionSede recibido no sea null.
        if (config == null) {

            // Se genera una excepcion cuando no se recibe la configuracion de la sede.
            throw new IllegalArgumentException(
                    "La configuracion de la sede no puede ser null");
        }

        // Se asigna la referencia del objeto ConfiguracionSede
        // recibido al atributo config de la clase.
        this.config = config;

        // Se establece el estado inicial de la sede en false,
            // debido a que sus componentes aun no se han inicializado.
        this.iniciada = false;
    }

    //**********************************************************************
    // METODO INICIAR SEDE
    //**********************************************************************

    // Permite inicializar los componentes necesarios para el funcionamiento de la sede.
    public void iniciarSede() {

        // Se verifica que la sede no se encuentre iniciada,
        if (iniciada) {

            throw new IllegalStateException("La sede ya se encuentra iniciada");
        }

        // Se controla los errores de la inicializacion de la sede.
        try {

            // 1. CREACIÓN DE LA SEDE LOCAL
            // Clase Sede, constructor Sede().
            // Clase ConfiguracionSede, metodos getCodigoSede() y getNombreSede().
            // Se crea la sede utilizando el codigo y nombre almacenados en la configuracion.
            sede = new Sede(
                    config.getCodigoSede(),
                    config.getNombreSede()
            );


            // 2. CREACIÓN DEL CATALOGO DE PRODUCTOS
            // Clase ArbolAVL, constructor ArbolAVL().
            // Se crea el arbol AVL donde se almacenaran los objetos correspondientes a la clase Producto.
            catalogo = new ArbolAVL<>();

            // 3. INICIALIZACIÓN DEL GESTOR DE PEDIDOS
            // Clase GestorPedidos, constructor GestorPedidos().
            // Se inicializa el gestor de pedidos utilizando la sede.
            gestorPedidos = new GestorPedidos(sede);

            // 4. INICIALIZACIÓN DEL GESTOR DE VENTAS
            // Clase GestorVentas, constructor GestorVentas().
            // Se inicializa el gestor de ventas utilizando
            gestorVentas = new GestorVentas(gestorPedidos);

            // 5. INICIALIZACIÓN DEL GESTOR DE ARCHIVOS
            // Clase GestorArchivos, constructor GestorArchivos().
            // Clase ConfiguracionSede, método getRutaDatos().
            // Se inicializa el gestor de archivos, ruta de almacenamiento, sede y su gestor de pedidos.
            gestorArchivos = new GestorArchivos(
                    config.getRutaDatos(),
                    sede,
                    gestorPedidos
            );

            // 6. CARGA DE LA INFORMACIÓN ALMACENADA
            // Clase InicializadorSede, método recuperarDatos().
            // Carga la información almacenada del catalogo, inventario, pedidos,reservas y ventas.
            recuperarDatos();


            // 7. RECONSTRUCCIÓN DE LAS ESTRUCTURAS
            // Clase InicializadorSede, método reconstruirEstructuras().
            // Inicializa el grafo, el planificador de entregas y las estadísticas de ventas de la sede.
            reconstruirEstructuras();


            // 8. INICIALIZACIÓN DEL GESTOR DE MENSAJERÍA
            // Clase GestorMensajeria, constructor GestorMensajeria().
            // Clase ConfiguracionSede, metodo getCodigoSede().
            // Se inicializa el gestor de mensajeria utilizando el codigo de identificacion de la sede.
            gestorMensajeria = new GestorMensajeria(
                    config.getCodigoSede()
            );

            // 9. INICIALIZACIÓN DEL INVENTARIO GLOBAL
            // Clase InventarioGlobal, constructor InventarioGlobal().
                // Se inicializa el inventario global utilizando la sede local y su gestor de mensajeria.
            inventarioGlobal = new InventarioGlobal(sede, gestorMensajeria);
            inventarioGlobal.configurarCatalogo(catalogo);
            inventarioGlobal.configurarCacheCatalogo(
                    gestorArchivos.getCarpetaSede().resolve("catalogo-global-cache.txt"));
            estadisticasVentas.configurarInventarioGlobal(inventarioGlobal);

            // 10. CONEXIÓN CON RABBITMQ
            // Clase GestorMensajeria, metodo conectar().
            // Clase ConfiguracionSede, metodos getHostRabbitMQ(),
            // Se establece la conexion con RabbitMQ
            gestorMensajeria.conectar(
                    config.getHostRabbitMQ(),
                    config.getPuertoRabbitMQ(),
                    config.getUsuarioRabbitMQ(),
                    config.getContrasenaRabbitMQ()
            );

            // 11. RECEPCIÓN DE MENSAJES
            // Clase GestorMensajeria, método iniciarEscucha().
            // Inicia la recepción de mensajes enviados por las otras sedes mediante RabbitMQ.
            gestorMensajeria.iniciarEscucha();

            // 12. INICIALIZACIÓN DEL COORDINADOR DE RESERVAS
                // Clase CoordinadorReservas, constructor CoordinadorReservas().
                    // Se inicializa el coordinador utilizando el gestor de pedidos,
                        // el inventario global y el gestor de mensajería.
            coordinadorReservas = new CoordinadorReservas(
                    gestorPedidos,
                    inventarioGlobal,
                    gestorMensajeria
            );

            // 13. CONFIGURACIÓN DE LA VALIDACIÓN DE RUTAS
                // Clase CoordinadorReservas, método configurarValidacionRuta().
                    // Permite verificar que el destino de un pedido sea alcanzable
                        // antes de realizar las reservas de productos.
            coordinadorReservas.configurarValidacionRuta(planificador);

            // 14. SINCRONIZACIÓN DEL INVENTARIO GLOBAL
                // Clase InicializadorSede, método sincronizarInventarioGlobal().
                    // Solicita la sincronización del inventario global para la disponibilidad de los productos.
            sincronizarInventarioGlobal();

            // 15. INICIALIZACIÓN DEL SERVICIO WEB
            // Clase ServicioWeb, constructor ServicioWeb().
                // Se inicializa el servicio web utilizando
            servicioWeb = new ServicioWeb(
                                            sede,
                                            catalogo,
                                            inventarioGlobal,
                                            gestorPedidos,
                                            gestorVentas,
                                            estadisticasVentas,
                                            planificador,
                                            coordinadorReservas
                                    );
            servicioWeb.configurarPersistencia(gestorArchivos);

            // 16. ACTUALIZACIÓN DEL ESTADO DE LA SEDE
                // Se establece el estado de la sede en true,
            iniciada = true;


        } catch (IOException | TimeoutException e) {

            // Se controlan los errores de entrada y salida
                // y los errores relacionados con el tiempo de espera
                    // durante la comunicacion con RabbitMQ.

            // Se verifica que el gestor de mensajeria exista
                // antes de intentar cerrar su conexion.
            if (gestorMensajeria != null) {

                // Clase GestorMensajeria, método cerrar().
                    // Cierra los recursos de comunicación con RabbitMQ.
                gestorMensajeria.cerrar();
            }

            // Excepción que indican que no fu posible establecer la comunicación de la sede.
            throw new IllegalStateException(
                    "No se pudo establecer la comunicación de la sede", e);


        } catch (RuntimeException e) {

            // Se verifica que el gestor de mensajeria exista antes de intentar cerrar su conexion.
            if (gestorMensajeria != null) {

                // Clase GestorMensajeria, método cerrar().
                    // Cierra los recursos de comunicación con RabbitMQ.
                gestorMensajeria.cerrar();
            }

            // Se conserva el mensaje original del error para informar por que no se pudo iniciar la sede.
            throw e;
        }
    }

    //**********************************************************************
    // MÉTODO RECUPERAR DATOS
    //**********************************************************************

    // Permite cargar la informacion almacenada del catalogo, inventario,
        // pedidos, reservas y ventas de la sede.
    public void recuperarDatos() {

    // 1. VERIFICACIÓN DEL GESTOR DE ARCHIVOS Y DEL CATALOGO

        // Verifica que el gestor de archivos esté inicializado
        // antes de recuperar la información almacenada de la sede.
        if (gestorArchivos == null) {

            throw new IllegalStateException(
                    "No se ha podido completar la carga de los archivos de la sede.");
        }


        // Verifica que el árbol AVL del catalogo esté inicializado
            // antes de recuperar los productos almacenados.
        if (catalogo == null) {

            throw new IllegalStateException(
                    "No se puede recuperar la información de la sede "
                            + "porque el catalogo de productos no está inicializado.");
        }

        // 2. VALIDACIÓN DE LA RUTA DE ALMACENAMIENTO

        // Clase GestorArchivos, método getCarpetaSede().
        // Clase Files, método createDirectories().
            // Verifica que la ruta de almacenamiento de la sede
                // corresponda a una carpeta y permite crearla
                    // cuando se inicializa la sede por primera vez.
        try {

            Files.createDirectories(gestorArchivos.getCarpetaSede());

        } catch (IOException e) {

            // Se genera una excepción cuando no es posible
            // utilizar la ruta de almacenamiento de la sede.
            throw new IllegalStateException(
                    "La ruta de almacenamiento de la sede no es válida.", e);
        }


        // 3. OBTENCIÓN DE LA RUTA DE ALMACENAMIENTO

        // Clase GestorArchivos, método getCarpetaSede().
            // Obtiene la ubicación de la carpeta donde se almacena
                // la información correspondiente a la sede local.
        Path carpetaSede = gestorArchivos.getCarpetaSede();

        // La recuperación debe ocurrir antes de exigir todos los archivos:
        // un apagón podría detener el reemplazo entre dos de ellos.
        gestorArchivos.recuperarSnapshotPendiente();


        // 4. IDENTIFICACIÓN DE LOS ARCHIVOS DE ALMACENAMIENTO

        // Clase GestorArchivos.
            // Se obtienen los nombres de los cinco archivos TXT
                // donde se almacena la información del catálogo,
                    // inventario, pedidos, reservas y ventas de la sede,
                        // para verificar posteriormente su existencia.
        String[] archivos = {

                GestorArchivos.ARCHIVO_CATALOGO,
                GestorArchivos.ARCHIVO_INVENTARIO,
                GestorArchivos.ARCHIVO_PEDIDOS,
                GestorArchivos.ARCHIVO_RESERVAS,
                GestorArchivos.ARCHIVO_VENTAS
        };


        // 5. VERIFICACIÓN DE LA INFORMACIÓN ALMACENADA

        // Clase GestorArchivos, método hayDatosGuardados().
            // Verifica si existen archivos de inventario, pedidos,
                // reservas o ventas almacenados anteriormente.
        boolean existenDatos = gestorArchivos.hayDatosGuardados();

        // Clase Files, método exists().
        // Clase Path, método resolve().
            // Verifica adicionalmente si existe el archivo del catalogo,
                // debido a que el método hayDatosGuardados()
                    // no contempla actualmente este archivo.
        if (Files.exists(carpetaSede.resolve(
                GestorArchivos.ARCHIVO_CATALOGO))) {

            existenDatos = true;
        }


        // 6. VALIDACIÓN DE LOS ARCHIVOS DE ALMACENAMIENTO

        // Si existe información almacenada anteriormente,
            // se verifica que estén presentes los cinco archivos.
                // Si la sede inicia por primera vez y no existen
                    // archivos almacenados, se omite esta validación.
        if (existenDatos) {

            for (int i = 0; i < archivos.length; i++) {

                // Clase Path, método resolve().
                    // Obtiene la ubicación del archivo correspondiente.
                Path archivo = carpetaSede.resolve(archivos[i]);

                // Clase Files, método isRegularFile().
                    // Verifica que el archivo exista y corresponda
                        // a un archivo regular de almacenamiento.
                if (!Files.isRegularFile(archivo)) {

                    // Se genera una excepción indicando el archivo
                        // faltante para evitar que la sede inicie
                            // con información incompleta.
                    throw new IllegalStateException(
                            "Existen datos almacenados de la sede "
                                    + config.getCodigoSede()
                                    + ", pero no se encuentra un archivo válido: "
                                    + archivos[i]);
                }
            }
        }


        // 7. CARGA DEL CATALOGO DE PRODUCTOS

        // Clase GestorArchivos, método cargarCatalogo().
            // Carga los productos almacenados anteriormente
                // y reconstruye el árbol AVL del catalogo.
        gestorArchivos.cargarCatalogo(catalogo);


        // 8. CARGA DE LA INFORMACIÓN DE LA SEDE

        // Clase GestorArchivos, método cargarTodo().
            // Carga la información del inventario, pedidos,
                // reservas y ventas almacenadas anteriormente.
        gestorArchivos.cargarTodo();

        // Si se cortó una entrega antes de registrar una venta, se conserva
        // su reserva y vuelve a la cola del siguiente turno, sin doble cobro.
        gestorPedidos.recuperarEntregasInterrumpidas();
    }

    //**********************************************************************
    // MÉTODO RECONSTRUIR ESTRUCTURAS
    //**********************************************************************

    // Inicializa las estructuras necesarias para planificar
        // las entregas y consultar las estadísticas de ventas.
    public void reconstruirEstructuras() {

        // Se verifica que los objetos GestorPedidos,
            // GestorVentas y ArbolAVL hayan sido inicializados.
        if (gestorPedidos == null || gestorVentas == null || catalogo == null) {

            throw new IllegalStateException(
                    "El gestor de pedidos, el gestor de ventas o el catalogo no están inicializados.");
        }

        // 1. PREPARACIÓN PARA CARGAR EL GRAFO
        // Clase CargadorGrafoJSON, constructor CargadorGrafoJSON().
            // Se crea el objeto para cargar la informacion almacenada en el archivo JSON.
        CargadorGrafoJSON cargador = new CargadorGrafoJSON();

        // 2. CARGA DEL GRAFO DE DISTRIBUCIÓN
            // Se construye el grafo utilizando la ruta del archivo
                // JSON almacenada en la configuracion de la sede.
        grafo = cargador.cargarGrafo(config.getRutaGrafo());


        // 3. VALIDACIÓN DEL VÉRTICE DE ORIGEN
            // Clase GrafoDistribucion, método buscarIndiceVertice().
                // Clase ConfiguracionSede, método getVerticeOrigen().
                    // Se verifica que el vertice de origen de la sede
                        // exista dentro del grafo de distribucion.
        if (grafo.buscarIndiceVertice(config.getVerticeOrigen()) == -1) {

            throw new IllegalArgumentException(
                    "El vértice de origen de la sede no existe en el grafo");
        }

        // 4. INICIALIZACIÓN DEL PLANIFICADOR DE ENTREGAS
            // Clase PlanificadorEntregas, constructor PlanificadorEntregas().
                // Clase ConfiguracionSede, metodo getVerticeOrigen().
                    // Se inicializa el planificador de entregas utilizando
                        // el grafo, el gestor de pedidos y el vertice de origen.
        planificador = new PlanificadorEntregas(
                                                    grafo,
                                                    gestorPedidos,
                                                    config.getVerticeOrigen()
                                            );

        // MODO DEMO (opcional): java -Dconvitec.modoDemo=true ...
            // Permite ejecutar desde la web una entrega en cualquier momento,
                // sin esperar las 11:00 o las 15:00. Útil para pruebas y la defensa.
        if (Boolean.getBoolean("convitec.modoDemo")) {
            planificador.setSalidaInmediata(true);
            System.out.println("MODO DEMO: las entregas solicitadas desde la web "
                    + "se ejecutan de inmediato, sin esperar el horario.");
        }


        // 5. CARGA DE LOS PEDIDOS CONFIRMADOS
            // Clase GestorPedidos, método getCantidadPedidos().
                // Obtiene la cantidad de pedidos almacenados para recorrerlos uno por uno.
        for (int i = 0; i < gestorPedidos.getCantidadPedidos(); i++) {

            // Clase GestorPedidos, método obtenerPedido().
                // Se obtiene el pedido correspondiente con base en su posición
            Pedido pedido = gestorPedidos.obtenerPedido(i);

            // Clase Pedido, metodo getEstado().
                // Se verifica que el pedido se encuentre con estado confirmado,
            if (pedido.getEstado() == EstadoPedido.EN_ENTREGA) {
                // Reanuda únicamente el pedido que ya estaba despachándose;
                // el gestor conserva las reservas y bloquea ventas duplicadas.
                planificador.restaurarEnEntrega(pedido);
            } else if (pedido.getEstado() == EstadoPedido.CONFIRMADO) {

                // Clase PlanificadorEntregas, método agregarPedido().
                    // Se incorpora el pedido al planificador para que pueda ser entregado
                planificador.agregarPedido(pedido);
            }
        }


        // 6. INICIALIZACIÓN DE LAS ESTADÍSTICAS DE VENTAS
            // Clase EstadisticasVentas, constructor EstadisticasVentas().
                // Se inicializa el servicio de estadisticas de ventas, catalogo y pedidos.
        estadisticasVentas = new EstadisticasVentas(
                                                        gestorVentas,
                                                        catalogo,
                                                        gestorPedidos
                                                );

        // El tiempo de cada recorrido también debe sobrevivir al reinicio.
        PersistenciaEntregas.cargar(gestorArchivos.getCarpetaSede(),
                estadisticasVentas, gestorPedidos);
    }

    //**********************************************************************
    // MÉTODO SINCRONIZAR INVENTARIO GLOBAL
    //**********************************************************************

    // Permite comunicar la disponibilidad de productos
        // entre las diferentes sedes mediante RabbitMQ.
    public void sincronizarInventarioGlobal() {

        // Se verifica que los objetos GestorMensajeria
            // e InventarioGlobal hayan sido inicializados.
        if (gestorMensajeria == null || inventarioGlobal == null) {

            throw new IllegalStateException(
                    "No se ha inicializado la comunicación entre sedes");
        }

        // Se verifica que el coordinador de reservas haya sido inicializado correctamente.
        if (coordinadorReservas == null) {

            throw new IllegalStateException(
                    "No se ha inicializado el coordinador de reservas.");
        }

        // Clase GestorMensajeria, método estaConectado().
            // Se verifica que exista una conexión con RabbitMQ
                // antes de solicitar la sincronización del inventario.
        if (!gestorMensajeria.estaConectado()) {

            throw new IllegalStateException(
                    "No existe una conexión con RabbitMQ");
        }

        // Clase CoordinadorReservas, método getAbastecimiento().
        // Clase CoordinadorAbastecimiento, método actualizarInventarioRemoto().
            // Solicita la actualización de la disponibilidad
             // de los productos entre las diferentes sedes.
        coordinadorReservas.getAbastecimiento().actualizarInventarioRemoto();
    }

    //**********************************************************************
    // MÉTODOS GETTERS
    //**********************************************************************

    // Clase InicializadorSede, metodo getSede().
        // Permite acceder a la sede local para consultar su codigo, nombre e inventario.
    public Sede getSede() {
        return sede;
    }

    // Clase InicializadorSede, método getCatalogo().
        // Permite acceder al árbol AVL para consultar, buscar o incorporar productos al catalogo de la sede.
    public ArbolAVL<Producto> getCatalogo() {
        return catalogo;
    }

    // Clase InicializadorSede, método getGestorArchivos().
        // Permite utilizar los métodos para guardar y cargar
            // el catalogo, inventario, pedidos, reservas y ventas.
    public GestorArchivos getGestorArchivos() {
        return gestorArchivos;
    }

    // Clase InicializadorSede, método getGestorMensajeria().
        // Permite utilizar los métodos para establecer,
        // consultar o cerrar la comunicación con RabbitMQ.
    public GestorMensajeria getGestorMensajeria() {
        return gestorMensajeria;
    }

    // Clase InicializadorSede, método getInventarioGlobal().
        // Permite consultar la disponibilidad de productos
            // y sincronizar el inventario entre las diferentes sedes.
    public InventarioGlobal getInventarioGlobal() {
        return inventarioGlobal;
    }

    // Clase InicializadorSede, método getCoordinadorReservas().
        // Permite acceder al coordinador de reservas
            // para gestionar las operaciones entre las diferentes sedes.
    public CoordinadorReservas getCoordinadorReservas() {

        return coordinadorReservas;
    }

    // Clase InicializadorSede, método getServicioWeb().
        // Permite acceder a los servicios que utilizara
            // la interfaz web para realizar las operaciones de la sede.
    public EstadisticasVentas getEstadisticasVentas() {
        return estadisticasVentas;
    }

    public ServicioWeb getServicioWeb() {
        return servicioWeb;
    }

    // Clase InicializadorSede, método estaIniciada().
        // Permite verificar si la sede se inicio correctamente (True).
    public boolean estaIniciada() {
        return iniciada;
    }
}