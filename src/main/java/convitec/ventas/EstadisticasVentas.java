package convitec.ventas;

// Permite almacenar los productos y pedidos en listas propias.
import convitec.estructuras.ListaEnlazada;

// Permite consultar los productos registrados en el catálogo.
import convitec.estructuras.ArbolAVL;

// Permite acceder a la información de los productos.
import convitec.modelo.Producto;
import convitec.inventario.InventarioGlobal;

// Permite acceder a la información de los pedidos.
import convitec.modelo.Pedido;

// Permite verificar el estado de los pedidos.
import convitec.modelo.EstadoPedido;

// Permite consultar la información de las ventas.
import convitec.modelo.Venta;

// Permite consultar los pedidos registrados en la sede.
import convitec.pedidos.GestorPedidos;

// Permite consultar las entregas y sus tiempos de traslado.
import convitec.rutas.Entrega;

// Permite realizar operaciones con valores monetarios.
import java.math.BigDecimal;

// Permite establecer el redondeo del rendimiento.
import java.math.RoundingMode;


// Clase encargada de generar las estadísticas de ventas a una sede.
public class EstadisticasVentas {

    // Permite consultar las ventas realizadas en la sede,
        // así como los ingresos generados por cada producto.
    private final GestorVentas gestorVentas;

    // Permite acceder al catálogo de productos mediante
        //el árbol AVL para identificar los productos estrella.
    private final ArbolAVL<Producto> catalogo;

    // Opcional: el catálogo remoto recibido por RabbitMQ para ventas de otras sedes.
    private InventarioGlobal inventarioGlobal;

    // Permite consultar los pedidos registrados en la sede
    //     y verificar que hayan sido entregados correctamente.
    private final GestorPedidos gestorPedidos;

    // Almacena el historial de las entregas realizadas,
    //     incluyendo los pedidos asociados y los tiempos
    //         de traslado necesarios para calcular su rendimiento.
    private final ListaEnlazada<Entrega> entregasRealizadas;


    //**********************************************************************
    // CONSTRUCTOR DE ESTADISTICAS DE VENTAS
    //**********************************************************************

    public EstadisticasVentas(GestorVentas gestorVentas,
                              ArbolAVL<Producto> catalogo,
                              GestorPedidos gestorPedidos) {

        // Se verifica que los objetos recibidos sean válidos.
        if (gestorVentas == null || catalogo == null
                || gestorPedidos == null) {

            throw new IllegalArgumentException(
                    "No se pueden generar las estadísticas de ventas. "
                    + "Verifique que la información de ventas, "
                    + "productos y pedidos esté disponible");
        }

        // Verifica que los gestores correspondan a la misma sede.
        if (!gestorVentas.getCodigoSedeLocal().equals(
                gestorPedidos.getCodigoSedeLocal())) {

            throw new IllegalArgumentException(
                    "No se pueden generar las estadísticas de ventas. "
                            + "La información de ventas y pedidos "
                            + "debe corresponder a la misma sede");
        }

        this.gestorVentas = gestorVentas;
        this.catalogo = catalogo;
        this.gestorPedidos = gestorPedidos;

        // Inicializa el historial de entregas realizadas.
        this.entregasRealizadas = new ListaEnlazada<>();
    }


    public void configurarInventarioGlobal(InventarioGlobal global) {
        if (global == null) {
            throw new IllegalArgumentException("El inventario global no puede ser null");
        }
        this.inventarioGlobal = global;
    }

    //**********************************************************************
    // MÉTODO REGISTRAR ENTREGA REALIZADA
    //**********************************************************************

    // Permite registrar una entrega en el historial de entregas realizadas de la sede
    public boolean registrarEntrega(Entrega entrega) {

        // Se verifica que la entrega recibida sea válida.
        if (entrega == null) {
            return false;
        }

        // Recorre el historial de entregas realizadas de la sede
            //para verificar que no se registre dos veces la misma entrega.
        for (int i = 0; i < entregasRealizadas.tamaño(); i++) {

            // Clase ListaEnlazada, método obtener(int indice).
            Entrega registrada = entregasRealizadas.obtener(i);

            if (registrada.getId().equals(entrega.getId())) {
                return false;
            }
        }

        // Clase Entrega, método getPedidos().
            // Obtiene la lista de pedidos asociados a la entrega
        ListaEnlazada<Pedido> pedidos = entrega.getPedidos();

        // Verifica que la entrega contenga pedidos.
        if (pedidos.estaVacia()) {
            return false;
        }

        // Se crea una copia de los productos entregados para conservar su información
            // y evitar que se agreguen pedidos al historial sin ser validados.
        Entrega entregaRegistrada = new Entrega(
                                                    entrega.getId(),
                                                    entrega.obtenerRuta(),
                                                    entrega.getHoraSalida(),
                                                    entrega.getTiempoTraslado());

        for (int i = 0; i < pedidos.tamaño(); i++) {

            Pedido pedido = pedidos.obtener(i);

            // Clase GestorPedidos, método buscarPedido(String id).
                // Busca el pedido mediante su id en los pedidos para validar que pertenezca a la sede
                    // y que haya sido entregado
            Pedido pedidoLocal = gestorPedidos.buscarPedido(pedido.getId());

            // Se verifica que el pedido pertenezca a la sede.
            if (pedidoLocal != pedido) {
                return false;
            }

            // Se verifica que el pedido haya sido entregado.
            if (pedido.getEstado() != EstadoPedido.ENTREGADO) {
                return false;
            }

            // Se verifica que exista una venta asociada al pedido.
            ListaEnlazada<Venta> ventas = gestorVentas.consultarVentas();

            boolean ventaEncontrada = false;

            for (int j = 0; j < ventas.tamaño(); j++) {

                Venta venta = ventas.obtener(j);

                if (venta.getIdPedido().equals(pedido.getId())) {
                    ventaEncontrada = true;
                    break;
                }
            }

            if (!ventaEncontrada) {
                return false;
            }

            // Se recorre el historial de entregas realizadas para verificar
                //que el pedido no haya sido registrado en otra entrega.
            for (int j = 0; j < entregasRealizadas.tamaño(); j++) {

                Entrega anterior = entregasRealizadas.obtener(j);

                // Clase Entrega, método getPedidos()
                // Se obtiene los pedidos asociados a la entrega anterior
                    //para posteriormente comparar sus identificadores.
                ListaEnlazada<Pedido> pedidosAnteriores = anterior.getPedidos();

                for (int k = 0; k < pedidosAnteriores.tamaño(); k++) {

                    if (pedidosAnteriores.obtener(k).getId().equals(pedido.getId())) {

                        return false;
                    }
                }
            }

            // Clase Entrega, método agregarPedido(Pedido pedido).
            // Se agrega el pedido previamente validado a la copia de la entrega.
            entregaRegistrada.agregarPedido(pedido);
        }

        // Clase ListaEnlazada, método agregar(T elemento).
            // Registra la entrega en el historial de entregas realizadas
        entregasRealizadas.agregar(entregaRegistrada);

        return true;
    }

    //**********************************************************************
    // CONSULTAR HISTORIAL DE ENTREGAS
    //**********************************************************************

    // Permite consultar el historial de entregas realizadas en la sede
    public ListaEnlazada<Entrega> consultarEntregas() {

        // Se crea una lista enlazada para almacenar las copias
            //de las entregas registradas en el historial de la sede.
        ListaEnlazada<Entrega> historial = new ListaEnlazada<>();

        // Se recorre las entregas registradas en la sede.
        for (int i = 0; i < entregasRealizadas.tamaño(); i++) {

            Entrega entrega = entregasRealizadas.obtener(i);

            // Se crea una copia para proteger el historial original.
            Entrega copia = new Entrega(
                                        entrega.getId(),
                                        entrega.obtenerRuta(),
                                        entrega.getHoraSalida(),
                                        entrega.getTiempoTraslado());

            // Clase Entrega, método getPedidos().
                // Obtiene la lista de pedidos asociados a la entrega original.
            ListaEnlazada<Pedido> pedidos = entrega.getPedidos();

            for (int j = 0; j < pedidos.tamaño(); j++) {


                // Clase ListaEnlazada, método obtener(int indice).
                // Clase Entrega, método agregarPedido(Pedido pedido).
                    // Obtiene el pedido de la posición actual y lo agrega a la copia de la entrega.
                copia.agregarPedido(pedidos.obtener(j));
            }

            historial.agregar(copia);
        }

        return historial;
    }


    //**********************************************************************
    // OBTENER PRODUCTOS ESTRELLA
    //**********************************************************************

    // Permite identificar los productos que han generado
        //los mayores ingresos por ventas en la sede.
    public ListaEnlazada<Producto> obtenerProductosEstrella() {

        // Se crea una lista enlazada para almacenar los productos
            //que han generado los mayores ingresos por ventas.
        ListaEnlazada<Producto> productosEstrella = new ListaEnlazada<>();

        // Clase ArbolAVL, método enOrden().
            // Obtiene todos los productos registrados en el catálogo del árbol AVL.
        ListaEnlazada<Producto> productos = inventarioGlobal == null
                ? catalogo.enOrden() : inventarioGlobal.obtenerCatalogoGlobal();

        // Inicializa en cero el mayor ingreso generado por un producto
        BigDecimal mayorIngreso = BigDecimal.ZERO;

        // Recorre los productos registrados en el catálogo.
        for (int i = 0; i < productos.tamaño(); i++) {

            Producto producto = productos.obtener(i);

            // Clase GestorVentas, método obtenerVentasPorProducto().
                // Obtiene el ingreso total generado por las ventas del producto de la sede por su id.
            BigDecimal ingreso = gestorVentas.obtenerVentasPorProducto(producto.getCodigo());

            // // Compara el ingreso del producto actual con el mayor ingreso encontrado hasta el momento.
            if (ingreso.compareTo(mayorIngreso) > 0) {

                mayorIngreso = ingreso;

                // Se reinicia la lista porque existe un nuevo producto con mayores ingresos.
                productosEstrella = new ListaEnlazada<>();

                productosEstrella.agregar(producto);

                // Se Verifica si el producto ha generado el mismo ingreso máximo
                    //que otro producto y si dicho ingreso es mayor que cero.
            } else if (ingreso.compareTo(mayorIngreso) == 0 && ingreso.compareTo(BigDecimal.ZERO) > 0) {

                // Se agrega los productos que presentan un empate en el mayor ingreso.
                productosEstrella.agregar(producto);
            }
        }

        return productosEstrella;
    }


    //**********************************************************************
    // CALCULAR RENDIMIENTO DE UN PEDIDO
    //**********************************************************************


    // Calcula el rendimiento de un pedido entregado en la sede,
        //dividiendo el monto de venta entre el tiempo de traslado.
    public BigDecimal calcularRendimientoPedido(String idPedido) {

        // Verifica que el id del pedido recibido sea válido.
        if (idPedido == null || idPedido.isBlank()) {

            throw new IllegalArgumentException(
                    "No se puede calcular el rendimiento del pedido. Por favor, ingrese un código de pedido válido");
        }
        // Elimina los espacios en blanco al inicio y al final
        idPedido = idPedido.trim();

        // Clase GestorPedidos, método buscarPedido(String id).
            // Se busca el pedido mediante su código en el historial de pedidos
        Pedido pedido = gestorPedidos.buscarPedido(idPedido);

        // Se verifica que el pedido exista y haya sido entregado.
        if (pedido == null || pedido.getEstado() != EstadoPedido.ENTREGADO) {

            return null;
        }

        // Clase GestorVentas, método consultarVentas().
            // Obtiene el historial de ventas realizadas en la sede
        ListaEnlazada<Venta> ventas = gestorVentas.consultarVentas();

        // Inicializa la variable en null hasta encontrar el código del pedido.
        Venta ventaPedido = null;

        // Busca la venta correspondiente al pedido.
        for (int i = 0; i < ventas.tamaño(); i++) {

            Venta venta = ventas.obtener(i);

            if (venta.getIdPedido().equals(idPedido)) {

                ventaPedido = venta;
                break;
            }
        }

        // Se Verifica que exista una venta asociada.
        if (ventaPedido == null) {
            return null;
        }

        // Se recorre el historial de entregas realizadas.
        for (int i = 0; i < entregasRealizadas.tamaño(); i++) {

            Entrega entrega = entregasRealizadas.obtener(i);

            // Clase Entrega, método getPedidos().
                // Obtiene los pedidos asociados a la entrega
                    //para saber el pedido cuyo rendimiento se desea calcular.
            ListaEnlazada<Pedido> pedidos = entrega.getPedidos();

            for (int j = 0; j < pedidos.tamaño(); j++) {

                Pedido pedidoEntregado = pedidos.obtener(j);

                if (pedidoEntregado.getId().equals(idPedido)) {

                    // Clase Entrega, método getTiempoTraslado().
                        // Se obtiene el tiempo total de traslado de la entrega en minutos
                            //para calcular el rendimiento del pedido.
                    int tiempo = entrega.getTiempoTraslado();

                    // Evita realizar una división entre cero.
                    if (tiempo <= 0) {
                        return null;
                    }

                    // Clase Venta, método getTotal().
                        // Se obtiene el monto total de la venta asociada al pedido.
                    BigDecimal monto = ventaPedido.getTotal();

                    // Rendimiento = monto de venta / tiempo de traslado.
                    return monto.divide(BigDecimal.valueOf(tiempo), 2, RoundingMode.HALF_UP);
                }
            }
        }

        // El pedido no posee una entrega registrada.
        return null;
    }


    //**********************************************************************
    // OBTENER PEDIDOS CON MENOR RENDIMIENTO
    //**********************************************************************

    // Permite identificar los pedidos entregados en la sede
        //que han generado el menor ingreso por minuto de traslado.
    public ListaEnlazada<Pedido> obtenerPedidosMenorRendimiento() {

        // Crea una lista enlazada para almacenar los pedidos con el menor rendimiento.
        ListaEnlazada<Pedido> pedidosMenorRendimiento = new ListaEnlazada<>();

        // Inicializa la variable en null hasta encontrar el monto menor
        BigDecimal menorMonto = null;
        int menorTiempo = 0;

        // Clase GestorVentas, método consultarVentas().
        // Obtiene el historial de ventas realizadas en la sede para consultar el monto de venta
        ListaEnlazada<Venta> ventas = gestorVentas.consultarVentas();

        // Recorre las entregas realizadas.
        for (int i = 0; i < entregasRealizadas.tamaño(); i++) {

            Entrega entrega = entregasRealizadas.obtener(i);

            int tiempo = entrega.getTiempoTraslado();

            // Omite entregas cuyo rendimiento no puede calcularse.
            if (tiempo <= 0) {
                continue;
            }

            // Clase Entrega, método getPedidos().
                // Obtiene la lista de pedidos asociados a la entrega.
            ListaEnlazada<Pedido> pedidos = entrega.getPedidos();

            // Recorre los pedidos asociados a la entrega para determinar el rendimiento de cada uno.
            for (int j = 0; j < pedidos.tamaño(); j++) {

                Pedido pedido = pedidos.obtener(j);

                // Verifica que el pedido haya sido entregado.
                if (pedido.getEstado() != EstadoPedido.ENTREGADO) {
                    continue;
                }

                // Busca la venta asociada al pedido.
                for (int k = 0; k < ventas.tamaño(); k++) {

                    Venta venta = ventas.obtener(k);

                    if (!venta.getIdPedido().equals(pedido.getId())) {
                        continue;
                    }

                    // Clase Venta, método getTotal().
                        // Se obtiene el monto total de la venta asociada al pedido.
                    BigDecimal monto = venta.getTotal();

                    int comparacion;

                    // Verifica si aún no se ha almacenado un monto de venta
                        //para comparar los rendimientos.
                    if (menorMonto == null) {

                        // Asigna -1 para el primer pedido como referencia para las siguientes comparaciones.
                        comparacion = -1;

                    } else {

                        // Compara el rendimiento de ambos pedidos sin realizar divisiones
                            //para evitar errores de comparación por redondeo.
                        comparacion = monto.multiply(BigDecimal.valueOf(menorTiempo))
                                .compareTo(menorMonto.multiply(BigDecimal.valueOf(tiempo)));
                    }

                    // Verifica si existe un rendimiento menor.
                    if (comparacion < 0) {

                        menorMonto = monto;
                        menorTiempo = tiempo;

                        // Se crea una nueva lista enlazada para descartar los pedidos
                            //que presentaban un rendimiento mayor al del pedido actual.
                        pedidosMenorRendimiento = new ListaEnlazada<>();

                        // Clase ListaEnlazada, método agregar(T elemento).
                            // Se agrega el pedido que presenta el menor rendimiento encontrado.
                        pedidosMenorRendimiento.agregar(pedido);

                        // Verifica si el pedido actual presenta el mismo rendimiento
                            //que los pedidos con menor rendimiento encontrados.
                    } else if (comparacion == 0) {

                        // Agrega los pedidos que presentan el mismo rendimiento mínimo.
                        pedidosMenorRendimiento.agregar(pedido);
                    }

                    break;
                }
            }
        }

        return pedidosMenorRendimiento;
    }


    //**********************************************************************
    // CALCULAR VENTAS TOTALES
    //**********************************************************************

    // Calcula el ingreso total generado por las ventas de la sede,
        // sumando el monto de cada venta registrada.
    public BigDecimal calcularVentasTotales() {

        // Inicializa en cero el monto total de ventas
            //para posteriormente acumular los ingresos de cada venta.
        BigDecimal total = BigDecimal.ZERO;

        // Clase GestorVentas, método consultarVentas().
            // Obtiene el historial de ventas realizadas en la sede
                //para sumar el monto total de cada venta registrada.
        ListaEnlazada<Venta> ventas = gestorVentas.consultarVentas();

        // Recorre las ventas realizadas en la sede.
        for (int i = 0; i < ventas.tamaño(); i++) {

            Venta venta = ventas.obtener(i);

            // Clase Venta, método getTotal().
            // Suma el monto de la venta actual al total acumulado
            total = total.add(venta.getTotal());
        }

        return total;
    }


    //**********************************************************************
    // GENERAR REPORTE DE ESTADISTICAS
    //**********************************************************************

    // Genera un reporte con las estadísticas de ventas de la sede,
        //incluyendo los ingresos, productos estrella y pedidos de menor rendimiento.
    public String generarReporte() {

        StringBuilder reporte = new StringBuilder();

        reporte.append("========================================\n");
        reporte.append("       ESTADISTICAS DE VENTAS\n");
        reporte.append("========================================\n");

        reporte.append("Sede: ")
                .append(gestorVentas.getCodigoSedeLocal())
                .append("\n");

        reporte.append("Cantidad de ventas: ")
                .append(gestorVentas.getCantidadVentas())
                .append("\n");

        reporte.append("Cantidad de entregas realizadas: ")
                .append(entregasRealizadas.tamaño())
                .append("\n");

        reporte.append("Ingresos totales: CRC ")
                .append(calcularVentasTotales())
                .append("\n");

        // Consulta los productos con mayores ingresos.
        ListaEnlazada<Producto> productos =
                obtenerProductosEstrella();

        reporte.append("\nPRODUCTOS ESTRELLA\n");
        reporte.append("----------------------------------------\n");

        if (productos.estaVacia()) {

            reporte.append("No existen productos estrella.\n");

        } else {

            for (int i = 0; i < productos.tamaño(); i++) {

                Producto producto = productos.obtener(i);

                reporte.append("Codigo: ")
                        .append(producto.getCodigo())
                        .append("\n");

                reporte.append("Producto: ")
                        .append(producto.getNombre())
                        .append("\n");

                reporte.append("Ingresos: CRC ")
                        .append(gestorVentas.obtenerVentasPorProducto(
                                producto.getCodigo()))
                        .append("\n\n");
            }
        }

        // Consulta los pedidos con menor rendimiento.
        ListaEnlazada<Pedido> pedidos =
                obtenerPedidosMenorRendimiento();

        reporte.append("\nPEDIDOS CON MENOR RENDIMIENTO\n");
        reporte.append("----------------------------------------\n");

        if (pedidos.estaVacia()) {

            reporte.append(
                    "No existen pedidos con rendimiento calculable.\n");

        } else {

            for (int i = 0; i < pedidos.tamaño(); i++) {

                Pedido pedido = pedidos.obtener(i);

                reporte.append("Pedido: ")
                        .append(pedido.getId())
                        .append("\n");

                reporte.append("Destino: ")
                        .append(pedido.getDestino())
                        .append("\n");

                reporte.append("Rendimiento: CRC ")
                        .append(calcularRendimientoPedido(
                                pedido.getId()))
                        .append(" por minuto\n\n");
            }
        }

        reporte.append("========================================\n");

        return reporte.toString();
    }
}