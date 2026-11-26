package convitec.rutas;

import convitec.estructuras.ListaEnlazada;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;
import convitec.inventario.InventarioGlobal;
import convitec.mensajeria.GestorMensajeria;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Producto;
import convitec.modelo.Sede;

import java.math.BigDecimal;

// Clase encargada de comprobar la integración de Dijkstra
// con las clases de pedidos, productos, sedes e inventarios.
//
// Comprueba reservas completas y parciales, cancelaciones,
// recuperación de existencias y múltiples pedidos que
// utilizan productos de un mismo inventario.
//
// No requiere clases pendientes de desarrollo ni establece
// una conexión con RabbitMQ.

public class PruebaDijkstraPedidos {

    private static int correctas = 0;
    private static int incorrectas = 0;

    // Productos utilizados durante las pruebas.

    private static final Producto P001 = new Producto(
            "P001", "Computadora", "Computadora portátil",
            "Tecnología", new BigDecimal("250000")
    );

    private static final Producto P002 = new Producto(
            "P002", "Teclado", "Teclado para computadora",
            "Tecnología", new BigDecimal("12000")
    );

    private static final Producto P003 = new Producto(
            "P003", "Monitor", "Monitor para computadora",
            "Tecnología", new BigDecimal("85000")
    );

    // Producto sin existencias registradas.

    private static final Producto P004 = new Producto(
            "P004", "Impresora", "Impresora multifuncional",
            "Tecnología", new BigDecimal("95000")
    );

    //************************************************************
    // MÉTODO PRINCIPAL
    //************************************************************

    public static void main(String[] args) {

        GrafoDistribucion grafo = crearGrafo();

        Dijkstra dijkstra = new Dijkstra(grafo);

        pruebaPedidoDisponible(grafo, dijkstra);
        pruebaDestinoInalcanzable(grafo, dijkstra);
        pruebaProductoInsuficiente(grafo, dijkstra);
        pruebaVariosProductos(grafo, dijkstra);
        pruebaReservaParcial(grafo, dijkstra);
        pruebaDestinoMismaSede(grafo, dijkstra);
        pruebaCancelacionPedido(grafo, dijkstra);
        pruebaProductoNoRegistrado(grafo, dijkstra);
        pruebaDestinoNoRegistrado(grafo, dijkstra);
        pruebaPedidoSinProductos();
        pruebaLiberacionPorRutaInalcanzable(grafo, dijkstra);
        pruebaCancelacionSinAfectarOtrosPedidos(grafo, dijkstra);
        pruebaReutilizacionExistencias(grafo, dijkstra);
        pruebaAgotamientoInventario(grafo, dijkstra);

        mostrarResultados();
    }

    //************************************************************
    // PRUEBA 1: PEDIDO DISPONIBLE Y DESTINO ALCANZABLE
    //************************************************************

    // Comprueba que se puedan reservar los productos
    // cuando existe una ruta hacia el destino solicitado.

    private static void pruebaPedidoDisponible(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 1: PEDIDO DISPONIBLE Y RUTA ALCANZABLE");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED001", "San José");

        agregarProducto(pedido, P001, 5);

        procesarPedido(
                pedido, inventario, grafo, dijkstra, 35, true
        );

        verificar("Estado final",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        verificarMonto(pedido, "1250000");

        verificarExistencias(inventario, P001, 20, 15, 5);
        verificarExistencias(inventario, P002, 15, 15, 0);
        verificarExistencias(inventario, P003, 10, 10, 0);
    }

    //************************************************************
    // PRUEBA 2: DESTINO INALCANZABLE ANTES DE RESERVAR
    //************************************************************

    // Comprueba que la existencia de productos no sea
    // suficiente cuando no existe una ruta de entrega.

    private static void pruebaDestinoInalcanzable(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 2: DESTINO INALCANZABLE");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED002", "Liberia");

        agregarProducto(pedido, P001, 5);
        agregarProducto(pedido, P002, 10);
        agregarProducto(pedido, P003, 3);

        procesarPedido(
                pedido, inventario, grafo, dijkstra, -1, false
        );

        verificar("Estado final",
                EstadoPedido.CANCELADO, pedido.getEstado());

        verificarInventarioInicial(inventario);
    }

    //************************************************************
    // PRUEBA 3: PRODUCTOS INSUFICIENTES
    //************************************************************

    // Comprueba que una ruta válida no permita confirmar
    // un pedido cuando no existen suficientes productos
    // en el inventario local utilizado durante la prueba.

    private static void pruebaProductoInsuficiente(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 3: PRODUCTOS INSUFICIENTES");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED003", "San José");

        // Se solicitan 25 computadoras, pero existen 20.

        agregarProducto(pedido, P001, 25);

        procesarPedido(
                pedido, inventario, grafo, dijkstra, 35, true
        );

        verificar("Estado final",
                EstadoPedido.CANCELADO, pedido.getEstado());

        verificarInventarioInicial(inventario);
    }

    //************************************************************
    // PRUEBA 4: PEDIDO CON VARIOS PRODUCTOS
    //************************************************************

    // Comprueba las reservas de tres productos diferentes,
    // el monto total y una ruta con varias ubicaciones.

    private static void pruebaVariosProductos(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 4: PEDIDO CON VARIOS PRODUCTOS");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED004", "Limón");

        agregarProducto(pedido, P001, 5);
        agregarProducto(pedido, P002, 10);
        agregarProducto(pedido, P003, 3);

        procesarPedido(
                pedido, inventario, grafo, dijkstra, 215, true
        );

        verificar("Estado final",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        verificar("Cantidad de productos diferentes",
                3, pedido.getCantidadDetalles());

        verificarMonto(pedido, "1625000");

        verificarExistencias(inventario, P001, 20, 15, 5);
        verificarExistencias(inventario, P002, 15, 5, 10);
        verificarExistencias(inventario, P003, 10, 7, 3);

        ResultadoDijkstra resultado = dijkstra.calcularCamino(
                grafo.buscarIndiceVertice("Alajuela"),
                grafo.buscarIndiceVertice("Limón")
        );

        verificarCamino(resultado, new String[]{
                "Alajuela",
                "San José",
                "Cartago",
                "Paraíso",
                "Turrialba",
                "Limón"
        });
    }

    //************************************************************
    // PRUEBA 5: RESERVA PARCIAL DE VARIOS PRODUCTOS
    //************************************************************

    // Comprueba que las reservas de los primeros productos
    // se recuperen cuando falla la reserva del último.

    private static void pruebaReservaParcial(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 5: RESERVA PARCIAL");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED005", "Heredia");

        agregarProducto(pedido, P001, 5);
        agregarProducto(pedido, P002, 10);

        // Se solicitan 15 monitores, pero existen 10.

        agregarProducto(pedido, P003, 15);

        procesarPedido(
                pedido, inventario, grafo, dijkstra, 20, true
        );

        verificar("Estado final",
                EstadoPedido.CANCELADO, pedido.getEstado());

        // Ninguno de los productos debe quedar reservado.

        verificarInventarioInicial(inventario);
    }

    //************************************************************
    // PRUEBA 6: DESTINO EN LA MISMA SEDE
    //************************************************************

    // Comprueba que un tiempo de cero minutos sea
    // considerado una ruta válida.

    private static void pruebaDestinoMismaSede(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 6: DESTINO EN LA MISMA SEDE");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED006", "Alajuela");

        agregarProducto(pedido, P001, 5);
        agregarProducto(pedido, P002, 3);

        procesarPedido(
                pedido, inventario, grafo, dijkstra, 0, true
        );

        verificar("Estado final",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        verificarExistencias(inventario, P001, 20, 15, 5);
        verificarExistencias(inventario, P002, 15, 12, 3);
        verificarExistencias(inventario, P003, 10, 10, 0);

        ResultadoDijkstra resultado = dijkstra.calcularCamino(
                grafo.buscarIndiceVertice("Alajuela"),
                grafo.buscarIndiceVertice("Alajuela")
        );

        verificarCamino(resultado, new String[]{"Alajuela"});
    }

    //************************************************************
    // PRUEBA 7: CANCELACIÓN DE PEDIDO CONFIRMADO
    //************************************************************

    // Comprueba que puedan recuperarse todas las reservas
    // correspondientes a un pedido confirmado.

    private static void pruebaCancelacionPedido(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 7: CANCELACIÓN DE PEDIDO CONFIRMADO");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED007", "Cartago");

        agregarProducto(pedido, P001, 8);
        agregarProducto(pedido, P002, 4);
        agregarProducto(pedido, P003, 6);

        procesarPedido(
                pedido, inventario, grafo, dijkstra, 80, true
        );

        verificar("Estado antes de cancelar",
                EstadoPedido.CONFIRMADO, pedido.getEstado());

        verificarExistencias(inventario, P001, 20, 12, 8);
        verificarExistencias(inventario, P002, 15, 11, 4);
        verificarExistencias(inventario, P003, 10, 4, 6);

        cancelarPedido(pedido, inventario);

        verificar("Estado después de cancelar",
                EstadoPedido.CANCELADO, pedido.getEstado());

        verificarInventarioInicial(inventario);

        // Un pedido cancelado no debe volver a confirmarse.

        verificarCambioEstadoRechazado(
                pedido, EstadoPedido.CONFIRMADO
        );

        verificarInventarioInicial(inventario);
    }

    //************************************************************
    // PRUEBA 8: PRODUCTO NO REGISTRADO
    //************************************************************

    // Comprueba que las reservas anteriores sean liberadas
    // cuando otro producto no existe en el inventario.

    private static void pruebaProductoNoRegistrado(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 8: PRODUCTO NO REGISTRADO");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED008", "San José");

        agregarProducto(pedido, P001, 5);
        agregarProducto(pedido, P002, 4);
        agregarProducto(pedido, P004, 2);

        procesarPedido(
                pedido, inventario, grafo, dijkstra, 35, true
        );

        verificar("Estado final",
                EstadoPedido.CANCELADO, pedido.getEstado());

        verificarInventarioInicial(inventario);

        verificarExistencias(inventario, P004, 0, 0, 0);
    }

    //************************************************************
    // PRUEBA 9: DESTINO NO REGISTRADO
    //************************************************************

    // Comprueba que un destino inexistente sea identificado
    // antes de ejecutar el algoritmo Dijkstra.

    private static void pruebaDestinoNoRegistrado(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 9: DESTINO NO REGISTRADO");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED009", "Nicoya");

        agregarProducto(pedido, P001, 5);
        agregarProducto(pedido, P002, 4);

        verificar("Posición del destino",
                -1, grafo.buscarIndiceVertice("Nicoya"));

        procesarPedido(
                pedido, inventario, grafo, dijkstra, -1, false
        );

        verificar("Estado final",
                EstadoPedido.CANCELADO, pedido.getEstado());

        verificarInventarioInicial(inventario);
    }

    //************************************************************
    // PRUEBA 10: PEDIDO SIN PRODUCTOS
    //************************************************************

    // Comprueba que Pedido impida confirmar una solicitud
    // que no contiene productos registrados.

    private static void pruebaPedidoSinProductos() {

        encabezado("PRUEBA 10: PEDIDO SIN PRODUCTOS");

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED010", "San José");

        verificar("Cantidad de productos",
                0, pedido.getCantidadDetalles());

        verificarMonto(pedido, "0");

        verificarCambioEstadoRechazado(
                pedido, EstadoPedido.CONFIRMADO
        );

        verificar("Estado después del intento de confirmación",
                EstadoPedido.PENDIENTE, pedido.getEstado());

        verificarInventarioInicial(inventario);
    }

    //************************************************************
    // PRUEBA 11: LIBERACIÓN DE RESERVAS POR RUTA INALCANZABLE
    //************************************************************

    // Comprueba que después de reservar todos los productos
    // se puedan recuperar las existencias cuando Dijkstra
    // determina que no existe una ruta de entrega.
    //
    // También comprueba que Dijkstra no modifique directamente
    // las existencias ni el estado del pedido.

    private static void pruebaLiberacionPorRutaInalcanzable(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado(
                "PRUEBA 11: LIBERACIÓN DE RESERVAS "
                        + "POR RUTA INALCANZABLE"
        );

        InventarioGlobal inventario = crearInventario();

        Pedido pedido = new Pedido("PED011", "Liberia");

        agregarProducto(pedido, P001, 5);
        agregarProducto(pedido, P002, 10);
        agregarProducto(pedido, P003, 4);

        System.out.println("\nPASO 1: INVENTARIO INICIAL");

        verificarInventarioInicial(inventario);

        verificar("Estado inicial",
                EstadoPedido.PENDIENTE, pedido.getEstado());

        System.out.println("\nPASO 2: RESERVAR TODOS LOS PRODUCTOS");

        // Se realizan las reservas antes de validar la ruta.

        int detallesReservados = reservarProductos(
                pedido, inventario
        );

        verificar("Cantidad de detalles reservados",
                3, detallesReservados);

        if (detallesReservados != pedido.getCantidadDetalles()) {

            liberarReservas(pedido, inventario, detallesReservados);

            pedido.cambiarEstado(EstadoPedido.CANCELADO);

            verificarInventarioInicial(inventario);

            return;
        }

        System.out.println("\nPASO 3: COMPROBAR LAS RESERVAS");

        verificarExistencias(inventario, P001, 20, 15, 5);
        verificarExistencias(inventario, P002, 15, 5, 10);
        verificarExistencias(inventario, P003, 10, 6, 4);

        verificar("Estado después de reservar",
                EstadoPedido.PENDIENTE, pedido.getEstado());

        System.out.println("\nPASO 4: EJECUTAR DIJKSTRA");

        ResultadoDijkstra resultado = calcularRuta(
                pedido, inventario, grafo, dijkstra, -1, false
        );

        verificar("Dijkstra devolvió un resultado",
                true, resultado != null);

        if (resultado != null) {

            verificar("Destino alcanzable",
                    false, resultado.esAlcanzable());

            verificar("Tiempo de traslado",
                    -1, resultado.getDistancia());

            verificar("Cantidad de ubicaciones del recorrido",
                    0, resultado.getCamino().tamaño());
        }

        System.out.println(
                "\nPASO 5: COMPROBAR QUE DIJKSTRA "
                        + "NO MODIFICÓ LAS RESERVAS"
        );

        verificarExistencias(inventario, P001, 20, 15, 5);
        verificarExistencias(inventario, P002, 15, 5, 10);
        verificarExistencias(inventario, P003, 10, 6, 4);

        verificar("Estado después de ejecutar Dijkstra",
                EstadoPedido.PENDIENTE, pedido.getEstado());

        System.out.println("\nPASO 6: LIBERAR LAS RESERVAS");

        // Se liberan las reservas realizadas durante la prueba.
        // Si Dijkstra devuelve una ruta inesperada, igualmente
        // se recuperan las existencias para limpiar la prueba.

        liberarReservas(
                pedido, inventario, detallesReservados
        );

        verificarInventarioInicial(inventario);

        System.out.println("\nPASO 7: CANCELAR EL PEDIDO");

        if (resultado != null && !resultado.esAlcanzable()) {

            pedido.cambiarEstado(EstadoPedido.CANCELADO);

            System.out.println(
                    "Pedido cancelado porque no existe una ruta "
                            + "de entrega desde Alajuela hasta Liberia."
            );
        }

        verificar("Estado final",
                EstadoPedido.CANCELADO, pedido.getEstado());

        System.out.println("\nPASO 8: VERIFICAR INVENTARIO FINAL");

        verificarInventarioInicial(inventario);
    }

    //************************************************************
    // PRUEBA 12: CANCELACIÓN SIN AFECTAR OTROS PEDIDOS
    //************************************************************

    // Comprueba que varios pedidos puedan compartir productos
    // de un mismo inventario y que la liberación de reservas
    // de uno no afecte las cantidades reservadas por otro.
    //
    // Incluye un tercer pedido con destino inalcanzable
    // que debe liberar sus reservas sin afectar los anteriores.

    private static void pruebaCancelacionSinAfectarOtrosPedidos(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 12: MÚLTIPLES PEDIDOS Y CANCELACIONES");

        InventarioGlobal inventario = crearInventario();

        Pedido pedidoA = new Pedido("PED012-A", "San José");
        Pedido pedidoB = new Pedido("PED012-B", "Limón");
        Pedido pedidoC = new Pedido("PED012-C", "Liberia");

        agregarProducto(pedidoA, P001, 8);
        agregarProducto(pedidoA, P002, 5);
        agregarProducto(pedidoA, P003, 2);

        agregarProducto(pedidoB, P001, 7);
        agregarProducto(pedidoB, P002, 6);
        agregarProducto(pedidoB, P003, 4);

        agregarProducto(pedidoC, P001, 3);
        agregarProducto(pedidoC, P002, 2);
        agregarProducto(pedidoC, P003, 1);

        System.out.println("\nPASO 1: PROCESAR PEDIDO A");

        procesarPedido(
                pedidoA, inventario, grafo, dijkstra, 35, true
        );

        verificar("Estado del pedido A",
                EstadoPedido.CONFIRMADO, pedidoA.getEstado());

        System.out.println("\nPASO 2: PROCESAR PEDIDO B");

        procesarPedido(
                pedidoB, inventario, grafo, dijkstra, 215, true
        );

        verificar("Estado del pedido B",
                EstadoPedido.CONFIRMADO, pedidoB.getEstado());

        verificarExistencias(inventario, P001, 20, 5, 15);
        verificarExistencias(inventario, P002, 15, 4, 11);
        verificarExistencias(inventario, P003, 10, 4, 6);

        System.out.println(
                "\nPASO 3: RESERVAR PRODUCTOS DEL PEDIDO C"
        );

        int detallesReservados = reservarProductos(
                pedidoC, inventario
        );

        verificar("Detalles reservados del pedido C",
                3, detallesReservados);

        verificarExistencias(inventario, P001, 20, 2, 18);
        verificarExistencias(inventario, P002, 15, 2, 13);
        verificarExistencias(inventario, P003, 10, 3, 7);

        System.out.println(
                "\nPASO 4: VALIDAR LA RUTA DEL PEDIDO C"
        );

        ResultadoDijkstra resultado = calcularRuta(
                pedidoC, inventario, grafo, dijkstra, -1, false
        );

        verificar("Resultado de Dijkstra disponible",
                true, resultado != null);

        // Se recuperan exclusivamente las reservas del pedido C.

        liberarReservas(
                pedidoC, inventario, detallesReservados
        );

        if (resultado != null && !resultado.esAlcanzable()) {

            pedidoC.cambiarEstado(EstadoPedido.CANCELADO);
        }

        verificar("Estado del pedido C",
                EstadoPedido.CANCELADO, pedidoC.getEstado());

        verificar("Estado del pedido A",
                EstadoPedido.CONFIRMADO, pedidoA.getEstado());

        verificar("Estado del pedido B",
                EstadoPedido.CONFIRMADO, pedidoB.getEstado());

        // Las reservas de A y B deben mantenerse.

        verificarExistencias(inventario, P001, 20, 5, 15);
        verificarExistencias(inventario, P002, 15, 4, 11);
        verificarExistencias(inventario, P003, 10, 4, 6);

        System.out.println("\nPASO 5: CANCELAR PEDIDO A");

        cancelarPedido(pedidoA, inventario);

        verificar("Estado del pedido A",
                EstadoPedido.CANCELADO, pedidoA.getEstado());

        verificar("Estado del pedido B",
                EstadoPedido.CONFIRMADO, pedidoB.getEstado());

        verificarExistencias(inventario, P001, 20, 13, 7);
        verificarExistencias(inventario, P002, 15, 9, 6);
        verificarExistencias(inventario, P003, 10, 6, 4);

        System.out.println(
                "\nPASO 6: INTENTAR CANCELAR NUEVAMENTE PEDIDO A"
        );

        cancelarPedido(pedidoA, inventario);

        // No deben liberarse las reservas del pedido B.

        verificarExistencias(inventario, P001, 20, 13, 7);
        verificarExistencias(inventario, P002, 15, 9, 6);
        verificarExistencias(inventario, P003, 10, 6, 4);

        verificarMonto(pedidoB, "2162000");

        System.out.println("\nPASO 7: CANCELAR PEDIDO B");

        cancelarPedido(pedidoB, inventario);

        verificar("Estado final del pedido B",
                EstadoPedido.CANCELADO, pedidoB.getEstado());

        verificarInventarioInicial(inventario);
    }

    //************************************************************
    // PRUEBA 13: REUTILIZACIÓN DE EXISTENCIAS RECUPERADAS
    //************************************************************

    // Comprueba que un pedido rechazado por falta de productos
    // no afecte las reservas de otro pedido confirmado.
    //
    // Posteriormente comprueba que las existencias recuperadas
    // puedan utilizarse para atender un nuevo pedido.

    private static void pruebaReutilizacionExistencias(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 13: REUTILIZACIÓN DE EXISTENCIAS");

        InventarioGlobal inventario = crearInventario();

        Pedido pedidoA = new Pedido("PED013-A", "Cartago");

        agregarProducto(pedidoA, P001, 15);
        agregarProducto(pedidoA, P002, 10);

        procesarPedido(
                pedidoA, inventario, grafo, dijkstra, 80, true
        );

        verificar("Estado del pedido A",
                EstadoPedido.CONFIRMADO, pedidoA.getEstado());

        verificarExistencias(inventario, P001, 20, 5, 15);
        verificarExistencias(inventario, P002, 15, 5, 10);

        Pedido pedidoB = new Pedido("PED013-B", "Heredia");

        // Primero se reservan monitores disponibles.
        // Después se solicitan más computadoras de las existentes.

        agregarProducto(pedidoB, P003, 3);
        agregarProducto(pedidoB, P001, 10);

        procesarPedido(
                pedidoB, inventario, grafo, dijkstra, 20, true
        );

        verificar("Estado del pedido B",
                EstadoPedido.CANCELADO, pedidoB.getEstado());

        verificar("Estado del pedido A",
                EstadoPedido.CONFIRMADO, pedidoA.getEstado());

        verificarExistencias(inventario, P001, 20, 5, 15);
        verificarExistencias(inventario, P002, 15, 5, 10);
        verificarExistencias(inventario, P003, 10, 10, 0);

        // Se cancela A para recuperar sus existencias.

        cancelarPedido(pedidoA, inventario);

        verificarInventarioInicial(inventario);

        // Se registra una nueva solicitud.

        Pedido pedidoC = new Pedido("PED013-C", "Heredia");

        agregarProducto(pedidoC, P003, 3);
        agregarProducto(pedidoC, P001, 10);

        procesarPedido(
                pedidoC, inventario, grafo, dijkstra, 20, true
        );

        verificar("Estado del pedido C",
                EstadoPedido.CONFIRMADO, pedidoC.getEstado());

        verificar("El pedido B continúa cancelado",
                EstadoPedido.CANCELADO, pedidoB.getEstado());

        verificarExistencias(inventario, P001, 20, 10, 10);
        verificarExistencias(inventario, P002, 15, 15, 0);
        verificarExistencias(inventario, P003, 10, 7, 3);

        verificarMonto(pedidoC, "2755000");
    }

    //************************************************************
    // PRUEBA 14: AGOTAMIENTO DEL INVENTARIO
    //************************************************************

    // Comprueba que puedan reservarse exactamente todas
    // las unidades disponibles sin superar las existencias.
    //
    // También comprueba el rechazo de nuevas solicitudes
    // y la recuperación posterior de los productos.

    private static void pruebaAgotamientoInventario(
            GrafoDistribucion grafo,
            Dijkstra dijkstra) {

        encabezado("PRUEBA 14: AGOTAMIENTO DEL INVENTARIO");

        InventarioGlobal inventario = crearInventario();

        Pedido pedidoA = new Pedido("PED014-A", "Limón");

        agregarProducto(pedidoA, P001, 20);
        agregarProducto(pedidoA, P002, 15);
        agregarProducto(pedidoA, P003, 10);

        procesarPedido(
                pedidoA, inventario, grafo, dijkstra, 215, true
        );

        verificar("Estado del pedido A",
                EstadoPedido.CONFIRMADO, pedidoA.getEstado());

        verificarExistencias(inventario, P001, 20, 0, 20);
        verificarExistencias(inventario, P002, 15, 0, 15);
        verificarExistencias(inventario, P003, 10, 0, 10);

        verificarMonto(pedidoA, "6030000");

        Pedido pedidoB = new Pedido("PED014-B", "San José");

        agregarProducto(pedidoB, P001, 1);

        procesarPedido(
                pedidoB, inventario, grafo, dijkstra, 35, true
        );

        verificar("Estado del pedido B",
                EstadoPedido.CANCELADO, pedidoB.getEstado());

        verificar("El pedido A continúa confirmado",
                EstadoPedido.CONFIRMADO, pedidoA.getEstado());

        verificarExistencias(inventario, P001, 20, 0, 20);
        verificarExistencias(inventario, P002, 15, 0, 15);
        verificarExistencias(inventario, P003, 10, 0, 10);

        cancelarPedido(pedidoA, inventario);

        verificarInventarioInicial(inventario);

        Pedido pedidoC = new Pedido("PED014-C", "Orotina");

        agregarProducto(pedidoC, P001, 1);
        agregarProducto(pedidoC, P002, 2);
        agregarProducto(pedidoC, P003, 1);

        procesarPedido(
                pedidoC, inventario, grafo, dijkstra, 55, true
        );

        verificar("Estado del pedido C",
                EstadoPedido.CONFIRMADO, pedidoC.getEstado());

        verificarExistencias(inventario, P001, 20, 19, 1);
        verificarExistencias(inventario, P002, 15, 13, 2);
        verificarExistencias(inventario, P003, 10, 9, 1);

        verificar("El pedido B continúa cancelado",
                EstadoPedido.CANCELADO, pedidoB.getEstado());
    }

    //************************************************************
    // MÉTODO CREAR INVENTARIO
    //************************************************************

    // Permite crear un inventario independiente para cada
    // escenario, evitando que las reservas de una prueba
    // afecten las existencias de las demás.

    private static InventarioGlobal crearInventario() {

        // Clase Sede, constructor:
        // permite crear una sede con su propio inventario.

        Sede sede = new Sede("ALAJUELA", "Alajuela");

        // Clase Sede, método getInventario():
        // permite recuperar el inventario local.

        Inventario inventario = sede.getInventario();

        // Clase Inventario, método registrarProducto():
        // permite registrar las existencias iniciales.

        verificar("Registro de computadoras", true,
                inventario.registrarProducto(
                        new ExistenciaProducto(P001.getCodigo(), 20)
                ));

        verificar("Registro de teclados", true,
                inventario.registrarProducto(
                        new ExistenciaProducto(P002.getCodigo(), 15)
                ));

        verificar("Registro de monitores", true,
                inventario.registrarProducto(
                        new ExistenciaProducto(P003.getCodigo(), 10)
                ));

        // Clase GestorMensajeria, constructor:
        // permite crear el gestor correspondiente a la sede.

        GestorMensajeria gestor =
                new GestorMensajeria(sede.getCodigo());

        verificar("Conexión con RabbitMQ",
                false, gestor.estaConectado());

        // Clase InventarioGlobal, constructor:
        // permite utilizar las operaciones de consulta,
        // reserva y liberación del inventario local.

        InventarioGlobal inventarioGlobal =
                new InventarioGlobal(sede, gestor);

        verificar("Cantidad de sedes registradas",
                1, inventarioGlobal.getCantidadSedes());

        return inventarioGlobal;
    }

    //************************************************************
    // MÉTODO AGREGAR PRODUCTO
    //************************************************************

    // Permite incorporar un producto dentro de un pedido
    // utilizando su código, cantidad y precio unitario.

    private static void agregarProducto(
            Pedido pedido,
            Producto producto,
            int cantidad) {

        // Clase Producto, métodos getCodigo() y getPrecio():
        // permiten recuperar la información del producto.

        DetallePedido detalle = new DetallePedido(
                producto.getCodigo(),
                cantidad,
                producto.getPrecio()
        );

        int detallesAntes = pedido.getCantidadDetalles();

        // Clase Pedido, método agregarDetalle():
        // permite registrar el producto solicitado.

        pedido.agregarDetalle(detalle);

        verificar("Registro del producto " + producto.getCodigo(),
                detallesAntes + 1, pedido.getCantidadDetalles());

        System.out.println(
                "Pedido: " + pedido.getId()
                        + " | Producto: " + producto.getNombre()
                        + " | Cantidad: " + cantidad
        );
    }

    //************************************************************
    // MÉTODO PROCESAR PEDIDO
    //************************************************************

    // Coordina las operaciones de las clases existentes
    // exclusivamente para comprobar su integración.
    //
    // Primero valida la ruta y después realiza las reservas.

    private static void procesarPedido(
            Pedido pedido,
            InventarioGlobal inventario,
            GrafoDistribucion grafo,
            Dijkstra dijkstra,
            int tiempoEsperado,
            boolean rutaEsperada) {

        System.out.println("\nProcesando pedido: " + pedido.getId());

        verificar("Estado inicial",
                EstadoPedido.PENDIENTE, pedido.getEstado());

        ResultadoDijkstra resultado = calcularRuta(
                pedido, inventario, grafo, dijkstra,
                tiempoEsperado, rutaEsperada
        );

        // Si no existe una ruta, se cancela el pedido
        // antes de reservar los productos.

        if (resultado == null || !resultado.esAlcanzable()) {

            pedido.cambiarEstado(EstadoPedido.CANCELADO);

            System.out.println(
                    "Pedido cancelado por falta de una ruta válida."
            );

            return;
        }

        if (pedido.getCantidadDetalles() == 0) {

            pedido.cambiarEstado(EstadoPedido.CANCELADO);

            return;
        }

        int detallesReservados = reservarProductos(
                pedido, inventario
        );

        // Si alguna reserva falla, se recuperan todas
        // las unidades reservadas anteriormente.

        if (detallesReservados != pedido.getCantidadDetalles()) {

            liberarReservas(
                    pedido, inventario, detallesReservados
            );

            pedido.cambiarEstado(EstadoPedido.CANCELADO);

            System.out.println(
                    "Pedido cancelado porque no fue posible "
                            + "reservar todos los productos "
                            + "en el inventario local."
            );

            return;
        }

        // Clase Pedido, método cambiarEstado():
        // permite confirmar el pedido después de completar
        // las validaciones y reservas correspondientes.

        pedido.cambiarEstado(EstadoPedido.CONFIRMADO);

        System.out.println("Pedido confirmado.");
    }

    //************************************************************
    // MÉTODO CALCULAR RUTA
    //************************************************************

    // Permite calcular la ruta desde la sede de registro
    // hasta el destino solicitado por el cliente.

    private static ResultadoDijkstra calcularRuta(
            Pedido pedido,
            InventarioGlobal inventario,
            GrafoDistribucion grafo,
            Dijkstra dijkstra,
            int tiempoEsperado,
            boolean rutaEsperada) {

        // Clase InventarioGlobal, método getSedeLocal():
        // permite recuperar la sede de registro.

        Sede sede = inventario.getSedeLocal();

        // Clase GrafoDistribucion, método buscarIndiceVertice():
        // permite recuperar las posiciones del origen y destino.

        int origen = grafo.buscarIndiceVertice(sede.getNombre());

        int destino = grafo.buscarIndiceVertice(pedido.getDestino());

        System.out.println("Origen: " + sede.getNombre());
        System.out.println("Destino: " + pedido.getDestino());

        verificar("Origen registrado", true, origen >= 0);

        verificar("Destino registrado",
                !pedido.getDestino().equals("Nicoya"),
                destino >= 0);

        if (origen < 0 || destino < 0) {

            verificar("Ruta esperada", false, rutaEsperada);

            System.out.println(
                    "No fue posible calcular la ruta porque "
                            + "la ubicación no está registrada."
            );

            return null;
        }

        // Clase Dijkstra, método calcularCamino():
        // permite obtener el recorrido de menor tiempo.

        ResultadoDijkstra resultado =
                dijkstra.calcularCamino(origen, destino);

        verificar("Destino alcanzable",
                rutaEsperada, resultado.esAlcanzable());

        verificar("Tiempo de traslado en minutos",
                tiempoEsperado, resultado.getDistancia());

        mostrarRecorrido(resultado);

        if (resultado.esAlcanzable()) {

            verificarRecorrido(
                    resultado, grafo,
                    sede.getNombre(), pedido.getDestino()
            );

        } else {

            verificar("Cantidad de ubicaciones del recorrido",
                    0, resultado.getCamino().tamaño());
        }

        return resultado;
    }

    //************************************************************
    // MÉTODO RESERVAR PRODUCTOS
    //************************************************************

    // Permite solicitar la reserva de cada producto.
    // Devuelve la cantidad de detalles reservados antes
    // de encontrar una solicitud rechazada.

    private static int reservarProductos(
            Pedido pedido,
            InventarioGlobal inventario) {

        Sede sede = inventario.getSedeLocal();

        Inventario inventarioLocal = sede.getInventario();

        int detallesReservados = 0;

        for (int i = 0; i < pedido.getCantidadDetalles(); i++) {

            // Clase Pedido, método getDetalle():
            // permite recuperar cada producto solicitado.

            DetallePedido detalle = pedido.getDetalle(i);

            String codigo = detalle.getCodigoProducto();

            int cantidad = detalle.getCantidad();

            int disponiblesAntes = inventario.consultarDisponibles(
                    sede.getCodigo(), codigo
            );

            int reservadasAntes =
                    inventarioLocal.consultarCantidadReservada(codigo);

            int totalAntes =
                    inventarioLocal.consultarCantidadTotal(codigo);

            System.out.println("\nSolicitando reserva: " + codigo);
            System.out.println("Cantidad solicitada: " + cantidad);
            System.out.println("Disponibles: " + disponiblesAntes);
            System.out.println("Reservadas: " + reservadasAntes);

            // Clase InventarioGlobal, método reservarEnSede():
            // permite solicitar la reserva de las unidades.

            boolean reservado = inventario.reservarEnSede(
                    sede.getCodigo(), codigo, cantidad
            );

            verificar("Resultado de la reserva",
                    disponiblesAntes >= cantidad, reservado);

            if (!reservado) {

                // Una reserva rechazada no debe modificar
                // las existencias anteriores.

                verificar("Disponibles después del rechazo",
                        disponiblesAntes,
                        inventario.consultarDisponibles(
                                sede.getCodigo(), codigo
                        ));

                verificar("Reservadas después del rechazo",
                        reservadasAntes,
                        inventarioLocal.consultarCantidadReservada(
                                codigo
                        ));

                verificar("Total después del rechazo",
                        totalAntes,
                        inventarioLocal.consultarCantidadTotal(
                                codigo
                        ));

                return detallesReservados;
            }

            detallesReservados++;

            verificar("Disponibles después de reservar",
                    disponiblesAntes - cantidad,
                    inventario.consultarDisponibles(
                            sede.getCodigo(), codigo
                    ));

            verificar("Reservadas después de la operación",
                    reservadasAntes + cantidad,
                    inventarioLocal.consultarCantidadReservada(
                            codigo
                    ));

            verificar("Cantidad total después de reservar",
                    totalAntes,
                    inventarioLocal.consultarCantidadTotal(codigo));
        }

        return detallesReservados;
    }

    //************************************************************
    // MÉTODO LIBERAR RESERVAS
    //************************************************************

    // Permite recuperar únicamente las cantidades reservadas
    // para los detalles correspondientes al pedido.

    private static void liberarReservas(
            Pedido pedido,
            InventarioGlobal inventario,
            int detallesReservados) {

        Sede sede = inventario.getSedeLocal();

        Inventario inventarioLocal = sede.getInventario();

        for (int i = 0; i < detallesReservados; i++) {

            DetallePedido detalle = pedido.getDetalle(i);

            String codigo = detalle.getCodigoProducto();

            int cantidad = detalle.getCantidad();

            int disponiblesAntes = inventario.consultarDisponibles(
                    sede.getCodigo(), codigo
            );

            int reservadasAntes =
                    inventarioLocal.consultarCantidadReservada(codigo);

            int totalAntes =
                    inventarioLocal.consultarCantidadTotal(codigo);

            // Clase InventarioGlobal, método liberarEnSede():
            // permite recuperar las unidades reservadas.

            inventario.liberarEnSede(
                    sede.getCodigo(), codigo, cantidad
            );

            System.out.println(
                    "Reserva liberada: " + codigo
                            + " | Cantidad: " + cantidad
            );

            verificar("Disponibles después de liberar",
                    disponiblesAntes + cantidad,
                    inventario.consultarDisponibles(
                            sede.getCodigo(), codigo
                    ));

            verificar("Reservadas después de liberar",
                    reservadasAntes - cantidad,
                    inventarioLocal.consultarCantidadReservada(
                            codigo
                    ));

            verificar("Cantidad total después de liberar",
                    totalAntes,
                    inventarioLocal.consultarCantidadTotal(codigo));
        }
    }

    //************************************************************
    // MÉTODO CANCELAR PEDIDO
    //************************************************************

    // Coordina la liberación de reservas de un pedido
    // confirmado y posteriormente cambia su estado.
    //
    // Evita que la prueba libere dos veces las reservas
    // correspondientes a un mismo pedido.

    private static void cancelarPedido(
            Pedido pedido,
            InventarioGlobal inventario) {

        System.out.println(
                "\nSolicitud de cancelación: " + pedido.getId()
        );

        if (pedido.getEstado() != EstadoPedido.CONFIRMADO) {

            System.out.println(
                    "No se liberan reservas porque el pedido "
                            + "no se encuentra confirmado."
            );

            return;
        }

        liberarReservas(
                pedido, inventario, pedido.getCantidadDetalles()
        );

        pedido.cambiarEstado(EstadoPedido.CANCELADO);

        verificar("Estado después de cancelar",
                EstadoPedido.CANCELADO, pedido.getEstado());
    }

    //************************************************************
    // MÉTODO VERIFICAR EXISTENCIAS
    //************************************************************

    // Comprueba las cantidades totales, disponibles y reservadas.
    // También comprueba que no existan cantidades negativas
    // ni reservas superiores a las existencias totales.

    private static void verificarExistencias(
            InventarioGlobal inventario,
            Producto producto,
            int totalEsperado,
            int disponiblesEsperados,
            int reservadasEsperadas) {

        Sede sede = inventario.getSedeLocal();

        Inventario inventarioLocal = sede.getInventario();

        String codigo = producto.getCodigo();

        int total = inventarioLocal.consultarCantidadTotal(codigo);

        int disponibles = inventario.consultarDisponibles(
                sede.getCodigo(), codigo
        );

        int reservadas =
                inventarioLocal.consultarCantidadReservada(codigo);

        System.out.println(
                "\nVERIFICACIÓN DE INVENTARIO: " + producto.getNombre()
        );

        verificar("Cantidad total", totalEsperado, total);

        verificar("Cantidad disponible",
                disponiblesEsperados, disponibles);

        verificar("Cantidad reservada",
                reservadasEsperadas, reservadas);

        verificar("Disponibles más reservadas",
                total, disponibles + reservadas);

        verificar("Disponibles no negativas",
                true, disponibles >= 0);

        verificar("Reservadas no negativas",
                true, reservadas >= 0);

        verificar("Reservas dentro del límite",
                true, reservadas <= total);

        verificar("Consistencia entre Inventario e InventarioGlobal",
                inventarioLocal.consultarDisponibles(codigo),
                disponibles);
    }

    //************************************************************
    // MÉTODO VERIFICAR INVENTARIO INICIAL
    //************************************************************

    // Comprueba que todos los productos recuperen
    // sus cantidades iniciales sin reservas pendientes.

    private static void verificarInventarioInicial(
            InventarioGlobal inventario) {

        verificarExistencias(inventario, P001, 20, 20, 0);
        verificarExistencias(inventario, P002, 15, 15, 0);
        verificarExistencias(inventario, P003, 10, 10, 0);
    }

    //************************************************************
    // MÉTODO VERIFICAR MONTO
    //************************************************************

    // Comprueba que el monto total del pedido coincida
    // con la suma esperada de los productos solicitados.

    private static void verificarMonto(
            Pedido pedido,
            String montoEsperado) {

        BigDecimal esperado = new BigDecimal(montoEsperado);

        BigDecimal obtenido = pedido.getTotal();

        System.out.println("Monto esperado: " + esperado);
        System.out.println("Monto obtenido: " + obtenido);

        verificar("Monto total correcto",
                true, esperado.compareTo(obtenido) == 0);
    }

    //************************************************************
    // MÉTODO VERIFICAR CAMBIO DE ESTADO RECHAZADO
    //************************************************************

    // Comprueba que Pedido rechace un cambio de estado
    // que no se encuentra permitido.

    private static void verificarCambioEstadoRechazado(
            Pedido pedido,
            EstadoPedido nuevoEstado) {

        EstadoPedido estadoAnterior = pedido.getEstado();

        boolean excepcionControlada = false;

        try {

            pedido.cambiarEstado(nuevoEstado);

        } catch (IllegalStateException e) {

            excepcionControlada = true;

            System.out.println("Mensaje obtenido: " + e.getMessage());
        }

        verificar("Cambio de estado rechazado",
                true, excepcionControlada);

        verificar("Estado anterior conservado",
                estadoAnterior, pedido.getEstado());
    }

    //************************************************************
    // MÉTODO VERIFICAR CAMINO
    //************************************************************

    // Comprueba que las ubicaciones del recorrido coincidan
    // con las ubicaciones esperadas.

    private static void verificarCamino(
            ResultadoDijkstra resultado,
            String[] caminoEsperado) {

        // Clase ResultadoDijkstra, método getCamino():
        // permite recuperar el recorrido calculado.

        ListaEnlazada<String> camino = resultado.getCamino();

        verificar("Cantidad de ubicaciones",
                caminoEsperado.length, camino.tamaño());

        if (camino.tamaño() == caminoEsperado.length) {

            for (int i = 0; i < caminoEsperado.length; i++) {

                verificar("Ubicación en posición " + i,
                        caminoEsperado[i], camino.obtener(i));
            }
        }
    }

    //************************************************************
    // MÉTODO VERIFICAR RECORRIDO
    //************************************************************

    // Comprueba que el recorrido comience en el origen,
    // termine en el destino y que sus conexiones sean válidas.
    //
    // También comprueba que la suma de los tiempos coincida
    // con la distancia devuelta por Dijkstra.

    private static void verificarRecorrido(
            ResultadoDijkstra resultado,
            GrafoDistribucion grafo,
            String origenEsperado,
            String destinoEsperado) {

        ListaEnlazada<String> camino = resultado.getCamino();

        verificar("Recorrido contiene ubicaciones",
                true, camino.tamaño() > 0);

        if (camino.tamaño() == 0) {

            return;
        }

        verificar("Origen del recorrido",
                origenEsperado, camino.obtener(0));

        verificar("Destino del recorrido",
                destinoEsperado, camino.obtener(camino.tamaño() - 1));

        int tiempoAcumulado = 0;

        for (int i = 0; i < camino.tamaño() - 1; i++) {

            String origen = camino.obtener(i);

            String destino = camino.obtener(i + 1);

            int indiceOrigen = grafo.buscarIndiceVertice(origen);

            int indiceDestino = grafo.buscarIndiceVertice(destino);

            verificar("Ubicaciones registradas",
                    true, indiceOrigen >= 0 && indiceDestino >= 0);

            if (indiceOrigen < 0 || indiceDestino < 0) {

                return;
            }

            // Clase GrafoDistribucion, método obtenerTiempo():
            // permite consultar el tiempo entre dos ubicaciones.

            int tiempo = grafo.obtenerTiempo(
                    indiceOrigen, indiceDestino
            );

            verificar("Conexión válida: " + origen + " - " + destino,
                    true, tiempo > 0);

            tiempoAcumulado += tiempo;
        }

        verificar("Suma de tiempos del recorrido",
                resultado.getDistancia(), tiempoAcumulado);
    }

    //************************************************************
    // MÉTODO MOSTRAR RECORRIDO
    //************************************************************

    // Permite mostrar las ubicaciones que forman parte
    // del recorrido calculado por Dijkstra.

    private static void mostrarRecorrido(
            ResultadoDijkstra resultado) {

        if (!resultado.esAlcanzable()) {

            System.out.println("Recorrido: No existe una ruta.");

            return;
        }

        ListaEnlazada<String> camino = resultado.getCamino();

        System.out.print("Recorrido: ");

        for (int i = 0; i < camino.tamaño(); i++) {

            if (i > 0) {

                System.out.print(" -> ");
            }

            System.out.print(camino.obtener(i));
        }

        System.out.println();
    }

    //************************************************************
    // MÉTODO CREAR GRAFO
    //************************************************************

    // Permite registrar las ubicaciones y conexiones
    // oficiales del proyecto ConviTEC.

    private static GrafoDistribucion crearGrafo() {

        GrafoDistribucion grafo = new GrafoDistribucion();

        grafo.agregarVertice("Liberia");
        grafo.agregarVertice("Cañas");
        grafo.agregarVertice("Puntarenas");
        grafo.agregarVertice("Orotina");
        grafo.agregarVertice("Alajuela");
        grafo.agregarVertice("San José");
        grafo.agregarVertice("Heredia");
        grafo.agregarVertice("Cartago");
        grafo.agregarVertice("Paraíso");
        grafo.agregarVertice("Turrialba");
        grafo.agregarVertice("Guápiles");
        grafo.agregarVertice("Siquirres");
        grafo.agregarVertice("Limón");

        conectar(grafo, "Liberia", "Cañas", 65);
        conectar(grafo, "Puntarenas", "Orotina", 45);
        conectar(grafo, "Puntarenas", "Alajuela", 80);
        conectar(grafo, "Orotina", "Alajuela", 55);
        conectar(grafo, "Alajuela", "San José", 35);
        conectar(grafo, "Alajuela", "Heredia", 20);
        conectar(grafo, "San José", "Heredia", 20);
        conectar(grafo, "San José", "Cartago", 45);
        conectar(grafo, "Cartago", "Paraíso", 15);
        conectar(grafo, "Paraíso", "Turrialba", 45);
        conectar(grafo, "San José", "Guápiles", 70);
        conectar(grafo, "Guápiles", "Siquirres", 55);
        conectar(grafo, "Siquirres", "Limón", 65);
        conectar(grafo, "Turrialba", "Limón", 75);
        conectar(grafo, "Guápiles", "Turrialba", 80);

        verificar("Cantidad de ubicaciones",
                13, grafo.obtenerCantidadVertices());

        int conexiones = 0;

        for (int i = 0; i < grafo.obtenerCantidadVertices(); i++) {

            for (int j = i + 1;
                 j < grafo.obtenerCantidadVertices(); j++) {

                int tiempo = grafo.obtenerTiempo(i, j);

                if (tiempo > 0) {

                    conexiones++;

                    verificar("Conexión bidireccional " + i + "-" + j,
                            tiempo, grafo.obtenerTiempo(j, i));
                }
            }
        }

        verificar("Cantidad de conexiones", 15, conexiones);

        return grafo;
    }

    //************************************************************
    // MÉTODO CONECTAR UBICACIONES
    //************************************************************

    // Permite registrar una conexión bidireccional
    // con su correspondiente tiempo de traslado.

    private static void conectar(
            GrafoDistribucion grafo,
            String origen,
            String destino,
            int tiempo) {

        int indiceOrigen = grafo.buscarIndiceVertice(origen);

        int indiceDestino = grafo.buscarIndiceVertice(destino);

        grafo.agregarConexion(
                indiceOrigen, indiceDestino, tiempo
        );
    }

    //************************************************************
    // MÉTODO ENCABEZADO
    //************************************************************

    // Permite identificar cada escenario en la consola.

    private static void encabezado(String titulo) {

        System.out.println();
        System.out.println("========================================");
        System.out.println(titulo);
        System.out.println("========================================");
    }

    //************************************************************
    // MÉTODO VERIFICAR
    //************************************************************

    // Compara el resultado esperado con el resultado obtenido
    // y registra las verificaciones correctas e incorrectas.

    private static void verificar(
            String descripcion,
            Object esperado,
            Object obtenido) {

        boolean correcto = esperado.equals(obtenido);

        System.out.println();
        System.out.println(descripcion);
        System.out.println("Esperado: " + esperado);
        System.out.println("Obtenido: " + obtenido);

        if (correcto) {

            correctas++;

            System.out.println("Resultado: CORRECTO");

        } else {

            incorrectas++;

            System.out.println("Resultado: INCORRECTO");
        }
    }

    //************************************************************
    // MÉTODO MOSTRAR RESULTADOS
    //************************************************************

    // Permite mostrar el resultado general de las pruebas.

    private static void mostrarResultados() {

        encabezado("RESULTADOS GENERALES");

        System.out.println("Escenarios de prueba: 14");

        System.out.println(
                "Total de verificaciones: " + (correctas + incorrectas)
        );

        System.out.println("Verificaciones correctas: " + correctas);

        System.out.println("Verificaciones incorrectas: " + incorrectas);

        if (incorrectas == 0) {

            System.out.println(
                    "Todas las verificaciones fueron satisfactorias."
            );

        } else {

            throw new AssertionError(
                    "Se encontraron errores durante las pruebas "
                            + "de integración de Dijkstra y pedidos."
            );
        }
    }
}