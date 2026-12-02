package convitec.web;

// Permite utilizar el arbol AVL desarrollado en el proyecto.
import convitec.estructuras.ArbolAVL;

// Permite utilizar la lista enlazada desarrollada en el proyecto.
import convitec.estructuras.ListaEnlazada;

// Permite consultar el inventario local.
import convitec.inventario.Inventario;

// Permite registrar las existencias de los productos.
import convitec.inventario.ExistenciaProducto;

// Permite consultar el inventario global.
import convitec.inventario.InventarioGlobal;

// Permite utilizar la mensajeria entre sedes.
import convitec.mensajeria.GestorMensajeria;

// Permite procesar mensajes de inventario.
import convitec.mensajeria.MensajeInventario;

// Permite crear las sedes.
import convitec.modelo.Sede;

// Permite crear los productos.
import convitec.modelo.Producto;

// Permite crear los pedidos.
import convitec.modelo.Pedido;

// Permite agregar productos a los pedidos.
import convitec.modelo.DetallePedido;

// Permite verificar los estados de los pedidos.
import convitec.modelo.EstadoPedido;

// Permite consultar las ventas.
import convitec.modelo.Venta;

// Permite administrar los pedidos.
import convitec.pedidos.GestorPedidos;

// Permite consultar las ventas realizadas.
import convitec.ventas.GestorVentas;

// Permite consultar las estadisticas de ventas.
import convitec.ventas.EstadisticasVentas;

// Permite establecer las conexiones entre destinos.
import convitec.rutas.GrafoDistribucion;

// Permite planificar las entregas.
import convitec.rutas.PlanificadorEntregas;

// Permite consultar las entregas.
import convitec.rutas.Entrega;

// Permite representar los montos monetarios.
import java.math.BigDecimal;

// Permite establecer una hora fija para las pruebas.
import java.time.Clock;

// Permite establecer la fecha y hora.
import java.time.LocalDateTime;

// Permite utilizar la zona horaria de Costa Rica.
import java.time.ZoneId;

// Permite establecer la hora de salida de una entrega.
import java.time.LocalTime;


// Clase encargada de verificar el funcionamiento de ServicioWeb,
// utilizando las clases desarrolladas por los integrantes,
// para comprobar la integracion de sus funcionalidades.
public class PruebaServicioWeb {

    private static int pruebas = 0;
    private static int pruebasSuperadas = 0;
    private static int verificaciones = 0;
    private static int verificacionesCorrectas = 0;
    private static int errores = 0;
    private static int erroresIniciales = 0;

    private static Sede sedeLocal;
    private static ArbolAVL<Producto> catalogo;
    private static InventarioGlobal inventarioGlobal;
    private static GestorMensajeria mensajeria;
    private static GestorPedidos gestorPedidos;
    private static GestorVentas gestorVentas;
    private static EstadisticasVentas estadisticasVentas;
    private static GrafoDistribucion grafo;
    private static PlanificadorEntregas planificador;
    private static ServicioWeb servicioWeb;


    //**********************************************************************
    // METODO PRINCIPAL
    //**********************************************************************

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("PRUEBAS DE INTEGRACION DE SERVICIO WEB");
        System.out.println("========================================");

        prueba01();
        prueba02();
        prueba03();
        prueba04();
        prueba05();
        prueba06();
        prueba07();
        prueba08();
        prueba09();
        prueba10();

        prueba11();
        prueba12();
        prueba13();
        prueba14();
        prueba15();
        prueba16();
        prueba17();
        prueba18();
        prueba19();
        prueba20();

        prueba21();
        prueba22();
        prueba23();
        prueba24();
        prueba25();
        prueba26();
        prueba27();
        prueba28();
        prueba29();
        prueba30();

        mostrarResumen();

        if (errores > 0) {

            throw new AssertionError(
                    "Existen pruebas que no fueron superadas");
        }
    }


    //**********************************************************************
    // METODO PREPARAR DATOS
    //**********************************************************************

    // Inicializa los objetos utilizados en cada prueba,
    // evitando que una prueba modifique los datos
    // utilizados por las siguientes.
    private static void prepararDatos(int hora, int minuto) {

        // Clase Sede, constructor.
        sedeLocal = new Sede("ALA", "Alajuela");

        // Clase ArbolAVL, constructor.
        catalogo = new ArbolAVL<>();

        registrarProducto(
                "P001", "Computadora", "200000", 20);

        registrarProducto(
                "P002", "Teclado", "20000", 15);

        registrarProducto(
                "P003", "Monitor", "100000", 10);

        registrarProducto(
                "P004", "Mouse", "10000", 25);

        registrarProducto(
                "P005", "Impresora", "90000", 5);

        // Clase GestorMensajeria, constructor.
        mensajeria = new GestorMensajeria("ALA");

        // Clase InventarioGlobal, constructor.
        inventarioGlobal = new InventarioGlobal(
                sedeLocal, mensajeria);

        // Registra las replicas de las otras sedes.
        inventarioGlobal.registrarSede(
                new Sede("SJO", "San Jose"));

        inventarioGlobal.registrarSede(
                new Sede("LIM", "Limon"));

        inventarioGlobal.registrarSede(
                new Sede("LIB", "Liberia"));

        // Registra la disponibilidad de las sedes remotas,
        // utilizando los mensajes de sincronizacion.
        registrarDisponibilidadRemota("SJO", "P001", 10);
        registrarDisponibilidadRemota("LIM", "P001", 15);
        registrarDisponibilidadRemota("LIB", "P001", 5);

        registrarDisponibilidadRemota("SJO", "P002", 20);
        registrarDisponibilidadRemota("LIM", "P002", 10);
        registrarDisponibilidadRemota("LIB", "P002", 5);

        // Clase GestorPedidos, constructor.
        gestorPedidos = new GestorPedidos(sedeLocal);

        // Clase GestorVentas, constructor.
        gestorVentas = new GestorVentas(gestorPedidos);

        // Clase EstadisticasVentas, constructor.
        estadisticasVentas = new EstadisticasVentas(
                gestorVentas, catalogo, gestorPedidos);

        // Clase GrafoDistribucion, constructor.
        grafo = new GrafoDistribucion();

        grafo.agregarVertice("Alajuela");
        grafo.agregarVertice("San Jose");
        grafo.agregarVertice("Heredia");
        grafo.agregarVertice("Cartago");
        grafo.agregarVertice("Guapiles");
        grafo.agregarVertice("Siquirres");
        grafo.agregarVertice("Limon");
        grafo.agregarVertice("Liberia");
        grafo.agregarVertice("Canas");

        conectarDestinos("Alajuela", "San Jose", 35);
        conectarDestinos("Alajuela", "Heredia", 20);
        conectarDestinos("San Jose", "Heredia", 20);
        conectarDestinos("San Jose", "Cartago", 45);
        conectarDestinos("San Jose", "Guapiles", 70);
        conectarDestinos("Guapiles", "Siquirres", 55);
        conectarDestinos("Siquirres", "Limon", 65);

        // Registra dos destinos sin conexion con Alajuela.
        conectarDestinos("Liberia", "Canas", 65);

        // Establece una hora fija para ejecutar las pruebas,
        // sin depender de la hora actual de la computadora.
        ZoneId zona = ZoneId.of("America/Costa_Rica");

        LocalDateTime fechaHora = LocalDateTime.of(
                2026, 11, 28, hora, minuto);

        Clock reloj = Clock.fixed(
                fechaHora.atZone(zona).toInstant(), zona);

        // Clase PlanificadorEntregas, constructor.
        planificador = new PlanificadorEntregas(
                grafo, gestorPedidos, "Alajuela", reloj);

        // Clase ServicioWeb, constructor.
        servicioWeb = new ServicioWeb(
                sedeLocal,
                catalogo,
                inventarioGlobal,
                gestorPedidos,
                gestorVentas,
                estadisticasVentas,
                planificador);
    }


    //**********************************************************************
    // METODO REGISTRAR PRODUCTO
    //**********************************************************************

    // Registra un producto en el catalogo y en el inventario.
    private static void registrarProducto(
            String codigo,
            String nombre,
            String precio,
            int cantidad) {

        // Clase Producto, constructor.
        Producto producto = new Producto(
                codigo,
                nombre,
                "Producto de tecnologia",
                "Tecnologia",
                new BigDecimal(precio));

        // Clase ArbolAVL, metodo insertar().
        catalogo.insertar(producto);

        // Clase ExistenciaProducto, constructor.
        ExistenciaProducto existencia =
                new ExistenciaProducto(codigo, cantidad);

        // Clase Inventario, metodo registrarProducto().
        sedeLocal.getInventario().registrarProducto(existencia);
    }


    //**********************************************************************
    // METODO REGISTRAR DISPONIBILIDAD REMOTA
    //**********************************************************************

    // Registra la disponibilidad de una sede remota,
    // mediante los mensajes de sincronizacion existentes.
    private static void registrarDisponibilidadRemota(
            String sede, String producto, int cantidad) {

        // Clase MensajeInventario, constructor.
        MensajeInventario mensaje = new MensajeInventario(
                MensajeInventario.TipoMensaje.SINCRONIZACION,
                sede,
                sedeLocal.getCodigo(),
                producto,
                cantidad,
                "");

        // Clase GestorMensajeria, metodo procesarMensaje().
        mensajeria.procesarMensaje(mensaje);
    }


    //**********************************************************************
    // METODO CONECTAR DESTINOS
    //**********************************************************************

    // Registra las conexiones y tiempos entre los destinos.
    private static void conectarDestinos(
            String origen, String destino, int tiempo) {

        // Clase GrafoDistribucion, metodo buscarIndiceVertice().
        int indiceOrigen = grafo.buscarIndiceVertice(origen);
        int indiceDestino = grafo.buscarIndiceVertice(destino);

        // Clase GrafoDistribucion, metodo agregarConexion().
        grafo.agregarConexion(
                indiceOrigen, indiceDestino, tiempo);
    }


    //**********************************************************************
    // METODO CREAR PEDIDO
    //**********************************************************************

    // Crea un pedido utilizando el precio existente en el catalogo.
    private static Pedido crearPedido(
            String id, String destino, String codigo, int cantidad) {

        // Clase Pedido, constructor.
        Pedido pedido = new Pedido(id, destino);

        // Clase ArbolAVL, metodo buscar().
        Producto producto = catalogo.buscar(codigo);

        // Clase DetallePedido, constructor.
        DetallePedido detalle = new DetallePedido(
                codigo, cantidad, producto.getPrecio());

        // Clase Pedido, metodo agregarDetalle().
        pedido.agregarDetalle(detalle);

        return pedido;
    }


    //**********************************************************************
    // METODO INICIAR PRUEBA
    //**********************************************************************

    private static void iniciarPrueba(String titulo) {

        pruebas++;
        erroresIniciales = errores;

        System.out.println();
        System.out.println("========================================");
        System.out.println("PRUEBA " + pruebas + ": " + titulo);
        System.out.println("========================================");
    }


    //**********************************************************************
    // METODO VERIFICAR RESULTADO
    //**********************************************************************

    // Compara el resultado esperado con el resultado obtenido.
    private static void verificar(
            String descripcion, Object esperado, Object obtenido) {

        verificaciones++;

        boolean correcto;

        if (esperado == null) {

            correcto = obtenido == null;

        } else {

            correcto = esperado.equals(obtenido);
        }

        System.out.println();
        System.out.println("Validacion: " + descripcion);
        System.out.println("Esperado: " + esperado);
        System.out.println("Obtenido: " + obtenido);

        if (correcto) {

            verificacionesCorrectas++;
            System.out.println("Resultado: CORRECTO");

        } else {

            errores++;
            System.out.println("Resultado: INCORRECTO");
        }
    }


    //**********************************************************************
    // METODO VERIFICAR CONTENIDO
    //**********************************************************************

    // Verifica que la respuesta contenga la informacion esperada.
    private static void verificarContenido(
            String descripcion, String esperado, String respuesta) {

        verificar(
                descripcion,
                true,
                respuesta != null && respuesta.contains(esperado));
    }


    //**********************************************************************
    // METODO FINALIZAR PRUEBA
    //**********************************************************************

    private static void finalizarPrueba() {

        System.out.println();

        if (errores == erroresIniciales) {

            pruebasSuperadas++;

            System.out.println(
                    "RESULTADO DE LA PRUEBA: SUPERADA");

        } else {

            System.out.println(
                    "RESULTADO DE LA PRUEBA: NO SUPERADA");
        }
    }


    //**********************************************************************
    // PRUEBA 1 - CREACION DEL SERVICIO WEB
    //**********************************************************************

    private static void prueba01() {

        iniciarPrueba("CREACION DEL SERVICIO WEB");

        prepararDatos(10, 0);

        verificar("Servicio web creado",
                true, servicioWeb != null);

        verificar("Cantidad de productos",
                5, sedeLocal.getInventario().getCantidadProductos());

        verificar("Cantidad de sedes",
                4, inventarioGlobal.getCantidadSedes());

        verificar("Cantidad inicial de pedidos",
                0, gestorPedidos.getCantidadPedidos());

        verificar("Cantidad inicial de ventas",
                0, gestorVentas.getCantidadVentas());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 2 - CONSTRUCTOR CON VALORES NULOS
    //**********************************************************************

    private static void prueba02() {

        iniciarPrueba("CONSTRUCTOR CON VALORES NULOS");

        prepararDatos(10, 0);

        // Verifica los siete parametros del constructor.
        for (int i = 0; i < 7; i++) {

            boolean excepcion = false;

            try {

                new ServicioWeb(
                        i == 0 ? null : sedeLocal,
                        i == 1 ? null : catalogo,
                        i == 2 ? null : inventarioGlobal,
                        i == 3 ? null : gestorPedidos,
                        i == 4 ? null : gestorVentas,
                        i == 5 ? null : estadisticasVentas,
                        i == 6 ? null : planificador);

            } catch (IllegalArgumentException e) {

                excepcion = true;

                System.out.println(
                        "Mensaje obtenido: " + e.getMessage());
            }

            verificar("Rechazo del parametro nulo " + (i + 1),
                    true, excepcion);
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 3 - CONSTRUCTOR CON SEDES DIFERENTES
    //**********************************************************************

    private static void prueba03() {

        iniciarPrueba("CONSTRUCTOR CON SEDES DIFERENTES");

        prepararDatos(10, 0);

        Sede otraSede = new Sede("SJO", "San Jose");

        GestorPedidos otrosPedidos =
                new GestorPedidos(otraSede);

        GestorVentas otrasVentas =
                new GestorVentas(otrosPedidos);

        GestorMensajeria otrosMensajes =
                new GestorMensajeria("SJO");

        InventarioGlobal otroInventario =
                new InventarioGlobal(otraSede, otrosMensajes);

        boolean rechazoPedidos = false;
        boolean rechazoVentas = false;
        boolean rechazoInventario = false;

        try {

            new ServicioWeb(
                    sedeLocal, catalogo, inventarioGlobal,
                    otrosPedidos, gestorVentas,
                    estadisticasVentas, planificador);

        } catch (IllegalArgumentException e) {

            rechazoPedidos = true;
            System.out.println(e.getMessage());
        }

        try {

            new ServicioWeb(
                    sedeLocal, catalogo, inventarioGlobal,
                    gestorPedidos, otrasVentas,
                    estadisticasVentas, planificador);

        } catch (IllegalArgumentException e) {

            rechazoVentas = true;
            System.out.println(e.getMessage());
        }

        try {

            new ServicioWeb(
                    sedeLocal, catalogo, otroInventario,
                    gestorPedidos, gestorVentas,
                    estadisticasVentas, planificador);

        } catch (IllegalArgumentException e) {

            rechazoInventario = true;
            System.out.println(e.getMessage());
        }

        verificar("Rechazo de pedidos de otra sede",
                true, rechazoPedidos);

        verificar("Rechazo de ventas de otra sede",
                true, rechazoVentas);

        verificar("Rechazo de inventario de otra sede",
                true, rechazoInventario);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 4 - CONSULTAR INVENTARIO LOCAL
    //**********************************************************************

    private static void prueba04() {

        iniciarPrueba("CONSULTAR INVENTARIO LOCAL");

        prepararDatos(10, 0);

        String respuesta = servicioWeb.consultarInventario();

        System.out.println(respuesta);

        String[] productos = {
                "Computadora",
                "Teclado",
                "Monitor",
                "Mouse",
                "Impresora"
        };

        for (int i = 0; i < productos.length; i++) {

            verificarContenido(
                    "Producto incluido: " + productos[i],
                    productos[i], respuesta);
        }

        verificarContenido("Sede local",
                "Alajuela", respuesta);

        verificar("Computadoras disponibles",
                20, sedeLocal.getInventario()
                        .consultarDisponibles("P001"));

        verificar("Teclados disponibles",
                15, sedeLocal.getInventario()
                        .consultarDisponibles("P002"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 5 - CONSULTAR INVENTARIO VACIO
    //**********************************************************************

    private static void prueba05() {

        iniciarPrueba("CONSULTAR INVENTARIO VACIO");

        prepararDatos(10, 0);

        Sede sedeVacia = new Sede("VAC", "Sede vacia");

        ArbolAVL<Producto> catalogoVacio = new ArbolAVL<>();

        GestorMensajeria mensajes =
                new GestorMensajeria("VAC");

        InventarioGlobal inventarioVacio =
                new InventarioGlobal(sedeVacia, mensajes);

        GestorPedidos pedidosVacios =
                new GestorPedidos(sedeVacia);

        GestorVentas ventasVacias =
                new GestorVentas(pedidosVacios);

        EstadisticasVentas estadisticasVacias =
                new EstadisticasVentas(
                        ventasVacias, catalogoVacio, pedidosVacios);

        PlanificadorEntregas rutasVacias =
                new PlanificadorEntregas(
                        grafo, pedidosVacios, "Alajuela");

        ServicioWeb servicioVacio = new ServicioWeb(
                sedeVacia, catalogoVacio, inventarioVacio,
                pedidosVacios, ventasVacias,
                estadisticasVacias, rutasVacias);

        String respuesta = servicioVacio.consultarInventario();

        System.out.println(respuesta);

        verificar("Cantidad de productos",
                0, sedeVacia.getInventario().getCantidadProductos());

        verificar("Inventario no contiene computadoras",
                false, respuesta.contains("Computadora"));

        verificar("Catalogo vacio",
                true, catalogoVacio.estaVacio());

        System.out.println(
                servicioVacio.consultarCatalogoGlobal());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 6 - CONSULTAR CATALOGO GLOBAL
    //**********************************************************************

    private static void prueba06() {

        iniciarPrueba("CONSULTAR CATALOGO GLOBAL");

        prepararDatos(10, 0);

        String respuesta =
                servicioWeb.consultarCatalogoGlobal();

        System.out.println(respuesta);

        verificarContenido("Computadora incluida",
                "Computadora", respuesta);

        verificar("Disponibilidad Alajuela",
                20, inventarioGlobal.consultarDisponibles(
                        "ALA", "P001"));

        verificar("Disponibilidad San Jose",
                10, inventarioGlobal.consultarDisponibles(
                        "SJO", "P001"));

        verificar("Disponibilidad Limon",
                15, inventarioGlobal.consultarDisponibles(
                        "LIM", "P001"));

        verificar("Disponibilidad Liberia",
                5, inventarioGlobal.consultarDisponibles(
                        "LIB", "P001"));

        verificar("Disponibilidad global de computadoras",
                50, inventarioGlobal.consultarDisponiblesGlobal(
                        "P001"));

        verificar("Disponibilidad global de teclados",
                50, inventarioGlobal.consultarDisponiblesGlobal(
                        "P002"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 7 - AGREGAR UNIDADES
    //**********************************************************************

    private static void prueba07() {

        iniciarPrueba("AGREGAR UNIDADES");

        prepararDatos(10, 0);

        Inventario inventario = sedeLocal.getInventario();

        verificar("Cantidad inicial",
                20, inventario.consultarCantidadTotal("P001"));

        String respuesta =
                servicioWeb.agregarUnidades("P001", 10);

        System.out.println(respuesta);

        verificar("Cantidad total actualizada",
                30, inventario.consultarCantidadTotal("P001"));

        verificar("Cantidad disponible actualizada",
                30, inventario.consultarDisponibles("P001"));

        verificar("Disponibilidad global actualizada",
                60, inventarioGlobal.consultarDisponiblesGlobal(
                        "P001"));

        verificar("Inventario de San Jose sin modificaciones",
                10, inventarioGlobal.consultarDisponibles(
                        "SJO", "P001"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 8 - CANTIDADES INVALIDAS
    //**********************************************************************

    private static void prueba08() {

        iniciarPrueba("CANTIDADES INVALIDAS");

        prepararDatos(10, 0);

        int[] cantidades = {
                0, -1, -100, Integer.MIN_VALUE
        };

        for (int i = 0; i < cantidades.length; i++) {

            String respuesta = servicioWeb.agregarUnidades(
                    "P001", cantidades[i]);

            System.out.println(respuesta);

            verificarContenido(
                    "Rechazo de cantidad " + cantidades[i],
                    "ERROR:", respuesta);

            verificar("Inventario sin modificaciones",
                    20, sedeLocal.getInventario()
                            .consultarCantidadTotal("P001"));
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 9 - CODIGOS INVALIDOS
    //**********************************************************************

    private static void prueba09() {

        iniciarPrueba("CODIGOS INVALIDOS");

        prepararDatos(10, 0);

        String[] codigos = {
                null, "", "   ", "\t", "P999"
        };

        for (int i = 0; i < codigos.length; i++) {

            String respuesta =
                    servicioWeb.agregarUnidades(codigos[i], 10);

            System.out.println(respuesta);

            verificarContenido(
                    "Rechazo del codigo " + codigos[i],
                    "ERROR:", respuesta);
        }

        verificar("Cantidad de productos sin modificaciones",
                5, sedeLocal.getInventario().getCantidadProductos());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 10 - PRODUCTO SIN EXISTENCIAS REGISTRADAS
    //**********************************************************************

    private static void prueba10() {

        iniciarPrueba("PRODUCTO SIN EXISTENCIAS REGISTRADAS");

        prepararDatos(10, 0);

        Producto producto = new Producto(
                "P006", "Archivador",
                "Archivador de documentos",
                "Oficina", new BigDecimal("5000"));

        catalogo.insertar(producto);

        String respuesta =
                servicioWeb.agregarUnidades("P006", 10);

        System.out.println(respuesta);

        verificarContenido("Rechazo de la operacion",
                "ERROR:", respuesta);

        verificar("Producto existente en el catalogo",
                true, catalogo.buscar("P006") != null);

        verificar("Producto no registrado en inventario",
                false, sedeLocal.getInventario()
                        .contieneProducto("P006"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 11 - LIMITE MAXIMO DE UNIDADES
    //**********************************************************************

    private static void prueba11() {

        iniciarPrueba("LIMITE MAXIMO DE UNIDADES");

        prepararDatos(10, 0);

        String respuesta = servicioWeb.agregarUnidades(
                "P005", Integer.MAX_VALUE - 5);

        System.out.println(respuesta);

        verificar("Cantidad maxima permitida",
                Integer.MAX_VALUE,
                sedeLocal.getInventario()
                        .consultarCantidadTotal("P005"));

        String respuestaError =
                servicioWeb.agregarUnidades("P005", 1);

        System.out.println(respuestaError);

        verificarContenido("Rechazo del desbordamiento",
                "ERROR:", respuestaError);

        verificar("Cantidad maxima sin modificaciones",
                Integer.MAX_VALUE,
                sedeLocal.getInventario()
                        .consultarCantidadTotal("P005"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 12 - REGISTRAR PEDIDO VALIDO
    //**********************************************************************

    private static void prueba12() {

        iniciarPrueba("REGISTRAR PEDIDO VALIDO");

        prepararDatos(10, 0);

        Pedido pedido = crearPedido(
                "ALA-001", "Heredia", "P001", 3);

        String respuesta = servicioWeb.registrarPedido(pedido);

        System.out.println(respuesta);

        verificar("Estado del pedido",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        verificar("Cantidad de pedidos",
                1, gestorPedidos.getCantidadPedidos());

        verificar("Referencia del pedido original",
                true, gestorPedidos.buscarPedido("ALA-001") == pedido);

        verificar("Cantidad reservada",
                3, sedeLocal.getInventario()
                        .consultarCantidadReservada("P001"));

        verificar("Cantidad disponible",
                17, sedeLocal.getInventario()
                        .consultarDisponibles("P001"));

        verificar("Cantidad total",
                20, sedeLocal.getInventario()
                        .consultarCantidadTotal("P001"));

        verificar("Ventas antes de la entrega",
                0, gestorVentas.getCantidadVentas());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 13 - PEDIDO CON VARIOS PRODUCTOS
    //**********************************************************************

    private static void prueba13() {

        iniciarPrueba("PEDIDO CON VARIOS PRODUCTOS");

        prepararDatos(10, 0);

        Pedido pedido = crearPedido(
                "ALA-002", "San Jose", "P001", 2);

        pedido.agregarDetalle(new DetallePedido(
                "P002", 3, new BigDecimal("20000")));

        pedido.agregarDetalle(new DetallePedido(
                "P004", 5, new BigDecimal("10000")));

        System.out.println(
                servicioWeb.registrarPedido(pedido));

        verificar("Estado del pedido",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        verificar("Cantidad de detalles",
                3, pedido.getCantidadDetalles());

        verificar("Monto total del pedido",
                0, new BigDecimal("510000")
                        .compareTo(pedido.getTotal()));

        verificar("Computadoras reservadas",
                2, sedeLocal.getInventario()
                        .consultarCantidadReservada("P001"));

        verificar("Teclados reservados",
                3, sedeLocal.getInventario()
                        .consultarCantidadReservada("P002"));

        verificar("Mouse reservados",
                5, sedeLocal.getInventario()
                        .consultarCantidadReservada("P004"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 14 - PEDIDO NULO
    //**********************************************************************

    private static void prueba14() {

        iniciarPrueba("PEDIDO NULO");

        prepararDatos(10, 0);

        String respuesta = servicioWeb.registrarPedido(null);

        System.out.println(respuesta);

        verificarContenido("Rechazo del pedido nulo",
                "ERROR:", respuesta);

        verificar("Cantidad de pedidos",
                0, gestorPedidos.getCantidadPedidos());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 15 - PEDIDO SIN PRODUCTOS
    //**********************************************************************

    private static void prueba15() {

        iniciarPrueba("PEDIDO SIN PRODUCTOS");

        prepararDatos(10, 0);

        Pedido pedido = new Pedido("ALA-003", "Heredia");

        String respuesta = servicioWeb.registrarPedido(pedido);

        System.out.println(respuesta);

        verificarContenido("Rechazo del pedido vacio",
                "ERROR:", respuesta);

        verificar("Cantidad de pedidos registrados",
                0, gestorPedidos.getCantidadPedidos());

        verificar("Cantidad de ventas",
                0, gestorVentas.getCantidadVentas());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 16 - PRODUCTO INEXISTENTE
    //**********************************************************************

    private static void prueba16() {

        iniciarPrueba("PEDIDO CON PRODUCTO INEXISTENTE");

        prepararDatos(10, 0);

        Pedido pedido = new Pedido("ALA-004", "Heredia");

        pedido.agregarDetalle(new DetallePedido(
                "P999", 2, new BigDecimal("10000")));

        String respuesta = servicioWeb.registrarPedido(pedido);

        System.out.println(respuesta);

        verificarContenido("Rechazo del producto inexistente",
                "ERROR:", respuesta);

        verificar("Cantidad de pedidos registrados",
                0, gestorPedidos.getCantidadPedidos());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 17 - PRECIO INCORRECTO
    //**********************************************************************

    private static void prueba17() {

        iniciarPrueba("PEDIDO CON PRECIO INCORRECTO");

        prepararDatos(10, 0);

        Pedido pedido = new Pedido("ALA-005", "Heredia");

        pedido.agregarDetalle(new DetallePedido(
                "P001", 2, new BigDecimal("100")));

        String respuesta = servicioWeb.registrarPedido(pedido);

        System.out.println(respuesta);

        verificarContenido("Rechazo del precio incorrecto",
                "ERROR:", respuesta);

        verificar("Cantidad de pedidos",
                0, gestorPedidos.getCantidadPedidos());

        verificar("Cantidad reservada",
                0, sedeLocal.getInventario()
                        .consultarCantidadReservada("P001"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 18 - ESTADO INCORRECTO DEL PEDIDO
    //**********************************************************************

    private static void prueba18() {

        iniciarPrueba("ESTADO INCORRECTO DEL PEDIDO");

        prepararDatos(10, 0);

        Pedido pedido = crearPedido(
                "ALA-006", "Heredia", "P001", 2);

        servicioWeb.registrarPedido(pedido);

        String respuesta = servicioWeb.registrarPedido(pedido);

        System.out.println(respuesta);

        verificarContenido("Rechazo del pedido confirmado",
                "ERROR:", respuesta);

        verificar("Estado original conservado",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        verificar("Cantidad de pedidos",
                1, gestorPedidos.getCantidadPedidos());

        verificar("Reservas sin duplicar",
                2, sedeLocal.getInventario()
                        .consultarCantidadReservada("P001"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 19 - IDENTIFICADOR DUPLICADO
    //**********************************************************************

    private static void prueba19() {

        iniciarPrueba("IDENTIFICADOR DUPLICADO");

        prepararDatos(10, 0);

        Pedido primero = crearPedido(
                "ALA-007", "Heredia", "P001", 3);

        Pedido segundo = crearPedido(
                "ALA-007", "San Jose", "P002", 5);

        servicioWeb.registrarPedido(primero);

        String respuesta = servicioWeb.registrarPedido(segundo);

        System.out.println(respuesta);

        verificarContenido("Rechazo del identificador duplicado",
                "ERROR:", respuesta);

        verificar("Cantidad de pedidos",
                1, gestorPedidos.getCantidadPedidos());

        verificar("Pedido original conservado",
                true, gestorPedidos.buscarPedido("ALA-007") == primero);

        verificar("Teclados sin reservas",
                0, sedeLocal.getInventario()
                        .consultarCantidadReservada("P002"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 20 - RESERVAS INSUFICIENTES
    //**********************************************************************

    private static void prueba20() {

        iniciarPrueba("RESERVAS INSUFICIENTES");

        prepararDatos(10, 0);

        Pedido primero = crearPedido(
                "ALA-008", "Heredia", "P001", 8);

        Pedido segundo = crearPedido(
                "ALA-009", "San Jose", "P001", 7);

        Pedido tercero = crearPedido(
                "ALA-010", "Cartago", "P001", 6);

        System.out.println(servicioWeb.registrarPedido(primero));
        System.out.println(servicioWeb.registrarPedido(segundo));
        System.out.println(servicioWeb.registrarPedido(tercero));

        verificar("Primer pedido confirmado",
                EstadoPedido.CONFIRMADO, primero.getEstado());

        verificar("Segundo pedido confirmado",
                EstadoPedido.CONFIRMADO, segundo.getEstado());

        // Comprueba el comportamiento actual de ServicioWeb.
        verificar("Tercer pedido pendiente",
                EstadoPedido.PENDIENTE, tercero.getEstado());

        verificar("Cantidad reservada",
                15, sedeLocal.getInventario()
                        .consultarCantidadReservada("P001"));

        verificar("Cantidad disponible",
                5, sedeLocal.getInventario()
                        .consultarDisponibles("P001"));

        verificar("Cantidad de ventas",
                0, gestorVentas.getCantidadVentas());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 21 - LIBERACION DE RESERVAS PARCIALES
    //**********************************************************************

    private static void prueba21() {

        iniciarPrueba("LIBERACION DE RESERVAS PARCIALES");

        prepararDatos(10, 0);

        Pedido pedido = crearPedido(
                "ALA-011", "Heredia", "P001", 3);

        pedido.agregarDetalle(new DetallePedido(
                "P005", 6, new BigDecimal("90000")));

        System.out.println(
                servicioWeb.registrarPedido(pedido));

        verificar("Pedido sin confirmacion",
                EstadoPedido.PENDIENTE, pedido.getEstado());

        verificar("Computadoras reservadas",
                0, sedeLocal.getInventario()
                        .consultarCantidadReservada("P001"));

        verificar("Impresoras reservadas",
                0, sedeLocal.getInventario()
                        .consultarCantidadReservada("P005"));

        verificar("Computadoras disponibles",
                20, sedeLocal.getInventario()
                        .consultarDisponibles("P001"));

        verificar("Impresoras disponibles",
                5, sedeLocal.getInventario()
                        .consultarDisponibles("P005"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 22 - HISTORIAL DE PEDIDOS
    //**********************************************************************

    private static void prueba22() {

        iniciarPrueba("HISTORIAL DE PEDIDOS");

        prepararDatos(10, 0);

        servicioWeb.registrarPedido(crearPedido(
                "ALA-012", "Heredia", "P001", 2));

        servicioWeb.registrarPedido(crearPedido(
                "ALA-013", "San Jose", "P002", 3));

        servicioWeb.registrarPedido(crearPedido(
                "ALA-014", "Cartago", "P003", 1));

        String respuesta =
                servicioWeb.consultarHistorialPedidos();

        System.out.println(respuesta);

        verificarContenido("Primer pedido",
                "ALA-012", respuesta);

        verificarContenido("Segundo pedido",
                "ALA-013", respuesta);

        verificarContenido("Tercer pedido",
                "ALA-014", respuesta);

        verificar("Cantidad de pedidos",
                3, gestorPedidos.getCantidadPedidos());

        verificarContenido("Monto del primer pedido",
                "400000", respuesta);

        verificarContenido("Monto del segundo pedido",
                "60000", respuesta);

        verificarContenido("Monto del tercer pedido",
                "100000", respuesta);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 23 - PEDIDOS PENDIENTES
    //**********************************************************************

    private static void prueba23() {

        iniciarPrueba("PEDIDOS PENDIENTES");

        prepararDatos(10, 0);

        servicioWeb.registrarPedido(crearPedido(
                "ALA-015", "Heredia", "P001", 2));

        servicioWeb.registrarPedido(crearPedido(
                "ALA-016", "San Jose", "P005", 6));

        Pedido cancelado = crearPedido(
                "ALA-017", "Cartago", "P002", 2);

        servicioWeb.registrarPedido(cancelado);

        gestorPedidos.cancelarPedido(cancelado.getId());

        String respuesta =
                servicioWeb.consultarPedidosPendientes();

        System.out.println(respuesta);

        verificarContenido("Pedido pendiente incluido",
                "ALA-016", respuesta);

        verificar("Pedido confirmado incluido (aún no entregado)",
                true, respuesta.contains("ALA-015"));

        verificar("Pedido cancelado excluido",
                false, respuesta.contains("ALA-017"));

        verificar("Estado del pedido cancelado",
                EstadoPedido.CANCELADO, cancelado.getEstado());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 24 - ENTREGAS PENDIENTES
    //**********************************************************************

    private static void prueba24() {

        iniciarPrueba("ENTREGAS PENDIENTES");

        prepararDatos(10, 0);

        Pedido confirmado = crearPedido(
                "ALA-018", "Heredia", "P001", 2);

        Pedido enEntrega = crearPedido(
                "ALA-019", "San Jose", "P002", 3);

        Pedido cancelado = crearPedido(
                "ALA-020", "Cartago", "P003", 1);

        Pedido pendiente = crearPedido(
                "ALA-021", "Heredia", "P005", 6);

        servicioWeb.registrarPedido(confirmado);
        servicioWeb.registrarPedido(enEntrega);
        servicioWeb.registrarPedido(cancelado);
        servicioWeb.registrarPedido(pendiente);

        gestorPedidos.iniciarEntrega(enEntrega.getId());

        gestorPedidos.cancelarPedido(cancelado.getId());

        String respuesta =
                servicioWeb.consultarEntregasPendientes();

        System.out.println(respuesta);

        verificarContenido("Pedido confirmado incluido",
                "ALA-018", respuesta);

        verificarContenido("Pedido en entrega incluido",
                "ALA-019", respuesta);

        verificar("Pedido cancelado excluido",
                false, respuesta.contains("ALA-020"));

        verificar("Pedido sin confirmacion excluido",
                false, respuesta.contains("ALA-021"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 25 - CONSULTAR RUTAS SIN PEDIDOS
    //**********************************************************************

    private static void prueba25() {

        iniciarPrueba("CONSULTAR RUTAS SIN PEDIDOS");

        prepararDatos(10, 0);

        String respuesta = servicioWeb.obtenerRutas();

        System.out.println(respuesta);

        System.out.println(
                servicioWeb.consultarSiguienteDestino());

        verificar("Cantidad de recorridos",
                0, planificador.generarRecorrido().tamaño());

        verificar("Siguiente destino",
                null, planificador.seleccionarSiguienteDestino());

        verificar("Cantidad de pedidos",
                0, gestorPedidos.getCantidadPedidos());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 26 - RUTAS CON VARIOS DESTINOS
    //**********************************************************************

    private static void prueba26() {

        iniciarPrueba("RUTAS CON VARIOS DESTINOS");

        prepararDatos(10, 0);

        servicioWeb.registrarPedido(crearPedido(
                "ALA-022", "Cartago", "P001", 2));

        servicioWeb.registrarPedido(crearPedido(
                "ALA-023", "Heredia", "P002", 3));

        servicioWeb.registrarPedido(crearPedido(
                "ALA-024", "San Jose", "P003", 1));

        servicioWeb.registrarPedido(crearPedido(
                "ALA-025", "Heredia", "P004", 5));

        String respuesta = servicioWeb.obtenerRutas();

        System.out.println(respuesta);

        verificarContenido("Recorrido calculado",
                "Alajuela -> Heredia -> San Jose -> Cartago",
                respuesta);

        ListaEnlazada<Entrega> recorridos =
                planificador.generarRecorrido();

        verificar("Cantidad de recorridos",
                1, recorridos.tamaño());

        if (!recorridos.estaVacia()) {

            Entrega entrega = recorridos.obtener(0);

            verificar("Tiempo total en minutos",
                    85, entrega.getTiempoTraslado());

            verificar("Hora de salida",
                    LocalTime.of(11, 0), entrega.getHoraSalida());

            verificar("Hora de llegada",
                    LocalTime.of(12, 25), entrega.getHoraLlegada());

            verificar("Cantidad de pedidos asociados",
                    4, entrega.getPedidos().tamaño());
        }

        String siguienteDestino =
                servicioWeb.consultarSiguienteDestino();

        System.out.println(siguienteDestino);

        verificarContenido("Destino mas cercano",
                "Heredia", siguienteDestino);

        verificar("Ventas antes de ejecutar la ruta",
                0, gestorVentas.getCantidadVentas());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 27 - DESTINO NO ALCANZABLE
    //**********************************************************************

    private static void prueba27() {

        iniciarPrueba("DESTINO NO ALCANZABLE");

        prepararDatos(10, 0);

        Pedido alcanzable = crearPedido(
                "ALA-026", "Heredia", "P001", 2);

        Pedido noAlcanzable = crearPedido(
                "ALA-027", "Liberia", "P002", 3);

        servicioWeb.registrarPedido(alcanzable);
        String respuestaCancelacion =
                servicioWeb.registrarPedido(noAlcanzable);

        System.out.println(respuestaCancelacion);

        verificar("Pedido alcanzable confirmado",
                EstadoPedido.CONFIRMADO, alcanzable.getEstado());

        verificarContenido("Mensaje de cancelacion",
                "El pedido fue cancelado", respuestaCancelacion);

        verificarContenido("Destino inalcanzable informado",
                "Destino inalcanzable: Liberia", respuestaCancelacion);

        verificar("Pedido no alcanzable cancelado",
                EstadoPedido.CANCELADO, noAlcanzable.getEstado());

        verificar("Teclados sin reservas",
                0, sedeLocal.getInventario()
                        .consultarCantidadReservada("P002"));

        verificar("Teclados disponibles",
                15, sedeLocal.getInventario()
                        .consultarDisponibles("P002"));

        verificar("Cantidad total de teclados",
                15, sedeLocal.getInventario()
                        .consultarCantidadTotal("P002"));

        String respuesta = servicioWeb.obtenerRutas();

        System.out.println(respuesta);

        ListaEnlazada<Entrega> recorridos =
                planificador.generarRecorrido();

        verificar("Cantidad de recorridos",
                1, recorridos.tamaño());

        if (!recorridos.estaVacia()) {

            ListaEnlazada<Pedido> pedidos =
                    recorridos.obtener(0).getPedidos();

            verificar("Cantidad de pedidos alcanzables",
                    1, pedidos.tamaño());

            if (!pedidos.estaVacia()) {

                verificar("Pedido incluido",
                        "ALA-026", pedidos.obtener(0).getId());
            }
        }

        verificar("Pedido no alcanzable sin entregar",
                false,
                noAlcanzable.getEstado() == EstadoPedido.ENTREGADO);

        verificar("Pedido cancelado excluido del recorrido",
                false, respuesta.contains("ALA-027"));

        verificar("Ausencia de incidencias",
                true, planificador.obtenerIncidencias().estaVacia());

        System.out.println("Estado del pedido no alcanzable: "
                + noAlcanzable.getEstado());

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 28 - EJECUCION DE ENTREGAS INVALIDAS
    //**********************************************************************

    private static void prueba28() {

        iniciarPrueba("EJECUCION DE ENTREGAS INVALIDAS");

        prepararDatos(10, 0);

        String[] identificadores = {
                null, "", "   ", "ENT-999"
        };

        for (int i = 0; i < identificadores.length; i++) {

            String respuesta =
                    servicioWeb.ejecutarEntrega(identificadores[i]);

            System.out.println(respuesta);

            verificarContenido(
                    "Rechazo del identificador " + identificadores[i],
                    "ERROR:", respuesta);
        }

        Pedido pedido = crearPedido(
                "ALA-028", "Heredia", "P001", 2);

        servicioWeb.registrarPedido(pedido);

        ListaEnlazada<Entrega> recorridos =
                planificador.generarRecorrido();

        verificar("Existencia de recorrido",
                false, recorridos.estaVacia());

        if (!recorridos.estaVacia()) {

            String idEntrega = recorridos.obtener(0).getId();

            // Intenta ejecutar una entrega fuera del horario permitido.
            System.out.println(
                    servicioWeb.ejecutarEntrega(idEntrega));
        }

        verificar("Estado del pedido sin modificaciones",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        verificar("Cantidad de ventas",
                0, gestorVentas.getCantidadVentas());

        verificar("Reservas conservadas",
                2, sedeLocal.getInventario()
                        .consultarCantidadReservada("P001"));

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 29 - EJECUCION DE ENTREGAS Y VENTAS
    //**********************************************************************

    private static void prueba29() {

        iniciarPrueba("EJECUCION DE ENTREGAS Y VENTAS");

        // Establece la hora permitida para realizar las entregas.
        prepararDatos(11, 0);

        Pedido primero = crearPedido(
                "ALA-029", "Heredia", "P001", 2);

        Pedido segundo = crearPedido(
                "ALA-030", "Heredia", "P002", 3);

        servicioWeb.registrarPedido(primero);
        servicioWeb.registrarPedido(segundo);

        ListaEnlazada<Entrega> recorridos =
                planificador.generarRecorrido();

        verificar("Existencia de recorrido",
                false, recorridos.estaVacia());

        if (!recorridos.estaVacia()) {

            String idEntrega = recorridos.obtener(0).getId();

            String respuesta =
                    servicioWeb.ejecutarEntrega(idEntrega);

            System.out.println(respuesta);

            verificar("Estado del primer pedido",
                    EstadoPedido.ENTREGADO, primero.getEstado());

            verificar("Estado del segundo pedido",
                    EstadoPedido.ENTREGADO, segundo.getEstado());

            verificar("Cantidad de ventas",
                    2, gestorVentas.getCantidadVentas());

            verificar("Computadoras restantes",
                    18, sedeLocal.getInventario()
                            .consultarCantidadTotal("P001"));

            verificar("Teclados restantes",
                    12, sedeLocal.getInventario()
                            .consultarCantidadTotal("P002"));

            verificar("Computadoras reservadas",
                    0, sedeLocal.getInventario()
                            .consultarCantidadReservada("P001"));

            verificar("Teclados reservados",
                    0, sedeLocal.getInventario()
                            .consultarCantidadReservada("P002"));

            String historial =
                    servicioWeb.consultarHistorialVentas();

            System.out.println(historial);

            verificarContenido("Primera venta",
                    "ALA-029", historial);

            verificarContenido("Segunda venta",
                    "ALA-030", historial);

            verificarContenido("Monto de la primera venta",
                    "400000", historial);

            verificarContenido("Monto de la segunda venta",
                    "60000", historial);

            verificar("Monto total de ventas",
                    0, new BigDecimal("460000").compareTo(
                            estadisticasVentas.calcularVentasTotales()));

            // Verifica que todas las ventas correspondan a la sede local.
            for (int i = 0; i < gestorVentas.getCantidadVentas(); i++) {

                Venta venta = gestorVentas.obtenerVenta(i);

                verificar("Sede de la venta " + venta.getId(),
                        "ALA", venta.getCodigoSede());
            }

            // Intenta ejecutar nuevamente la misma entrega.
            servicioWeb.ejecutarEntrega(idEntrega);

            verificar("Ventas sin duplicar",
                    2, gestorVentas.getCantidadVentas());

            verificar("Inventario sin descuentos duplicados",
                    18, sedeLocal.getInventario()
                            .consultarCantidadTotal("P001"));
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 30 - ESTADISTICAS DE VENTAS
    //**********************************************************************

    private static void prueba30() {

        iniciarPrueba("ESTADISTICAS DE VENTAS");

        prepararDatos(11, 0);

        String reporteInicial =
                servicioWeb.consultarEstadisticas();

        System.out.println(reporteInicial);

        verificar("Monto inicial de ventas",
                0, BigDecimal.ZERO.compareTo(
                        estadisticasVentas.calcularVentasTotales()));

        verificar("Reporte inicial",
                estadisticasVentas.generarReporte(),
                reporteInicial);

        Pedido primero = crearPedido(
                "ALA-031", "Heredia", "P001", 2);

        Pedido segundo = crearPedido(
                "ALA-032", "Heredia", "P002", 3);

        servicioWeb.registrarPedido(primero);
        servicioWeb.registrarPedido(segundo);

        ListaEnlazada<Entrega> recorridos =
                planificador.generarRecorrido();

        verificar("Existencia de recorrido",
                false, recorridos.estaVacia());

        if (!recorridos.estaVacia()) {

            Entrega entregaProgramada = recorridos.obtener(0);

            // Clase ServicioWeb, metodo ejecutarEntrega(String idEntrega).
                // Ejecuta el recorrido y registra automaticamente las estadisticas.
            String respuestaEntrega = servicioWeb.ejecutarEntrega(
                    entregaProgramada.getId());

            System.out.println(respuestaEntrega);

            verificarContenido("Registro automatico informado",
                    "Entrega registrada correctamente en las estadisticas.",
                    respuestaEntrega);

            verificar("Estado del primer pedido",
                    EstadoPedido.ENTREGADO, primero.getEstado());

            verificar("Estado del segundo pedido",
                    EstadoPedido.ENTREGADO, segundo.getEstado());

            verificar("Cantidad de ventas",
                    2, gestorVentas.getCantidadVentas());

            verificar("Monto total de ventas",
                    0, new BigDecimal("460000").compareTo(
                            estadisticasVentas.calcularVentasTotales()));

            ListaEnlazada<Producto> productosEstrella =
                    estadisticasVentas.obtenerProductosEstrella();

            verificar("Cantidad de productos estrella",
                    1, productosEstrella.tamaño());

            if (!productosEstrella.estaVacia()) {

                verificar("Producto estrella",
                        "P001",
                        productosEstrella.obtener(0).getCodigo());
            }

            // Verifica el rendimiento sin registrar manualmente la entrega.
            verificar("Rendimiento registrado automaticamente",
                    new BigDecimal("3000.00"),
                    estadisticasVentas.calcularRendimientoPedido(
                            segundo.getId()));

            // Comprueba que los pedidos entregados no se registren nuevamente.
            if (primero.getEstado() == EstadoPedido.ENTREGADO
                    && segundo.getEstado() == EstadoPedido.ENTREGADO) {

                ListaEnlazada<String> ruta =
                        new ListaEnlazada<>();

                ruta.agregar("Alajuela");
                ruta.agregar("Heredia");

                Entrega entregaPrueba = new Entrega(
                        "ENT-ESTADISTICAS-001",
                        ruta,
                        LocalTime.of(11, 0),
                        20);

                entregaPrueba.agregarPedido(primero);
                entregaPrueba.agregarPedido(segundo);

                verificar("Rechazo de los mismos pedidos con otro id",
                        false,
                        estadisticasVentas.registrarEntrega(
                                entregaPrueba));

                verificar("Cantidad de entregas registradas",
                        1, estadisticasVentas.consultarEntregas()
                                .tamaño());

                verificar("Rendimiento del primer pedido",
                        new BigDecimal("20000.00"),
                        estadisticasVentas.calcularRendimientoPedido(
                                primero.getId()));

                verificar("Rendimiento del segundo pedido",
                        new BigDecimal("3000.00"),
                        estadisticasVentas.calcularRendimientoPedido(
                                segundo.getId()));

                ListaEnlazada<Pedido> menorRendimiento =
                        estadisticasVentas.obtenerPedidosMenorRendimiento();

                verificar("Cantidad de pedidos con menor rendimiento",
                        1, menorRendimiento.tamaño());

                if (!menorRendimiento.estaVacia()) {

                    verificar("Pedido con menor rendimiento",
                            "ALA-032",
                            menorRendimiento.obtener(0).getId());
                }

                String reporteFinal =
                        servicioWeb.consultarEstadisticas();

                System.out.println(reporteFinal);

                verificar("Reporte generado por ServicioWeb",
                        estadisticasVentas.generarReporte(),
                        reporteFinal);

                verificarContenido("Producto estrella en el reporte",
                        "Computadora", reporteFinal);

                verificarContenido("Pedido con menor rendimiento",
                        "ALA-032", reporteFinal);

                verificarContenido("Monto total de ventas",
                        "460000", reporteFinal);

                verificar("Rechazo de entrega duplicada",
                        false,
                        estadisticasVentas.registrarEntrega(
                                entregaProgramada));

                verificar("Cantidad de entregas sin duplicar",
                        1, estadisticasVentas.consultarEntregas().tamaño());
            }
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // METODO MOSTRAR RESUMEN
    //**********************************************************************

    // Presenta los resultados generales de las pruebas.
    private static void mostrarResumen() {

        double porcentaje = 0;

        if (verificaciones > 0) {

            porcentaje =
                    verificacionesCorrectas * 100.0 / verificaciones;
        }

        System.out.println();
        System.out.println("========================================");
        System.out.println("RESUMEN GENERAL DE PRUEBAS");
        System.out.println("========================================");

        System.out.println("Pruebas ejecutadas: "
                + pruebas);

        System.out.println("Pruebas superadas: "
                + pruebasSuperadas);

        System.out.println("Pruebas no superadas: "
                + (pruebas - pruebasSuperadas));

        System.out.println("Verificaciones realizadas: "
                + verificaciones);

        System.out.println("Verificaciones correctas: "
                + verificacionesCorrectas);

        System.out.println("Verificaciones incorrectas: "
                + errores);

        System.out.printf(
                "Porcentaje de exito: %.2f%%%n", porcentaje);

        if (errores == 0) {

            System.out.println(
                    "RESULTADO GENERAL: PRUEBAS SUPERADAS");

        } else {

            System.out.println(
                    "RESULTADO GENERAL: EXISTEN ERRORES");
        }

        System.out.println("========================================");
    }
}
