package convitec.configuracion;

// Clase Sede.
    // Permite acceder a la información de la sede que se encuentra en funcionamiento.
import convitec.modelo.Sede;

// Clase ServicioWeb.
    // Permite acceder a las operaciones de la sede desde la interfaz web.
import convitec.web.ServicioWeb;
import convitec.web.ServidorWeb;
import java.io.IOException;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

// Clase GestorArchivos.
    // Permite guardar la información de la sede en archivos TXT.
import convitec.persistencia.GestorArchivos;
import convitec.persistencia.PersistenciaEntregas;

// Clase GestorMensajeria.
    // Permite cerrar la comunicación entre sedes mediante RabbitMQ.
import convitec.mensajeria.GestorMensajeria;

// Clase Scanner.
    // Permite recibir desde la consola la instrucción
        // para finalizar la ejecución de ConviTEC.
import java.util.Scanner;


// Clase encargada de controlar el inicio y cierre de ConviTEC en cada sede
public class AplicacionConviTEC {

    //**********************************************************************
    // ATRIBUTOS DE LA APLICACIÓN
    //**********************************************************************

    // Clase ConfiguracionSede.
        // Almacena los parámetros de configuración de la sede
            // para utilizarlos cada vez que se inicie ConviTEC.
    private final ConfiguracionSede config;

    // Clase InicializadorSede.
        // Almacena el objeto encargado de inicializar
            // los componentes de la sede.
    private InicializadorSede inicializador;

    // Clase Sede.
        // Almacena la referencia de la sede que se encuentra en funcionamiento.
    private Sede sede;

    // Clase ServicioWeb.
        // Almacena los servicios que permiten realizar
            // las operaciones de la sede desde la interfaz web.
    private ServicioWeb servicioWeb;

    // Servidor HTTP que expone el panel web de esta sede. Es opcional para
    // conservar las pruebas e integraciones Java directas ya existentes.
    private ServidorWeb servidorHttp;
    private ScheduledExecutorService programadorEntregas;

    // Identifica si ConviTEC se encuentra en funcionamiento.
    private volatile boolean enFuncionamiento;


    //**********************************************************************
    // CONSTRUCTOR DE LA APLICACIÓN
    //**********************************************************************

    // Recibe los parámetros de configuración necesarios
        // para iniciar ConviTEC en una sede determinada.
    public AplicacionConviTEC(ConfiguracionSede config) {

        // 1. VALIDACIÓN DE LA CONFIGURACIÓN
        // Se verifica que se haya proporcionado
            // la configuración de la sede necesaria para iniciar ConviTEC.
        if (config == null) {

            throw new IllegalArgumentException(
                    "No se puede iniciar ConviTEC porque no se ha " +
                            "proporcionado la configuración de la sede.");
        }

        // 2. ALMACENAMIENTO DE LA CONFIGURACIÓN DE LA SEDE
            // Se almacena la configuración recibida para utilizarla cada vez que se inicie la sede.
        this.config = config;

        // 3. ESTABLECIMIENTO DEL ESTADO INICIAL
            // Se establece el estado inicial en false,
                // debido a que ConviTEC todavía no se encuentra en funcionamiento.
        this.enFuncionamiento = false;
    }

    //**********************************************************************
    // MÉTODO INICIAR
    //**********************************************************************

    // Permite iniciar ConviTEC y obtener los componentes
        // necesarios para el funcionamiento de la sede.
    public void iniciar() {

        // 1. VALIDACIÓN DEL ESTADO DE LA APLICACIÓN
        // Se verifica si ConviTEC se encuentra actualmente en funcionamiento.
        if (enFuncionamiento) {

            throw new IllegalStateException(
                    "No se puede iniciar nuevamente ConviTEC porque " +
                            "la aplicación ya se encuentra en funcionamiento.");
        }

        // 2. INICIALIZACIÓN DE LOS COMPONENTES DE LA SEDE

        // Clase InicializadorSede, constructor InicializadorSede().
        // Se crea un nuevo objeto para inicializar los componentes de la sede
        inicializador = new InicializadorSede(config);

        // Clase InicializadorSede, método iniciarSede().
        // Se recupera la información almacenada,se reconstruyen las estructuras de datos
        // y se establece la comunicación con RabbitMQ.
        inicializador.iniciarSede();

        // 3. OBTENCIÓN DE LA SEDE LOCAL
            // Clase InicializadorSede, método getSede().
                // Se obtiene la referencia de la sede inicializada para acceder a su información.
        sede = inicializador.getSede();


        // 4. OBTENCIÓN DEL SERVICIO WEB
            // Clase InicializadorSede, método getServicioWeb().
                // Se obtiene el servicio web que permite consultar el inventario, registrar pedidos,
                    // consultar ventas y realizar otras operaciones de la sede.
        servicioWeb = inicializador.getServicioWeb();

        // 5. ACTUALIZACIÓN DEL ESTADO DE LA APLICACIÓN

        // Se establece el estado en true una vez que
            // los componentes de la sede se han inicializado correctamente.
        enFuncionamiento = true;


        // 6. CONFIRMACIÓN DEL INICIO DE LA APLICACIÓN
            // Clase Sede, métodos getCodigo() y getNombre().
                // Se muestra las características de la sede que se encuentra en funcionamiento.
        System.out.println();
        System.out.println("========================================");
        System.out.println("       INICIO DE CONVITEC");
        System.out.println("========================================");
        System.out.println("Código de sede: " + sede.getCodigo());
        System.out.println("Nombre de sede: " + sede.getNombre());
        System.out.println("ConviTEC se ha iniciado correctamente.");
        System.out.println("========================================");
    }


    //**********************************************************************
    // MÉTODO DETENER
    //**********************************************************************

    // Permite guardar la información de la sede y finalizar la comunicación con RabbitMQ.
    public synchronized void detener() {

        // 1. VALIDACIÓN DEL ESTADO DE LA APLICACIÓN

        // Se verifica que ConviTEC se encuentre en funcionamiento antes de iniciar su cierre.
        if (!enFuncionamiento) {

            throw new IllegalStateException(
                    "ConviTEC no se encuentra en funcionamiento.");
        }

        // El acceso HTTP debe cerrarse ANTES de cerrar RabbitMQ o guardar
        // archivos, para impedir nuevos pedidos durante el apagado.
        detenerServidorWeb();
        detenerProgramadorEntregas();

        // 2. OBTENCIÓN DEL GESTOR DE ARCHIVOS
            // Se obtiene el gestor encargado de guardar
                // la información de la sede en archivos TXT.
        GestorArchivos gestorArchivos = inicializador.getGestorArchivos();


        // 3. OBTENCIÓN DEL GESTOR DE MENSAJERÍA
            // Clase InicializadorSede, método getGestorMensajeria().
                // Se obtiene el componente encargado de administrar
                    // la comunicación de la sede mediante RabbitMQ.
        GestorMensajeria gestorMensajeria =
                inicializador.getGestorMensajeria();

        // 4. CANCELACIÓN DE LAS RESERVAS PENDIENTES
            // Clase InicializadorSede, método getCoordinadorReservas().
                // Clase CoordinadorReservas, método cancelarPendientes().
                    // Se cancelan las reservas pendientes antes de cerrar
                        // la comunicación entre las diferentes sedes.
        inicializador.getCoordinadorReservas().cancelarPendientes();


        // 5. CIERRE DE LA COMUNICACIÓN ENTRE SEDES
            // Clase GestorMensajeria, método cerrar().
                // Se solicita el cierre de la conexión con RabbitMQ
                    // antes de guardar la información de la sede,
                        // para evitar la recepción de nuevas solicitudes.
        gestorMensajeria.cerrar();


        // 6-7. ALMACENAMIENTO DEL CATÁLOGO, INVENTARIO, PEDIDOS, RESERVAS,
            // VENTAS Y ENTREGAS (mismo método que usa el guardado inmediato).
        guardarDatosInterno();


        // 8. ACTUALIZACIÓN DEL ESTADO DE LA APLICACIÓN
            // Se establece el estado en false una vez que
                // se ha cerrado la comunicación y guardado correctamente la información de la sede.
        enFuncionamiento = false;

        // Se elimina la referencia al servicio web
            // debido a que la sede ha finalizado sus operaciones.
        servicioWeb = null;

        // Se elimina la referencia al inicializador utilizado,
            // para permitir la creación de nuevos componentes cuando se vuelva a iniciar la sede.
        inicializador = null;

        // 9. CONFIRMACIÓN DEL CIERRE DE LA APLICACIÓN

        // Se informa que la información de la sede
        // se ha guardado y que ConviTEC ha finalizado.
        System.out.println();
        System.out.println("========================================");
        System.out.println("       CIERRE DE CONVITEC");
        System.out.println("========================================");
        System.out.println("Código de sede: " + sede.getCodigo());
        System.out.println("Información almacenada correctamente.");
        System.out.println("Conexión con RabbitMQ cerrada.");
        System.out.println("ConviTEC ha finalizado su funcionamiento.");
        System.out.println("========================================");
    }


    //**********************************************************************
    // GUARDADO INMEDIATO (AUTOGUARDADO)
    //**********************************************************************

    /**
     * Guarda en disco el estado actual de la sede (catálogo, inventario,
     * pedidos, reservas, ventas y entregas) sin detenerla.
     *
     * Se llama después de cada operación web exitosa (productos, unidades,
     * pedidos y entregas), así lo registrado no depende del guardado
     * periódico de 30 s ni de cerrar la sede con Enter.
     */
    public synchronized void guardarDatos() {
        if (!enFuncionamiento || inicializador == null) {
            return;
        }
        guardarDatosInterno();
    }

    /** Escribe todos los archivos de la sede como una sola foto coherente. */
    private void guardarDatosInterno() {
        GestorArchivos gestorArchivos = inicializador.getGestorArchivos();
        // ServicioWeb es el único que modifica el catálogo AVL y siempre es
        // el primer candado que se toma (luego gestorPedidos -> inventario),
        // así que tomarlo aquí impide guardar a mitad de una operación.
        Object candado = servicioWeb != null ? servicioWeb : this;
        synchronized (candado) {
            gestorArchivos.guardarEstadoCompleto(inicializador.getCatalogo());
            PersistenciaEntregas.guardar(gestorArchivos.getCarpetaSede(),
                    inicializador.getEstadisticasVentas());
        }
    }

    /** Guarda sin propagar el error, para hilos de fondo y del servidor web. */
    private void guardarDatosSeguro(String motivo) {
        try {
            guardarDatos();
        } catch (RuntimeException error) {
            System.err.println("[ConviTEC] No se pudieron guardar los datos ("
                    + motivo + "): " + error.getMessage());
        }
    }

    /** Detiene la sede solo si todavía está activa (cierre idempotente). */
    public synchronized void detenerSiActivo() {
        if (enFuncionamiento) {
            detener();
        }
    }

    /**
     * Arranca el servidor HTTP cuando la sede ya inicializó todos sus
     * gestores. Separarlo de iniciar() conserva compatibilidad con los
     * consumidores Java y las pruebas existentes que no necesitan HTTP.
     */
    public synchronized void iniciarServidorWeb() {
        if (!enFuncionamiento || servicioWeb == null) {
            throw new IllegalStateException("Primero debe iniciar la sede");
        }
        if (servidorHttp != null) {
            throw new IllegalStateException("El servidor HTTP ya está iniciado");
        }
        ServidorWeb nuevo = new ServidorWeb(config.getPuertoWeb(), "/", servicioWeb);
        // Cada producto, unidad, pedido o entrega registrado desde la web se
        // escribe en disco de inmediato.
        nuevo.setAlModificarDatos(() -> guardarDatosSeguro("operación web"));
        try {
            nuevo.iniciar();
            servidorHttp = nuevo;
            iniciarProgramadorEntregas();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo abrir el puerto HTTP "
                    + config.getPuertoWeb(), e);
        }
    }

    /** Activa las salidas sin interacción del navegador, dos veces al día. */
    private synchronized void iniciarProgramadorEntregas() {
        if (programadorEntregas != null) {
            return;
        }
        programadorEntregas = Executors.newSingleThreadScheduledExecutor(trabajo -> {
            Thread hilo = new Thread(trabajo, "convitec-salidas-" + config.getCodigoSede());
            hilo.setDaemon(true);
            return hilo;
        });
        programadorEntregas.scheduleAtFixedRate(() -> {
            try {
                ServicioWeb servicio = servicioWeb;
                if (servicio != null && enFuncionamiento) {
                    servicio.ejecutarSalidaAutomatica();
                }
            } catch (RuntimeException error) {
                System.err.println("[ConviTEC] Fallo de salida programada: " + error);
            }
        }, 0, 10, TimeUnit.SECONDS);

        // Las sedes que vuelven a conectarse deben reconstruir sus replicas.
        programadorEntregas.scheduleWithFixedDelay(() -> {
            try {
                InicializadorSede actual = inicializador;
                if (enFuncionamiento && actual != null) {
                    actual.getInventarioGlobal().sincronizar();
                }
            } catch (RuntimeException error) {
                System.err.println("[ConviTEC] No se pudo resincronizar: " + error);
            }
        }, 30, 60, TimeUnit.SECONDS);

        // Protege pedidos, reservas y ventas modificados por RabbitMQ.
        programadorEntregas.scheduleWithFixedDelay(() -> {
            try {
                InicializadorSede actual = inicializador;
                if (enFuncionamiento && actual != null) {
                    GestorArchivos archivos = actual.getGestorArchivos();
                    archivos.guardarEstadoCompleto(actual.getCatalogo());
                    PersistenciaEntregas.guardar(archivos.getCarpetaSede(),
                            actual.getEstadisticasVentas());
                }
            } catch (RuntimeException error) {
                System.err.println("[ConviTEC] No se pudo guardar estado periodico: " + error);
            }
        }, 30, 30, TimeUnit.SECONDS);
    }

    private synchronized void detenerProgramadorEntregas() {
        if (programadorEntregas != null) {
            programadorEntregas.shutdown();
            try {
                if (!programadorEntregas.awaitTermination(10, TimeUnit.SECONDS)) {
                    programadorEntregas.shutdownNow();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                programadorEntregas.shutdownNow();
            }
            programadorEntregas = null;
        }
    }

    /** Detención idempotente del HTTP; no modifica los objetos del dominio. */
    public synchronized void detenerServidorWeb() {
        if (servidorHttp != null) {
            servidorHttp.detener();
            servidorHttp = null;
        }
    }

    /** Puerto configurado para la sede mientras el servidor HTTP está activo. */
    public synchronized int obtenerPuertoServidorWeb() {
        if (servidorHttp == null) {
            throw new IllegalStateException("El servidor HTTP no está iniciado");
        }
        return servidorHttp.getPuerto();
    }

    //**********************************************************************
    // MÉTODO OBTENER SERVICIO WEB
    //**********************************************************************

    // Permite obtener el servicio web para consultar el inventario,
        // registrar pedidos, consultar ventas y realizar otras operaciones de la sede.
    public ServicioWeb obtenerServicioWeb() {

        // 1. VALIDACIÓN DEL ESTADO DE LA APLICACIÓN
            // Se verifica que ConviTEC se encuentre
                // en funcionamiento antes de permitir el acceso a los servicios de la sede.
        if (!enFuncionamiento || servicioWeb == null) {

            throw new IllegalStateException(
                    "Verifique que ConviTEC se encuentre en funcionamiento " +
                            "y que el servicio web esté inicializado correctamente.");
        }
        // 2. OBTENCIÓN DEL SERVICIO WEB
        // Se retorna la referencia del servicio web  previamente obtenido del inicializador.
        return servicioWeb;
    }

    //**********************************************************************
    // MÉTODO PRINCIPAL DE LA APLICACIÓN
    //**********************************************************************

    // Permite ejecutar ConviTEC utilizando los parámetros
        // de configuración correspondientes a una sede.
    public static void main(String[] args) {

        // 1. VALIDACIÓN DE LOS PARÁMETROS DE CONFIGURACIÓN
            // Se verifica que se hayan recibido los diez
                // parámetros necesarios para configurar la sede.
        if (args.length != 10) {

            System.out.println(
                    "No se han proporcionado todos los parámetros "
                            + "necesarios para iniciar ConviTEC.");

            System.out.println("Parámetros requeridos:");
            System.out.println("1. Código de sede");
            System.out.println("2. Nombre de sede");
            System.out.println("3. Host de RabbitMQ");
            System.out.println("4. Puerto de RabbitMQ");
            System.out.println("5. Usuario de RabbitMQ");
            System.out.println("6. Contraseña de RabbitMQ");
            System.out.println("7. Puerto web");
            System.out.println("8. Ruta de almacenamiento");
            System.out.println("9. Ruta del archivo JSON");
            System.out.println("10. Vértice de origen");

            return;
        }


        // Se controlan los errores que puedan presentarse
        // durante la configuración, inicio y cierre de ConviTEC.
        try {

            // 2. CONVERSIÓN DE LOS PUERTOS
            // Clase Integer, método parseInt().
                // Se convierten los puertos de RabbitMQ y del servicio web
                    // a números enteros (int), debido a que la clase ConfiguracionSede
                     // requiere ambos parámetros en ese tipo de dato.
            int puertoRabbitMQ = Integer.parseInt(args[3]);
            int puertoWeb = Integer.parseInt(args[6]);


            // 3. CREACIÓN DE LA CONFIGURACIÓN DE LA SEDE
            // Clase ConfiguracionSede, constructor ConfiguracionSede().
                // Se crea la configuración utilizando los parámetros
                    // recibidos durante la ejecución de ConviTEC.
            ConfiguracionSede config = new ConfiguracionSede(
                    args[0], // Código de la sede.
                    args[1],// Nombre de la sede.
                    args[2], // Dirección del servidor RabbitMQ.
                    puertoRabbitMQ, // Puerto de conexión con RabbitMQ.
                    args[4], // Usuario de RabbitMQ.
                    args[5], // Contraseña de RabbitMQ.
                    puertoWeb,  // Puerto de acceso al servidor web.
                    args[7], // Ruta de almacenamiento de los archivos TXT.
                    args[8], // Ruta del archivo JSON del grafo de distribución.
                    args[9] // Vértice de origen de la sede en el grafo.
            );


            // 4. CREACIÓN DE LA APLICACIÓN
                // Clase AplicacionConviTEC, constructor AplicacionConviTEC().
                    // Se crea una instancia de ConviTEC utilizando
                        // la configuración correspondiente a la sede.
            AplicacionConviTEC aplicacion = new AplicacionConviTEC(config);

            // Ctrl+C debe ejecutar el mismo guardado que un cierre con Enter.
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    aplicacion.detenerSiActivo();
                } catch (RuntimeException error) {
                    System.err.println("[ConviTEC] Error al guardar en apagado: " + error);
                }
            }, "convitec-cierre-" + config.getCodigoSede()));


            // 5. INICIO DE LA APLICACIÓN
                // Clase AplicacionConviTEC, método iniciar().
                    // Se inicia ConviTEC utilizando los parámetros de configuración
            aplicacion.iniciar();

            System.out.println("Datos de la sede en: "
                    + java.nio.file.Path.of(config.getRutaDatos(),
                            config.getCodigoSede()).toAbsolutePath());

            // El servicio de Luis ya quedó preparado por InicializadorSede.
            // Se expone mediante el servidor HTTP de José Miguel para que
            // el dependiente pueda abrir el navegador de la sede.
            try {
                aplicacion.iniciarServidorWeb();
                System.out.println("Panel de la sede: http://localhost:"
                        + aplicacion.obtenerPuertoServidorWeb() + "/");

                // La aplicación se mantiene activa hasta que se pulse Enter.
                Scanner entrada = new Scanner(System.in);
                System.out.println("Presione Enter para finalizar ConviTEC.");
                if (entrada.hasNextLine()) {
                    entrada.nextLine();
                }
            } finally {
                // También cierra HTTP y RabbitMQ y guarda los cinco archivos.
                // Garantiza el apagado aun si abrir el puerto web falla.
                aplicacion.detenerSiActivo();
            }

        } catch (NumberFormatException e) {

            // Se informa cuando los puertos recibidos no corresponden a valores numéricos enteros.
            System.out.println(
                    "Los puertos de RabbitMQ y del servicio web "
                            + "deben ser valores numéricos enteros.");

        } catch (RuntimeException e) {

            // Se informa el error presentado durante la configuración, inicio o cierre de ConviTEC.
            System.out.println(
                    "No se ha podido completar la operación de ConviTEC.");

            System.out.println("Detalle: " + e.getMessage());
        }
    }
}
