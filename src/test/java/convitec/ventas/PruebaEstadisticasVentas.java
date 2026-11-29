package convitec.ventas;

// Permite almacenar información mediante nuestras listas propias.
import convitec.estructuras.ListaEnlazada;

// Permite almacenar y consultar el catálogo de productos.
import convitec.estructuras.ArbolAVL;

// Permite registrar las existencias de los productos.
import convitec.inventario.ExistenciaProducto;

// Permite consultar el inventario de cada sede.
import convitec.inventario.Inventario;

// Permite crear los productos del catálogo.
import convitec.modelo.Producto;

// Permite crear los pedidos de cada sede.
import convitec.modelo.Pedido;

// Permite agregar productos y cantidades a los pedidos.
import convitec.modelo.DetallePedido;

// Permite verificar el estado de los pedidos.
import convitec.modelo.EstadoPedido;

// Permite crear las cuatro sedes independientes.
import convitec.modelo.Sede;

// Permite registrar, confirmar y completar los pedidos.
import convitec.pedidos.GestorPedidos;

// Permite crear los recorridos y asociar sus pedidos.
import convitec.rutas.Entrega;

// Permite realizar comparaciones de valores monetarios.
import java.math.BigDecimal;

// Permite establecer las horas de salida de las entregas.
import java.time.LocalTime;


// Clase encargada de realizar pruebas avanzadas de EstadisticasVentas,
//     verificando las operaciones de las cuatro sedes,
//         los casos especiales y la integración con las clases existentes.
public class PruebaEstadisticasVentas {

    // Almacena los códigos de las cuatro sedes.
    private static final String[] CODIGOS_SEDES = {
            "ALA", "SJO", "LIM", "LIB"
    };

    // Almacena los nombres de las cuatro sedes.
    private static final String[] NOMBRES_SEDES = {
            "Alajuela", "San José", "Limón", "Liberia"
    };

    // Almacena los códigos de los productos.
    private static final String[] CODIGOS_PRODUCTOS = {
            "P001", "P002", "P003", "P004", "P005", "P006"
    };

    // Almacena los nombres de los productos.
    private static final String[] NOMBRES_PRODUCTOS = {
            "Computadora", "Teclado", "Monitor",
            "Mouse", "Impresora", "Archivador"
    };

    // Almacena los precios unitarios de los productos.
    private static final int[] PRECIOS = {
            200000, 20000, 100000, 10000, 90000, 5000
    };

    // Almacena las cantidades iniciales de cada producto
    //     correspondientes a las cuatro sedes.
    private static final int[][] INVENTARIO_INICIAL = {
            {30, 50, 40, 80, 20, 15},
            {20, 30, 25, 50, 10, 20},
            {10, 50, 20, 100, 15, 30},
            {15, 40, 30, 60, 12, 25}
    };

    // Almacena las cuatro sedes utilizadas en las pruebas.
    private static final Sede[] sedes = new Sede[4];

    // Almacena los gestores de pedidos de cada sede.
    private static final GestorPedidos[] gestoresPedidos =
            new GestorPedidos[4];

    // Almacena los gestores de ventas de cada sede.
    private static final GestorVentas[] gestoresVentas =
            new GestorVentas[4];

    // Almacena las estadísticas correspondientes a cada sede.
    private static final EstadisticasVentas[] estadisticas =
            new EstadisticasVentas[4];

    // Almacena los catálogos independientes de las cuatro sedes.
    private static final ListaEnlazada<ArbolAVL<Producto>> catalogos =
            new ListaEnlazada<>();

    // Almacena los pedidos utilizados durante las pruebas.
    private static final Pedido[] pedidos = new Pedido[16];

    // Almacena las entregas utilizadas durante las pruebas.
    private static final Entrega[] entregas = new Entrega[8];

    // Contabiliza los escenarios ejecutados.
    private static int cantidadEscenarios = 0;

    // Contabiliza los escenarios exitosos e incorrectos.
    private static int escenariosExitosos = 0;
    private static int escenariosIncorrectos = 0;

    // Contabiliza las validaciones correctas e incorrectas.
    private static int correctas = 0;
    private static int incorrectas = 0;

    // Conserva los resultados existentes al iniciar cada escenario.
    private static int correctasIniciales = 0;
    private static int incorrectasIniciales = 0;


    //**********************************************************************
    // MÉTODO PRINCIPAL DE PRUEBAS
    //**********************************************************************

    // Ejecuta los escenarios de prueba en orden,
    //     desde la creación de los datos hasta la validación de los reportes.
    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("PRUEBAS AVANZADAS DE ESTADISTICAS DE VENTAS");
        System.out.println("========================================");

        probarCatalogos();
        probarInventarios();
        probarConstructor();
        probarEstadisticasIniciales();
        probarPedidos();
        probarEntregasValidas();
        probarEntregasInvalidas();
        probarProteccionHistorial();
        probarProductosEstrella();
        probarRendimientos();
        probarTiempoCero();
        probarVentasTotales();
        probarReportes();

        probarAusenciaRendimientos();
        probarEmpatesMultiplesRendimiento();

        mostrarResumen();
    }


    //**********************************************************************
    // MÉTODO PROBAR CATÁLOGOS
    //**********************************************************************

    // Verifica la creación de un catálogo independiente
    //     con seis productos para cada sede.
    private static void probarCatalogos() {

        iniciarPrueba("CREACION DE LOS CATALOGOS");

        for (int i = 0; i < CODIGOS_SEDES.length; i++) {

            ArbolAVL<Producto> catalogo = new ArbolAVL<>();

            System.out.println("\nSEDE: " + NOMBRES_SEDES[i]);

            for (int j = 0; j < CODIGOS_PRODUCTOS.length; j++) {

                Producto producto = new Producto(
                        CODIGOS_PRODUCTOS[j],
                        NOMBRES_PRODUCTOS[j],
                        "Producto de prueba",
                        "Tecnologia y oficina",
                        BigDecimal.valueOf(PRECIOS[j]));

                // Clase ArbolAVL, método insertar(T elemento).
                validar("Registro de " + producto.getCodigo(),
                        true, catalogo.insertar(producto));

                // Clase ArbolAVL, método buscar(String codigo).
                Producto encontrado =
                        catalogo.buscar(CODIGOS_PRODUCTOS[j]);

                validar("Producto localizado",
                        producto, encontrado);
            }

            catalogos.agregar(catalogo);

            validar("Cantidad de productos del catalogo",
                    6, catalogo.getCantidad());
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR INVENTARIOS
    //**********************************************************************

    // Crea las cuatro sedes y verifica las cantidades
    //     totales, disponibles y reservadas de cada producto.
    private static void probarInventarios() {

        iniciarPrueba("CREACION DE SEDES E INVENTARIOS");

        for (int i = 0; i < sedes.length; i++) {

            sedes[i] = new Sede(
                    CODIGOS_SEDES[i], NOMBRES_SEDES[i]);

            gestoresPedidos[i] = new GestorPedidos(sedes[i]);

            gestoresVentas[i] =
                    new GestorVentas(gestoresPedidos[i]);

            Inventario inventario = sedes[i].getInventario();

            System.out.println("\nSEDE: " + NOMBRES_SEDES[i]);

            for (int j = 0; j < CODIGOS_PRODUCTOS.length; j++) {

                ExistenciaProducto existencia =
                        new ExistenciaProducto(
                                CODIGOS_PRODUCTOS[j],
                                INVENTARIO_INICIAL[i][j]);

                validar("Registro de " + CODIGOS_PRODUCTOS[j],
                        true, inventario.registrarProducto(existencia));

                validar("Cantidad total",
                        INVENTARIO_INICIAL[i][j],
                        inventario.consultarCantidadTotal(
                                CODIGOS_PRODUCTOS[j]));

                validar("Cantidad disponible",
                        INVENTARIO_INICIAL[i][j],
                        inventario.consultarDisponibles(
                                CODIGOS_PRODUCTOS[j]));

                validar("Cantidad reservada",
                        0, inventario.consultarCantidadReservada(
                                CODIGOS_PRODUCTOS[j]));
            }

            validar("Cantidad de productos registrados",
                    6, inventario.getCantidadProductos());
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR CONSTRUCTOR
    //**********************************************************************

    // Verifica la creación de las estadísticas de cada sede
    //     y el rechazo de información inválida.
    private static void probarConstructor() {

        iniciarPrueba("CONSTRUCTOR CON INFORMACION VALIDA");

        for (int i = 0; i < estadisticas.length; i++) {

            estadisticas[i] = new EstadisticasVentas(
                    gestoresVentas[i],
                    catalogos.obtener(i),
                    gestoresPedidos[i]);

            validar("Estadisticas creadas: " + NOMBRES_SEDES[i],
                    true, estadisticas[i] != null);
        }

        finalizarPrueba();

        probarConstructorInvalido(
                "CONSTRUCTOR SIN GESTOR DE VENTAS",
                null, catalogos.obtener(0), gestoresPedidos[0]);

        probarConstructorInvalido(
                "CONSTRUCTOR SIN CATALOGO",
                gestoresVentas[0], null, gestoresPedidos[0]);

        probarConstructorInvalido(
                "CONSTRUCTOR SIN GESTOR DE PEDIDOS",
                gestoresVentas[0], catalogos.obtener(0), null);

        probarConstructorInvalido(
                "CONSTRUCTOR CON DIFERENTES SEDES",
                gestoresVentas[0], catalogos.obtener(0),
                gestoresPedidos[1]);
    }


    //**********************************************************************
    // MÉTODO PROBAR CONSTRUCTOR INVÁLIDO
    //**********************************************************************

    // Verifica que el constructor rechace información inválida
    //     mediante una excepción IllegalArgumentException.
    private static void probarConstructorInvalido(
            String nombre,
            GestorVentas ventas,
            ArbolAVL<Producto> catalogo,
            GestorPedidos pedidosSede) {

        iniciarPrueba(nombre);

        boolean excepcion = false;

        try {

            new EstadisticasVentas(ventas, catalogo, pedidosSede);

        } catch (IllegalArgumentException e) {

            excepcion = true;

            System.out.println("Mensaje recibido: " + e.getMessage());
        }

        validar("Excepcion generada", true, excepcion);

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR ESTADÍSTICAS INICIALES
    //**********************************************************************

    // Verifica que las cuatro sedes no presenten estadísticas
    //     de ventas antes de registrar pedidos y entregas.
    private static void probarEstadisticasIniciales() {

        iniciarPrueba("ESTADISTICAS SIN VENTAS NI ENTREGAS");

        for (int i = 0; i < estadisticas.length; i++) {

            System.out.println("\nSEDE: " + NOMBRES_SEDES[i]);

            validar("Ingresos iniciales",
                    BigDecimal.ZERO,
                    estadisticas[i].calcularVentasTotales());

            validar("Cantidad de productos estrella",
                    0, estadisticas[i].obtenerProductosEstrella().tamaño());

            validar("Cantidad de pedidos de menor rendimiento",
                    0, estadisticas[i]
                            .obtenerPedidosMenorRendimiento().tamaño());

            validar("Cantidad de entregas",
                    0, estadisticas[i].consultarEntregas().tamaño());

            validar("Cantidad de ventas",
                    0, gestoresVentas[i].getCantidadVentas());
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR PEDIDOS
    //**********************************************************************

    // Registra pedidos con diferentes productos, cantidades y estados
    //     para generar ventas reales en las sedes.
    private static void probarPedidos() {

        iniciarPrueba("PEDIDOS ENTREGADOS EN ALAJUELA");

        pedidos[0] = crearPedido(0, "ALA-001", "Heredia",
                new int[]{0, 1}, new int[]{5, 5});

        completarPedido(0, pedidos[0]);

        pedidos[1] = crearPedido(0, "ALA-002", "Cartago",
                new int[]{0, 2}, new int[]{7, 3});

        completarPedido(0, pedidos[1]);

        pedidos[2] = crearPedido(0, "ALA-003", "San José",
                new int[]{4}, new int[]{2});

        completarPedido(0, pedidos[2]);

        pedidos[3] = crearPedido(0, "ALA-004", "Heredia",
                new int[]{4}, new int[]{1});

        completarPedido(0, pedidos[3]);

        validar("Cantidad de ventas de Alajuela",
                4, gestoresVentas[0].getCantidadVentas());

        finalizarPrueba();


        iniciarPrueba("PEDIDOS ENTREGADOS EN SAN JOSE");

        pedidos[4] = crearPedido(1, "SJO-001", "Heredia",
                new int[]{0}, new int[]{3});

        completarPedido(1, pedidos[4]);

        pedidos[5] = crearPedido(1, "SJO-002", "Cartago",
                new int[]{0, 2}, new int[]{5, 2});

        completarPedido(1, pedidos[5]);

        pedidos[6] = crearPedido(1, "SJO-003", "Alajuela",
                new int[]{3}, new int[]{10});

        completarPedido(1, pedidos[6]);

        validar("Cantidad de ventas de San Jose",
                3, gestoresVentas[1].getCantidadVentas());

        finalizarPrueba();


        iniciarPrueba("PEDIDOS ENTREGADOS EN LIMON");

        pedidos[7] = crearPedido(2, "LIM-001", "Siquirres",
                new int[]{1, 2, 3}, new int[]{10, 2, 20});

        completarPedido(2, pedidos[7]);

        pedidos[8] = crearPedido(2, "LIM-002", "Guápiles",
                new int[]{1, 2, 3}, new int[]{15, 3, 30});

        completarPedido(2, pedidos[8]);

        pedidos[9] = crearPedido(2, "LIM-003", "Turrialba",
                new int[]{1, 2, 3}, new int[]{5, 1, 10});

        completarPedido(2, pedidos[9]);

        pedidos[10] = crearPedido(2, "LIM-004", "Siquirres",
                new int[]{0}, new int[]{2});

        completarPedido(2, pedidos[10]);

        validar("Cantidad de ventas de Limon",
                4, gestoresVentas[2].getCantidadVentas());

        finalizarPrueba();


        iniciarPrueba("PEDIDO PENDIENTE EN LIBERIA");

        pedidos[11] = crearPedido(3, "LIB-001", "Cañas",
                new int[]{0, 1}, new int[]{2, 3});

        validar("Estado del pedido",
                EstadoPedido.PENDIENTE, pedidos[11].getEstado());

        validar("Ventas de Liberia",
                0, gestoresVentas[3].getCantidadVentas());

        finalizarPrueba();


        iniciarPrueba("PEDIDO CANCELADO EN ALAJUELA");

        pedidos[12] = crearPedido(0, "ALA-005", "Heredia",
                new int[]{1}, new int[]{4});

        validar("Confirmacion del pedido", true,
                gestoresPedidos[0].confirmarPedido("ALA-005"));

        validar("Cancelacion del pedido", true,
                gestoresPedidos[0].cancelarPedido("ALA-005"));

        validar("Estado del pedido",
                EstadoPedido.CANCELADO, pedidos[12].getEstado());

        validar("Reservas liberadas", 0,
                sedes[0].getInventario()
                        .consultarCantidadReservada("P002"));

        validar("Cantidad de ventas sin cambios",
                4, gestoresVentas[0].getCantidadVentas());

        finalizarPrueba();


        iniciarPrueba("PEDIDO CONFIRMADO SIN ENTREGAR");

        pedidos[13] = crearPedido(0, "ALA-006", "Cartago",
                new int[]{1}, new int[]{3});

        validar("Confirmacion del pedido", true,
                gestoresPedidos[0].confirmarPedido("ALA-006"));

        validar("Estado del pedido",
                EstadoPedido.CONFIRMADO, pedidos[13].getEstado());

        validar("Cantidad reservada",
                3, sedes[0].getInventario()
                        .consultarCantidadReservada("P002"));

        validar("Cantidad de ventas sin cambios",
                4, gestoresVentas[0].getCantidadVentas());

        finalizarPrueba();


        iniciarPrueba("PEDIDO EN PROCESO DE ENTREGA");

        pedidos[14] = crearPedido(0, "ALA-007", "San José",
                new int[]{3}, new int[]{2});

        validar("Confirmacion del pedido", true,
                gestoresPedidos[0].confirmarPedido("ALA-007"));

        validar("Inicio de entrega", true,
                gestoresPedidos[0].iniciarEntrega("ALA-007"));

        validar("Estado del pedido",
                EstadoPedido.EN_ENTREGA, pedidos[14].getEstado());

        validar("Cantidad de ventas sin cambios",
                4, gestoresVentas[0].getCantidadVentas());

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO CREAR PEDIDO
    //**********************************************************************

    // Crea un pedido con los productos y cantidades recibidos,
    //     utilizando los precios del catálogo de la sede.
    private static Pedido crearPedido(
            int sede, String id, String destino,
            int[] productos, int[] cantidades) {

        Pedido pedido = new Pedido(id, destino);

        BigDecimal totalEsperado = BigDecimal.ZERO;

        System.out.println("\nPEDIDO: " + id);
        System.out.println("Destino: " + destino);

        for (int i = 0; i < productos.length; i++) {

            int posicion = productos[i];

            Producto producto = catalogos.obtener(sede)
                    .buscar(CODIGOS_PRODUCTOS[posicion]);

            // Clase DetallePedido, constructor.
            DetallePedido detalle = new DetallePedido(
                    producto.getCodigo(),
                    cantidades[i],
                    producto.getPrecio());

            // Clase Pedido, método agregarDetalle(DetallePedido detalle).
            pedido.agregarDetalle(detalle);

            System.out.println("Producto: " + producto.getNombre());
            System.out.println("Cantidad: " + cantidades[i]);

            totalEsperado = totalEsperado.add(
                    BigDecimal.valueOf(PRECIOS[posicion])
                            .multiply(BigDecimal.valueOf(cantidades[i])));
        }

        validar("Cantidad de detalles",
                productos.length, pedido.getCantidadDetalles());

        validar("Monto total del pedido",
                totalEsperado, pedido.getTotal());

        validar("Registro del pedido", true,
                gestoresPedidos[sede].registrarPedido(pedido));

        validar("Estado inicial",
                EstadoPedido.PENDIENTE, pedido.getEstado());

        return pedido;
    }


    //**********************************************************************
    // MÉTODO COMPLETAR PEDIDO
    //**********************************************************************

    // Ejecuta el proceso completo de un pedido,
    //     generando su venta mediante el gestor de pedidos.
    private static void completarPedido(int sede, Pedido pedido) {

        String id = pedido.getId();

        int ventasAnteriores =
                gestoresVentas[sede].getCantidadVentas();

        validar("Confirmacion de " + id, true,
                gestoresPedidos[sede].confirmarPedido(id));

        validar("Estado confirmado",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        validar("Inicio de entrega de " + id, true,
                gestoresPedidos[sede].iniciarEntrega(id));

        validar("Estado en entrega",
                EstadoPedido.EN_ENTREGA, pedido.getEstado());

        // Clase GestorPedidos, método completarEntrega().
        validar("Entrega completada de " + id, true,
                gestoresPedidos[sede].completarEntrega(
                        id, "V-" + id));

        validar("Estado entregado",
                EstadoPedido.ENTREGADO, pedido.getEstado());

        validar("Venta generada",
                ventasAnteriores + 1,
                gestoresVentas[sede].getCantidadVentas());

        validar("Venta localizada", true,
                gestoresVentas[sede].buscarVenta("V-" + id) != null);
    }


    //**********************************************************************
    // MÉTODO CREAR ENTREGA
    //**********************************************************************

    // Crea un recorrido con su tiempo de traslado
    //     y asocia los pedidos recibidos a la entrega.
    private static Entrega crearEntrega(
            String id, int tiempo, LocalTime salida,
            String[] ubicaciones, Pedido[] pedidosEntrega) {

        ListaEnlazada<String> ruta = new ListaEnlazada<>();

        for (int i = 0; i < ubicaciones.length; i++) {

            ruta.agregar(ubicaciones[i]);
        }

        Entrega entrega = new Entrega(id, ruta, salida, tiempo);

        for (int i = 0; i < pedidosEntrega.length; i++) {

            entrega.agregarPedido(pedidosEntrega[i]);
        }

        return entrega;
    }


    //**********************************************************************
    // MÉTODO PROBAR ENTREGAS VÁLIDAS
    //**********************************************************************

    // Registra entregas individuales y consolidadas
    //     correspondientes a las ventas de cada sede.
    private static void probarEntregasValidas() {

        iniciarPrueba("ENTREGA INDIVIDUAL EN ALAJUELA");

        entregas[0] = crearEntrega(
                "ENT-ALA-001", 100, LocalTime.of(11, 0),
                new String[]{"Alajuela", "Heredia"},
                new Pedido[]{pedidos[0]});

        validar("Registro de entrega", true,
                estadisticas[0].registrarEntrega(entregas[0]));

        validar("Cantidad de entregas",
                1, estadisticas[0].consultarEntregas().tamaño());

        validar("Cantidad de pedidos asociados",
                1, entregas[0].getPedidos().tamaño());

        finalizarPrueba();


        iniciarPrueba("ENTREGAS CON VARIOS PEDIDOS EN ALAJUELA");

        entregas[1] = crearEntrega(
                "ENT-ALA-002", 90, LocalTime.of(15, 0),
                new String[]{"Alajuela", "San José", "Cartago"},
                new Pedido[]{pedidos[1], pedidos[2]});

        entregas[2] = crearEntrega(
                "ENT-ALA-003", 45, LocalTime.of(11, 0),
                new String[]{"Alajuela", "Heredia"},
                new Pedido[]{pedidos[3]});

        validar("Registro de entrega consolidada", true,
                estadisticas[0].registrarEntrega(entregas[1]));

        validar("Registro de entrega individual", true,
                estadisticas[0].registrarEntrega(entregas[2]));

        validar("Cantidad de entregas de Alajuela",
                3, estadisticas[0].consultarEntregas().tamaño());

        validar("Pedidos de la entrega consolidada",
                2, entregas[1].getPedidos().tamaño());

        finalizarPrueba();


        iniciarPrueba("ENTREGAS REALIZADAS EN SAN JOSE");

        entregas[3] = crearEntrega(
                "ENT-SJO-001", 60, LocalTime.of(11, 0),
                new String[]{"San José", "Heredia", "Cartago"},
                new Pedido[]{pedidos[4], pedidos[5]});

        entregas[4] = crearEntrega(
                "ENT-SJO-002", 35, LocalTime.of(15, 0),
                new String[]{"San José", "Alajuela"},
                new Pedido[]{pedidos[6]});

        validar("Primera entrega de San Jose", true,
                estadisticas[1].registrarEntrega(entregas[3]));

        validar("Segunda entrega de San Jose", true,
                estadisticas[1].registrarEntrega(entregas[4]));

        validar("Cantidad de entregas de San Jose",
                2, estadisticas[1].consultarEntregas().tamaño());

        finalizarPrueba();


        iniciarPrueba("ENTREGAS REALIZADAS EN LIMON");

        entregas[5] = crearEntrega(
                "ENT-LIM-001", 150, LocalTime.of(11, 0),
                new String[]{"Limón", "Siquirres", "Guápiles"},
                new Pedido[]{pedidos[7], pedidos[8], pedidos[10]});

        entregas[6] = crearEntrega(
                "ENT-LIM-002", 75, LocalTime.of(15, 0),
                new String[]{"Limón", "Turrialba"},
                new Pedido[]{pedidos[9]});

        validar("Primera entrega de Limon", true,
                estadisticas[2].registrarEntrega(entregas[5]));

        validar("Segunda entrega de Limon", true,
                estadisticas[2].registrarEntrega(entregas[6]));

        validar("Cantidad de entregas de Limon",
                2, estadisticas[2].consultarEntregas().tamaño());

        validar("Cantidad de entregas de Liberia",
                0, estadisticas[3].consultarEntregas().tamaño());

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR ENTREGAS INVÁLIDAS
    //**********************************************************************

    // Verifica el rechazo de entregas que no cumplen
    //     las condiciones necesarias para registrar sus pedidos.
    private static void probarEntregasInvalidas() {

        probarRechazoEntrega("ENTREGA NULA", null);

        probarRechazoEntrega("ENTREGA SIN PEDIDOS",
                crearEntregaPrueba("INV-001", new Pedido[]{}));

        probarRechazoEntrega("IDENTIFICADOR DE ENTREGA DUPLICADO",
                entregas[0]);

        probarRechazoEntrega("PEDIDO REGISTRADO EN OTRA ENTREGA",
                crearEntregaPrueba("INV-002",
                        new Pedido[]{pedidos[0]}));

        probarRechazoEntrega("PEDIDO DE OTRA SEDE",
                crearEntregaPrueba("INV-003",
                        new Pedido[]{pedidos[4]}));

        Pedido inexistente =
                new Pedido("NO-EXISTE", "Heredia");

        probarRechazoEntrega("PEDIDO INEXISTENTE",
                crearEntregaPrueba("INV-004",
                        new Pedido[]{inexistente}));

        Pedido pendiente = new Pedido("ALA-PENDIENTE", "Heredia");

        // Registra un pedido local sin confirmar.
        gestoresPedidos[0].registrarPedido(pendiente);

        probarRechazoEntrega("PEDIDO PENDIENTE",
                crearEntregaPrueba("INV-005",
                        new Pedido[]{pendiente}));

        probarRechazoEntrega("PEDIDO CANCELADO",
                crearEntregaPrueba("INV-006",
                        new Pedido[]{pedidos[12]}));

        probarRechazoEntrega("PEDIDO CONFIRMADO",
                crearEntregaPrueba("INV-007",
                        new Pedido[]{pedidos[13]}));

        probarRechazoEntrega("PEDIDO EN PROCESO DE ENTREGA",
                crearEntregaPrueba("INV-008",
                        new Pedido[]{pedidos[14]}));


        iniciarPrueba("ENTREGA CON PEDIDOS VALIDOS E INVALIDOS");

        // Genera una venta nueva que todavía no posee
        //     una entrega registrada en las estadísticas.
        pedidos[15] = crearPedido(0, "ALA-008", "Heredia",
                new int[]{5}, new int[]{2});

        completarPedido(0, pedidos[15]);

        Entrega mixta = crearEntregaPrueba(
                "ENT-MIXTA",
                new Pedido[]{pedidos[15], pedidos[12]});

        int cantidadAnterior =
                estadisticas[0].consultarEntregas().tamaño();

        validar("Rechazo de la entrega mixta",
                false, estadisticas[0].registrarEntrega(mixta));

        validar("Historial sin registros parciales",
                cantidadAnterior,
                estadisticas[0].consultarEntregas().tamaño());

        validar("Pedido valido sin entrega registrada",
                null,
                estadisticas[0].calcularRendimientoPedido("ALA-008"));

        // Verifica que el rechazo anterior no impida
        //     registrar posteriormente el pedido válido.
        Entrega corregida = crearEntregaPrueba(
                "ENT-MIXTA",
                new Pedido[]{pedidos[15]});

        validar("Registro posterior del pedido valido",
                true, estadisticas[0].registrarEntrega(corregida));

        validar("Cantidad de entregas actualizada",
                cantidadAnterior + 1,
                estadisticas[0].consultarEntregas().tamaño());

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO CREAR ENTREGA DE PRUEBA
    //**********************************************************************

    // Crea una entrega de Alajuela con una duración de 30 minutos
    //     para evaluar diferentes combinaciones de pedidos.
    private static Entrega crearEntregaPrueba(
            String id, Pedido[] pedidosEntrega) {

        return crearEntrega(
                id, 30, LocalTime.of(11, 0),
                new String[]{"Alajuela", "Heredia"},
                pedidosEntrega);
    }


    //**********************************************************************
    // MÉTODO PROBAR RECHAZO DE ENTREGA
    //**********************************************************************

    // Verifica que una entrega inválida sea rechazada
    //     sin modificar las estadísticas previamente registradas.
    private static void probarRechazoEntrega(
            String nombre, Entrega entrega) {

        iniciarPrueba(nombre);

        int cantidadAnterior =
                estadisticas[0].consultarEntregas().tamaño();

        BigDecimal ingresosAnteriores =
                estadisticas[0].calcularVentasTotales();

        validar("Entrega rechazada", false,
                estadisticas[0].registrarEntrega(entrega));

        validar("Cantidad de entregas sin cambios",
                cantidadAnterior,
                estadisticas[0].consultarEntregas().tamaño());

        validar("Ingresos sin cambios",
                ingresosAnteriores,
                estadisticas[0].calcularVentasTotales());

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR PROTECCIÓN DEL HISTORIAL
    //**********************************************************************

    // Verifica que las modificaciones realizadas sobre las copias
    //     no alteren las entregas almacenadas originalmente.
    private static void probarProteccionHistorial() {

        iniciarPrueba("PROTECCION DEL HISTORIAL DE ENTREGAS");

        ListaEnlazada<Entrega> historial =
                estadisticas[0].consultarEntregas();

        Entrega copia = historial.obtener(0);

        validar("Objeto diferente de la entrega original",
                true, copia != entregas[0]);

        validar("Identificador conservado",
                entregas[0].getId(), copia.getId());

        validar("Hora de salida conservada",
                entregas[0].getHoraSalida(), copia.getHoraSalida());

        validar("Hora de llegada conservada",
                entregas[0].getHoraLlegada(), copia.getHoraLlegada());

        validar("Tiempo de traslado conservado",
                100, copia.getTiempoTraslado());

        validar("Cantidad de pedidos conservada",
                1, copia.getPedidos().tamaño());

        validar("Cantidad de ubicaciones conservada",
                2, copia.obtenerRuta().tamaño());

        validar("Origen conservado",
                "Alajuela", copia.obtenerRuta().obtener(0));

        validar("Destino conservado",
                "Heredia", copia.obtenerRuta().obtener(1));

        // Modifica la copia obtenida mediante consultarEntregas().
        copia.agregarPedido(pedidos[1]);

        validar("Cantidad de pedidos de la copia",
                2, copia.getPedidos().tamaño());

        validar("Cantidad de pedidos del historial original",
                1, estadisticas[0].consultarEntregas()
                        .obtener(0).getPedidos().tamaño());

        // Modifica el objeto recibido originalmente por registrarEntrega().
        entregas[0].agregarPedido(pedidos[2]);

        validar("Cantidad de pedidos de la entrega externa",
                2, entregas[0].getPedidos().tamaño());

        validar("Historial protegido de modificaciones externas",
                1, estadisticas[0].consultarEntregas()
                        .obtener(0).getPedidos().tamaño());

        // Agrega una entrega a la lista devuelta por la consulta.
        historial.agregar(entregas[0]);

        validar("Cantidad de entregas de la copia",
                5, historial.tamaño());

        validar("Cantidad de entregas del historial original",
                4, estadisticas[0].consultarEntregas().tamaño());

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR PRODUCTOS ESTRELLA
    //**********************************************************************

    // Verifica los productos estrella de las cuatro sedes,
    //     incluyendo sedes sin ventas y productos empatados.
    private static void probarProductosEstrella() {

        iniciarPrueba("PRODUCTOS ESTRELLA DE LAS CUATRO SEDES");

        validarProductosEstrella(0, new String[]{"P001"});
        validarProductosEstrella(1, new String[]{"P001"});
        validarProductosEstrella(2,
                new String[]{"P002", "P003", "P004"});
        validarProductosEstrella(3, new String[]{});

        validar("Ingreso de computadora en Alajuela",
                new BigDecimal("2400000"),
                gestoresVentas[0].obtenerVentasPorProducto("P001"));

        validar("Ingreso de computadora en San Jose",
                new BigDecimal("1600000"),
                gestoresVentas[1].obtenerVentasPorProducto("P001"));

        finalizarPrueba();


        iniciarPrueba("EMPATE ENTRE TRES PRODUCTOS ESTRELLA");

        String[] productosEmpatados = {"P002", "P003", "P004"};

        for (int i = 0; i < productosEmpatados.length; i++) {

            validar("Ingresos de " + productosEmpatados[i],
                    new BigDecimal("600000"),
                    gestoresVentas[2].obtenerVentasPorProducto(
                            productosEmpatados[i]));
        }

        validarProductosEstrella(2, productosEmpatados);

        validar("Producto sin ventas excluido", false,
                contieneProducto(
                        estadisticas[2].obtenerProductosEstrella(),
                        "P006"));

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO VALIDAR PRODUCTOS ESTRELLA
    //**********************************************************************

    // Compara los productos estrella obtenidos
    //     con los productos esperados de cada sede.
    private static void validarProductosEstrella(
            int sede, String[] esperados) {

        ListaEnlazada<Producto> obtenidos =
                estadisticas[sede].obtenerProductosEstrella();

        System.out.println("\nSEDE: " + NOMBRES_SEDES[sede]);

        validar("Cantidad de productos estrella",
                esperados.length, obtenidos.tamaño());

        for (int i = 0; i < esperados.length; i++) {

            validar("Producto estrella " + esperados[i],
                    true, contieneProducto(obtenidos, esperados[i]));
        }
    }


    //**********************************************************************
    // MÉTODO CONTIENE PRODUCTO
    //**********************************************************************

    // Recorre una lista propia para determinar
    //     si contiene un producto con el código recibido.
    private static boolean contieneProducto(
            ListaEnlazada<Producto> productos, String codigo) {

        for (int i = 0; i < productos.tamaño(); i++) {

            if (productos.obtener(i).getCodigo().equals(codigo)) {

                return true;
            }
        }

        return false;
    }


    //**********************************************************************
    // MÉTODO PROBAR RENDIMIENTOS
    //**********************************************************************

    // Verifica los rendimientos individuales, los casos inválidos
    //     y los pedidos con menor rendimiento de cada sede.
    private static void probarRendimientos() {

        iniciarPrueba("CALCULO INDIVIDUAL DEL RENDIMIENTO");

        validarRendimiento(0, "ALA-001", "11000.00");
        validarRendimiento(0, "ALA-002", "18888.89");
        validarRendimiento(0, "ALA-003", "2000.00");
        validarRendimiento(0, "ALA-004", "2000.00");
        validarRendimiento(0, "ALA-008", "333.33");

        validarRendimiento(1, "SJO-001", "10000.00");
        validarRendimiento(1, "SJO-002", "20000.00");
        validarRendimiento(1, "SJO-003", "2857.14");

        validarRendimiento(2, "LIM-001", "4000.00");
        validarRendimiento(2, "LIM-002", "6000.00");
        validarRendimiento(2, "LIM-003", "4000.00");
        validarRendimiento(2, "LIM-004", "2666.67");

        finalizarPrueba();


        iniciarPrueba("RENDIMIENTO DE PEDIDOS NO VALIDOS");

        validar("Pedido inexistente", null,
                estadisticas[0].calcularRendimientoPedido("NO-EXISTE"));

        validar("Pedido de otra sede", null,
                estadisticas[0].calcularRendimientoPedido("SJO-001"));

        validar("Pedido cancelado", null,
                estadisticas[0].calcularRendimientoPedido("ALA-005"));

        validar("Pedido confirmado", null,
                estadisticas[0].calcularRendimientoPedido("ALA-006"));

        validar("Pedido en entrega", null,
                estadisticas[0].calcularRendimientoPedido("ALA-007"));

        validar("Pedido pendiente", null,
                estadisticas[3].calcularRendimientoPedido("LIB-001"));

        finalizarPrueba();


        iniciarPrueba("CODIGOS INVALIDOS Y ESPACIOS ADICIONALES");

        String[] codigosInvalidos = {null, "", "   ", "\t"};

        for (int i = 0; i < codigosInvalidos.length; i++) {

            boolean excepcion = false;

            try {

                estadisticas[0].calcularRendimientoPedido(
                        codigosInvalidos[i]);

            } catch (IllegalArgumentException e) {

                excepcion = true;

                System.out.println("Mensaje: " + e.getMessage());
            }

            validar("Codigo invalido numero " + (i + 1),
                    true, excepcion);
        }

        validarRendimiento(0, "  ALA-001  ", "11000.00");

        finalizarPrueba();


        iniciarPrueba("PEDIDOS CON MENOR RENDIMIENTO Y EMPATES");

        validarPedidosMenorRendimiento(
                0, new String[]{"ALA-008"});

        validarPedidosMenorRendimiento(
                1, new String[]{"SJO-003"});

        validarPedidosMenorRendimiento(
                2, new String[]{"LIM-004"});

        validarPedidosMenorRendimiento(
                3, new String[]{});

        // Crea una sede independiente para comprobar un empate
        //     exacto entre pedidos con montos y tiempos diferentes.
        Sede sedeEmpate = new Sede("EMP", "Sede de prueba");

        sedeEmpate.getInventario().registrarProducto(
                new ExistenciaProducto("P002", 20));

        GestorPedidos gestorEmpate = new GestorPedidos(sedeEmpate);

        GestorVentas ventasEmpate = new GestorVentas(gestorEmpate);

        EstadisticasVentas estadisticasEmpate =
                new EstadisticasVentas(
                        ventasEmpate, catalogos.obtener(0), gestorEmpate);

        Pedido primero = new Pedido("EMP-001", "Heredia");

        primero.agregarDetalle(new DetallePedido(
                "P002", 1, new BigDecimal("20000")));

        Pedido segundo = new Pedido("EMP-002", "Cartago");

        segundo.agregarDetalle(new DetallePedido(
                "P002", 2, new BigDecimal("20000")));

        Pedido tercero = new Pedido("EMP-003", "San José");

        tercero.agregarDetalle(new DetallePedido(
                "P002", 3, new BigDecimal("20000")));

        Pedido[] pedidosEmpate = {primero, segundo, tercero};

        int[] tiempos = {20, 40, 30};

        for (int i = 0; i < pedidosEmpate.length; i++) {

            Pedido actual = pedidosEmpate[i];

            validar("Registro del pedido", true,
                    gestorEmpate.registrarPedido(actual));

            validar("Confirmacion del pedido", true,
                    gestorEmpate.confirmarPedido(actual.getId()));

            validar("Inicio de entrega", true,
                    gestorEmpate.iniciarEntrega(actual.getId()));

            validar("Finalizacion de entrega", true,
                    gestorEmpate.completarEntrega(
                            actual.getId(), "V-" + actual.getId()));

            Entrega entrega = crearEntrega(
                    "ENT-" + actual.getId(),
                    tiempos[i], LocalTime.of(11, 0),
                    new String[]{"Origen", actual.getDestino()},
                    new Pedido[]{actual});

            validar("Registro de entrega", true,
                    estadisticasEmpate.registrarEntrega(entrega));
        }

        validar("Rendimiento del primer pedido",
                new BigDecimal("1000.00"),
                estadisticasEmpate.calcularRendimientoPedido("EMP-001"));

        validar("Rendimiento del segundo pedido",
                new BigDecimal("1000.00"),
                estadisticasEmpate.calcularRendimientoPedido("EMP-002"));

        validar("Rendimiento del tercer pedido",
                new BigDecimal("2000.00"),
                estadisticasEmpate.calcularRendimientoPedido("EMP-003"));

        ListaEnlazada<Pedido> resultado =
                estadisticasEmpate.obtenerPedidosMenorRendimiento();

        validar("Cantidad de pedidos empatados",
                2, resultado.tamaño());

        validar("Primer pedido incluido", true,
                contienePedido(resultado, "EMP-001"));

        validar("Segundo pedido incluido", true,
                contienePedido(resultado, "EMP-002"));

        validar("Tercer pedido excluido", false,
                contienePedido(resultado, "EMP-003"));

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO VALIDAR RENDIMIENTO
    //**********************************************************************

    // Compara el rendimiento obtenido de un pedido
    //     con un resultado esperado establecido previamente.
    private static void validarRendimiento(
            int sede, String id, String esperado) {

        validar("Rendimiento de " + id,
                new BigDecimal(esperado),
                estadisticas[sede].calcularRendimientoPedido(id));
    }


    //**********************************************************************
    // MÉTODO VALIDAR PEDIDOS DE MENOR RENDIMIENTO
    //**********************************************************************

    // Verifica la cantidad y los códigos de los pedidos
    //     que presentan el menor rendimiento de cada sede.
    private static void validarPedidosMenorRendimiento(
            int sede, String[] esperados) {

        ListaEnlazada<Pedido> resultado =
                estadisticas[sede].obtenerPedidosMenorRendimiento();

        System.out.println("\nSEDE: " + NOMBRES_SEDES[sede]);

        validar("Cantidad de pedidos de menor rendimiento",
                esperados.length, resultado.tamaño());

        for (int i = 0; i < esperados.length; i++) {

            validar("Pedido esperado " + esperados[i],
                    true, contienePedido(resultado, esperados[i]));
        }
    }


    //**********************************************************************
    // MÉTODO CONTIENE PEDIDO
    //**********************************************************************

    // Recorre una lista propia para determinar
    //     si contiene un pedido con el código recibido.
    private static boolean contienePedido(
            ListaEnlazada<Pedido> lista, String id) {

        for (int i = 0; i < lista.tamaño(); i++) {

            if (lista.obtener(i).getId().equals(id)) {

                return true;
            }
        }

        return false;
    }


    //**********************************************************************
    // MÉTODO PROBAR TIEMPO CERO
    //**********************************************************************

    // Verifica que una entrega de cero minutos no genere
    //     una división entre cero ni un rendimiento incorrecto.
    private static void probarTiempoCero() {

        iniciarPrueba("ENTREGA CON TIEMPO DE TRASLADO CERO");

        Pedido pedido = crearPedido(
                1, "SJO-004", "San José",
                new int[]{5}, new int[]{1});

        completarPedido(1, pedido);

        entregas[7] = crearEntrega(
                "ENT-SJO-003", 0, LocalTime.of(11, 0),
                new String[]{"San José"},
                new Pedido[]{pedido});

        validar("Registro de entrega con tiempo cero", true,
                estadisticas[1].registrarEntrega(entregas[7]));

        validar("Rendimiento no calculable", null,
                estadisticas[1].calcularRendimientoPedido("SJO-004"));

        validar("Pedido excluido del menor rendimiento", false,
                contienePedido(
                        estadisticas[1].obtenerPedidosMenorRendimiento(),
                        "SJO-004"));

        validarPedidosMenorRendimiento(
                1, new String[]{"SJO-003"});

        validar("Cantidad de ventas de San Jose",
                4, gestoresVentas[1].getCantidadVentas());

        validar("Cantidad de entregas de San Jose",
                3, estadisticas[1].consultarEntregas().tamaño());

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR VENTAS TOTALES
    //**********************************************************************

    // Verifica los ingresos de cada sede y comprueba
    //     que las ventas afecten únicamente su inventario local.
    private static void probarVentasTotales() {

        iniciarPrueba("VENTAS TOTALES E INDEPENDENCIA DE INVENTARIOS");

        BigDecimal[] ingresosEsperados = {
                new BigDecimal("3080000"),
                new BigDecimal("1905000"),
                new BigDecimal("2200000"),
                BigDecimal.ZERO
        };

        int[] ventasEsperadas = {5, 4, 4, 0};

        int[][] existenciasEsperadas = {
                {18, 45, 37, 80, 17, 13},
                {12, 30, 23, 40, 10, 19},
                {8, 20, 14, 40, 15, 30},
                {15, 40, 30, 60, 12, 25}
        };

        int[][] reservasEsperadas = {
                {0, 3, 0, 2, 0, 0},
                {0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0},
                {0, 0, 0, 0, 0, 0}
        };

        BigDecimal totalGeneral = BigDecimal.ZERO;

        for (int i = 0; i < sedes.length; i++) {

            System.out.println("\nSEDE: " + NOMBRES_SEDES[i]);

            BigDecimal ingreso =
                    estadisticas[i].calcularVentasTotales();

            validar("Ingresos totales de la sede",
                    ingresosEsperados[i], ingreso);

            validar("Cantidad de ventas",
                    ventasEsperadas[i],
                    gestoresVentas[i].getCantidadVentas());

            totalGeneral = totalGeneral.add(ingreso);

            Inventario inventario = sedes[i].getInventario();

            for (int j = 0; j < CODIGOS_PRODUCTOS.length; j++) {

                String codigo = CODIGOS_PRODUCTOS[j];

                System.out.println("\nPRODUCTO: " + codigo);

                validar("Cantidad total",
                        existenciasEsperadas[i][j],
                        inventario.consultarCantidadTotal(codigo));

                validar("Cantidad reservada",
                        reservasEsperadas[i][j],
                        inventario.consultarCantidadReservada(codigo));

                validar("Cantidad disponible",
                        existenciasEsperadas[i][j]
                                - reservasEsperadas[i][j],
                        inventario.consultarDisponibles(codigo));
            }
        }

        validar("Ingresos acumulados de las cuatro sedes",
                new BigDecimal("7185000"), totalGeneral);

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR REPORTES
    //**********************************************************************

    // Verifica que cada reporte presente las estadísticas
    //     correspondientes únicamente a su sede.
    private static void probarReportes() {

        iniciarPrueba("GENERACION Y VALIDACION DE REPORTES");

        String[] ingresos = {
                "3080000", "1905000", "2200000", "0"
        };

        int[] ventas = {5, 4, 4, 0};

        int[] cantidadEntregas = {4, 3, 2, 0};

        for (int i = 0; i < estadisticas.length; i++) {

            String reporte = estadisticas[i].generarReporte();

            System.out.println("\nREPORTE GENERADO:");
            System.out.println(reporte);

            validar("Encabezado del reporte", true,
                    reporte.contains("ESTADISTICAS DE VENTAS"));

            validar("Codigo de la sede", true,
                    reporte.contains("Sede: " + CODIGOS_SEDES[i]));

            validar("Cantidad de ventas", true,
                    reporte.contains("Cantidad de ventas: " + ventas[i]));

            validar("Cantidad de entregas", true,
                    reporte.contains("Cantidad de entregas realizadas: "
                            + cantidadEntregas[i]));

            validar("Ingresos totales", true,
                    reporte.contains("Ingresos totales: CRC "
                            + ingresos[i]));

            validar("Seccion de productos estrella", true,
                    reporte.contains("PRODUCTOS ESTRELLA"));

            validar("Seccion de menor rendimiento", true,
                    reporte.contains("PEDIDOS CON MENOR RENDIMIENTO"));

            // Verifica que el reporte no incluya pedidos
            //     pertenecientes a las otras sedes.
            for (int j = 0; j < CODIGOS_SEDES.length; j++) {

                if (i != j) {

                    validar("Sin pedidos de " + NOMBRES_SEDES[j],
                            false, reporte.contains(
                                    "Pedido: " + CODIGOS_SEDES[j] + "-"));
                }
            }

            if (i == 3) {

                validar("Mensaje sin productos estrella", true,
                        reporte.contains("No existen productos estrella."));

                validar("Mensaje sin rendimientos", true,
                        reporte.contains(
                                "No existen pedidos con rendimiento calculable."));
            }
        }

        validar("Producto estrella de Alajuela", true,
                estadisticas[0].generarReporte()
                        .contains("Producto: Computadora"));

        validar("Pedido de menor rendimiento de Alajuela", true,
                estadisticas[0].generarReporte()
                        .contains("Pedido: ALA-008"));

        validar("Pedido de menor rendimiento de San Jose", true,
                estadisticas[1].generarReporte()
                        .contains("Pedido: SJO-003"));

        validar("Producto estrella Teclado en Limon", true,
                estadisticas[2].generarReporte()
                        .contains("Producto: Teclado"));

        validar("Producto estrella Monitor en Limon", true,
                estadisticas[2].generarReporte()
                        .contains("Producto: Monitor"));

        validar("Producto estrella Mouse en Limon", true,
                estadisticas[2].generarReporte()
                        .contains("Producto: Mouse"));

        finalizarPrueba();
    }


    //**********************************************************************
    // MÉTODO PROBAR AUSENCIA DE RENDIMIENTOS
    //**********************************************************************

    // Verifica cuatro situaciones sin rendimientos calculables,
    //     utilizando una sede independiente de las pruebas anteriores.
    private static void probarAusenciaRendimientos() {

        iniciarPrueba("INVENTARIO SIN PEDIDOS NI VENTAS");

        Sede sede = new Sede("AUS", "Sede de prueba");
        ArbolAVL<Producto> catalogo = crearCatalogoAdicional(sede);
        GestorPedidos gestor = new GestorPedidos(sede);
        GestorVentas ventas = new GestorVentas(gestor);
        EstadisticasVentas datos = new EstadisticasVentas(
                ventas, catalogo, gestor);

        validar("Productos en inventario", 6,
                sede.getInventario().getCantidadProductos());
        validar("Cantidad de pedidos", 0, gestor.getCantidadPedidos());
        validar("Cantidad de ventas", 0, ventas.getCantidadVentas());
        validar("Ingresos", BigDecimal.ZERO, datos.calcularVentasTotales());
        validarAusenciaRendimientos(datos, 0);
        finalizarPrueba();

        iniciarPrueba("PEDIDOS SIN COMPLETAR SU ENTREGA");

        Pedido pendiente = crearPedidoAdicional(gestor, catalogo,
                "AUS-001", "Heredia", 1, 1);
        Pedido confirmado = crearPedidoAdicional(gestor, catalogo,
                "AUS-002", "Heredia", 2, 1);
        Pedido cancelado = crearPedidoAdicional(gestor, catalogo,
                "AUS-003", "Heredia", 3, 1);

        validar("Confirmacion", true, gestor.confirmarPedido(confirmado.getId()));
        validar("Confirmacion previa a cancelacion", true,
                gestor.confirmarPedido(cancelado.getId()));
        validar("Cancelacion", true, gestor.cancelarPedido(cancelado.getId()));
        validar("Estado pendiente", EstadoPedido.PENDIENTE, pendiente.getEstado());
        validar("Estado confirmado", EstadoPedido.CONFIRMADO, confirmado.getEstado());
        validar("Estado cancelado", EstadoPedido.CANCELADO, cancelado.getEstado());
        validar("Cantidad de pedidos", 3, gestor.getCantidadPedidos());
        validar("Cantidad de ventas", 0, ventas.getCantidadVentas());
        validar("Reserva del pedido cancelado", 0,
                sede.getInventario().consultarCantidadReservada("P004"));
        for (Pedido pedido : new Pedido[]{pendiente, confirmado, cancelado}) {
            validar("Rendimiento de " + pedido.getId(), null,
                    datos.calcularRendimientoPedido(pedido.getId()));
        }
        validarAusenciaRendimientos(datos, 0);
        finalizarPrueba();

        iniciarPrueba("VENTAS SIN ENTREGAS REGISTRADAS EN ESTADISTICAS");

        Pedido primero = crearPedidoAdicional(gestor, catalogo,
                "AUS-004", "Sede de prueba", 1, 2);
        Pedido segundo = crearPedidoAdicional(gestor, catalogo,
                "AUS-005", "Sede de prueba", 2, 1);
        completarPedidoAdicional(gestor, ventas, primero);
        completarPedidoAdicional(gestor, ventas, segundo);
        validar("Cantidad de ventas", 2, ventas.getCantidadVentas());
        validar("Ingresos", new BigDecimal("140000"), datos.calcularVentasTotales());
        validar("Rendimiento del primer pedido", null,
                datos.calcularRendimientoPedido(primero.getId()));
        validar("Rendimiento del segundo pedido", null,
                datos.calcularRendimientoPedido(segundo.getId()));
        validarAusenciaRendimientos(datos, 0);
        finalizarPrueba();

        iniciarPrueba("VENTAS CON TIEMPOS DE TRASLADO CERO");

        Entrega entrega = crearEntrega("ENT-AUS-001", 0, LocalTime.of(11, 0),
                new String[]{"Sede de prueba"}, new Pedido[]{primero, segundo});
        validar("Registro de entrega", true, datos.registrarEntrega(entrega));
        validar("Tiempo de traslado", 0, entrega.getTiempoTraslado());
        validar("Pedidos asociados", 2, entrega.getPedidos().tamaño());
        validar("Cantidad de ventas", 2, ventas.getCantidadVentas());
        validar("Ingresos conservados", new BigDecimal("140000"),
                datos.calcularVentasTotales());
        validar("Rendimiento del primer pedido", null,
                datos.calcularRendimientoPedido(primero.getId()));
        validar("Rendimiento del segundo pedido", null,
                datos.calcularRendimientoPedido(segundo.getId()));
        validarAusenciaRendimientos(datos, 1);
        finalizarPrueba();
    }

    //**********************************************************************
    // MÉTODO VALIDAR AUSENCIA DE RENDIMIENTOS
    //**********************************************************************

    // Comprueba que la lista esté vacía y que el reporte
    //     presente el mensaje correspondiente sin incluir pedidos.
    private static void validarAusenciaRendimientos(
            EstadisticasVentas datos, int entregasEsperadas) {

        validar("Cantidad de entregas", entregasEsperadas,
                datos.consultarEntregas().tamaño());
        validar("Cantidad de pedidos de menor rendimiento", 0,
                datos.obtenerPedidosMenorRendimiento().tamaño());
        String reporte = datos.generarReporte();
        System.out.println("\nREPORTE GENERADO:");
        System.out.println(reporte);
        validar("Seccion sin rendimientos", true, reporte.contains(
                "PEDIDOS CON MENOR RENDIMIENTO\n"
                        + "----------------------------------------\n"
                        + "No existen pedidos con rendimiento calculable."));
        validar("Sin pedidos en el reporte", false, reporte.contains("Pedido: "));
    }

    //**********************************************************************
    // MÉTODO PROBAR EMPATES MÚLTIPLES DE RENDIMIENTO
    //**********************************************************************

    // Verifica empates entre tres pedidos con montos iguales
    //     y con montos diferentes pero rendimientos equivalentes.
    private static void probarEmpatesMultiplesRendimiento() {

        probarGrupoEmpatado("EMPATE DE TRES PEDIDOS CON IGUAL MONTO Y TIEMPO",
                "EMP", 1, new int[]{1, 2, 3, 0, 4},
                new int[]{5, 1, 10, 2, 3}, new int[]{50, 50, 50, 50, 60},
                new int[]{100000, 100000, 100000, 400000, 270000},
                new String[]{"2000.00", "2000.00", "2000.00", "8000.00", "4500.00"});

        probarGrupoEmpatado("EMPATE DE TRES PEDIDOS CON DIFERENTES MONTOS Y TIEMPOS",
                "EMP", 6, new int[]{1, 3, 1, 1, 2},
                new int[]{1, 4, 3, 3, 1}, new int[]{20, 40, 60, 30, 25},
                new int[]{20000, 40000, 60000, 60000, 100000},
                new String[]{"1000.00", "1000.00", "1000.00", "2000.00", "4000.00"});
    }

    //**********************************************************************
    // MÉTODO PROBAR GRUPO EMPATADO
    //**********************************************************************

    // Genera cinco ventas independientes y comprueba que solamente
    //     los tres pedidos empatados aparezcan en las estadísticas.
    private static void probarGrupoEmpatado(String nombre, String codigo,
            int inicio, int[] productos, int[] cantidades, int[] tiempos,
            int[] montos, String[] rendimientos) {

        iniciarPrueba(nombre);
        Sede sede = new Sede(codigo, "Sede de prueba");
        ArbolAVL<Producto> catalogo = crearCatalogoAdicional(sede);
        GestorPedidos gestor = new GestorPedidos(sede);
        GestorVentas ventas = new GestorVentas(gestor);
        EstadisticasVentas datos = new EstadisticasVentas(ventas, catalogo, gestor);
        Pedido[] grupo = new Pedido[5];
        BigDecimal totalEsperado = BigDecimal.ZERO;

        // Registra primero un pedido de mayor rendimiento
        //     para comprobar que sea reemplazado por los menores.
        int[] orden = {3, 0, 1, 2, 4};
        for (int i = 0; i < orden.length; i++) {
            int posicion = orden[i];
            String id = codigo + "-00" + (inicio + posicion);
            if (inicio + posicion >= 10) {
                id = codigo + "-0" + (inicio + posicion);
            }
            Pedido pedido = crearPedidoAdicional(gestor, catalogo, id,
                    "Heredia", productos[posicion], cantidades[posicion]);
            grupo[posicion] = pedido;
            completarPedidoAdicional(gestor, ventas, pedido);
            validar("Monto de venta " + id, BigDecimal.valueOf(montos[posicion]),
                    ventas.buscarVenta("V-" + id).getTotal());
            totalEsperado = totalEsperado.add(BigDecimal.valueOf(montos[posicion]));
            Entrega entrega = crearEntrega("ENT-" + id, tiempos[posicion],
                    LocalTime.of(11, 0), new String[]{"Sede de prueba", "Heredia"},
                    new Pedido[]{pedido});
            validar("Registro de entrega " + id, true, datos.registrarEntrega(entrega));
            validar("Rendimiento de " + id, new BigDecimal(rendimientos[posicion]),
                    datos.calcularRendimientoPedido(id));
        }

        validar("Cantidad de ventas", 5, ventas.getCantidadVentas());
        validar("Cantidad de entregas", 5, datos.consultarEntregas().tamaño());
        validar("Ingresos totales", totalEsperado, datos.calcularVentasTotales());
        ListaEnlazada<Pedido> resultado = datos.obtenerPedidosMenorRendimiento();
        validar("Cantidad de pedidos empatados", 3, resultado.tamaño());
        String reporte = datos.generarReporte();
        System.out.println("\nREPORTE GENERADO:");
        System.out.println(reporte);
        validar("Seccion de menor rendimiento", true,
                reporte.contains("PEDIDOS CON MENOR RENDIMIENTO"));
        validar("Sin mensaje de ausencia de rendimientos", false,
                reporte.contains("No existen pedidos con rendimiento calculable."));

        // Comprueba la inclusion de los tres pedidos empatados
        //     y la exclusion de los dos pedidos de mayor rendimiento.
        for (int i = 0; i < grupo.length; i++) {
            String id = grupo[i].getId();
            boolean esperado = i < 3;
            validar("Pedido incluido en lista: " + id, esperado,
                    contienePedido(resultado, id));
            validar("Pedido incluido en reporte: " + id, esperado,
                    reporte.contains("Pedido: " + id + "\n"));
            if (esperado) {
                validar("Detalle del rendimiento en reporte: " + id, true,
                        reporte.contains("Pedido: " + id + "\nDestino: Heredia\n"
                                + "Rendimiento: CRC " + rendimientos[i] + " por minuto"));
            }
        }
        finalizarPrueba();
    }

    //**********************************************************************
    // MÉTODO CREAR CATÁLOGO ADICIONAL
    //**********************************************************************

    // Crea un catálogo y un inventario independientes
    //     sin modificar los datos de las cuatro sedes originales.
    private static ArbolAVL<Producto> crearCatalogoAdicional(Sede sede) {

        ArbolAVL<Producto> catalogo = new ArbolAVL<>();
        for (int i = 0; i < CODIGOS_PRODUCTOS.length; i++) {
            Producto producto = new Producto(CODIGOS_PRODUCTOS[i],
                    NOMBRES_PRODUCTOS[i], "Producto de prueba", "Tecnologia y oficina",
                    BigDecimal.valueOf(PRECIOS[i]));
            // Clase ArbolAVL, método insertar(T elemento).
            validar("Registro en catalogo: " + producto.getCodigo(), true,
                    catalogo.insertar(producto));
            // Clase Inventario, método registrarProducto(ExistenciaProducto existencia).
            validar("Registro en inventario: " + producto.getCodigo(), true,
                    sede.getInventario().registrarProducto(
                            new ExistenciaProducto(producto.getCodigo(), 50)));
        }
        return catalogo;
    }

    //**********************************************************************
    // MÉTODO CREAR PEDIDO ADICIONAL
    //**********************************************************************

    // Crea y registra un pedido en el gestor independiente
    //     utilizando el precio del producto de su catálogo.
    private static Pedido crearPedidoAdicional(GestorPedidos gestor,
            ArbolAVL<Producto> catalogo, String id, String destino,
            int posicion, int cantidad) {

        // Clase ArbolAVL, método buscar(String codigo).
        Producto producto = catalogo.buscar(CODIGOS_PRODUCTOS[posicion]);
        Pedido pedido = new Pedido(id, destino);
        // Clase Pedido, método agregarDetalle(DetallePedido detalle).
        pedido.agregarDetalle(new DetallePedido(producto.getCodigo(),
                cantidad, producto.getPrecio()));
        System.out.println("\nPEDIDO: " + id);
        System.out.println("Producto: " + producto.getNombre());
        System.out.println("Cantidad: " + cantidad);
        validar("Monto del pedido", BigDecimal.valueOf(PRECIOS[posicion])
                .multiply(BigDecimal.valueOf(cantidad)), pedido.getTotal());
        validar("Registro del pedido", true, gestor.registrarPedido(pedido));
        validar("Estado inicial", EstadoPedido.PENDIENTE, pedido.getEstado());
        return pedido;
    }

    //**********************************************************************
    // MÉTODO COMPLETAR PEDIDO ADICIONAL
    //**********************************************************************

    // Completa el proceso del pedido mediante el gestor independiente
    //     y verifica que se genere la venta correspondiente.
    private static void completarPedidoAdicional(GestorPedidos gestor,
            GestorVentas ventas, Pedido pedido) {

        String id = pedido.getId();
        int cantidadAnterior = ventas.getCantidadVentas();
        validar("Confirmacion de " + id, true, gestor.confirmarPedido(id));
        validar("Estado confirmado", EstadoPedido.CONFIRMADO, pedido.getEstado());
        validar("Inicio de entrega", true, gestor.iniciarEntrega(id));
        validar("Estado en entrega", EstadoPedido.EN_ENTREGA, pedido.getEstado());
        validar("Finalizacion de entrega", true, gestor.completarEntrega(id, "V-" + id));
        validar("Estado entregado", EstadoPedido.ENTREGADO, pedido.getEstado());
        validar("Venta generada", cantidadAnterior + 1, ventas.getCantidadVentas());
        validar("Venta localizada", true, ventas.buscarVenta("V-" + id) != null);
    }


    //**********************************************************************
    // MÉTODO INICIAR PRUEBA
    //**********************************************************************

    // Identifica el inicio de cada escenario
    //     y conserva la cantidad de validaciones anteriores.
    private static void iniciarPrueba(String nombre) {

        cantidadEscenarios++;

        correctasIniciales = correctas;
        incorrectasIniciales = incorrectas;

        System.out.println("\n========================================");
        System.out.println("INICIO DE PRUEBA " + cantidadEscenarios);
        System.out.println("ESCENARIO: " + nombre);
        System.out.println("========================================");
    }


    //**********************************************************************
    // MÉTODO VALIDAR RESULTADOS
    //**********************************************************************

    // Compara el resultado esperado con el resultado obtenido
    //     y contabiliza las validaciones correctas e incorrectas.
    private static void validar(
            String descripcion, Object esperado, Object obtenido) {

        boolean resultado;

        // Compara valores monetarios sin considerar
        //     diferencias en la cantidad de decimales.
        if (esperado instanceof BigDecimal
                && obtenido instanceof BigDecimal) {

            resultado = ((BigDecimal) esperado)
                    .compareTo((BigDecimal) obtenido) == 0;

        } else if (esperado == null) {

            resultado = obtenido == null;

        } else {

            resultado = esperado.equals(obtenido);
        }

        System.out.println("\nVALIDACION: " + descripcion);
        System.out.println("Resultado esperado: " + esperado);
        System.out.println("Resultado obtenido: " + obtenido);

        if (resultado) {

            correctas++;

            System.out.println("Resultado: EXITOSO");

        } else {

            incorrectas++;

            System.out.println("Resultado: INCORRECTO");
        }
    }


    //**********************************************************************
    // MÉTODO FINALIZAR PRUEBA
    //**********************************************************************

    // Presenta los resultados individuales del escenario
    //     y determina si todas sus validaciones fueron correctas.
    private static void finalizarPrueba() {

        int correctasEscenario =
                correctas - correctasIniciales;

        int incorrectasEscenario =
                incorrectas - incorrectasIniciales;

        System.out.println("\n----------------------------------------");
        System.out.println("FIN DE PRUEBA " + cantidadEscenarios);

        System.out.println("Validaciones realizadas: "
                + (correctasEscenario + incorrectasEscenario));

        System.out.println("Validaciones correctas: "
                + correctasEscenario);

        System.out.println("Validaciones incorrectas: "
                + incorrectasEscenario);

        if (incorrectasEscenario == 0) {

            escenariosExitosos++;

            System.out.println("RESULTADO DEL ESCENARIO: EXITOSO");

        } else {

            escenariosIncorrectos++;

            System.out.println("RESULTADO DEL ESCENARIO: INCORRECTO");
        }

        System.out.println("----------------------------------------");
    }


    //**********************************************************************
    // MÉTODO MOSTRAR RESUMEN
    //**********************************************************************

    // Presenta el resultado general de todos los escenarios
    //     y el porcentaje de validaciones correctas.
    private static void mostrarResumen() {

        int totalValidaciones = correctas + incorrectas;

        double porcentaje = 0;

        if (totalValidaciones > 0) {

            porcentaje = correctas * 100.0 / totalValidaciones;
        }

        System.out.println("\n========================================");
        System.out.println("RESUMEN GENERAL DE PRUEBAS");
        System.out.println("========================================");

        System.out.println("Escenarios ejecutados: "
                + cantidadEscenarios);

        System.out.println("Escenarios exitosos: "
                + escenariosExitosos);

        System.out.println("Escenarios incorrectos: "
                + escenariosIncorrectos);

        System.out.println("Total de validaciones: "
                + totalValidaciones);

        System.out.println("Validaciones correctas: " + correctas);

        System.out.println("Validaciones incorrectas: " + incorrectas);

        System.out.printf("Porcentaje de exito: %.2f%%%n", porcentaje);

        if (incorrectas == 0) {

            System.out.println("RESULTADO GENERAL: EXITOSO");

        } else {

            System.out.println("RESULTADO GENERAL: INCORRECTO");
        }

        System.out.println("========================================");

        if (incorrectas > 0) {

            throw new AssertionError(
                    "Se encontraron validaciones incorrectas");
        }
    }
}
