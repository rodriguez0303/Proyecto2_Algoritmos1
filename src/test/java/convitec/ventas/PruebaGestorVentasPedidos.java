
package convitec.ventas;

// Se importa la clase Sede para crear sedes independientes.
import convitec.modelo.Sede;

// Se importa la clase Producto para crear los productos de prueba.
import convitec.modelo.Producto;

// Se importa la clase Inventario para consultar las existencias.
import convitec.inventario.Inventario;

// Se importa la clase ExistenciaProducto,
// para registrar las cantidades iniciales de los productos.
import convitec.inventario.ExistenciaProducto;

// Se importa la clase Pedido para crear los pedidos de los clientes.
import convitec.modelo.Pedido;

// Se importa la clase DetallePedido,
// para registrar los productos solicitados en cada pedido.
import convitec.modelo.DetallePedido;

// Se importa la clase GestorPedidos,
// para registrar, confirmar y completar los pedidos.
import convitec.pedidos.GestorPedidos;

// Se importa la clase EstadoPedido,
// para verificar los estados de los pedidos.
import convitec.modelo.EstadoPedido;

// Se importa la clase Venta para consultar las ventas generadas.
import convitec.modelo.Venta;

// Se importa la clase ListaEnlazada,
// para consultar el historial de ventas.
import convitec.estructuras.ListaEnlazada;

// Se importa BigDecimal para realizar operaciones monetarias.
import java.math.BigDecimal;

// Clase encargada de realizar pruebas complejas de integración,
// entre inventarios, pedidos, reservas y ventas,
// utilizando cuatro sedes independientes.
public class PruebaGestorVentasPedidos {

    // Contadores generales de las validaciones.
    private static int correctas = 0;
    private static int incorrectas = 0;

    // Contador de los escenarios ejecutados.
    private static int numeroPrueba = 0;

    // Contadores de los escenarios exitosos e incorrectos.
    private static int escenariosCorrectos = 0;
    private static int escenariosIncorrectos = 0;

    // Almacenan los contadores al iniciar cada escenario.
    private static int correctasIniciales = 0;
    private static int incorrectasIniciales = 0;

    // Almacena los productos utilizados durante las pruebas.
    private static Producto[] productos;

    // Cantidades iniciales de los productos en cada sede.
    private static final int[] existenciasIniciales = {
            20, 50, 30, 60, 15,
            12, 18, 25, 5, 20,
            15, 40, 10, 8, 100,
            80, 120, 150, 200, 0
    };

    //**********************************************************************
    // MÉTODO PRINCIPAL
    //**********************************************************************

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println(" PRUEBAS DE INTEGRACIÓN DE GESTOR VENTAS");
        System.out.println("========================================");

        crearProductos();

        // Clase Sede, constructor Sede(String codigo, String nombre).
        Sede alajuela = new Sede("ALA", "Alajuela");
        Sede sanJose = new Sede("SJO", "San José");
        Sede limon = new Sede("LIM", "Limón");
        Sede liberia = new Sede("LIB", "Liberia");

        // Registra los productos en los inventarios independientes.
        cargarInventario(alajuela);
        cargarInventario(sanJose);
        cargarInventario(limon);
        cargarInventario(liberia);

        // Clase GestorPedidos, constructor GestorPedidos(Sede sedeLocal).
        GestorPedidos pedidosALA = new GestorPedidos(alajuela);
        GestorPedidos pedidosSJO = new GestorPedidos(sanJose);
        GestorPedidos pedidosLIM = new GestorPedidos(limon);
        GestorPedidos pedidosLIB = new GestorPedidos(liberia);

        // Clase GestorVentas, constructor GestorVentas(GestorPedidos).
        GestorVentas ventasALA = new GestorVentas(pedidosALA);
        GestorVentas ventasSJO = new GestorVentas(pedidosSJO);
        GestorVentas ventasLIM = new GestorVentas(pedidosLIM);
        GestorVentas ventasLIB = new GestorVentas(pedidosLIB);

        // Ejecuta los 15 pedidos correspondientes a Alajuela.
        probarPedidosAlajuela(alajuela, pedidosALA, ventasALA);

        // Ejecuta cinco pedidos en cada una de las otras sedes.
        probarPedidosSede(sanJose, pedidosSJO, ventasSJO);
        probarPedidosSede(limon, pedidosLIM, ventasLIM);
        probarPedidosSede(liberia, pedidosLIB, ventasLIB);

        // Comprueba la independencia de las ventas.
        probarIndependenciaSedes(
                ventasALA, ventasSJO, ventasLIM, ventasLIB);

        // Comprueba las consultas del historial de ventas.
        probarConsultas(ventasALA);

        // Comprueba las excepciones de GestorVentas.
        probarExcepciones(ventasALA);

        // Comprueba las existencias finales de los 20 productos.
        validarInventarioFinal(alajuela, true);
        validarInventarioFinal(sanJose, false);
        validarInventarioFinal(limon, false);
        validarInventarioFinal(liberia, false);

        // Presenta los resultados generales de las pruebas.
        mostrarResumen();
    }

    //**********************************************************************
    // CREAR LOS PRODUCTOS
    //**********************************************************************

    // Crea los 20 productos utilizados durante las pruebas,
    // distribuidos en cinco categorías comerciales.
    private static void crearProductos() {

        String escenario = "CREACIÓN DE LOS 20 PRODUCTOS";

        iniciarPrueba(escenario);

        productos = new Producto[] {

                new Producto("P001", "Computadora", "",
                        "Tecnología", new BigDecimal("200000")),

                new Producto("P002", "Teclado", "",
                        "Tecnología", new BigDecimal("15000")),

                new Producto("P003", "Monitor", "",
                        "Tecnología", new BigDecimal("85000")),

                new Producto("P004", "Mouse", "",
                        "Tecnología", new BigDecimal("8000")),

                new Producto("P005", "Impresora", "",
                        "Tecnología", new BigDecimal("95000")),

                new Producto("P006", "Televisor", "",
                        "Electrodomésticos", new BigDecimal("250000")),

                new Producto("P007", "Microondas", "",
                        "Electrodomésticos", new BigDecimal("65000")),

                new Producto("P008", "Licuadora", "",
                        "Electrodomésticos", new BigDecimal("28000")),

                new Producto("P009", "Refrigeradora", "",
                        "Electrodomésticos", new BigDecimal("350000")),

                new Producto("P010", "Cafetera", "",
                        "Electrodomésticos", new BigDecimal("22000")),

                new Producto("P011", "Escritorio", "",
                        "Hogar", new BigDecimal("75000")),

                new Producto("P012", "Silla", "",
                        "Hogar", new BigDecimal("35000")),

                new Producto("P013", "Mesa", "",
                        "Hogar", new BigDecimal("90000")),

                new Producto("P014", "Estante", "",
                        "Hogar", new BigDecimal("45000")),

                new Producto("P015", "Detergente", "",
                        "Limpieza", new BigDecimal("3500")),

                new Producto("P016", "Desinfectante", "",
                        "Limpieza", new BigDecimal("2500")),

                new Producto("P017", "Jabón", "",
                        "Limpieza", new BigDecimal("1250")),

                new Producto("P018", "Cuaderno", "",
                        "Oficina", new BigDecimal("1500")),

                new Producto("P019", "Bolígrafo", "",
                        "Oficina", new BigDecimal("500")),

                new Producto("P020", "Archivador", "",
                        "Oficina", new BigDecimal("4500"))
        };

        validar("Cantidad de productos creados",
                20, productos.length);

        finalizarPrueba(escenario);
    }

    //**********************************************************************
    // CARGAR EL INVENTARIO DE UNA SEDE
    //**********************************************************************

    // Registra las existencias de los 20 productos,
    // creando objetos independientes para cada sede.
    private static void cargarInventario(Sede sede) {

        String escenario = "INVENTARIO INICIAL: " + sede.getNombre();

        iniciarPrueba(escenario);

        // Clase Sede, método getInventario().
        Inventario inventario = sede.getInventario();

        for (int i = 0; i < productos.length; i++) {

            Producto producto = productos[i];

            // Clase ExistenciaProducto, constructor.
            ExistenciaProducto existencia = new ExistenciaProducto(
                    producto.getCodigo(), existenciasIniciales[i]);

            // Clase Inventario, método registrarProducto().
            validar("Registrar " + producto.getNombre(),
                    true, inventario.registrarProducto(existencia));

            // Clase Inventario, método consultarCantidadTotal().
            validar("Existencias iniciales de " + producto.getCodigo(),
                    existenciasIniciales[i],
                    inventario.consultarCantidadTotal(
                            producto.getCodigo()));
        }

        // Clase Inventario, método getCantidadProductos().
        validar("Cantidad de productos registrados",
                20, inventario.getCantidadProductos());

        finalizarPrueba(escenario);
    }

    //**********************************************************************
    // CREAR UN PEDIDO
    //**********************************************************************

    // Crea un pedido con diferentes productos y cantidades,
    // utilizando los precios registrados en Producto.
    private static Pedido crearPedido(
            String id, String destino,
            int[] posiciones, int[] cantidades) {

        // Clase Pedido, constructor Pedido(String id, String destino).
        Pedido pedido = new Pedido(id, destino);

        for (int i = 0; i < posiciones.length; i++) {

            Producto producto = productos[posiciones[i]];

            // Clase DetallePedido, constructor.
            DetallePedido detalle = new DetallePedido(
                    producto.getCodigo(),
                    cantidades[i],
                    producto.getPrecio());

            // Clase Pedido, método agregarDetalle().
            pedido.agregarDetalle(detalle);
        }

        return pedido;
    }

    //**********************************************************************
    // MOSTRAR LOS PRODUCTOS SOLICITADOS
    //**********************************************************************

    // Presenta los datos del pedido antes de realizar las validaciones,
    // permitiendo identificar los productos y cantidades solicitadas.
    private static void mostrarPedido(Pedido pedido) {

        System.out.println("\nDATOS DEL PEDIDO");
        System.out.println("Identificador: " + pedido.getId());
        System.out.println("Destino: " + pedido.getDestino());
        System.out.println("Productos diferentes: "
                + pedido.getCantidadDetalles());

        System.out.println("----------------------------------------");

        for (int i = 0; i < pedido.getCantidadDetalles(); i++) {

            // Clase Pedido, método getDetalle().
            DetallePedido detalle = pedido.getDetalle(i);

            System.out.println("Producto: "
                    + detalle.getCodigoProducto());

            System.out.println("Cantidad solicitada: "
                    + detalle.getCantidad());

            System.out.println("Precio unitario: "
                    + detalle.getPrecioUnitario());

            System.out.println("Subtotal: "
                    + detalle.getSubtotal());

            System.out.println("----------------------------------------");
        }

        System.out.println("Monto del pedido: " + pedido.getTotal());
    }

    //**********************************************************************
    // PROCESAR UN PEDIDO EXITOSO
    //**********************************************************************

    // Ejecuta el proceso completo de un pedido,
    // verificando que la venta solamente se genere
    // cuando se complete su entrega.
    private static void procesarPedido(
            GestorPedidos gestorPedidos,
            GestorVentas gestorVentas,
            Pedido pedido, String idVenta,
            String montoEsperado) {

        String escenario = "PROCESAR PEDIDO " + pedido.getId();

        iniciarPrueba(escenario);

        mostrarPedido(pedido);

        int ventasAnteriores = gestorVentas.getCantidadVentas();

        // Clase GestorPedidos, método registrarPedido().
        validar("Registrar pedido",
                true, gestorPedidos.registrarPedido(pedido));

        validar("Estado pendiente",
                EstadoPedido.PENDIENTE, pedido.getEstado());

        validar("Ventas después del registro",
                ventasAnteriores, gestorVentas.getCantidadVentas());

        // Clase GestorPedidos, método confirmarPedido().
        validar("Confirmar pedido",
                true, gestorPedidos.confirmarPedido(pedido.getId()));

        validar("Estado confirmado",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        validar("Ventas después de confirmar",
                ventasAnteriores, gestorVentas.getCantidadVentas());

        // Clase GestorPedidos, método iniciarEntrega().
        validar("Iniciar entrega",
                true, gestorPedidos.iniciarEntrega(pedido.getId()));

        validar("Estado en entrega",
                EstadoPedido.EN_ENTREGA, pedido.getEstado());

        validar("Ventas durante la entrega",
                ventasAnteriores, gestorVentas.getCantidadVentas());

        // Clase GestorPedidos, método completarEntrega().
        validar("Completar entrega",
                true, gestorPedidos.completarEntrega(
                        pedido.getId(), idVenta));

        validar("Estado entregado",
                EstadoPedido.ENTREGADO, pedido.getEstado());

        validar("Cantidad de ventas después de entregar",
                ventasAnteriores + 1,
                gestorVentas.getCantidadVentas());

        // Clase GestorVentas, método buscarVenta().
        Venta venta = gestorVentas.buscarVenta(idVenta);

        validar("Venta registrada", true, venta != null);

        if (venta != null) {

            validar("Identificador de la venta",
                    idVenta, venta.getId());

            validar("Pedido asociado a la venta",
                    pedido.getId(), venta.getIdPedido());

            validar("Sede asociada a la venta",
                    gestorVentas.getCodigoSedeLocal(),
                    venta.getCodigoSede());

            validar("Cantidad de detalles de la venta",
                    pedido.getCantidadDetalles(),
                    venta.getCantidadDetalles());

            validar("Monto total de la venta",
                    new BigDecimal(montoEsperado),
                    venta.getTotal());

            validar("Fecha de venta registrada",
                    true, venta.getFecha() != null);
        }

        finalizarPrueba(escenario);
    }

    //**********************************************************************
    // PROBAR LOS 15 PEDIDOS DE ALAJUELA
    //**********************************************************************

    // Ejecuta los pedidos de Alajuela,
    // incluyendo entregas exitosas, pedidos rechazados,
    // cancelaciones y registros duplicados.
    private static void probarPedidosAlajuela(
            Sede sede, GestorPedidos pedidos,
            GestorVentas ventas) {

        System.out.println("\n########################################");
        System.out.println("INICIO DEL BLOQUE: SEDE ALAJUELA");
        System.out.println("########################################");

        Inventario inventario = sede.getInventario();

        // PEDIDO 1: Dos computadoras.
        procesarPedido(pedidos, ventas,
                crearPedido("ALA-001", "Heredia",
                        new int[]{0}, new int[]{2}),
                "V-ALA-001", "400000");

        // PEDIDO 2: Cinco productos diferentes.
        procesarPedido(pedidos, ventas,
                crearPedido("ALA-002", "San José",
                        new int[]{0, 1, 2, 3, 4},
                        new int[]{3, 4, 2, 5, 1}),
                "V-ALA-002", "965000");

        // PEDIDO 3: Diez productos diferentes.
        procesarPedido(pedidos, ventas,
                crearPedido("ALA-003", "Cartago",
                        new int[]{5, 6, 7, 8, 9, 10, 11, 12, 13, 14},
                        new int[]{1, 2, 3, 1, 2, 1, 4, 1, 2, 10}),
                "V-ALA-003", "1288000");

        // PEDIDO 4: Agota las refrigeradoras restantes.
        procesarPedido(pedidos, ventas,
                crearPedido("ALA-004", "Heredia",
                        new int[]{8}, new int[]{4}),
                "V-ALA-004", "1400000");

        String escenario = "AGOTAMIENTO DE REFRIGERADORAS";

        iniciarPrueba(escenario);

        validar("Refrigeradoras agotadas",
                0, inventario.consultarDisponibles("P009"));

        finalizarPrueba(escenario);

        // PEDIDO 5: Solicita un producto agotado.
        probarPedidoRechazado(pedidos, ventas,
                crearPedido("ALA-005", "San José",
                        new int[]{8}, new int[]{1}));

        // PEDIDO 6: Solicita más computadoras de las disponibles.
        probarPedidoRechazado(pedidos, ventas,
                crearPedido("ALA-006", "Heredia",
                        new int[]{0}, new int[]{100}));

        // PEDIDO 7: Solicita un producto inexistente.
        Pedido inexistente = new Pedido("ALA-007", "Cartago");

        inexistente.agregarDetalle(new DetallePedido(
                "P999", 2, new BigDecimal("10000")));

        probarPedidoRechazado(pedidos, ventas, inexistente);

        // PEDIDO 8: Reserva parcial seguida de un producto sin stock.
        int disponiblesAntes =
                inventario.consultarDisponibles("P001");

        probarPedidoRechazado(pedidos, ventas,
                crearPedido("ALA-008", "San José",
                        new int[]{0, 19}, new int[]{3, 1}));

        escenario = "REVERSIÓN DE RESERVAS PARCIALES";

        iniciarPrueba(escenario);

        validar("Reversión de la reserva parcial",
                disponiblesAntes,
                inventario.consultarDisponibles("P001"));

        validar("Reservas pendientes de computadoras",
                0, inventario.consultarCantidadReservada("P001"));

        finalizarPrueba(escenario);

        // PEDIDO 9: Pedido confirmado y posteriormente cancelado.
        probarCancelacion(inventario, pedidos, ventas,
                crearPedido("ALA-009", "Heredia",
                        new int[]{0, 1}, new int[]{2, 3}));

        // PEDIDO 10: Nueva venta de computadoras y teclados.
        procesarPedido(pedidos, ventas,
                crearPedido("ALA-010", "San José",
                        new int[]{0, 1}, new int[]{4, 5}),
                "V-ALA-010", "875000");

        // PEDIDO 11: Venta con un precio histórico diferente.
        Pedido precioHistorico = new Pedido("ALA-011", "Cartago");

        precioHistorico.agregarDetalle(new DetallePedido(
                "P001", 2, new BigDecimal("180000")));

        procesarPedido(pedidos, ventas, precioHistorico,
                "V-ALA-011", "360000");

        // PEDIDO 12: Productos de limpieza y oficina.
        procesarPedido(pedidos, ventas,
                crearPedido("ALA-012", "Heredia",
                        new int[]{14, 15, 16, 17, 18},
                        new int[]{20, 15, 30, 40, 50}),
                "V-ALA-012", "230000");

        // PEDIDO 13: Pedido que permanece pendiente.
        escenario = "PEDIDO PENDIENTE ALA-013";

        iniciarPrueba(escenario);

        Pedido pendiente = crearPedido("ALA-013", "San José",
                new int[]{0}, new int[]{1});

        mostrarPedido(pendiente);

        validar("Registrar pedido pendiente",
                true, pedidos.registrarPedido(pendiente));

        validar("Estado del pedido pendiente",
                EstadoPedido.PENDIENTE, pendiente.getEstado());

        validar("El pedido pendiente no genera venta",
                null, ventas.buscarVenta("V-ALA-013"));

        finalizarPrueba(escenario);

        // PEDIDO 14: Identificador de venta duplicado.
        escenario = "VENTA DUPLICADA DEL PEDIDO ALA-014";

        iniciarPrueba(escenario);

        Pedido duplicado = crearPedido("ALA-014", "Heredia",
                new int[]{3}, new int[]{2});

        mostrarPedido(duplicado);

        validar("Registrar pedido 14",
                true, pedidos.registrarPedido(duplicado));

        validar("Confirmar pedido 14",
                true, pedidos.confirmarPedido(duplicado.getId()));

        validar("Iniciar entrega del pedido 14",
                true, pedidos.iniciarEntrega(duplicado.getId()));

        int cantidadAntes = ventas.getCantidadVentas();

        validar("Rechazar identificador de venta duplicado",
                false, pedidos.completarEntrega(
                        duplicado.getId(), "V-ALA-001"));

        validar("No se genera una venta duplicada",
                cantidadAntes, ventas.getCantidadVentas());

        validar("Conservar estado en entrega",
                EstadoPedido.EN_ENTREGA, duplicado.getEstado());

        validar("Completar con un identificador válido",
                true, pedidos.completarEntrega(
                        duplicado.getId(), "V-ALA-014"));

        finalizarPrueba(escenario);

        // PEDIDO 15: Venta de múltiples productos.
        procesarPedido(pedidos, ventas,
                crearPedido("ALA-015", "Cartago",
                        new int[]{1, 2, 3, 10, 11},
                        new int[]{2, 3, 4, 2, 3}),
                "V-ALA-015", "572000");

        // Intenta registrar nuevamente un pedido existente.
        escenario = "RECHAZAR IDENTIFICADOR DE PEDIDO DUPLICADO";

        iniciarPrueba(escenario);

        Pedido pedidoDuplicado = crearPedido("ALA-001", "Heredia",
                new int[]{0}, new int[]{1});

        validar("Rechazar identificador de pedido duplicado",
                false, pedidos.registrarPedido(pedidoDuplicado));

        finalizarPrueba(escenario);

        // Intenta completar nuevamente una entrega realizada.
        escenario = "RECHAZAR SEGUNDA ENTREGA DEL MISMO PEDIDO";

        iniciarPrueba(escenario);

        validar("Rechazar una segunda entrega del mismo pedido",
                false, pedidos.completarEntrega(
                        "ALA-001", "V-ALA-REPETIDA"));

        finalizarPrueba(escenario);

        // Comprueba los resultados finales de Alajuela.
        escenario = "RESULTADOS FINALES DE PEDIDOS DE ALAJUELA";

        iniciarPrueba(escenario);

        validar("Cantidad de pedidos registrados",
                15, pedidos.getCantidadPedidos());

        validar("Cantidad final de ventas de Alajuela",
                9, ventas.getCantidadVentas());

        finalizarPrueba(escenario);

        System.out.println("\n########################################");
        System.out.println("FIN DEL BLOQUE: SEDE ALAJUELA");
        System.out.println("########################################");
    }

    //**********************************************************************
    // PROBAR PEDIDOS RECHAZADOS
    //**********************************************************************

    // Comprueba que un pedido sin existencias suficientes,
    // no pueda confirmarse, entregarse ni generar una venta.
    private static void probarPedidoRechazado(
            GestorPedidos pedidos,
            GestorVentas ventas, Pedido pedido) {

        String escenario = "PEDIDO RECHAZADO " + pedido.getId();

        iniciarPrueba(escenario);

        mostrarPedido(pedido);

        int cantidadAnterior = ventas.getCantidadVentas();

        validar("Registrar pedido",
                true, pedidos.registrarPedido(pedido));

        validar("Rechazar confirmación",
                false, pedidos.confirmarPedido(pedido.getId()));

        validar("No iniciar una entrega sin confirmar",
                false, pedidos.iniciarEntrega(pedido.getId()));

        validar("No completar una entrega inválida",
                false, pedidos.completarEntrega(
                        pedido.getId(), "V-" + pedido.getId()));

        validar("No generar una venta",
                cantidadAnterior, ventas.getCantidadVentas());

        finalizarPrueba(escenario);
    }

    //**********************************************************************
    // PROBAR LA CANCELACIÓN DE UN PEDIDO
    //**********************************************************************

    // Comprueba que las existencias reservadas se liberen,
    // cuando se cancela un pedido confirmado.
    private static void probarCancelacion(
            Inventario inventario,
            GestorPedidos pedidos,
            GestorVentas ventas, Pedido pedido) {

        String escenario = "CANCELACIÓN DEL PEDIDO " + pedido.getId();

        iniciarPrueba(escenario);

        mostrarPedido(pedido);

        int ventasAnteriores = ventas.getCantidadVentas();

        int computadorasAntes =
                inventario.consultarDisponibles("P001");

        int tecladosAntes =
                inventario.consultarDisponibles("P002");

        validar("Registrar pedido",
                true, pedidos.registrarPedido(pedido));

        validar("Confirmar pedido",
                true, pedidos.confirmarPedido(pedido.getId()));

        validar("Computadoras reservadas",
                2, inventario.consultarCantidadReservada("P001"));

        validar("Teclados reservados",
                3, inventario.consultarCantidadReservada("P002"));

        validar("Cancelar pedido",
                true, pedidos.cancelarPedido(pedido.getId()));

        validar("Estado cancelado",
                EstadoPedido.CANCELADO, pedido.getEstado());

        validar("Restaurar computadoras disponibles",
                computadorasAntes,
                inventario.consultarDisponibles("P001"));

        validar("Restaurar teclados disponibles",
                tecladosAntes,
                inventario.consultarDisponibles("P002"));

        validar("No generar ventas por cancelación",
                ventasAnteriores, ventas.getCantidadVentas());

        finalizarPrueba(escenario);
    }

    //**********************************************************************
    // PROBAR LOS PEDIDOS DE LAS OTRAS SEDES
    //**********************************************************************

    // Ejecuta cinco pedidos en cada sede,
    // utilizando los mismos productos para comprobar
    // que los ingresos se mantienen independientes.
    private static void probarPedidosSede(
            Sede sede, GestorPedidos pedidos,
            GestorVentas ventas) {

        String codigo = sede.getCodigo();

        System.out.println("\n########################################");
        System.out.println("INICIO DEL BLOQUE: SEDE " + sede.getNombre());
        System.out.println("########################################");

        procesarPedido(pedidos, ventas,
                crearPedido(codigo + "-001", sede.getNombre(),
                        new int[]{0, 1}, new int[]{2, 3}),
                "V-" + codigo + "-001", "445000");

        procesarPedido(pedidos, ventas,
                crearPedido(codigo + "-002", sede.getNombre(),
                        new int[]{0, 2, 3}, new int[]{1, 2, 4}),
                "V-" + codigo + "-002", "402000");

        procesarPedido(pedidos, ventas,
                crearPedido(codigo + "-003", sede.getNombre(),
                        new int[]{5, 6, 7, 8, 9},
                        new int[]{1, 1, 2, 1, 2}),
                "V-" + codigo + "-003", "765000");

        procesarPedido(pedidos, ventas,
                crearPedido(codigo + "-004", sede.getNombre(),
                        new int[]{14, 15, 16, 17, 18},
                        new int[]{10, 5, 10, 20, 30}),
                "V-" + codigo + "-004", "105000");

        probarPedidoRechazado(pedidos, ventas,
                crearPedido(codigo + "-005", sede.getNombre(),
                        new int[]{0, 19}, new int[]{2, 1}));

        String escenario = "RESULTADOS FINALES DE " + sede.getNombre();

        iniciarPrueba(escenario);

        validar("Cantidad de pedidos registrados",
                5, pedidos.getCantidadPedidos());

        validar("Cantidad de ventas de la sede",
                4, ventas.getCantidadVentas());

        validar("Ingresos por computadoras",
                new BigDecimal("600000"),
                ventas.obtenerVentasPorProducto("P001"));

        validar("Computadoras restantes",
                17, sede.getInventario()
                        .consultarCantidadTotal("P001"));

        finalizarPrueba(escenario);

        System.out.println("\n########################################");
        System.out.println("FIN DEL BLOQUE: SEDE " + sede.getNombre());
        System.out.println("########################################");
    }

    //**********************************************************************
    // PROBAR LA INDEPENDENCIA ENTRE SEDES
    //**********************************************************************

    // Comprueba que cada sede administre sus propias ventas,
    // sin incorporar las ventas de las otras sedes.
    private static void probarIndependenciaSedes(
            GestorVentas alajuela,
            GestorVentas sanJose,
            GestorVentas limon,
            GestorVentas liberia) {

        String escenario = "INDEPENDENCIA DE LAS CUATRO SEDES";

        iniciarPrueba(escenario);

        validar("Ventas de Alajuela",
                9, alajuela.getCantidadVentas());

        validar("Ventas de San José",
                4, sanJose.getCantidadVentas());

        validar("Ventas de Limón",
                4, limon.getCantidadVentas());

        validar("Ventas de Liberia",
                4, liberia.getCantidadVentas());

        validar("Ingresos de computadoras en Alajuela",
                new BigDecimal("2160000"),
                alajuela.obtenerVentasPorProducto("P001"));

        validar("Ingresos de computadoras en San José",
                new BigDecimal("600000"),
                sanJose.obtenerVentasPorProducto("P001"));

        validar("Ingresos de computadoras en Limón",
                new BigDecimal("600000"),
                limon.obtenerVentasPorProducto("P001"));

        validar("Ingresos de computadoras en Liberia",
                new BigDecimal("600000"),
                liberia.obtenerVentasPorProducto("P001"));

        validar("Buscar venta de San José desde Alajuela",
                null, alajuela.buscarVenta("V-SJO-001"));

        validar("Buscar venta de Limón desde Liberia",
                null, liberia.buscarVenta("V-LIM-001"));

        validar("Buscar venta de Alajuela desde San José",
                null, sanJose.buscarVenta("V-ALA-001"));

        validar("Buscar venta de Liberia desde Limón",
                null, limon.buscarVenta("V-LIB-001"));

        finalizarPrueba(escenario);
    }

    //**********************************************************************
    // PROBAR LAS CONSULTAS DE VENTAS
    //**********************************************************************

    // Comprueba las búsquedas, consultas del historial,
    // ingresos por producto y consistencia de las ventas.
    private static void probarConsultas(GestorVentas ventas) {

        String escenario = "BÚSQUEDA DE VENTAS POR IDENTIFICADOR";

        iniciarPrueba(escenario);

        validar("Buscar primera venta",
                true, ventas.buscarVenta("V-ALA-001") != null);

        validar("Buscar venta intermedia",
                true, ventas.buscarVenta("V-ALA-010") != null);

        validar("Buscar última venta",
                true, ventas.buscarVenta("V-ALA-015") != null);

        validar("Buscar venta inexistente",
                null, ventas.buscarVenta("V-999"));

        validar("Buscar venta con código null",
                null, ventas.buscarVenta(null));

        validar("Buscar venta con código vacío",
                null, ventas.buscarVenta(""));

        validar("Buscar venta con espacios",
                null, ventas.buscarVenta("   "));

        finalizarPrueba(escenario);

        // Consulta las ventas mediante su posición en el historial.
        escenario = "CONSULTAR VENTAS POR POSICIÓN";

        iniciarPrueba(escenario);

        validar("Obtener primera venta por posición",
                "V-ALA-001", ventas.obtenerVenta(0).getId());

        validar("Obtener venta intermedia por posición",
                "V-ALA-010", ventas.obtenerVenta(4).getId());

        validar("Obtener última venta por posición",
                "V-ALA-015", ventas.obtenerVenta(8).getId());

        finalizarPrueba(escenario);

        // Comprueba que la lista temporal sea independiente.
        escenario = "CONSULTAR Y MODIFICAR HISTORIAL TEMPORAL";

        iniciarPrueba(escenario);

        // Clase GestorVentas, método consultarVentas().
        ListaEnlazada<Venta> historial = ventas.consultarVentas();

        validar("Cantidad de ventas del historial",
                9, historial.tamaño());

        // Modifica únicamente la lista temporal.
        historial.agregar(ventas.obtenerVenta(0));

        validar("Cantidad de elementos en la lista temporal",
                10, historial.tamaño());

        validar("Conservar el historial original",
                9, ventas.getCantidadVentas());

        validar("Consultar nuevamente el historial",
                9, ventas.consultarVentas().tamaño());

        finalizarPrueba(escenario);

        // Comprueba los ingresos acumulados de los 20 productos.
        escenario = "INGRESOS ACUMULADOS DE LOS 20 PRODUCTOS";

        iniciarPrueba(escenario);

        // Ingresos esperados calculados independientemente
        // de los resultados devueltos por GestorVentas.
        String[] ingresosEsperados = {
                "2160000", "165000", "425000", "88000", "95000",
                "250000", "130000", "84000", "1750000", "44000",
                "225000", "245000", "90000", "90000", "105000",
                "37500", "37500", "60000", "25000", "0"
        };

        for (int i = 0; i < productos.length; i++) {

            Producto producto = productos[i];

            BigDecimal esperado =
                    new BigDecimal(ingresosEsperados[i]);

            validar("Ingresos de " + producto.getNombre(),
                    esperado,
                    ventas.obtenerVentasPorProducto(
                            producto.getCodigo()));

            validar("Rendimiento de " + producto.getNombre(),
                    esperado,
                    ventas.calcularRendimiento(producto));
        }

        finalizarPrueba(escenario);

        // Comprueba las consultas especiales de ingresos.
        escenario = "CONSULTAS ESPECIALES DE INGRESOS";

        iniciarPrueba(escenario);

        validar("Consultar producto inexistente",
                BigDecimal.ZERO,
                ventas.obtenerVentasPorProducto("P999"));

        validar("Consultar código con espacios externos",
                new BigDecimal("2160000"),
                ventas.obtenerVentasPorProducto(" P001 "));

        validar("Consultar nuevamente los ingresos",
                new BigDecimal("2160000"),
                ventas.obtenerVentasPorProducto("P001"));

        finalizarPrueba(escenario);

        // Calcula el total de las ventas del historial original.
        escenario = "MONTO TOTAL DE VENTAS DE ALAJUELA";

        iniciarPrueba(escenario);

        BigDecimal total = BigDecimal.ZERO;

        historial = ventas.consultarVentas();

        for (int i = 0; i < historial.tamaño(); i++) {

            // Clase ListaEnlazada, método obtener(int indice).
            Venta venta = historial.obtener(i);

            // Clase Venta, método getTotal().
            total = total.add(venta.getTotal());
        }

        validar("Monto total de ventas de Alajuela",
                new BigDecimal("6106000"), total);

        finalizarPrueba(escenario);
    }

    //**********************************************************************
    // PROBAR LAS EXCEPCIONES
    //**********************************************************************

    // Comprueba que los métodos rechacen parámetros inválidos,
    // mediante las excepciones correspondientes.
    private static void probarExcepciones(GestorVentas ventas) {

        String escenario = "EXCEPCIÓN POR ÍNDICE NEGATIVO";

        iniciarPrueba(escenario);

        try {
            ventas.obtenerVenta(-1);
            validar("Índice negativo", true, false);

        } catch (IndexOutOfBoundsException e) {
            System.out.println("Excepción: " + e.getMessage());
            validar("Índice negativo", true, true);
        }

        finalizarPrueba(escenario);

        escenario = "EXCEPCIÓN POR ÍNDICE FUERA DEL RANGO";

        iniciarPrueba(escenario);

        try {
            ventas.obtenerVenta(ventas.getCantidadVentas());
            validar("Índice fuera del rango", true, false);

        } catch (IndexOutOfBoundsException e) {
            System.out.println("Excepción: " + e.getMessage());
            validar("Índice fuera del rango", true, true);
        }

        finalizarPrueba(escenario);

        escenario = "EXCEPCIÓN POR CÓDIGO DE PRODUCTO NULL";

        iniciarPrueba(escenario);

        try {
            ventas.obtenerVentasPorProducto(null);
            validar("Código de producto null", true, false);

        } catch (IllegalArgumentException e) {
            System.out.println("Excepción: " + e.getMessage());
            validar("Código de producto null", true, true);
        }

        finalizarPrueba(escenario);

        escenario = "EXCEPCIÓN POR CÓDIGO DE PRODUCTO VACÍO";

        iniciarPrueba(escenario);

        try {
            ventas.obtenerVentasPorProducto("");
            validar("Código de producto vacío", true, false);

        } catch (IllegalArgumentException e) {
            System.out.println("Excepción: " + e.getMessage());
            validar("Código de producto vacío", true, true);
        }

        finalizarPrueba(escenario);

        escenario = "EXCEPCIÓN POR CÓDIGO COMPUESTO POR ESPACIOS";

        iniciarPrueba(escenario);

        try {
            ventas.obtenerVentasPorProducto("   ");
            validar("Código compuesto por espacios", true, false);

        } catch (IllegalArgumentException e) {
            System.out.println("Excepción: " + e.getMessage());
            validar("Código compuesto por espacios", true, true);
        }

        finalizarPrueba(escenario);

        escenario = "EXCEPCIÓN POR RENDIMIENTO DE PRODUCTO NULL";

        iniciarPrueba(escenario);

        try {
            ventas.calcularRendimiento(null);
            validar("Rendimiento de producto null", true, false);

        } catch (IllegalArgumentException e) {
            System.out.println("Excepción: " + e.getMessage());
            validar("Rendimiento de producto null", true, true);
        }

        finalizarPrueba(escenario);
    }

    //**********************************************************************
    // VALIDAR EL INVENTARIO FINAL
    //**********************************************************************

    // Compara las existencias finales de cada producto,
    // utilizando cantidades esperadas previamente calculadas.
    private static void validarInventarioFinal(
            Sede sede, boolean esAlajuela) {

        String escenario = "INVENTARIO FINAL: " + sede.getNombre();

        iniciarPrueba(escenario);

        int[] unidadesVendidas;

        if (esAlajuela) {

            unidadesVendidas = new int[]{
                    11, 11, 5, 11, 1,
                    1, 2, 3, 5, 2,
                    3, 7, 1, 2, 30,
                    15, 30, 40, 50, 0
            };

        } else {

            unidadesVendidas = new int[]{
                    3, 3, 2, 4, 0,
                    1, 1, 2, 1, 2,
                    0, 0, 0, 0, 10,
                    5, 10, 20, 30, 0
            };
        }

        Inventario inventario = sede.getInventario();

        for (int i = 0; i < productos.length; i++) {

            String codigo = productos[i].getCodigo();

            int esperado =
                    existenciasIniciales[i] - unidadesVendidas[i];

            System.out.println("\n----------------------------------------");
            System.out.println("PRODUCTO: " + codigo
                    + " - " + productos[i].getNombre());

            System.out.println("Existencias iniciales: "
                    + existenciasIniciales[i]);

            System.out.println("Unidades vendidas esperadas: "
                    + unidadesVendidas[i]);

            System.out.println("Existencias finales esperadas: "
                    + esperado);

            validar("Cantidad total de " + codigo,
                    esperado,
                    inventario.consultarCantidadTotal(codigo));

            validar("Cantidad disponible de " + codigo,
                    esperado,
                    inventario.consultarDisponibles(codigo));

            validar("Cantidad reservada de " + codigo,
                    0,
                    inventario.consultarCantidadReservada(codigo));
        }

        finalizarPrueba(escenario);
    }

    //**********************************************************************
    // INICIAR ESCENARIO DE PRUEBA
    //**********************************************************************

    // Identifica el inicio de cada escenario,
    // almacenando los resultados acumulados hasta ese momento.
    private static void iniciarPrueba(String nombre) {

        // Incrementa el número del escenario.
        numeroPrueba++;

        // Almacena los resultados de las pruebas anteriores.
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

    // Identifica el final de cada escenario,
    // mostrando únicamente los resultados correspondientes
    // a las validaciones realizadas durante esa prueba.
    private static void finalizarPrueba(String nombre) {

        int correctasPrueba = correctas - correctasIniciales;

        int incorrectasPrueba = incorrectas - incorrectasIniciales;

        int totalPrueba = correctasPrueba + incorrectasPrueba;

        System.out.println("\n========================================");
        System.out.println("FIN DE PRUEBA " + numeroPrueba);
        System.out.println("ESCENARIO: " + nombre);
        System.out.println("----------------------------------------");

        System.out.println("Validaciones realizadas: " + totalPrueba);

        System.out.println("Validaciones correctas: "
                + correctasPrueba);

        System.out.println("Validaciones incorrectas: "
                + incorrectasPrueba);

        // Determina si todas las validaciones fueron correctas.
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

    // Compara el resultado esperado con el obtenido,
    // incrementando el contador correspondiente.
    private static void validar(
            String descripcion, Object esperado, Object obtenido) {

        boolean resultado;

        // Compara valores monetarios sin depender
        // de la cantidad de posiciones decimales.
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
    // MOSTRAR EL RESUMEN FINAL
    //**********************************************************************

    // Presenta los resultados generales de los escenarios,
    // incluyendo las validaciones correctas e incorrectas.
    private static void mostrarResumen() {

        int total = correctas + incorrectas;

        double porcentajeExito = 0;

        if (total > 0) {
            porcentajeExito = correctas * 100.0 / total;
        }

        System.out.println("\n========================================");
        System.out.println("       RESUMEN FINAL DE PRUEBAS");
        System.out.println("========================================");

        System.out.println("\nDATOS GENERALES");
        System.out.println("----------------------------------------");

        System.out.println("Sedes utilizadas: 4");
        System.out.println("Productos diferentes: 20");
        System.out.println("Registros de inventario planificados: 80");
        System.out.println("Pedidos planificados: 30");

        System.out.println("\nRESULTADOS DE LOS ESCENARIOS");
        System.out.println("----------------------------------------");

        System.out.println("Escenarios ejecutados: " + numeroPrueba);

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
                porcentajeExito);

        System.out.println("\n========================================");

        if (incorrectas == 0
                && escenariosIncorrectos == 0
                && total > 0) {

            System.out.println("RESULTADO GENERAL: EXITOSO");

        } else {

            System.out.println("RESULTADO GENERAL: REVISAR ERRORES");
        }

        System.out.println("========================================");
    }
}
