
package convitec.ventas;

// Se importa la clase Sede para crear las cuatro sedes.
import convitec.modelo.Sede;

// Se importa la clase Producto para crear el catálogo de prueba.
import convitec.modelo.Producto;

// Se importa la clase ExistenciaProducto,
// para registrar las existencias de cada sede.
import convitec.inventario.ExistenciaProducto;

// Se importa la clase Pedido para crear los pedidos.
import convitec.modelo.Pedido;

// Se importa la clase DetallePedido,
// para establecer los productos, cantidades y precios.
import convitec.modelo.DetallePedido;

// Se importa la clase GestorPedidos,
// para generar las ventas mediante pedidos entregados.
import convitec.pedidos.GestorPedidos;

// Se importa la clase Venta para consultar las ventas.
import convitec.modelo.Venta;

// Se importa la estructura de datos desarrollada en el proyecto.
import convitec.estructuras.ListaEnlazada;

// Se importa BigDecimal para realizar cálculos monetarios.
import java.math.BigDecimal;

// Clase encargada de realizar pruebas avanzadas de GestorVentas,
// utilizando diferentes comportamientos comerciales,
// ingresos por producto, empates y sedes sin ventas.
public class PruebaGestorVentasAvanzada {

    private static int correctas = 0;
    private static int incorrectas = 0;

    private static int numeroPrueba = 0;

    private static int escenariosCorrectos = 0;
    private static int escenariosIncorrectos = 0;

    private static int correctasIniciales = 0;
    private static int incorrectasIniciales = 0;

    // Catálogo utilizado durante las pruebas.
    private static Producto[] productos;

    // Sedes independientes.
    private static Sede alajuela;
    private static Sede sanJose;
    private static Sede limon;
    private static Sede liberia;

    // Gestores de ventas correspondientes a cada sede.
    private static GestorVentas ventasALA;
    private static GestorVentas ventasSJO;
    private static GestorVentas ventasLIM;
    private static GestorVentas ventasLIB;

    // Ingresos esperados por producto en cada sede.
    private static final String[] ingresosALA = {
            "2400000", "100000", "300000",
            "0", "260000", "0"
    };

    private static final String[] ingresosSJO = {
            "1600000", "0", "200000",
            "100000", "0", "0"
    };

    private static final String[] ingresosLIM = {
            "400000", "600000", "600000",
            "600000", "0", "0"
    };

    private static final String[] ingresosLIB = {
            "0", "0", "0", "0", "0", "0"
    };

    //**********************************************************************
    // MÉTODO PRINCIPAL
    //**********************************************************************

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println(" PRUEBAS AVANZADAS DE GESTOR DE VENTAS");
        System.out.println("========================================");

        // Prepara los datos antes de ejecutar los escenarios.
        try {

            prepararDatos();

        } catch (RuntimeException e) {

            System.out.println("ERROR AL PREPARAR LOS DATOS");
            System.out.println(e.getMessage());
            System.out.println("No se ejecutarán las pruebas.");

            return;
        }

        probarCodigosSedes();
        probarCantidadVentas();

        probarHistorial("Alajuela", ventasALA,
                new String[]{
                        "V-ALA-001", "V-ALA-002",
                        "V-ALA-003", "V-ALA-004"
                });

        probarHistorial("San José", ventasSJO,
                new String[]{
                        "V-SJO-001", "V-SJO-002",
                        "V-SJO-003"
                });

        probarHistorial("Limón", ventasLIM,
                new String[]{
                        "V-LIM-001", "V-LIM-002",
                        "V-LIM-003", "V-LIM-004"
                });

        probarHistorialVacio();

        probarIngresos("Alajuela", ventasALA, ingresosALA);
        probarIngresos("San José", ventasSJO, ingresosSJO);
        probarIngresos("Limón", ventasLIM, ingresosLIM);
        probarIngresos("Liberia", ventasLIB, ingresosLIB);

        probarMayorIngreso("Alajuela", ventasALA,
                "P001", "2400000");

        probarMayorIngreso("San José", ventasSJO,
                "P001", "1600000");

        probarMismoProductoDiferentesIngresos();
        probarEmpateTresProductos();
        probarSedeSinVentas();
        probarProductoNuncaVendido();
        probarPreciosHistoricos();
        probarMontosTotales();
        probarBusquedaVentas();
        probarBusquedaOtrasSedes();
        probarBusquedaInvalida();
        probarVentasPorPosicion();
        probarHistorialTemporal();
        probarHistorialRepetido();
        probarIngresosRepetidos();
        probarCodigosEspeciales();
        probarExcepcionesPosiciones();
        probarExcepcionesCodigos();
        probarCalcularRendimiento();
        probarRendimientoNull();

        mostrarResumen();
    }

    //**********************************************************************
    // PREPARAR LOS DATOS DE PRUEBA
    //**********************************************************************

    // Crea los productos, inventarios y pedidos,
    // necesarios para realizar las pruebas de GestorVentas.
    private static void prepararDatos() {

        System.out.println("\n========================================");
        System.out.println("INICIO DE PREPARACIÓN DE DATOS");
        System.out.println("========================================");

        productos = new Producto[]{

                new Producto("P001", "Computadora", "",
                        "Tecnología", new BigDecimal("200000")),

                new Producto("P002", "Teclado", "",
                        "Tecnología", new BigDecimal("20000")),

                new Producto("P003", "Monitor", "",
                        "Tecnología", new BigDecimal("100000")),

                new Producto("P004", "Mouse", "",
                        "Tecnología", new BigDecimal("10000")),

                new Producto("P005", "Impresora", "",
                        "Tecnología", new BigDecimal("90000")),

                new Producto("P006", "Archivador", "",
                        "Oficina", new BigDecimal("5000"))
        };

        alajuela = new Sede("ALA", "Alajuela");
        sanJose = new Sede("SJO", "San José");
        limon = new Sede("LIM", "Limón");
        liberia = new Sede("LIB", "Liberia");

        // Registra cantidades diferentes en cada sede.
        cargarInventario(alajuela,
                new int[]{30, 50, 40, 80, 20, 15});

        cargarInventario(sanJose,
                new int[]{20, 30, 25, 50, 10, 20});

        cargarInventario(limon,
                new int[]{10, 50, 20, 100, 15, 30});

        cargarInventario(liberia,
                new int[]{15, 40, 30, 60, 12, 25});

        // Clase GestorPedidos, constructor GestorPedidos(Sede).
        GestorPedidos pedidosALA = new GestorPedidos(alajuela);
        GestorPedidos pedidosSJO = new GestorPedidos(sanJose);
        GestorPedidos pedidosLIM = new GestorPedidos(limon);
        GestorPedidos pedidosLIB = new GestorPedidos(liberia);

        ventasALA = new GestorVentas(pedidosALA);
        ventasSJO = new GestorVentas(pedidosSJO);
        ventasLIM = new GestorVentas(pedidosLIM);
        ventasLIB = new GestorVentas(pedidosLIB);

        // ALAJUELA: Cuatro pedidos entregados.

        generarVenta(pedidosALA, "ALA-001", "Heredia",
                new int[]{0, 1},
                new int[]{5, 5},
                new String[]{"200000", "20000"});

        generarVenta(pedidosALA, "ALA-002", "Cartago",
                new int[]{0, 2},
                new int[]{7, 3},
                new String[]{"200000", "100000"});

        generarVenta(pedidosALA, "ALA-003", "San José",
                new int[]{4},
                new int[]{2},
                new String[]{"90000"});

        // La impresora se vende a un precio diferente.
        generarVenta(pedidosALA, "ALA-004", "Heredia",
                new int[]{4},
                new int[]{1},
                new String[]{"80000"});

        // SAN JOSÉ: Tres pedidos entregados.

        generarVenta(pedidosSJO, "SJO-001", "Heredia",
                new int[]{0},
                new int[]{3},
                new String[]{"200000"});

        generarVenta(pedidosSJO, "SJO-002", "Cartago",
                new int[]{0, 2},
                new int[]{5, 2},
                new String[]{"200000", "100000"});

        generarVenta(pedidosSJO, "SJO-003", "Alajuela",
                new int[]{3},
                new int[]{10},
                new String[]{"10000"});

        // LIMÓN: Cuatro pedidos entregados.

        generarVenta(pedidosLIM, "LIM-001", "Siquirres",
                new int[]{1, 2, 3},
                new int[]{10, 2, 20},
                new String[]{"20000", "100000", "10000"});

        generarVenta(pedidosLIM, "LIM-002", "Guápiles",
                new int[]{1, 2, 3},
                new int[]{15, 3, 30},
                new String[]{"20000", "100000", "10000"});

        generarVenta(pedidosLIM, "LIM-003", "Turrialba",
                new int[]{1, 2, 3},
                new int[]{5, 1, 10},
                new String[]{"20000", "100000", "10000"});

        generarVenta(pedidosLIM, "LIM-004", "Siquirres",
                new int[]{0},
                new int[]{2},
                new String[]{"200000"});

        // LIBERIA: No se registra ningún pedido ni venta.

        System.out.println("\nLiberia conserva su inventario inicial.");
        System.out.println("No se generaron ventas en Liberia.");

        System.out.println("\n========================================");
        System.out.println("FIN DE PREPARACIÓN DE DATOS");
        System.out.println("RESULTADO: EXITOSO");
        System.out.println("========================================");
    }

    //**********************************************************************
    // CARGAR INVENTARIO
    //**********************************************************************

    // Registra las existencias de cada producto,
    // utilizando el inventario independiente de cada sede.
    private static void cargarInventario(
            Sede sede, int[] cantidades) {

        System.out.println("\nINVENTARIO: " + sede.getNombre());

        for (int i = 0; i < productos.length; i++) {

            ExistenciaProducto existencia =
                    new ExistenciaProducto(
                            productos[i].getCodigo(),
                            cantidades[i]);

            // Clase Inventario, método registrarProducto().
            boolean registrado = sede.getInventario()
                    .registrarProducto(existencia);

            if (!registrado) {

                throw new IllegalStateException(
                        "No se pudo registrar el producto "
                                + productos[i].getCodigo());
            }

            System.out.println(
                    productos[i].getNombre()
                            + " - Existencias: " + cantidades[i]);
        }
    }

    //**********************************************************************
    // GENERAR UNA VENTA
    //**********************************************************************

    // Genera una venta utilizando el proceso real de los pedidos,
    // sin insertar directamente objetos Venta en el historial.
    private static void generarVenta(
            GestorPedidos gestor,
            String idPedido,
            String destino,
            int[] posiciones,
            int[] cantidades,
            String[] precios) {

        Pedido pedido = new Pedido(idPedido, destino);

        for (int i = 0; i < posiciones.length; i++) {

            Producto producto = productos[posiciones[i]];

            DetallePedido detalle = new DetallePedido(
                    producto.getCodigo(),
                    cantidades[i],
                    new BigDecimal(precios[i]));

            pedido.agregarDetalle(detalle);
        }

        // Clase GestorPedidos, método registrarPedido().
        if (!gestor.registrarPedido(pedido)) {

            throw new IllegalStateException(
                    "No se pudo registrar " + idPedido);
        }

        // Clase GestorPedidos, método confirmarPedido().
        if (!gestor.confirmarPedido(idPedido)) {

            throw new IllegalStateException(
                    "No se pudo confirmar " + idPedido);
        }

        // Clase GestorPedidos, método iniciarEntrega().
        if (!gestor.iniciarEntrega(idPedido)) {

            throw new IllegalStateException(
                    "No se pudo iniciar la entrega de " + idPedido);
        }

        // Clase GestorPedidos, método completarEntrega().
        if (!gestor.completarEntrega(
                idPedido, "V-" + idPedido)) {

            throw new IllegalStateException(
                    "No se pudo completar " + idPedido);
        }

        System.out.println("\nVenta generada: V-" + idPedido);
        System.out.println("Monto: " + pedido.getTotal());
    }

    //**********************************************************************
    // ESCENARIO 1: CÓDIGOS DE LAS SEDES
    //**********************************************************************

    private static void probarCodigosSedes() {

        iniciarPrueba("CÓDIGOS LOCALES DE LAS CUATRO SEDES");

        validar("Código Alajuela",
                "ALA", ventasALA.getCodigoSedeLocal());

        validar("Código San José",
                "SJO", ventasSJO.getCodigoSedeLocal());

        validar("Código Limón",
                "LIM", ventasLIM.getCodigoSedeLocal());

        validar("Código Liberia",
                "LIB", ventasLIB.getCodigoSedeLocal());

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 2: CANTIDAD DE VENTAS
    //**********************************************************************

    private static void probarCantidadVentas() {

        iniciarPrueba("CANTIDAD DE VENTAS POR SEDE");

        validar("Ventas Alajuela",
                4, ventasALA.getCantidadVentas());

        validar("Ventas San José",
                3, ventasSJO.getCantidadVentas());

        validar("Ventas Limón",
                4, ventasLIM.getCantidadVentas());

        validar("Ventas Liberia",
                0, ventasLIB.getCantidadVentas());

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIOS 3, 4 Y 5: HISTORIAL DE VENTAS
    //**********************************************************************

    // Comprueba el historial de cada sede,
    // verificando los identificadores y la sede de cada venta.
    private static void probarHistorial(
            String sede,
            GestorVentas gestor,
            String[] identificadores) {

        iniciarPrueba("HISTORIAL DE VENTAS DE " + sede);

        ListaEnlazada<Venta> historial =
                gestor.consultarVentas();

        validar("Cantidad de ventas",
                identificadores.length, historial.tamaño());

        for (int i = 0; i < identificadores.length; i++) {

            Venta venta = gestor.buscarVenta(identificadores[i]);

            validar("Existencia de " + identificadores[i],
                    true, venta != null);

            if (venta != null) {

                validar("Identificador de la venta",
                        identificadores[i], venta.getId());

                validar("Sede correspondiente",
                        gestor.getCodigoSedeLocal(),
                        venta.getCodigoSede());

                validar("Fecha registrada",
                        true, venta.getFecha() != null);
            }

            if (i < historial.tamaño()) {

                validar("Posición en el historial " + i,
                        identificadores[i],
                        historial.obtener(i).getId());

            } else {

                validar("Existe la posición " + i,
                        true, false);
            }
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 6: HISTORIAL VACÍO
    //**********************************************************************

    private static void probarHistorialVacio() {

        iniciarPrueba("HISTORIAL VACÍO DE LIBERIA");

        ListaEnlazada<Venta> historial =
                ventasLIB.consultarVentas();

        validar("Historial vacío",
                true, historial.estaVacia());

        validar("Cantidad de registros",
                0, historial.tamaño());

        validar("Cantidad de ventas",
                0, ventasLIB.getCantidadVentas());

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIOS 7, 8, 9 Y 10: INGRESOS POR PRODUCTO
    //**********************************************************************

    // Compara los ingresos de cada producto,
    // con los montos esperados de cada sede.
    private static void probarIngresos(
            String sede,
            GestorVentas gestor,
            String[] esperados) {

        iniciarPrueba("INGRESOS POR PRODUCTO DE " + sede);

        for (int i = 0; i < productos.length; i++) {

            Producto producto = productos[i];

            // Clase GestorVentas, método obtenerVentasPorProducto().
            BigDecimal obtenido = gestor.obtenerVentasPorProducto(
                    producto.getCodigo());

            validar("Ingresos de " + producto.getNombre(),
                    new BigDecimal(esperados[i]),
                    obtenido);
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIOS 11 Y 12: PRODUCTO DE MAYORES INGRESOS
    //**********************************************************************

    // Comprueba que la computadora tenga mayores ingresos,
    // que todos los demás productos de la sede.
    private static void probarMayorIngreso(
            String sede,
            GestorVentas gestor,
            String codigoEsperado,
            String montoEsperado) {

        iniciarPrueba("PRODUCTO DE MAYORES INGRESOS EN " + sede);

        BigDecimal ingresoPrincipal =
                gestor.obtenerVentasPorProducto(codigoEsperado);

        validar("Monto del producto principal",
                new BigDecimal(montoEsperado),
                ingresoPrincipal);

        for (int i = 0; i < productos.length; i++) {

            Producto producto = productos[i];

            if (!producto.getCodigo().equals(codigoEsperado)) {

                BigDecimal ingreso = gestor.obtenerVentasPorProducto(
                        producto.getCodigo());

                System.out.println("\nProducto comparado: "
                        + producto.getNombre());

                System.out.println("Ingreso principal: "
                        + ingresoPrincipal);

                System.out.println("Ingreso comparado: "
                        + ingreso);

                validar("El ingreso principal es mayor",
                        true,
                        ingresoPrincipal.compareTo(ingreso) > 0);
            }
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 13: MISMO PRODUCTO CON INGRESOS DIFERENTES
    //**********************************************************************

    private static void probarMismoProductoDiferentesIngresos() {

        iniciarPrueba("MISMO PRODUCTO ESTRELLA EN DOS SEDES");

        BigDecimal ingresoALA =
                ventasALA.obtenerVentasPorProducto("P001");

        BigDecimal ingresoSJO =
                ventasSJO.obtenerVentasPorProducto("P001");

        validar("Computadoras vendidas en Alajuela",
                new BigDecimal("2400000"), ingresoALA);

        validar("Computadoras vendidas en San José",
                new BigDecimal("1600000"), ingresoSJO);

        validar("Los ingresos son diferentes",
                true, ingresoALA.compareTo(ingresoSJO) != 0);

        validar("Alajuela obtuvo mayores ingresos",
                true, ingresoALA.compareTo(ingresoSJO) > 0);

        validar("Diferencia de ingresos",
                new BigDecimal("800000"),
                ingresoALA.subtract(ingresoSJO));

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 14: TRES PRODUCTOS CON INGRESOS IGUALES
    //**********************************************************************

    // Comprueba que tres productos tengan el mismo ingreso máximo,
    // sin seleccionar arbitrariamente uno de ellos.
    private static void probarEmpateTresProductos() {

        iniciarPrueba("TRES PRODUCTOS ESTRELLA EN LIMÓN");

        BigDecimal teclado =
                ventasLIM.obtenerVentasPorProducto("P002");

        BigDecimal monitor =
                ventasLIM.obtenerVentasPorProducto("P003");

        BigDecimal mouse =
                ventasLIM.obtenerVentasPorProducto("P004");

        validar("Ingresos de Teclado",
                new BigDecimal("600000"), teclado);

        validar("Ingresos de Monitor",
                new BigDecimal("600000"), monitor);

        validar("Ingresos de Mouse",
                new BigDecimal("600000"), mouse);

        validar("Empate entre Teclado y Monitor",
                true, teclado.compareTo(monitor) == 0);

        validar("Empate entre Monitor y Mouse",
                true, monitor.compareTo(mouse) == 0);

        int cantidadEmpatados = 0;

        System.out.println("\nPRODUCTOS CON EL INGRESO MÁXIMO");

        for (int i = 0; i < productos.length; i++) {

            Producto producto = productos[i];

            BigDecimal ingreso =
                    ventasLIM.obtenerVentasPorProducto(
                            producto.getCodigo());

            validar("No supera el ingreso máximo: "
                            + producto.getNombre(),
                    true, ingreso.compareTo(teclado) <= 0);

            if (ingreso.compareTo(teclado) == 0) {

                cantidadEmpatados++;

                System.out.println("Producto: "
                        + producto.getNombre());

                System.out.println("Ingresos: " + ingreso);
            }
        }

        validar("Cantidad de productos empatados",
                3, cantidadEmpatados);

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 15: SEDE CON PRODUCTOS PERO SIN VENTAS
    //**********************************************************************

    private static void probarSedeSinVentas() {

        iniciarPrueba("LIBERIA CON INVENTARIO PERO SIN VENTAS");

        validar("Productos registrados",
                6, liberia.getInventario().getCantidadProductos());

        validar("Cantidad de ventas",
                0, ventasLIB.getCantidadVentas());

        int productosConIngresos = 0;

        for (int i = 0; i < productos.length; i++) {

            Producto producto = productos[i];

            int disponibles = liberia.getInventario()
                    .consultarDisponibles(producto.getCodigo());

            BigDecimal ingreso =
                    ventasLIB.obtenerVentasPorProducto(
                            producto.getCodigo());

            validar("Existen unidades de " + producto.getNombre(),
                    true, disponibles > 0);

            validar("Ingresos de " + producto.getNombre(),
                    BigDecimal.ZERO, ingreso);

            if (ingreso.compareTo(BigDecimal.ZERO) > 0) {

                productosConIngresos++;
            }
        }

        validar("Productos que generaron ingresos",
                0, productosConIngresos);

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 16: PRODUCTO QUE NUNCA FUE VENDIDO
    //**********************************************************************

    private static void probarProductoNuncaVendido() {

        iniciarPrueba("PRODUCTO CON EXISTENCIAS Y SIN VENTAS");

        validar("Existencias de Archivador en Alajuela",
                15, alajuela.getInventario()
                        .consultarDisponibles("P006"));

        validar("Existencias de Archivador en San José",
                20, sanJose.getInventario()
                        .consultarDisponibles("P006"));

        validar("Existencias de Archivador en Limón",
                30, limon.getInventario()
                        .consultarDisponibles("P006"));

        validar("Existencias de Archivador en Liberia",
                25, liberia.getInventario()
                        .consultarDisponibles("P006"));

        validar("Ingresos en Alajuela",
                BigDecimal.ZERO,
                ventasALA.obtenerVentasPorProducto("P006"));

        validar("Ingresos en San José",
                BigDecimal.ZERO,
                ventasSJO.obtenerVentasPorProducto("P006"));

        validar("Ingresos en Limón",
                BigDecimal.ZERO,
                ventasLIM.obtenerVentasPorProducto("P006"));

        validar("Ingresos en Liberia",
                BigDecimal.ZERO,
                ventasLIB.obtenerVentasPorProducto("P006"));

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 17: DIFERENTES PRECIOS HISTÓRICOS
    //**********************************************************************

    private static void probarPreciosHistoricos() {

        iniciarPrueba("PRODUCTO VENDIDO CON DIFERENTES PRECIOS");

        Venta primera = ventasALA.buscarVenta("V-ALA-003");
        Venta segunda = ventasALA.buscarVenta("V-ALA-004");

        validar("Existe la primera venta",
                true, primera != null);

        validar("Existe la segunda venta",
                true, segunda != null);

        if (primera != null && segunda != null) {

            validar("Cantidad de impresoras de la primera venta",
                    2, primera.getDetalle(0).getCantidad());

            validar("Precio de la primera venta",
                    new BigDecimal("90000"),
                    primera.getDetalle(0).getPrecioUnitario());

            validar("Monto de la primera venta",
                    new BigDecimal("180000"),
                    primera.getTotal());

            validar("Cantidad de impresoras de la segunda venta",
                    1, segunda.getDetalle(0).getCantidad());

            validar("Precio de la segunda venta",
                    new BigDecimal("80000"),
                    segunda.getDetalle(0).getPrecioUnitario());

            validar("Monto de la segunda venta",
                    new BigDecimal("80000"),
                    segunda.getTotal());
        }

        validar("Ingresos históricos acumulados",
                new BigDecimal("260000"),
                ventasALA.obtenerVentasPorProducto("P005"));

        validar("Precio del producto en el catálogo de prueba",
                new BigDecimal("90000"),
                productos[4].getPrecio());

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 18: MONTOS TOTALES POR SEDE
    //**********************************************************************

    private static void probarMontosTotales() {

        iniciarPrueba("MONTO TOTAL DE VENTAS POR SEDE");

        validar("Monto total de Alajuela",
                new BigDecimal("3060000"),
                sumarHistorial(ventasALA));

        validar("Monto total de San José",
                new BigDecimal("1900000"),
                sumarHistorial(ventasSJO));

        validar("Monto total de Limón",
                new BigDecimal("2200000"),
                sumarHistorial(ventasLIM));

        validar("Monto total de Liberia",
                BigDecimal.ZERO,
                sumarHistorial(ventasLIB));

        finalizarPrueba();
    }

    //**********************************************************************
    // SUMAR EL HISTORIAL DE VENTAS
    //**********************************************************************

    // Método auxiliar exclusivo de las pruebas,
    // que permite sumar los montos del historial.
    private static BigDecimal sumarHistorial(GestorVentas gestor) {

        BigDecimal total = BigDecimal.ZERO;

        ListaEnlazada<Venta> historial =
                gestor.consultarVentas();

        for (int i = 0; i < historial.tamaño(); i++) {

            Venta venta = historial.obtener(i);

            total = total.add(venta.getTotal());
        }

        return total;
    }

    //**********************************************************************
    // ESCENARIO 19: BÚSQUEDA DE VENTAS
    //**********************************************************************

    private static void probarBusquedaVentas() {

        iniciarPrueba("BUSCAR PRIMERA, INTERMEDIA Y ÚLTIMA VENTA");

        validarVentaEncontrada(
                ventasALA, "V-ALA-001", "ALA", "1100000");

        validarVentaEncontrada(
                ventasALA, "V-ALA-002", "ALA", "1700000");

        validarVentaEncontrada(
                ventasALA, "V-ALA-004", "ALA", "80000");

        validarVentaEncontrada(
                ventasSJO, "V-SJO-002", "SJO", "1200000");

        validarVentaEncontrada(
                ventasLIM, "V-LIM-004", "LIM", "400000");

        finalizarPrueba();
    }

    //**********************************************************************
    // VALIDAR UNA VENTA ENCONTRADA
    //**********************************************************************

    private static void validarVentaEncontrada(
            GestorVentas gestor,
            String id,
            String sede,
            String monto) {

        Venta venta = gestor.buscarVenta(id);

        validar("Encontrar venta " + id,
                true, venta != null);

        if (venta != null) {

            validar("Identificador",
                    id, venta.getId());

            validar("Sede",
                    sede, venta.getCodigoSede());

            validar("Monto de la venta",
                    new BigDecimal(monto), venta.getTotal());
        }
    }

    //**********************************************************************
    // ESCENARIO 20: VENTAS DE OTRAS SEDES
    //**********************************************************************

    private static void probarBusquedaOtrasSedes() {

        iniciarPrueba("INDEPENDENCIA DEL HISTORIAL DE CADA SEDE");

        GestorVentas[] gestores = {
                ventasALA, ventasSJO, ventasLIM, ventasLIB
        };

        String[] ventasExistentes = {
                "V-ALA-001", "V-SJO-001", "V-LIM-001"
        };

        for (int i = 0; i < gestores.length; i++) {

            for (int j = 0; j < ventasExistentes.length; j++) {

                if (i != j) {

                    validar("Buscar " + ventasExistentes[j]
                                    + " desde "
                                    + gestores[i].getCodigoSedeLocal(),
                            null,
                            gestores[i].buscarVenta(
                                    ventasExistentes[j]));
                }
            }
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 21: BÚSQUEDAS INVÁLIDAS
    //**********************************************************************

    private static void probarBusquedaInvalida() {

        iniciarPrueba("BÚSQUEDA DE VENTAS INEXISTENTES O INVÁLIDAS");

        GestorVentas[] gestores = {
                ventasALA, ventasSJO, ventasLIM, ventasLIB
        };

        String[] codigos = {
                "V-999", null, "", "   "
        };

        for (int i = 0; i < gestores.length; i++) {

            for (int j = 0; j < codigos.length; j++) {

                validar("Sede " + gestores[i].getCodigoSedeLocal()
                                + " - Código: " + codigos[j],
                        null,
                        gestores[i].buscarVenta(codigos[j]));
            }
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 22: CONSULTAR VENTAS POR POSICIÓN
    //**********************************************************************

    private static void probarVentasPorPosicion() {

        iniciarPrueba("CONSULTAR VENTAS MEDIANTE SU POSICIÓN");

        validar("Primera venta de Alajuela",
                "V-ALA-001",
                ventasALA.obtenerVenta(0).getId());

        validar("Segunda venta de Alajuela",
                "V-ALA-002",
                ventasALA.obtenerVenta(1).getId());

        validar("Tercera venta de Alajuela",
                "V-ALA-003",
                ventasALA.obtenerVenta(2).getId());

        validar("Última venta de Alajuela",
                "V-ALA-004",
                ventasALA.obtenerVenta(3).getId());

        validar("Primera venta de San José",
                "V-SJO-001",
                ventasSJO.obtenerVenta(0).getId());

        validar("Última venta de San José",
                "V-SJO-003",
                ventasSJO.obtenerVenta(2).getId());

        validar("Primera venta de Limón",
                "V-LIM-001",
                ventasLIM.obtenerVenta(0).getId());

        validar("Última venta de Limón",
                "V-LIM-004",
                ventasLIM.obtenerVenta(3).getId());

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 23: MODIFICAR HISTORIAL TEMPORAL
    //**********************************************************************

    private static void probarHistorialTemporal() {

        iniciarPrueba("MODIFICAR HISTORIAL SIN AFECTAR EL ORIGINAL");

        ListaEnlazada<Venta> historial =
                ventasALA.consultarVentas();

        validar("Cantidad original de ventas",
                4, historial.tamaño());

        // Modifica solamente la lista temporal.
        historial.agregar(ventasALA.obtenerVenta(0));
        historial.agregar(ventasALA.obtenerVenta(1));

        validar("Cantidad de registros temporales",
                6, historial.tamaño());

        validar("Cantidad de ventas originales",
                4, ventasALA.getCantidadVentas());

        validar("Nuevo historial consultado",
                4, ventasALA.consultarVentas().tamaño());

        validar("Ingresos originales de Computadora",
                new BigDecimal("2400000"),
                ventasALA.obtenerVentasPorProducto("P001"));

        // Comprueba también el historial originalmente vacío.
        ListaEnlazada<Venta> historialLiberia =
                ventasLIB.consultarVentas();

        historialLiberia.agregar(ventasALA.obtenerVenta(0));

        validar("Historial temporal modificado de Liberia",
                1, historialLiberia.tamaño());

        validar("Historial original de Liberia",
                0, ventasLIB.consultarVentas().tamaño());

        validar("Ingresos originales de Liberia",
                BigDecimal.ZERO,
                ventasLIB.obtenerVentasPorProducto("P001"));

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 24: CONSULTAR REPETIDAMENTE EL HISTORIAL
    //**********************************************************************

    private static void probarHistorialRepetido() {

        iniciarPrueba("CONSULTAS REPETIDAS DEL HISTORIAL");

        for (int i = 1; i <= 5; i++) {

            System.out.println("\nCONSULTA NÚMERO " + i);

            validar("Historial Alajuela",
                    4, ventasALA.consultarVentas().tamaño());

            validar("Historial San José",
                    3, ventasSJO.consultarVentas().tamaño());

            validar("Historial Limón",
                    4, ventasLIM.consultarVentas().tamaño());

            validar("Historial Liberia",
                    0, ventasLIB.consultarVentas().tamaño());
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 25: CONSULTAR REPETIDAMENTE LOS INGRESOS
    //**********************************************************************

    private static void probarIngresosRepetidos() {

        iniciarPrueba("CONSISTENCIA DE LOS INGRESOS CONSULTADOS");

        for (int i = 1; i <= 5; i++) {

            System.out.println("\nCONSULTA NÚMERO " + i);

            validar("Computadoras Alajuela",
                    new BigDecimal("2400000"),
                    ventasALA.obtenerVentasPorProducto("P001"));

            validar("Computadoras San José",
                    new BigDecimal("1600000"),
                    ventasSJO.obtenerVentasPorProducto("P001"));

            validar("Teclados Limón",
                    new BigDecimal("600000"),
                    ventasLIM.obtenerVentasPorProducto("P002"));

            validar("Monitores Limón",
                    new BigDecimal("600000"),
                    ventasLIM.obtenerVentasPorProducto("P003"));

            validar("Mouse Limón",
                    new BigDecimal("600000"),
                    ventasLIM.obtenerVentasPorProducto("P004"));

            validar("Computadoras Liberia",
                    BigDecimal.ZERO,
                    ventasLIB.obtenerVentasPorProducto("P001"));
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 26: CÓDIGOS ESPECIALES
    //**********************************************************************

    private static void probarCodigosEspeciales() {

        iniciarPrueba("PRODUCTOS INEXISTENTES Y CÓDIGOS CON ESPACIOS");

        GestorVentas[] gestores = {
                ventasALA, ventasSJO, ventasLIM, ventasLIB
        };

        for (int i = 0; i < gestores.length; i++) {

            validar("Producto inexistente en "
                            + gestores[i].getCodigoSedeLocal(),
                    BigDecimal.ZERO,
                    gestores[i].obtenerVentasPorProducto("P999"));
        }

        validar("Código con espacios en Alajuela",
                new BigDecimal("2400000"),
                ventasALA.obtenerVentasPorProducto(" P001 "));

        validar("Código con espacios en San José",
                new BigDecimal("1600000"),
                ventasSJO.obtenerVentasPorProducto(" P001 "));

        validar("Código con espacios en Limón",
                new BigDecimal("600000"),
                ventasLIM.obtenerVentasPorProducto(" P002 "));

        validar("Código con espacios en Liberia",
                BigDecimal.ZERO,
                ventasLIB.obtenerVentasPorProducto(" P001 "));

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 27: POSICIONES INVÁLIDAS
    //**********************************************************************

    private static void probarExcepcionesPosiciones() {

        iniciarPrueba("EXCEPCIONES POR POSICIONES INVÁLIDAS");

        GestorVentas[] gestores = {
                ventasALA, ventasSJO, ventasLIM, ventasLIB
        };

        for (int i = 0; i < gestores.length; i++) {

            GestorVentas gestor = gestores[i];

            validarIndiceInvalido(gestor, -1);

            validarIndiceInvalido(
                    gestor, gestor.getCantidadVentas());

            validarIndiceInvalido(gestor, 1000);

            validarIndiceInvalido(gestor, Integer.MAX_VALUE);

            validarIndiceInvalido(gestor, Integer.MIN_VALUE);
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // VALIDAR UNA POSICIÓN INVÁLIDA
    //**********************************************************************

    private static void validarIndiceInvalido(
            GestorVentas gestor, int indice) {

        boolean excepcionGenerada = false;

        try {

            gestor.obtenerVenta(indice);

        } catch (IndexOutOfBoundsException e) {

            excepcionGenerada = true;

            System.out.println("Excepción: " + e.getMessage());

        } catch (RuntimeException e) {

            System.out.println("Excepción inesperada: "
                    + e.getClass().getSimpleName());
        }

        validar("Sede " + gestor.getCodigoSedeLocal()
                        + " - Índice " + indice,
                true, excepcionGenerada);
    }

    //**********************************************************************
    // ESCENARIO 28: CÓDIGOS DE PRODUCTOS INVÁLIDOS
    //**********************************************************************

    private static void probarExcepcionesCodigos() {

        iniciarPrueba("EXCEPCIONES POR CÓDIGOS INVÁLIDOS");

        GestorVentas[] gestores = {
                ventasALA, ventasSJO, ventasLIM, ventasLIB
        };

        String[] codigos = {
                null, "", "   ", "\t"
        };

        for (int i = 0; i < gestores.length; i++) {

            for (int j = 0; j < codigos.length; j++) {

                validarCodigoInvalido(
                        gestores[i], codigos[j]);
            }
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // VALIDAR UN CÓDIGO INVÁLIDO
    //**********************************************************************

    private static void validarCodigoInvalido(
            GestorVentas gestor, String codigo) {

        boolean excepcionGenerada = false;

        try {

            gestor.obtenerVentasPorProducto(codigo);

        } catch (IllegalArgumentException e) {

            excepcionGenerada = true;

            System.out.println("Excepción: " + e.getMessage());

        } catch (RuntimeException e) {

            System.out.println("Excepción inesperada: "
                    + e.getClass().getSimpleName());
        }

        validar("Sede " + gestor.getCodigoSedeLocal()
                        + " - Código: [" + codigo + "]",
                true, excepcionGenerada);
    }

    //**********************************************************************
    // ESCENARIO 29: CALCULAR RENDIMIENTO
    //**********************************************************************

    // Comprueba el método calcularRendimiento(Producto),
    // que actualmente devuelve los ingresos por producto.
    private static void probarCalcularRendimiento() {

        iniciarPrueba("RENDIMIENTO DE PRODUCTOS EN LAS CUATRO SEDES");

        GestorVentas[] gestores = {
                ventasALA, ventasSJO, ventasLIM, ventasLIB
        };

        String[][] esperados = {
                ingresosALA, ingresosSJO,
                ingresosLIM, ingresosLIB
        };

        for (int i = 0; i < gestores.length; i++) {

            System.out.println("\nSEDE: "
                    + gestores[i].getCodigoSedeLocal());

            for (int j = 0; j < productos.length; j++) {

                validar("Ingresos de " + productos[j].getNombre(),
                        new BigDecimal(esperados[i][j]),
                        gestores[i].calcularRendimiento(
                                productos[j]));
            }
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // ESCENARIO 30: RENDIMIENTO DE PRODUCTO NULL
    //**********************************************************************

    private static void probarRendimientoNull() {

        iniciarPrueba("RECHAZAR PRODUCTO NULL EN CALCULAR RENDIMIENTO");

        GestorVentas[] gestores = {
                ventasALA, ventasSJO, ventasLIM, ventasLIB
        };

        for (int i = 0; i < gestores.length; i++) {

            boolean excepcionGenerada = false;

            try {

                gestores[i].calcularRendimiento(null);

            } catch (IllegalArgumentException e) {

                excepcionGenerada = true;

                System.out.println("Excepción: " + e.getMessage());

            } catch (RuntimeException e) {

                System.out.println("Excepción inesperada: "
                        + e.getClass().getSimpleName());
            }

            validar("Rechazar producto null en "
                            + gestores[i].getCodigoSedeLocal(),
                    true, excepcionGenerada);
        }

        finalizarPrueba();
    }

    //**********************************************************************
    // INICIAR ESCENARIO DE PRUEBA
    //**********************************************************************

    private static void iniciarPrueba(String nombre) {

        numeroPrueba++;

        correctasIniciales = correctas;
        incorrectasIniciales = incorrectas;

        System.out.println("\n========================================");
        System.out.println("INICIO DE PRUEBA " + numeroPrueba);
        System.out.println("ESCENARIO: " + nombre);
        System.out.println("========================================");
    }

    //**********************************************************************
    // FINALIZAR ESCENARIO DE PRUEBA
    //**********************************************************************

    private static void finalizarPrueba() {

        int correctasPrueba =
                correctas - correctasIniciales;

        int incorrectasPrueba =
                incorrectas - incorrectasIniciales;

        int totalPrueba =
                correctasPrueba + incorrectasPrueba;

        System.out.println("\n========================================");
        System.out.println("FIN DE PRUEBA " + numeroPrueba);
        System.out.println("----------------------------------------");

        System.out.println("Validaciones realizadas: "
                + totalPrueba);

        System.out.println("Validaciones correctas: "
                + correctasPrueba);

        System.out.println("Validaciones incorrectas: "
                + incorrectasPrueba);

        if (incorrectasPrueba == 0 && totalPrueba > 0) {

            escenariosCorrectos++;

            System.out.println("RESULTADO DEL ESCENARIO: EXITOSO");

        } else {

            escenariosIncorrectos++;

            System.out.println("RESULTADO DEL ESCENARIO: INCORRECTO");
        }

        System.out.println("========================================");
    }

    //**********************************************************************
    // VALIDAR RESULTADOS
    //**********************************************************************

    private static void validar(
            String descripcion,
            Object esperado,
            Object obtenido) {

        boolean resultado;

        if (esperado instanceof BigDecimal
                && obtenido instanceof BigDecimal) {

            resultado = ((BigDecimal) esperado)
                    .compareTo((BigDecimal) obtenido) == 0;

        } else if (esperado == null) {

            resultado = obtenido == null;

        } else {

            resultado = esperado.equals(obtenido);
        }

        System.out.println("\nValidación: " + descripcion);
        System.out.println("Esperado: " + esperado);
        System.out.println("Obtenido: " + obtenido);

        if (resultado) {

            correctas++;

            System.out.println("Resultado: CORRECTO");

        } else {

            incorrectas++;

            System.out.println("Resultado: INCORRECTO");
        }
    }

    //**********************************************************************
    // MOSTRAR RESUMEN GENERAL
    //**********************************************************************

    private static void mostrarResumen() {

        int total = correctas + incorrectas;

        double porcentaje = 0;

        if (total > 0) {

            porcentaje = correctas * 100.0 / total;
        }

        System.out.println("\n========================================");
        System.out.println(" RESUMEN FINAL DE PRUEBAS AVANZADAS");
        System.out.println("========================================");

        System.out.println("\nDATOS GENERALES");
        System.out.println("----------------------------------------");

        System.out.println("Sedes utilizadas: 4");
        System.out.println("Productos diferentes: 6");

        System.out.println("Ventas Alajuela: "
                + ventasALA.getCantidadVentas());

        System.out.println("Ventas San José: "
                + ventasSJO.getCantidadVentas());

        System.out.println("Ventas Limón: "
                + ventasLIM.getCantidadVentas());

        System.out.println("Ventas Liberia: "
                + ventasLIB.getCantidadVentas());

        System.out.println("\nRESULTADOS DE LOS ESCENARIOS");
        System.out.println("----------------------------------------");

        System.out.println("Escenarios planificados: 30");

        System.out.println("Escenarios ejecutados: "
                + numeroPrueba);

        System.out.println("Escenarios correctos: "
                + escenariosCorrectos);

        System.out.println("Escenarios incorrectos: "
                + escenariosIncorrectos);

        System.out.println("\nRESULTADOS DE LAS VALIDACIONES");
        System.out.println("----------------------------------------");

        System.out.println("Validaciones realizadas: " + total);

        System.out.println("Validaciones correctas: " + correctas);

        System.out.println("Validaciones incorrectas: " + incorrectas);

        System.out.printf("Porcentaje de éxito: %.2f%%%n",
                porcentaje);

        System.out.println("\n========================================");

        if (incorrectas == 0
                && escenariosIncorrectos == 0
                && numeroPrueba == 30
                && escenariosCorrectos == 30) {

            System.out.println("RESULTADO GENERAL: EXITOSO");

        } else {

            System.out.println("RESULTADO GENERAL: REVISAR ERRORES");
        }

        System.out.println("========================================");
    }
}

