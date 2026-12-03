package convitec.configuracion;

import convitec.coordinacion.CoordinadorReservas;
import convitec.estructuras.ArbolAVL;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Producto;
import convitec.modelo.Reserva.EstadoReserva;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;
import convitec.persistencia.GestorArchivos;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;


// Clase encargada de validar la integración del coordinador de reservas
// durante el inicio, funcionamiento, cierre y reinicio de ConviTEC.
public class PruebaIntegracionCoordinadorReservas {

    //**********************************************************************
    // ATRIBUTOS DE LA PRUEBA
    //**********************************************************************

    private static int pruebasEjecutadas = 0;
    private static int pruebasExitosas = 0;
    private static int pruebasFallidas = 0;

    private static int escenariosEjecutados = 0;
    private static int escenariosExitosos = 0;
    private static int fallosIniciales = 0;

    private static final String IDENTIFICADOR =
            String.valueOf(System.nanoTime());

    private static final String P001 = "P001-" + IDENTIFICADOR;
    private static final String P002 = "P002-" + IDENTIFICADOR;
    private static final String P003 = "P003-" + IDENTIFICADOR;
    private static final String P004 = "P004-" + IDENTIFICADOR;
    private static final String P005 = "P005-" + IDENTIFICADOR;

    private static final String RUTA_GRAFO =
            "src/main/resources/rutas.json";

    private static final String CODIGO_ALAJUELA =
            "PRUEBA_ALAJUELA_" + IDENTIFICADOR;

    private static final String CODIGO_HEREDIA =
            "PRUEBA_HEREDIA_" + IDENTIFICADOR;


    //**********************************************************************
    // MÉTODO PRINCIPAL
    //**********************************************************************

    public static void main(String[] args) {

        AplicacionConviTEC aplicacionAlajuela = null;
        AplicacionConviTEC aplicacionHeredia = null;

        boolean alajuelaIniciada = false;
        boolean herediaIniciada = false;

        System.out.println("==============================================");
        System.out.println("PRUEBAS DE INTEGRACION DEL COORDINADOR");
        System.out.println("==============================================");

        try {

            // 1. PREPARACIÓN DE LAS CARPETAS DE PRUEBA
            // Clase Files, método createTempDirectory().
            // Se crean carpetas independientes para evitar modificar
            // los archivos utilizados por otras sedes.
            Path carpeta = Files.createTempDirectory(
                    "PruebaCoordinador_");

            System.out.println("Carpeta de prueba: " + carpeta);

            ConfiguracionSede configAlajuela =
                    new ConfiguracionSede(
                            CODIGO_ALAJUELA,
                            "Alajuela",
                            "localhost",
                            5672,
                            "guest",
                            "guest",
                            8081,
                            carpeta.toString(),
                            RUTA_GRAFO,
                            "Alajuela"
                    );

            ConfiguracionSede configHeredia =
                    new ConfiguracionSede(
                            CODIGO_HEREDIA,
                            "Heredia",
                            "localhost",
                            5672,
                            "guest",
                            "guest",
                            8082,
                            carpeta.toString(),
                            RUTA_GRAFO,
                            "Heredia"
                    );


            // 2. PREPARACIÓN DE LOS INVENTARIOS
            prepararDatos(configAlajuela,
                    new int[]{10, 15, 10, 25, 5});

            prepararDatos(configHeredia,
                    new int[]{20, 10, 15, 20, 10});


            //**************************************************************
            // ESCENARIO 1 - INICIALIZACIÓN DEL COORDINADOR
            //**************************************************************

            iniciarEscenario(
                    1, "INICIALIZACION DEL COORDINADOR");

            // Clase AplicacionConviTEC, método iniciar().
            // Se inicia cada sede utilizando su propia configuración.
            aplicacionHeredia =
                    new AplicacionConviTEC(configHeredia);

            aplicacionHeredia.iniciar();
            herediaIniciada = true;

            aplicacionAlajuela =
                    new AplicacionConviTEC(configAlajuela);

            aplicacionAlajuela.iniciar();
            alajuelaIniciada = true;

            InicializadorSede inicializadorAlajuela =
                    obtenerInicializador(aplicacionAlajuela);

            InicializadorSede inicializadorHeredia =
                    obtenerInicializador(aplicacionHeredia);

            // Clase InicializadorSede, método getCoordinadorReservas().
            // Se obtiene el coordinador creado durante el inicio.
            CoordinadorReservas coordinadorAlajuela =
                    inicializadorAlajuela.getCoordinadorReservas();

            CoordinadorReservas coordinadorHeredia =
                    inicializadorHeredia.getCoordinadorReservas();

            validar("Coordinador de Alajuela inicializado",
                    true, coordinadorAlajuela != null);

            validar("Coordinador de Heredia inicializado",
                    true, coordinadorHeredia != null);

            exigir(coordinadorAlajuela != null
                            && coordinadorHeredia != null,
                    "No se inicializaron los coordinadores.");

            validar("Coordinadores independientes",
                    true,
                    coordinadorAlajuela != coordinadorHeredia);

            validar("Gestor de mensajeria correspondiente a Alajuela",
                    true,
                    coordinadorAlajuela.getGestorMensajeria()
                            == inicializadorAlajuela.getGestorMensajeria());

            validar("Gestor de mensajeria correspondiente a Heredia",
                    true,
                    coordinadorHeredia.getGestorMensajeria()
                            == inicializadorHeredia.getGestorMensajeria());

            validar("Abastecimiento inicializado",
                    true,
                    coordinadorAlajuela.getAbastecimiento() != null);

            validar("Cantidad inicial de asignaciones",
                    0, coordinadorAlajuela.getCantidadAsignaciones());

            validar("Cantidad inicial de reservas en curso",
                    0, coordinadorAlajuela.getAbastecimiento()
                            .getCantidadEnCurso());

            validar("Conexion de Alajuela",
                    true,
                    inicializadorAlajuela.getGestorMensajeria()
                            .estaConectado());

            validar("Conexion de Heredia",
                    true,
                    inicializadorHeredia.getGestorMensajeria()
                            .estaConectado());

            finalizarEscenario(1);


            //**************************************************************
            // ESCENARIO 2 - SINCRONIZACIÓN DEL INVENTARIO REMOTO
            //**************************************************************

            iniciarEscenario(
                    2, "SINCRONIZACION DEL INVENTARIO REMOTO");

            Inventario inventarioAlajuela =
                    inicializadorAlajuela.getSede().getInventario();

            Inventario inventarioHeredia =
                    inicializadorHeredia.getSede().getInventario();

            // Se espera la recepción de los mensajes enviados
            // durante el inicio de las sedes.
            esperarInventarioRemoto(
                    inicializadorAlajuela,
                    CODIGO_HEREDIA, P001, 20);

            validarInventarioRemoto(
                    inicializadorAlajuela,
                    CODIGO_HEREDIA,
                    new int[]{20, 10, 15, 20, 10});

            // Clase InicializadorSede, método sincronizarInventarioGlobal().
            // Se comprueba también la sincronización explícita.
            inicializadorHeredia.sincronizarInventarioGlobal();

            validarInventarioRemoto(
                    inicializadorHeredia,
                    CODIGO_ALAJUELA,
                    new int[]{10, 15, 10, 25, 5});

            finalizarEscenario(2);

            GestorPedidos gestorPedidos =
                    obtenerGestorPedidos(inicializadorAlajuela);


            //**************************************************************
            // ESCENARIO 3 - VALIDACIÓN DE DESTINOS
            //**************************************************************

            iniciarEscenario(
                    3, "VALIDACION DE DESTINOS");

            Pedido pedido1 = crearPedido(
                    "PED-001", "DestinoInexistente",
                    P001, 2, 350000);

            registrarPedido(gestorPedidos, pedido1);

            // Clase CoordinadorReservas, método procesarReserva().
            // Se verifica que el coordinador rechace un destino
            // que no se encuentra disponible en el grafo.
            validar("Rechazo del destino invalido",
                    false,
                    coordinadorAlajuela.procesarReserva(pedido1));

            validar("Estado del pedido PED-001",
                    EstadoPedido.CANCELADO,
                    pedido1.getEstado());

            validar("Estado de la asignacion",
                    EstadoReserva.CANCELADA,
                    coordinadorAlajuela.consultarEstado("PED-001"));

            String motivo =
                    coordinadorAlajuela.consultarMotivo("PED-001");

            validar("Motivo relacionado con el destino",
                    true,
                    motivo != null
                            && motivo.contains("Destino inalcanzable"));

            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P001, 10, 0, 10);

            validarExistencia(
                    "Heredia", inventarioHeredia,
                    P001, 20, 0, 20);

            finalizarEscenario(3);


            //**************************************************************
            // ESCENARIO 4 - RESERVA LOCAL CONFIRMADA
            //**************************************************************

            iniciarEscenario(
                    4, "RESERVA LOCAL CONFIRMADA");

            Pedido pedido2 = crearPedido(
                    "PED-002", "Heredia",
                    P002, 4, 15000);

            registrarPedido(gestorPedidos, pedido2);

            procesarReserva(coordinadorAlajuela, pedido2);

            validar("Estado pendiente de la reserva",
                    EstadoReserva.PENDIENTE,
                    coordinadorAlajuela.consultarEstado("PED-002"));

            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P002, 15, 4, 11);

            // Clase CoordinadorReservas, método confirmarReserva().
            // Se confirma el pedido que dispone de existencias locales.
            coordinadorAlajuela.confirmarReserva("PED-002");

            validar("Estado del pedido confirmado",
                    EstadoPedido.CONFIRMADO,
                    pedido2.getEstado());

            validar("Estado de la reserva confirmada",
                    EstadoReserva.CONFIRMADA,
                    coordinadorAlajuela.consultarEstado("PED-002"));

            validar("Reserva retirada del abastecimiento en curso",
                    false,
                    coordinadorAlajuela.getAbastecimiento()
                            .estaEnCurso("PED-002"));

            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P002, 15, 4, 11);

            validarExistencia(
                    "Heredia", inventarioHeredia,
                    P002, 10, 0, 10);

            finalizarEscenario(4);


            //**************************************************************
            // ESCENARIO 5 - RESERVAS LOCALES Y REMOTAS PENDIENTES
            //**************************************************************

            iniciarEscenario(
                    5, "RESERVAS LOCALES Y REMOTAS PENDIENTES");

            Pedido pedido3 = crearPedido(
                    "PED-003", "Cartago",
                    P001, 18, 350000);

            Pedido pedido4 = crearPedido(
                    "PED-004", "San José",
                    P003, 3, 85000);

            Pedido pedido5 = crearPedido(
                    "PED-005", "Heredia",
                    P005, 6, 95000);

            registrarPedido(gestorPedidos, pedido3);
            registrarPedido(gestorPedidos, pedido4);
            registrarPedido(gestorPedidos, pedido5);

            procesarReserva(coordinadorAlajuela, pedido3);
            procesarReserva(coordinadorAlajuela, pedido4);
            procesarReserva(coordinadorAlajuela, pedido5);

            validarReservaPendiente(coordinadorAlajuela, pedido3);
            validarReservaPendiente(coordinadorAlajuela, pedido4);
            validarReservaPendiente(coordinadorAlajuela, pedido5);

            validar("Cantidad de abastecimientos en curso",
                    3, coordinadorAlajuela.getAbastecimiento()
                            .getCantidadEnCurso());

            // Se comprueba la distribución de las unidades reservadas
            // entre los inventarios de las dos sedes.
            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P001, 10, 10, 0);

            validarExistencia(
                    "Heredia", inventarioHeredia,
                    P001, 20, 8, 12);

            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P003, 10, 3, 7);

            validarExistencia(
                    "Heredia", inventarioHeredia,
                    P003, 15, 0, 15);

            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P005, 5, 5, 0);

            validarExistencia(
                    "Heredia", inventarioHeredia,
                    P005, 10, 1, 9);

            finalizarEscenario(5);


            //**************************************************************
            // ESCENARIO 6 - CIERRE CON RESERVAS PENDIENTES
            //**************************************************************

            iniciarEscenario(
                    6, "CIERRE CON RESERVAS PENDIENTES");

            mostrarInventario("INVENTARIO ANTES DEL CIERRE - ALAJUELA",
                    inventarioAlajuela);

            mostrarInventario("INVENTARIO ANTES DEL CIERRE - HEREDIA",
                    inventarioHeredia);

            // Clase AplicacionConviTEC, método detener().
            // Se ejecuta el cierre real de la aplicación.
            // El método debe cancelar las reservas pendientes
            // antes de cerrar RabbitMQ y guardar los archivos.
            aplicacionAlajuela.detener();
            alajuelaIniciada = false;

            // Se espera la recepción de las solicitudes de liberación
            // enviadas a Heredia mediante RabbitMQ.
            esperarLiberacion(inventarioHeredia, P001, 0);
            esperarLiberacion(inventarioHeredia, P005, 0);

            validarReservaCancelada(coordinadorAlajuela, pedido3);
            validarReservaCancelada(coordinadorAlajuela, pedido4);
            validarReservaCancelada(coordinadorAlajuela, pedido5);

            validar("No existen abastecimientos en curso",
                    0, coordinadorAlajuela.getAbastecimiento()
                            .getCantidadEnCurso());

            validar("RabbitMQ de Alajuela desconectado",
                    false,
                    inicializadorAlajuela.getGestorMensajeria()
                            .estaConectado());

            validar("RabbitMQ de Heredia permanece conectado",
                    true,
                    inicializadorHeredia.getGestorMensajeria()
                            .estaConectado());

            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P001, 10, 0, 10);

            validarExistencia(
                    "Heredia", inventarioHeredia,
                    P001, 20, 0, 20);

            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P003, 10, 0, 10);

            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P005, 5, 0, 5);

            validarExistencia(
                    "Heredia", inventarioHeredia,
                    P005, 10, 0, 10);

            mostrarInventario("INVENTARIO DESPUES DEL CIERRE - ALAJUELA",
                    inventarioAlajuela);

            mostrarInventario("INVENTARIO DESPUES DEL CIERRE - HEREDIA",
                    inventarioHeredia);

            finalizarEscenario(6);


            //**************************************************************
            // ESCENARIO 7 - CONSERVACIÓN DE RESERVAS CONFIRMADAS
            //**************************************************************

            iniciarEscenario(
                    7, "CONSERVACION DE RESERVAS CONFIRMADAS");

            validar("El pedido confirmado conserva su estado",
                    EstadoPedido.CONFIRMADO,
                    pedido2.getEstado());

            validar("La reserva confirmada conserva su estado",
                    EstadoReserva.CONFIRMADA,
                    coordinadorAlajuela.consultarEstado("PED-002"));

            validarExistencia(
                    "Alajuela", inventarioAlajuela,
                    P002, 15, 4, 11);

            validarExistencia(
                    "Heredia", inventarioHeredia,
                    P002, 10, 0, 10);

            validar("Cantidad de ventas antes del reinicio",
                    0, gestorPedidos.getCantidadVentas());

            finalizarEscenario(7);


            //**************************************************************
            // ESCENARIO 8 - REINICIO Y RECUPERACIÓN DE INFORMACIÓN
            //**************************************************************

            iniciarEscenario(
                    8, "REINICIO Y RECUPERACION DE INFORMACION");

            // Clase AplicacionConviTEC, método iniciar().
            // Se crea una nueva instancia utilizando los archivos
            // almacenados durante el cierre anterior.
            aplicacionAlajuela =
                    new AplicacionConviTEC(configAlajuela);

            aplicacionAlajuela.iniciar();
            alajuelaIniciada = true;

            InicializadorSede nuevoInicializador =
                    obtenerInicializador(aplicacionAlajuela);

            CoordinadorReservas nuevoCoordinador =
                    nuevoInicializador.getCoordinadorReservas();

            GestorPedidos nuevoGestor =
                    obtenerGestorPedidos(nuevoInicializador);

            Inventario nuevoInventario =
                    nuevoInicializador.getSede().getInventario();

            validar("Nuevo coordinador inicializado",
                    true, nuevoCoordinador != null);

            exigir(nuevoCoordinador != null,
                    "No se recupero el coordinador.");

            validar("Nueva instancia del coordinador",
                    true,
                    nuevoCoordinador != coordinadorAlajuela);

            validar("No existen abastecimientos pendientes",
                    0,
                    nuevoCoordinador.getAbastecimiento()
                            .getCantidadEnCurso());

            validar("Cantidad de pedidos recuperados",
                    5, nuevoGestor.getCantidadPedidos());

            validarPedidoRecuperado(
                    nuevoGestor, "PED-001",
                    EstadoPedido.CANCELADO);

            validarPedidoRecuperado(
                    nuevoGestor, "PED-002",
                    EstadoPedido.CONFIRMADO);

            validarPedidoRecuperado(
                    nuevoGestor, "PED-003",
                    EstadoPedido.CANCELADO);

            validarPedidoRecuperado(
                    nuevoGestor, "PED-004",
                    EstadoPedido.CANCELADO);

            validarPedidoRecuperado(
                    nuevoGestor, "PED-005",
                    EstadoPedido.CANCELADO);

            validarExistencia(
                    "Alajuela", nuevoInventario,
                    P001, 10, 0, 10);

            validarExistencia(
                    "Alajuela", nuevoInventario,
                    P002, 15, 4, 11);

            validarExistencia(
                    "Alajuela", nuevoInventario,
                    P003, 10, 0, 10);

            validarExistencia(
                    "Alajuela", nuevoInventario,
                    P004, 25, 0, 25);

            validarExistencia(
                    "Alajuela", nuevoInventario,
                    P005, 5, 0, 5);

            validarInventarioRemoto(
                    nuevoInicializador,
                    CODIGO_HEREDIA,
                    new int[]{20, 10, 15, 20, 10});

            validar("Cantidad de ventas recuperadas",
                    0, nuevoGestor.getCantidadVentas());

            validar("Conexion recuperada",
                    true,
                    nuevoInicializador.getGestorMensajeria()
                            .estaConectado());

            finalizarEscenario(8);

        } catch (Exception e) {

            pruebasEjecutadas++;
            pruebasFallidas++;

            System.out.println();
            System.out.println("ERROR DURANTE LA EJECUCION");
            System.out.println(e.getMessage());

            e.printStackTrace();

        } finally {

            // Se cierran las aplicaciones que permanezcan activas.
            if (alajuelaIniciada) {
                cerrarAplicacion(aplicacionAlajuela);
            }

            if (herediaIniciada) {
                cerrarAplicacion(aplicacionHeredia);
            }

            mostrarResumen();
        }

        // Se informa mediante el código de salida
        // si alguna validación no fue exitosa.
        if (pruebasFallidas > 0 || escenariosExitosos != 8) {
            throw new AssertionError(
                    "Existen pruebas fallidas o escenarios incompletos.");
        }
    }


    //**********************************************************************
    // PREPARACIÓN DE LOS DATOS
    //**********************************************************************

    // Permite crear los archivos iniciales de cada sede.
    private static void prepararDatos(
            ConfiguracionSede config, int[] cantidades) {

        Sede sede = new Sede(
                config.getCodigoSede(),
                config.getNombreSede());

        ArbolAVL<Producto> catalogo = new ArbolAVL<>();

        String[] codigos = {P001, P002, P003, P004, P005};

        String[] nombres = {
                "Computadora", "Teclado", "Monitor",
                "Mouse", "Impresora"
        };

        int[] precios = {
                350000, 15000, 85000, 8000, 95000
        };

        for (int i = 0; i < codigos.length; i++) {

            // Clase Producto, constructor Producto().
            // Se crea el producto correspondiente al catálogo.
            Producto producto = new Producto(
                    codigos[i],
                    nombres[i],
                    "Producto de prueba",
                    "Tecnologia",
                    BigDecimal.valueOf(precios[i])
            );

            // Clase ArbolAVL, método insertar().
            validar("Registro en catalogo: " + nombres[i],
                    true, catalogo.insertar(producto));

            // Clase Inventario, método registrarProducto().
            validar("Registro en inventario: " + nombres[i],
                    true,
                    sede.getInventario().registrarProducto(
                            new ExistenciaProducto(
                                    codigos[i], cantidades[i])));
        }

        GestorPedidos gestorPedidos = new GestorPedidos(sede);

        GestorArchivos gestorArchivos = new GestorArchivos(
                config.getRutaDatos(), sede, gestorPedidos);

        // Clase GestorArchivos, métodos guardarCatalogo() y guardarTodo().
        // Se almacenan los datos iniciales de la sede.
        gestorArchivos.guardarCatalogo(catalogo);
        gestorArchivos.guardarTodo();
    }


    //**********************************************************************
    // CREACIÓN Y REGISTRO DE PEDIDOS
    //**********************************************************************

    private static Pedido crearPedido(
            String id, String destino, String codigo,
            int cantidad, int precio) {

        Pedido pedido = new Pedido(id, destino);

        pedido.agregarDetalle(
                new DetallePedido(
                        codigo,
                        cantidad,
                        BigDecimal.valueOf(precio)));

        return pedido;
    }


    private static void registrarPedido(
            GestorPedidos gestor, Pedido pedido) {

        // Clase GestorPedidos, método registrarPedido().
        boolean registrado = gestor.registrarPedido(pedido);

        validar("Registro del pedido " + pedido.getId(),
                true, registrado);

        exigir(registrado,
                "No se pudo registrar " + pedido.getId());
    }


    private static void procesarReserva(
            CoordinadorReservas coordinador, Pedido pedido) {

        // Clase CoordinadorReservas, método procesarReserva().
        boolean resultado = coordinador.procesarReserva(pedido);

        validar("Procesamiento de reserva " + pedido.getId(),
                true, resultado);

        exigir(resultado,
                "No se pudo reservar " + pedido.getId()
                        + ". Motivo: "
                        + coordinador.consultarMotivo(pedido.getId()));
    }


    //**********************************************************************
    // VALIDACIÓN DE RESERVAS
    //**********************************************************************

    private static void validarReservaPendiente(
            CoordinadorReservas coordinador, Pedido pedido) {

        validar("Pedido pendiente: " + pedido.getId(),
                EstadoPedido.PENDIENTE,
                pedido.getEstado());

        validar("Reserva pendiente: " + pedido.getId(),
                EstadoReserva.PENDIENTE,
                coordinador.consultarEstado(pedido.getId()));

        validar("Abastecimiento en curso: " + pedido.getId(),
                true,
                coordinador.getAbastecimiento()
                        .estaEnCurso(pedido.getId()));
    }


    private static void validarReservaCancelada(
            CoordinadorReservas coordinador, Pedido pedido) {

        validar("Pedido cancelado: " + pedido.getId(),
                EstadoPedido.CANCELADO,
                pedido.getEstado());

        validar("Reserva cancelada: " + pedido.getId(),
                EstadoReserva.CANCELADA,
                coordinador.consultarEstado(pedido.getId()));

        validar("Abastecimiento finalizado: " + pedido.getId(),
                false,
                coordinador.getAbastecimiento()
                        .estaEnCurso(pedido.getId()));

        String motivo =
                coordinador.consultarMotivo(pedido.getId());

        validar("Cancelacion relacionada con el cierre",
                true,
                motivo != null
                        && motivo.contains("apagar la sede"));
    }


    private static void validarPedidoRecuperado(
            GestorPedidos gestor, String id,
            EstadoPedido estadoEsperado) {

        Pedido pedido = gestor.buscarPedido(id);

        validar("Existencia del pedido recuperado " + id,
                true, pedido != null);

        validar("Estado recuperado de " + id,
                estadoEsperado,
                pedido == null ? null : pedido.getEstado());
    }


    //**********************************************************************
    // VALIDACIÓN DEL INVENTARIO
    //**********************************************************************

    private static void validarExistencia(
            String sede, Inventario inventario, String codigo,
            int total, int reservadas, int disponibles) {

        validar(sede + " - Total de " + codigo,
                total,
                inventario.consultarCantidadTotal(codigo));

        validar(sede + " - Reservadas de " + codigo,
                reservadas,
                inventario.consultarCantidadReservada(codigo));

        validar(sede + " - Disponibles de " + codigo,
                disponibles,
                inventario.consultarDisponibles(codigo));
    }


    private static void validarInventarioRemoto(
            InicializadorSede inicializador,
            String sedeRemota, int[] cantidades)
            throws InterruptedException {

        String[] codigos = {P001, P002, P003, P004, P005};

        for (int i = 0; i < codigos.length; i++) {

            esperarInventarioRemoto(
                    inicializador,
                    sedeRemota,
                    codigos[i],
                    cantidades[i]);

            // Clase InventarioGlobal, método consultarDisponibles().
            validar("Existencias remotas de " + codigos[i],
                    cantidades[i],
                    inicializador.getInventarioGlobal()
                            .consultarDisponibles(
                                    sedeRemota, codigos[i]));
        }
    }


    //**********************************************************************
    // ESPERA DE MENSAJES DE RABBITMQ
    //**********************************************************************

    // Permite esperar hasta 10 segundos por la actualización remota.
    private static void esperarInventarioRemoto(
            InicializadorSede inicializador,
            String sede, String codigo, int esperado)
            throws InterruptedException {

        for (int i = 0; i < 100; i++) {

            if (inicializador.getInventarioGlobal()
                    .consultarDisponibles(sede, codigo) == esperado) {
                return;
            }

            Thread.sleep(100);
        }
    }


    // Permite esperar hasta 10 segundos por la liberación remota.
    private static void esperarLiberacion(
            Inventario inventario, String codigo, int esperado)
            throws InterruptedException {

        for (int i = 0; i < 100; i++) {

            if (inventario.consultarCantidadReservada(codigo)
                    == esperado) {
                return;
            }

            Thread.sleep(100);
        }
    }


    //**********************************************************************
    // ACCESO A LOS COMPONENTES INTERNOS PARA LAS PRUEBAS
    //**********************************************************************

    // Permite obtener el inicializador real de la aplicación
    // sin modificar las clases de producción.
    private static InicializadorSede obtenerInicializador(
            AplicacionConviTEC aplicacion) throws Exception {

        Field atributo = AplicacionConviTEC.class
                .getDeclaredField("inicializador");

        atributo.setAccessible(true);

        return (InicializadorSede) atributo.get(aplicacion);
    }


    // Permite obtener el gestor de pedidos utilizado por el coordinador.
    private static GestorPedidos obtenerGestorPedidos(
            InicializadorSede inicializador) throws Exception {

        Field atributo = InicializadorSede.class
                .getDeclaredField("gestorPedidos");

        atributo.setAccessible(true);

        return (GestorPedidos) atributo.get(inicializador);
    }


    //**********************************************************************
    // PRESENTACIÓN DEL INVENTARIO
    //**********************************************************************

    private static void mostrarInventario(
            String titulo, Inventario inventario) {

        System.out.println();
        System.out.println("==============================================");
        System.out.println(titulo);
        System.out.println("==============================================");

        String[] codigos = {P001, P002, P003, P004, P005};

        String[] nombres = {
                "Computadora", "Teclado", "Monitor",
                "Mouse", "Impresora"
        };

        for (int i = 0; i < codigos.length; i++) {

            System.out.println("Producto: " + nombres[i]);

            System.out.println("Cantidad total: "
                    + inventario.consultarCantidadTotal(codigos[i]));

            System.out.println("Cantidad reservada: "
                    + inventario.consultarCantidadReservada(codigos[i]));

            System.out.println("Cantidad disponible: "
                    + inventario.consultarDisponibles(codigos[i]));

            System.out.println("----------------------------------------------");
        }
    }


    //**********************************************************************
    // CONTROL DE RESULTADOS
    //**********************************************************************

    private static void validar(
            String descripcion, Object esperado, Object obtenido) {

        pruebasEjecutadas++;

        boolean resultado = esperado == null
                ? obtenido == null
                : esperado.equals(obtenido);

        System.out.println();
        System.out.println("PRUEBA " + pruebasEjecutadas
                + ": " + descripcion);

        System.out.println("Resultado esperado: " + esperado);
        System.out.println("Resultado obtenido: " + obtenido);

        if (resultado) {

            pruebasExitosas++;
            System.out.println("Estado: EXITOSA");

        } else {

            pruebasFallidas++;
            System.out.println("Estado: FALLIDA");
        }
    }


    // Detiene la ejecución cuando no se cumple una condición
    // indispensable para continuar con las siguientes pruebas.
    private static void exigir(
            boolean condicion, String mensaje) {

        if (!condicion) {
            throw new IllegalStateException(mensaje);
        }
    }


    private static void iniciarEscenario(
            int numero, String descripcion) {

        escenariosEjecutados++;
        fallosIniciales = pruebasFallidas;

        System.out.println();
        System.out.println("==============================================");
        System.out.println("ESCENARIO " + numero + " - " + descripcion);
        System.out.println("==============================================");
    }


    private static void finalizarEscenario(int numero) {

        boolean exitoso = pruebasFallidas == fallosIniciales;

        if (exitoso) {
            escenariosExitosos++;
        }

        System.out.println();
        System.out.println("==============================================");

        System.out.println("RESULTADO DEL ESCENARIO " + numero
                + ": " + (exitoso ? "EXITOSO" : "FALLIDO"));

        System.out.println("==============================================");
    }


    private static void cerrarAplicacion(
            AplicacionConviTEC aplicacion) {

        try {

            aplicacion.detener();

        } catch (RuntimeException e) {

            validar("Cierre final de la aplicacion",
                    "Sin errores", e.getMessage());
        }
    }


    //**********************************************************************
    // RESUMEN FINAL
    //**********************************************************************

    private static void mostrarResumen() {

        System.out.println();
        System.out.println("==============================================");
        System.out.println("RESUMEN FINAL DE LAS PRUEBAS");
        System.out.println("==============================================");

        System.out.println("Escenarios previstos: 8");
        System.out.println("Escenarios ejecutados: "
                + escenariosEjecutados);

        System.out.println("Escenarios exitosos: "
                + escenariosExitosos);

        System.out.println("Escenarios no exitosos o incompletos: "
                + (escenariosEjecutados - escenariosExitosos));

        System.out.println("Escenarios no ejecutados: "
                + (8 - escenariosEjecutados));

        System.out.println("Validaciones ejecutadas: "
                + pruebasEjecutadas);

        System.out.println("Validaciones exitosas: "
                + pruebasExitosas);

        System.out.println("Validaciones fallidas: "
                + pruebasFallidas);

        double porcentaje = pruebasEjecutadas == 0
                ? 0
                : pruebasExitosas * 100.0 / pruebasEjecutadas;

        System.out.printf("Porcentaje de exito: %.2f%%%n",
                porcentaje);

        System.out.println("==============================================");
    }
}