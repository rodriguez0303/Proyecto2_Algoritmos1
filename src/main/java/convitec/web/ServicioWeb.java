package convitec.web;

// Permite acceder a la lista enlazada propia del proyecto.
import convitec.estructuras.ListaEnlazada;

// Permite consultar los productos registrados en el catalogo.
import convitec.estructuras.ArbolAVL;

// Permite consultar y actualizar el inventario de la sede.
import convitec.inventario.Inventario;

// Permite consultar la disponibilidad global de los productos.
import convitec.inventario.InventarioGlobal;

// Permite acceder a la informacion de la sede local.
import convitec.modelo.Sede;

// Permite consultar la informacion de los productos.
import convitec.modelo.Producto;

// Permite acceder a los pedidos registrados.
import convitec.modelo.Pedido;

// Permite consultar los estados de los pedidos.
import convitec.modelo.EstadoPedido;

// Permite consultar los productos asociados a pedidos y ventas.
import convitec.modelo.DetallePedido;

// Permite acceder a las ventas realizadas.
import convitec.modelo.Venta;

// Permite registrar, confirmar y consultar los pedidos.
import convitec.pedidos.GestorPedidos;

// Permite consultar el historial de ventas.
import convitec.ventas.GestorVentas;

// Permite consultar las estadisticas de ventas.
import convitec.ventas.EstadisticasVentas;

// Permite consultar la informacion de las entregas.
import convitec.rutas.Entrega;

// Permite consultar y ejecutar los recorridos de entrega.
import convitec.rutas.PlanificadorEntregas;
import convitec.coordinacion.CoordinadorReservas;
import convitec.persistencia.GestorArchivos;
import java.math.BigDecimal;

// Clase encargada de comunicar la interfaz web
// Permite registrar pedidos, consultar inventarios,
// consultar ventas, rutas y estadisticas de la sede.
public class ServicioWeb {

    // Almacena la referencia de la sede local, para consultar su informacion e inventario.
    private final Sede sedeLocal;

    // Almacena la referencia del catalogo de productos, utilizando el arbol AVL existente.
    private final ArbolAVL<Producto> catalogo;

    // Permite consultar la disponibilidad de productos en la sede local y las demas sedes.
    private final InventarioGlobal inventarioGlobal;

    // Permite registrar, confirmar y consultar los pedidos correspondientes a la sede local.
    private final GestorPedidos gestorPedidos;

    // Permite consultar las ventas realizadas,
    private final GestorVentas gestorVentas;

    // Permite consultar las estadisticas de ventas, productos estrella y el rendimiento.
    private final EstadisticasVentas estadisticasVentas;

    // Permite consultar y ejecutar las rutas de entrega,
        // utilizando el grafo y el algoritmo Dijkstra existentes.
    private final PlanificadorEntregas planificador;

    // Compatible con las pruebas antiguas: puede ser null en el modo local.
    private final CoordinadorReservas coordinadorReservas;

    // Solo se configura en produccion: las pruebas en memoria siguen siendo compatibles.
    private GestorArchivos persistenciaLocal;


    //**********************************************************************
    // CONSTRUCTOR DEL SERVICIO WEB
    //**********************************************************************

    // Recibe las instancias existentes de las ventas, pedidos, productos y la sede local.
    public ServicioWeb(
            Sede sedeLocal,
            ArbolAVL<Producto> catalogo,
            InventarioGlobal inventarioGlobal,
            GestorPedidos gestorPedidos,
            GestorVentas gestorVentas,
            EstadisticasVentas estadisticasVentas,
            PlanificadorEntregas planificador) {
        this(sedeLocal, catalogo, inventarioGlobal, gestorPedidos, gestorVentas,
                estadisticasVentas, planificador, null);
    }

    /** El modo de producción utiliza coordinación distribuida y RabbitMQ. */
    public ServicioWeb(Sede sedeLocal, ArbolAVL<Producto> catalogo,
            InventarioGlobal inventarioGlobal, GestorPedidos gestorPedidos,
            GestorVentas gestorVentas, EstadisticasVentas estadisticasVentas,
            PlanificadorEntregas planificador, CoordinadorReservas coordinadorReservas) {

        // Se verifica que ninguno de los objetos recibidos sea nulo
        if (sedeLocal == null
                || catalogo == null
                || inventarioGlobal == null
                || gestorPedidos == null
                || gestorVentas == null
                || estadisticasVentas == null
                || planificador == null) {

            throw new IllegalArgumentException(
                    "Verifique que la información requerida no contenga valores nulos");
        }

        // Clase Sede, metodo getCodigo().
            // Se obtiene el codigo de la sede local.
        String codigoSede = sedeLocal.getCodigo();

        // Clase GestorPedidos, metodo getCodigoSedeLocal().
        // Clase GestorVentas, metodo getCodigoSedeLocal().
            // Verifica que los pedidos y ventas correspondan a la sede local.
        if (!codigoSede.equals(gestorPedidos.getCodigoSedeLocal())
                || !codigoSede.equals(gestorVentas.getCodigoSedeLocal())) {

            throw new IllegalArgumentException(
                    "Los pedidos y ventas consultados deben corresponder a la sede local");
        }

        // Clase InventarioGlobal, metodo getSedeLocal().
            // Verifica que se utilice la misma instancia de la sede,
                // evitando trabajar con inventarios diferentes.
        if (inventarioGlobal.getSedeLocal() != sedeLocal) {

            throw new IllegalArgumentException(
                    "El inventario global no corresponde a la sede local");
        }

        // Permite acceder a los métodos de las clases existentes
            // sin crear nuevos objetos ni duplicar la informacion.
        this.sedeLocal = sedeLocal;
        this.catalogo = catalogo;
        this.inventarioGlobal = inventarioGlobal;
        this.gestorPedidos = gestorPedidos;
        this.gestorVentas = gestorVentas;
        this.estadisticasVentas = estadisticasVentas;
        this.planificador = planificador;
        this.coordinadorReservas = coordinadorReservas;
    }


    /** Activa el guardado inmediato de cambios locales sin modificar las pruebas antiguas. */
    public synchronized void configurarPersistencia(GestorArchivos archivos) {
        if (archivos == null || persistenciaLocal != null) {
            throw new IllegalArgumentException("Persistencia invalida o ya configurada");
        }
        persistenciaLocal = archivos;
    }

    /** Retorna una advertencia si el cambio ya aplicado no pudo guardarse. */
    private String guardarCambioLocal(boolean incluirCatalogo) {
        if (persistenciaLocal == null) {
            return null;
        }
        try {
            if (incluirCatalogo) {
                persistenciaLocal.guardarEstadoCompleto(catalogo);
            } else {
                persistenciaLocal.guardarTodo();
            }
            return null;
        } catch (RuntimeException error) {
            System.err.println("[ConviTEC] Error de persistencia inmediata: " + error);
            return AVISO_SIN_GUARDAR;
        }
    }

    // Texto que indica que el cambio quedó en memoria pero no en disco.
    private static final String AVISO_SIN_GUARDAR =
            "ADVERTENCIA: El cambio se aplico en memoria pero no pudo guardarse "
            + "en disco. No repita la operacion; revise los archivos y el error.";

    /** true si la respuesta avisa que el cambio no pudo guardarse en disco. */
    public static boolean esAvisoSinGuardar(String respuesta) {
        return respuesta != null && respuesta.contains(AVISO_SIN_GUARDAR);
    }

    /**
     * Alta de producto en el catálogo jerárquico de la sede, sin BD.
     * El producto nace con existencias cero hasta recibir unidades.
     */
    public synchronized String crearProducto(String codigo, String nombre,
            String descripcion, String categoria, BigDecimal precio) {
        try {
            Producto producto = new Producto(codigo, nombre, descripcion, categoria, precio);
            if (!catalogo.insertar(producto)) {
                return "ERROR: El producto ya existe en el catálogo local.";
            }
            Inventario inventario = sedeLocal.getInventario();
            synchronized (inventario) {
                if (!inventario.contieneProducto(producto.getCodigo())) {
                    inventario.registrarProducto(
                            new convitec.inventario.ExistenciaProducto(producto.getCodigo(), 0));
                }
            }
            String avisoGuardado = guardarCambioLocal(true);
            try {
                inventarioGlobal.anunciarCatalogo();
                inventarioGlobal.sincronizarProducto(producto.getCodigo());
            } catch (RuntimeException e) {
                return (avisoGuardado == null ? "" : avisoGuardado + " ")
                        + "ADVERTENCIA: Producto registrado localmente; no se pudo sincronizar "
                        + "su anuncio con las otras sedes.";
            }
            return avisoGuardado != null ? avisoGuardado
                    : "PRODUCTO REGISTRADO: " + producto.getCodigo();
        } catch (IllegalArgumentException e) {
            return "ERROR: " + e.getMessage();
        }
    }

    //**********************************************************************
    // METODO REGISTRAR PEDIDO
    //**********************************************************************

    // Permite registrar un pedido recibido desde la interfaz web,
        // utilizando los pedidos y ventas de la sede local.
    public synchronized String registrarPedido(Pedido pedido) {
        return registrarPedidoInterno(pedido, false);
    }

    /** Ruta utilizada por el HTTP y sus formularios con reservas entre sedes. */
    public synchronized String registrarPedidoDistribuido(Pedido pedido) {
        return registrarPedidoInterno(pedido, true);
    }

    private String registrarPedidoInterno(Pedido pedido, boolean distribuido) {

        // Verifica que se haya recibido un pedido valido.
        if (pedido == null) {

            return "ERROR: No se ha recibido un pedido valido";
        }

        // Clase Pedido, metodo getEstado().
            // Verifica que el pedido se encuentre pendiente.
        if (pedido.getEstado() != EstadoPedido.PENDIENTE) {

            return "ERROR: El pedido debe encontrarse con el estado pendiente";
        }

        // Clase Pedido, metodo getCantidadDetalles().
            // Verifica que el pedido contenga productos.
        if (pedido.getCantidadDetalles() == 0) {

            return "ERROR: El pedido no contiene productos";
        }

        // Se recorre los productos asociados al pedido,
            // para comprobar que existan en el catalogo.
        for (int i = 0; i < pedido.getCantidadDetalles(); i++) {

            // Clase Pedido, metodo getDetalle(int indice).
                // Se obtiene el detalle del producto solicitado.
            DetallePedido detalle = pedido.getDetalle(i);

            // Clase DetallePedido, metodo getCodigoProducto().
                // Se obtiene el codigo del producto solicitado.
            String codigoProducto = detalle.getCodigoProducto();

            // Clase ArbolAVL, metodo buscar(String codigo).
                // Se busca el producto en el catalogo existente.
            Producto producto = catalogo.buscar(codigoProducto);
            if (producto == null) {
                producto = inventarioGlobal.consultarProducto(codigoProducto);
            }

            // Verifica que el producto exista.
            if (producto == null) {

                return "ERROR: El producto "
                        + codigoProducto
                        + " no existe en el catalogo";
            }

            // Clase Producto, metodo getPrecio().
            // Clase DetallePedido, metodo getPrecioUnitario().
            // Verifica que el precio recibido corresponda al precio registrado en el catalogo.
            if (producto.getPrecio().compareTo(detalle.getPrecioUnitario()) != 0) {

                return "ERROR: El precio del producto "
                        + codigoProducto
                        + " no corresponde al precio del catalogo";
            }
        }

        // Clase GestorPedidos, metodo registrarPedido(Pedido pedido).
            // Registrar el pedido en la lista de pedidos de la sede local.
        if (!gestorPedidos.registrarPedido(pedido)) {

            return "ERROR: No fue posible registrar el pedido, ya existe, esta en proceso  o no existe "
                    + pedido.getId();
        }

        // Clase PlanificadorEntregas, metodo validarDestino(String destino).
            // Verifica que exista una ruta entre la sede de origen y el destino solicitado por el cliente.
        if (!planificador.validarDestino(pedido.getDestino())) {

            // Clase GestorPedidos, metodo cancelarPedido(String idPedido).
                // Cancela el pedido cuando el destino no es alcanzable.
            boolean cancelado = gestorPedidos.cancelarPedido(pedido.getId());

            // Verifica que el pedido haya sido cancelado correctamente.
            if (cancelado) {

                return "ERROR: El pedido fue cancelado. "
                        + "Destino inalcanzable: "
                        + pedido.getDestino();
            }

            // Se informa cuando no fue posible cancelar el pedido.
            return "ERROR: El destino es inalcanzable "
                    + "y no fue posible cancelar el pedido.";
        }

        // Clase GestorPedidos, metodo confirmarPedido(String idPedido).
        // Confirmar el pedido y la reservar sus productos.
        if (distribuido && coordinadorReservas != null) {
            // En producción, primero asignar unidades entre las cuatro sedes.
            // El coordinador confirma reservas, traslada unidades remotas y
            // registra el inventario por mensajes; GestorPedidos no debe
            // confirmar otra vez por su cuenta.
            try {
                if (!coordinadorReservas.procesarReserva(pedido)) {
                    String motivo = coordinadorReservas.consultarMotivo(pedido.getId());
                    if (pedido.getEstado() == EstadoPedido.PENDIENTE) {
                        gestorPedidos.cancelarPedido(pedido.getId());
                    }
                    return "ERROR: Pedido cancelado: "
                            + (motivo == null ? "No fue posible obtener existencias" : motivo);
                }
                coordinadorReservas.confirmarReserva(pedido.getId());
            } catch (RuntimeException e) {
                try {
                    coordinadorReservas.cancelarReserva(pedido.getId());
                } catch (RuntimeException ignorado) {
                    gestorPedidos.cancelarPedido(pedido.getId());
                }
                return "ERROR: No se pudo confirmar la reserva distribuida: " + e.getMessage();
            }
        } else if (!gestorPedidos.confirmarPedido(pedido.getId())) {
            // Compatibilidad con la fachada antigua y sus pruebas locales.
            return "PEDIDO PENDIENTE: " + pedido.getId()
                    + ". No fue posible reservar los productos solicitados y permanece con estado pendiente";
        }

        // Clase PlanificadorEntregas, metodo agregarPedido(Pedido pedido).
            // Agrega el pedido confirmado a la lista de pedidos pendientes de entrega,
                // para que sea considerado al momento de calcular las rutas de distribucion.
        try {

            planificador.agregarPedido(pedido);

        } catch (IllegalArgumentException e) {

            // Si no se logra incorporar el pedido al planificador,
                // se intenta cancelar el pedido y liberar las reservas.
                    // Si no se logra cancelar, se informa un error.
            boolean cancelado;
            if (distribuido && coordinadorReservas != null) {
                try {
                    coordinadorReservas.cancelarReserva(pedido.getId());
                    cancelado = true;
                } catch (RuntimeException error) {
                    cancelado = gestorPedidos.cancelarPedido(pedido.getId());
                }
            } else {
                cancelado = gestorPedidos.cancelarPedido(pedido.getId());
            }
            if (cancelado) {

                return "ERROR: El pedido fue cancelado porque "
                        + "no pudo incorporarse al planificador";
            }

            return "ERROR: No fue posible incorporar el pedido "
                    + "al planificador ni cancelar sus reservas";
        }

        // Informa que el pedido fue registrado y confirmado.
            // Esto no significa que ya haya sido entregado.
        return "PEDIDO CONFIRMADO: "
                + pedido.getId()
                + "\nDestino: " + pedido.getDestino()
                + "\nMonto total (CRC): "
                + pedido.getTotal().toPlainString();
    }


    //**********************************************************************
    // METODO CANCELAR PEDIDO
    //**********************************************************************

    /**
     * Cancela un pedido pendiente o confirmado de esta sede y libera sus reservas.
     *
     * Con coordinador distribuido se usa CoordinadorReservas.cancelarReserva(),
     * que devuelve lo apartado en otras sedes (reserva pendiente) o libera las
     * reservas locales (reserva confirmada; las unidades trasladadas quedan
     * disponibles en esta sede). Sin coordinador, o si el pedido no tiene
     * asignación distribuida, se usa GestorPedidos.cancelarPedido().
     *
     * Un pedido en entrega, entregado o ya cancelado no se puede cancelar.
     *
     * Respuestas: "PEDIDO CANCELADO: ...", "PEDIDO NO ENCONTRADO: ..." o "ERROR: ...".
     */
    public synchronized String cancelarPedido(String idPedido) {
        if (idPedido == null || idPedido.isBlank()) {
            return "ERROR: Debe indicar el id del pedido.";
        }

        Pedido pedido = gestorPedidos.buscarPedido(idPedido);
        if (pedido == null) {
            return "PEDIDO NO ENCONTRADO: " + idPedido;
        }

        EstadoPedido estado = pedido.getEstado();
        if (estado != EstadoPedido.PENDIENTE && estado != EstadoPedido.CONFIRMADO) {
            return "ERROR: El pedido " + idPedido + " está " + estado
                    + "; solo se pueden cancelar pedidos pendientes o confirmados.";
        }

        if (coordinadorReservas != null) {
            try {
                coordinadorReservas.cancelarReserva(idPedido);
            } catch (IllegalArgumentException sinAsignacion) {
                // El pedido no pasó por el coordinador (por ejemplo, flujo local).
                gestorPedidos.cancelarPedido(idPedido);
            } catch (IllegalStateException e) {
                return "ERROR: " + e.getMessage();
            }
        } else {
            gestorPedidos.cancelarPedido(idPedido);
        }

        if (pedido.getEstado() != EstadoPedido.CANCELADO) {
            return "ERROR: No fue posible cancelar el pedido " + idPedido
                    + ". Puede haber una entrega en curso; intente de nuevo.";
        }

        // Clase PlanificadorEntregas, metodo retirarPedido(String idPedido).
            // El pedido deja de considerarse para los recorridos de entrega.
        planificador.retirarPedido(idPedido);

        return "PEDIDO CANCELADO: " + idPedido
                + "\nLas reservas del pedido fueron liberadas.";
    }


    //**********************************************************************
    // METODO CONSULTAR INVENTARIO
    //**********************************************************************

    // Permite consultar los productos registrados en el inventario de la sede local.
    // Presenta sus precios, cantidades totales, cantidades reservadas y unidades disponibles.
    public String consultarInventario() {

        // Clase Sede, metodo getInventario().
            // Obtiene el inventario existente de la sede.
        Inventario inventario = sedeLocal.getInventario();

        // Permite construir la respuesta del servicio,
        // sin almacenar nuevamente los productos.
        StringBuilder respuesta = new StringBuilder();

        respuesta.append("INVENTARIO LOCAL\n");
        respuesta.append("----------------------------------------\n");

        // Clase Sede, metodo getNombre().
            // Se incorpora el nombre de la sede a la respuesta.
        respuesta.append("Sede: ")
                .append(sedeLocal.getNombre())
                .append("\n");

        // Los productos que llegan de otra sede (por ejemplo, unidades compradas
            // a Liberia) no están en el catálogo local. Se consulta el catálogo
                // global ANTES de bloquear el inventario: InventarioGlobal toma
                    // su candado y luego el del inventario, nunca al revés.
        ListaEnlazada<Producto> catalogoGlobal = inventarioGlobal.obtenerCatalogoGlobal();

        // Sincroniza la consulta con el inventario,
            // evitando cambios en sus cantidades durante la lectura.
        synchronized (inventario) {

            // Clase Inventario, metodo obtenerCodigos().
                // Obtiene los codigos de los productos registrados.
            String[] codigos = inventario.obtenerCodigos();

            // Verifica si el inventario se encuentra vacio.
            if (codigos.length == 0) {

                respuesta.append("No existen productos registrados.\n");

                return respuesta.toString();
            }

            // Se recorre los codigos existentes en el inventario.
            for (int i = 0; i < codigos.length; i++) {

                // Obtiene el codigo de la posicion actual.
                String codigo = codigos[i];

                // Clase ArbolAVL, metodo buscar(String codigo).
                    // Recupera la informacion comercial del producto.
                Producto producto = catalogo.buscar(codigo);
                if (producto == null) {
                    producto = buscarEnLista(catalogoGlobal, codigo);
                }

                respuesta.append("\nCodigo: ")
                        .append(codigo)
                        .append("\n");

                // Verifica que exista la informacion del producto.
                if (producto != null) {

                    // Clase Producto, metodo getNombre().
                        //Se obtiene el nombre del producto registrado en el catalogo.
                    respuesta.append("Nombre: ")
                            .append(producto.getNombre())
                            .append("\n");

                    // Clase Producto, metodo getCategoria().
                    // Se obtiene la categoria del producto registrado en el catalogo.
                    respuesta.append("Categoria: ")
                            .append(producto.getCategoria())
                            .append("\n");

                    // Clase Producto, metodo getPrecio().
                    // Se obtiene el precio del producto registrado en el catalogo.
                    respuesta.append("Precio unitario (CRC): ")
                            .append(producto.getPrecio().toPlainString())
                            .append("\n");

                } else {

                    respuesta.append(
                            "Información del catalogo no disponible.\n");
                }

                // Clase Inventario, metodo consultarCantidadTotal().
                // Consulta la cantidad total del producto.
                respuesta.append("Cantidad total: ")
                        .append(inventario.consultarCantidadTotal(codigo))
                        .append("\n");

                // Clase Inventario, metodo consultarCantidadReservada().
                // Consulta las unidades reservadas.
                respuesta.append("Cantidad reservada: ")
                        .append(inventario.consultarCantidadReservada(codigo))
                        .append("\n");

                // Clase Inventario, metodo consultarDisponibles().
                // Consulta las unidades disponibles para nuevos pedidos.
                respuesta.append("Cantidad disponible: ")
                        .append(inventario.consultarDisponibles(codigo))
                        .append("\n");

                respuesta.append("----------------------------------------\n");
            }
        }

        // Devuelve la informacion del inventario como texto.
        return respuesta.toString();
    }


    //**********************************************************************
    // METODO CONSULTAR CATALOGO GLOBAL
    //**********************************************************************

    // Permite consultar los productos del catalogo,
        // incluyendo su disponibilidad en la sede local
            // y la disponibilidad global conocida por el sistema.
    public String consultarCatalogoGlobal() {

        // Permite construir una cadena de texto,
        // con la informacion de los productos consultados
        StringBuilder respuesta = new StringBuilder();

        respuesta.append("CATALOGO GLOBAL DE PRODUCTOS\n");
        respuesta.append("----------------------------------------\n");

        // Clase ArbolAVL, metodo enOrden().
            // Recupera los productos mediante el recorrido
                // implementado en el arbol AVL existente.
        ListaEnlazada<Producto> productos = inventarioGlobal.obtenerCatalogoGlobal();
        if (productos.estaVacia()) {
            productos = catalogo.enOrden();
        }

        // Se verifica si existen productos registrados.
        if (productos.estaVacia()) {

            return respuesta.append(
                    "No existen productos registrados.\n").toString();
        }

        // Recorre los productos obtenidos del catalogo.
        for (int i = 0; i < productos.tamaño(); i++) {

            // Clase ListaEnlazada, metodo obtener(int indice).
                // Se obtiene el producto de la posicion actual.
            Producto producto = productos.obtener(i);

            // Clase Producto, metodo getCodigo().
            String codigo = producto.getCodigo();

            // Clase InventarioGlobal, metodo consultarDisponibles().
                // Consulta las unidades disponibles en la sede local.
            int disponiblesLocal = inventarioGlobal.consultarDisponibles(
                    sedeLocal.getCodigo(), codigo);

            // Clase InventarioGlobal, metodo consultarDisponiblesGlobal().
                // Consulta la disponibilidad conocida de todas las sedes.
            int disponiblesGlobal =
                    inventarioGlobal.consultarDisponiblesGlobal(codigo);

            respuesta.append("\nCodigo: ")
                    .append(codigo)
                    .append("\n");

            // Clase Producto, metodo getNombre().
            respuesta.append("Nombre: ")
                    .append(producto.getNombre())
                    .append("\n");

            // Clase Producto, metodo getDescripcion().
            respuesta.append("Descripcion: ")
                    .append(producto.getDescripcion())
                    .append("\n");

            // Clase Producto, metodo getCategoria().
            respuesta.append("Categoria: ")
                    .append(producto.getCategoria())
                    .append("\n");

            // Clase Producto, metodo getPrecio().
            respuesta.append("Precio unitario (CRC): ")
                    .append(producto.getPrecio().toPlainString())
                    .append("\n");

            respuesta.append("Disponibles en sede local: ")
                    .append(disponiblesLocal)
                    .append("\n");

            respuesta.append("Disponibles globalmente: ")
                    .append(disponiblesGlobal)
                    .append("\n");
            // La tabla exige disponibilidad identificada por sede, no solo un total.
            String[] sedesConocidas = inventarioGlobal.obtenerCodigosSedes();
            for (String sede : sedesConocidas) {
                respuesta.append("Sede ").append(sede).append(": ")
                        .append(inventarioGlobal.consultarDisponibles(sede, codigo))
                        .append(" unidades disponibles\n");
            }

            respuesta.append("----------------------------------------\n");
        }

        return respuesta.toString();
    }


    //**********************************************************************
    // METODO AGREGAR UNIDADES AL INVENTARIO
    //**********************************************************************

    // Permite agregar unidades a un producto registrado en el inventario de la sede local.
    // Luego comunica su disponibilidad
    public synchronized String agregarUnidades(
            String codigoProducto, int cantidad) {

        // Verifica que el codigo recibido sea valido.
        if (codigoProducto == null || codigoProducto.isBlank()) {

            return "ERROR: El codigo del producto no es valido";
        }

        // Elimina adelante y atras espacios innecesarios del codigo.
        codigoProducto = codigoProducto.trim();

        // Verifica que la cantidad sea mayor que cero.
        if (cantidad <= 0) {

            return "ERROR: La cantidad debe ser mayor que cero";
        }

        // Clase ArbolAVL, metodo buscar(String codigo).
            // Verifica que el producto exista en el catalogo.
        if (catalogo.buscar(codigoProducto) == null) {

            return "ERROR: El producto no existe en el catalogo";
        }

        // Clase Sede, metodo getInventario().
            // obtiene el inventario existente.
        Inventario inventario = sedeLocal.getInventario();

        try {

            // Evita que otra operacion modifique el inventario
            // durante la validacion y el ingreso de unidades.
            synchronized (inventario) {

                // Clase Inventario, metodo contieneProducto().
                    // Verifica que el producto se encuentre registrado en el inventario local.
                if (!inventario.contieneProducto(codigoProducto)) {

                    return "ERROR: El producto no se encuentra "
                            + "registrado en el inventario local";
                }

                // Clase Inventario, metodo agregarUnidades().
                    // Actualiza las unidades mediante el metodo existente.
                inventario.agregarUnidades(codigoProducto, cantidad);
            }

        } catch (IllegalArgumentException | IllegalStateException | ArithmeticException e) {

            // Informa el problema identificado durante la actualizacion.
            return "ERROR: No fue posible agregar las unidades del producto. "
                    + e.getMessage();
        }

        String avisoGuardado = guardarCambioLocal(false);
        try {

            // Clase InventarioGlobal, metodo sincronizarProducto().
                // Comunica la disponibilidad actualizada utilizando la mensajeria existente.
            inventarioGlobal.sincronizarProducto(codigoProducto);

        } catch (RuntimeException e) {

            // Las unidades ya fueron agregadas localmente.
            // Se informa que la sincronizacion presento un problema,
            // evitando que se agreguen nuevamente por error.

            return (avisoGuardado == null ? "" : avisoGuardado + " ")
                + "ADVERTENCIA: Se agregaron correctamente " + cantidad
                + " unidades al producto " + codigoProducto
                + " en el inventario de la sede local. "
                + "Sin embargo, no fue posible sincronizar la disponibilidad "
                + "del producto con las demas sedes.";
        }
        if (avisoGuardado != null) {
            return avisoGuardado;
        }
        // Clase Inventario, metodo consultarDisponibles().
        // Consulta la cantidad disponible despues de la actualizacion.
        return "UNIDADES AGREGADAS: "
                + cantidad
                + "\nProducto: " + codigoProducto
                + "\nCantidad disponible: "
                + inventario.consultarDisponibles(codigoProducto);
    }


    //**********************************************************************
    // METODO CONSULTAR HISTORIAL DE PEDIDOS
    //**********************************************************************

    // Permite consultar todos los pedidos registrados de la sede local
    public String consultarHistorialPedidos() {

        // Permite construir una cadena de texto,
        StringBuilder respuesta = new StringBuilder();

        respuesta.append("HISTORIAL DE PEDIDOS\n");
        respuesta.append("----------------------------------------\n");

        // Sincroniza la consulta con el gestor de pedidos.
        synchronized (gestorPedidos) {

            // Clase GestorPedidos, metodo getCantidadPedidos().
                // Obtiene la cantidad de pedidos registrados.
            int cantidad = gestorPedidos.getCantidadPedidos();

            respuesta.append("Cantidad de pedidos: ")
                    .append(cantidad)
                    .append("\n");

            // Verifica si existen pedidos registrados.
            if (cantidad == 0) {

                return respuesta.append(
                        "No existen pedidos registrados.\n").toString();
            }

            // Recorre directamente los pedidos existentes.
            for (int i = 0; i < cantidad; i++) {

                // Clase GestorPedidos, metodo obtenerPedido(int indice).
                    // Recupera el pedido almacenado en la lista original.
                Pedido pedido = gestorPedidos.obtenerPedido(i);

                // Clase ServicioWeb, metodo agregarInformacionPedido().
                    // Incorpora la informacion del pedido a la respuesta.
                agregarInformacionPedido(respuesta, pedido);
            }
        }

        return respuesta.toString();
    }


    //**********************************************************************
    // METODO CONSULTAR PEDIDOS PENDIENTES
    //**********************************************************************

    // Permite consultar los pedidos que todavia
        // no han sido confirmados por el gestor de pedidos.
    public String consultarPedidosPendientes() {
        return consultarPedidosPendientes(false);
    }

    /** Para el dependiente: todos los pedidos que todavía requieren atención. */
    public String consultarPedidosNoEntregados() {
        return consultarPedidosPendientes(true);
    }

    private String consultarPedidosPendientes(boolean incluirConfirmados) {

        // Permite construir una cadena de texto,
        StringBuilder respuesta = new StringBuilder();

        respuesta.append("PEDIDOS PENDIENTES\n");
        respuesta.append("----------------------------------------\n");

        // Almacena la cantidad de pedidos pendientes encontrados.
        int cantidadPendientes = 0;

        synchronized (gestorPedidos) {

            // Clase GestorPedidos, metodo getCantidadPedidos().
                // Obtiene la cantidad de pedidos registrados.
            int cantidad = gestorPedidos.getCantidadPedidos();

            // Recorre directamente los pedidos existentes.
            for (int i = 0; i < cantidad; i++) {

                // Clase GestorPedidos, metodo obtenerPedido(int indice).
                    // Recupera el pedido de la posicion actual.
                Pedido pedido = gestorPedidos.obtenerPedido(i);

                // Clase Pedido, metodo getEstado().
                    // Incluye todo pedido no entregado ni cancelado.
                if (pedido.getEstado() == EstadoPedido.PENDIENTE
                        || (incluirConfirmados && (pedido.getEstado() == EstadoPedido.CONFIRMADO
                                || pedido.getEstado() == EstadoPedido.EN_ENTREGA))) {

                    // Clase ServicioWeb, metodo agregarInformacionPedido().
                        // Incorpora la informacion del pedido.
                    agregarInformacionPedido(respuesta, pedido);

                    // Incrementa la cantidad de pedidos pendientes.
                    cantidadPendientes++;
                }
            }
        }

        // Verifica si se encontraron pedidos pendientes.
        if (cantidadPendientes == 0) {

            respuesta.append("No existen pedidos pendientes.\n");
        }

        respuesta.append("Cantidad de pedidos pendientes: ")
                .append(cantidadPendientes)
                .append("\n");

        return respuesta.toString();
    }


    //**********************************************************************
    // METODO CONSULTAR ENTREGAS PENDIENTES
    //**********************************************************************

    // Permite consultar los pedidos confirmados que esperan ser entregados.
    // incluyendo aquellos cuyo proceso de entrega ya fue iniciado.
    public String consultarEntregasPendientes() {

        // Permite construir una cadena de texto,
        StringBuilder respuesta = new StringBuilder();

        respuesta.append("ENTREGAS PENDIENTES\n");
        respuesta.append("----------------------------------------\n");

        // Almacena la cantidad de pedidos pendientes de entrega.
        int cantidadPendientes = 0;

        synchronized (gestorPedidos) {

            // Clase GestorPedidos, metodo getCantidadPedidos().
            int cantidad = gestorPedidos.getCantidadPedidos();

            // Recorre los pedidos registrados en la sede.
            for (int i = 0; i < cantidad; i++) {

                // Clase GestorPedidos, metodo obtenerPedido(int indice).
                Pedido pedido = gestorPedidos.obtenerPedido(i);

                // Clase Pedido, metodo getEstado().
                    // Obtiene el estado actual del pedido.
                EstadoPedido estado = pedido.getEstado();

                // Verifica si el pedido espera ser entregado o si su entrega ya fue iniciada.
                if (estado == EstadoPedido.CONFIRMADO || estado == EstadoPedido.EN_ENTREGA) {

                    // Clase ServicioWeb, metodo agregarInformacionPedido().
                    agregarInformacionPedido(respuesta, pedido);

                    cantidadPendientes++;
                }
            }
        }

        // Verifica si existen pedidos pendientes de entrega.
        if (cantidadPendientes == 0) {

            respuesta.append("No existen entregas pendientes.\n");
        }

        respuesta.append("Cantidad de pedidos por entregar: ")
                .append(cantidadPendientes)
                .append("\n");

        return respuesta.toString();
    }


    //**********************************************************************
    // METODO AGREGAR INFORMACION DEL PEDIDO
    //**********************************************************************

    // Permite incorporar la informacion de un pedido
        // a las diferentes respuestas del servicio web.
    private void agregarInformacionPedido(
            StringBuilder respuesta, Pedido pedido) {

        // Clase Pedido, metodo getId().
        // Obtiene el id del pedido.
        respuesta.append("\nPedido: ").append(pedido.getId()).append("\n");

        // Clase Pedido, metodo getDestino().
        // Obtiene el destino del pedido.
        respuesta.append("Destino: ").append(pedido.getDestino()).append("\n");

        // Clase Pedido, metodo getFechaCreacion().
        // Obtiene la fecha de creación del registro.
        respuesta.append("Fecha de registro: ")
                .append(pedido.getFechaCreacion())
                .append("\n");

        // Clase Pedido, metodo getEstado().
            // Detalla el estado actual del pedido.
        respuesta.append("Estado: ")
                .append(pedido.getEstado())
                .append("\n");

        respuesta.append("Productos del pedido:\n");

        // Clase Pedido, metodo getCantidadDetalles().
            // Recorre los productos asociados al pedido.
        for (int i = 0; i < pedido.getCantidadDetalles(); i++) {

            // Clase Pedido, metodo getDetalle(int indice).
                // Recupera el detalle del pedido en la posicion actual.
            DetallePedido detalle = pedido.getDetalle(i);

            // Clase ServicioWeb, metodo agregarInformacionDetalle().
                // Incorpora la informacion del producto a la respuesta.
            agregarInformacionDetalle(respuesta, detalle);
        }

        // Clase Pedido, metodo getTotal().
            // Obtiene el monto total del pedido.
        respuesta.append("Monto total (CRC): ")
                .append(pedido.getTotal().toPlainString())
                .append("\n");

        respuesta.append("----------------------------------------\n");
    }


    //**********************************************************************
    // METODO AGREGAR INFORMACION DEL DETALLE
    //**********************************************************************

    // Permite presentar la informacion de un producto asociado a un pedido o una venta.
        // Agrega la informacion del producto a la cadena de texto recibida como parametro,
            // para posteriormente mostrarla al usuario en la interfaz web.
    /** Busca un producto por código en una lista ya obtenida del catálogo. */
    private static Producto buscarEnLista(ListaEnlazada<Producto> productos, String codigo) {
        for (int i = 0; i < productos.tamaño(); i++) {
            Producto producto = productos.obtener(i);
            if (producto.getCodigo().equals(codigo)) {
                return producto;
            }
        }
        return null;
    }

    private void agregarInformacionDetalle(
            StringBuilder respuesta, DetallePedido detalle) {

        // Clase DetallePedido, metodo getCodigoProducto().
            // Obtiene el codigo del producto.
        String codigo = detalle.getCodigoProducto();

        // Clase ArbolAVL, metodo buscar(String codigo).
            // Recupera el nombre del producto cuando se encuentra en el catalogo actual.
        Producto producto = catalogo.buscar(codigo);
        if (producto == null) {
            // Producto de otra sede: se toma del catálogo global.
            producto = inventarioGlobal.consultarProducto(codigo);
        }

        respuesta.append("  Codigo: ")
                .append(codigo)
                .append("\n");

        // Verifica que el producto exista en el catalogo.
        if (producto != null) {

            // Clase Producto, metodo getNombre().
            respuesta.append("  Nombre: ")
                    .append(producto.getNombre())
                    .append("\n");
        }

        // Clase DetallePedido, metodo getCantidad().
            // Incorpora la cantidad de unidades solicitadas.
        respuesta.append("  Cantidad: ")
                .append(detalle.getCantidad())
                .append("\n");

        // Clase DetallePedido, metodo getPrecioUnitario().
            // consultar el precio que tenía el producto al momento de registrar el pedido,
                // no el precio actual del catalogo (este puede haber cambiado tras pedirlo).
        respuesta.append("  Precio unitario (CRC): ")
                .append(detalle.getPrecioUnitario().toPlainString())
                .append("\n");

        // Clase DetallePedido, metodo getSubtotal().
        // Incorpora el subtotal correspondiente al producto.
        respuesta.append("  Subtotal (CRC): ")
                .append(detalle.getSubtotal().toPlainString())
                .append("\n");
    }


    //**********************************************************************
    // METODO CONSULTAR HISTORIAL DE VENTAS
    //**********************************************************************

    // Permite consultar las ventas realizadas en la sede local,
        // incluyendo los pedidos entregados, productos vendidos,
            // cantidades, precios, fechas y montos totales.
    public String consultarHistorialVentas() {

        // Permite construir una cadena de texto,
        // que se utilizará para formar la respuesta.
        StringBuilder respuesta = new StringBuilder();

        respuesta.append("HISTORIAL DE VENTAS\n");
        respuesta.append("----------------------------------------\n");

        // Sincroniza la consulta con el gestor que almacena
        // originalmente los registros de ventas.
        synchronized (gestorPedidos) {

            // Clase GestorVentas, metodo getCantidadVentas().
                // Obtiene la cantidad de ventas registradas.
            int cantidad = gestorVentas.getCantidadVentas();

            respuesta.append("Cantidad de ventas: ")
                    .append(cantidad)
                    .append("\n");

            // Verifica si existen ventas registradas.
            if (cantidad == 0) {

                return respuesta.append(
                        "No existen ventas registradas.\n").toString();
            }

            // Recorre directamente los registros existentes.
            for (int i = 0; i < cantidad; i++) {

                // Clase GestorVentas, metodo obtenerVenta(int indice).
                    // Recupera una venta registrada en GestorPedidos.
                Venta venta = gestorVentas.obtenerVenta(i);

                // Clase Venta, metodo getId().
                respuesta.append("\nVenta: ")
                        .append(venta.getId())
                        .append("\n");

                // Clase Venta, metodo getIdPedido().
                respuesta.append("Pedido asociado: ")
                        .append(venta.getIdPedido())
                        .append("\n");

                // Clase Venta, metodo getCodigoSede().
                respuesta.append("Sede: ")
                        .append(venta.getCodigoSede())
                        .append("\n");

                // Clase Venta, metodo getFecha().
                respuesta.append("Fecha de venta: ")
                        .append(venta.getFecha())
                        .append("\n");

                respuesta.append("Productos vendidos:\n");

                // Clase Venta, metodo getCantidadDetalles().
                // Recorre los productos vendidos.
                for (int j = 0; j < venta.getCantidadDetalles(); j++) {

                    // Clase Venta, metodo getDetalle(int indice).
                        // Obtiene el detalle del producto vendido.
                    DetallePedido detalle = venta.getDetalle(j);

                    // Clase ServicioWeb, metodo agregarInformacionDetalle().
                    agregarInformacionDetalle(respuesta, detalle);
                }

                // Clase Venta, metodo getTotal().
                // Presenta el monto total de la venta.
                respuesta.append("Monto total (CRC): ")
                        .append(venta.getTotal().toPlainString())
                        .append("\n");

                respuesta.append("----------------------------------------\n");
            }
        }

        return respuesta.toString();
    }


    //**********************************************************************
    // METODO OBTENER RUTAS
    //**********************************************************************

    // Permite consultar el recorrido programado para la proxima salida de la sede.
    public String obtenerRutas() {

        // Permite construir una cadena de texto,
        // que se utilizara para formar la respuesta.
        StringBuilder respuesta = new StringBuilder();

        respuesta.append("RUTAS DE ENTREGA PROGRAMADAS\n");
        respuesta.append("----------------------------------------\n");

        synchronized (planificador) {

            // Clase PlanificadorEntregas, metodo generarRecorrido().
            // Obtiene los recorridos calculados por el planificador.
            ListaEnlazada<Entrega> recorridos = planificador.generarRecorrido();

            // Verifica si existen recorridos programados.
            if (recorridos.estaVacia()) {

                respuesta.append("No existen recorridos programados.\n");

            } else {

                // Recorre las entregas obtenidas del planificador.
                for (int i = 0; i < recorridos.tamaño(); i++) {

                    // Clase ListaEnlazada, metodo obtener(int indice).
                    // Recupera la entrega de la posicion actual.
                    Entrega entrega = recorridos.obtener(i);

                    // Clase ServicioWeb, metodo agregarInformacionEntrega().
                    // Incorpora la informacion de la entrega.
                    agregarInformacionEntrega(respuesta, entrega);
                }
            }

            // Clase ServicioWeb, metodo agregarIncidencias().
            // Incorpora las incidencias detectadas en la planificacion.
            agregarIncidencias(respuesta);
        }

        return respuesta.toString();
    }


    //**********************************************************************
    // METODO CONSULTAR SIGUIENTE DESTINO
    //**********************************************************************

        // Permite consultar el destino de entrega que requiere
        // el menor tiempo de traslado desde la sede local,
            // considerando los pedidos pendientes de entrega.
    public String consultarSiguienteDestino() {

        StringBuilder respuesta = new StringBuilder();

        respuesta.append("SIGUIENTE DESTINO\n");
        respuesta.append("----------------------------------------\n");

        synchronized (planificador) {

            // Clase PlanificadorEntregas, metodo seleccionarSiguienteDestino().
                // Obtiene el pedido correspondiente al siguiente destino seleccionado.
            Pedido pedido = planificador.seleccionarSiguienteDestino();

            // Verifica si existe un destino alcanzable.
            if (pedido == null) {

                respuesta.append("No existe un destino disponible.\n");

            } else {

                // Clase Pedido, metodo getDestino().
                respuesta.append("Destino: ")
                        .append(pedido.getDestino())
                        .append("\n");

                // Clase Pedido, metodo getId().
                respuesta.append("Pedido asociado: ")
                        .append(pedido.getId())
                        .append("\n");
            }

            // Clase ServicioWeb, metodo agregarIncidencias().
            // Presenta los problemas detectados durante la seleccion.
            agregarIncidencias(respuesta);
        }

        return respuesta.toString();
    }


    //**********************************************************************
    // METODO AGREGAR INFORMACION DE LA ENTREGA
    //**********************************************************************

    // Permite presentar la informacion de una entrega programada,
        // incluyendo su identificador, horarios, recorrido,
            // tiempo total de traslado y pedidos asociados.
    private void agregarInformacionEntrega(
            StringBuilder respuesta, Entrega entrega) {

        // Clase Entrega, metodo getId().
        // Incorpora el id de la entrega.
        respuesta.append("\nEntrega: ")
                .append(entrega.getId())
                .append("\n");

        // Clase Entrega, metodo getHoraSalida().
            // Incorpora la hora programada de salida.
        respuesta.append("Hora de salida: ")
                .append(entrega.getHoraSalida())
                .append("\n");

        // Clase Entrega, metodo getHoraLlegada().
            // Incorpora la hora estimada de llegada.
        respuesta.append("Hora estimada de llegada: ")
                .append(entrega.getHoraLlegada())
                .append("\n");

        // Clase Entrega, metodo getTiempoTraslado().
            // Incorpora el tiempo de traslado en minutos.
        respuesta.append("Tiempo de traslado: ")
                .append(entrega.getTiempoTraslado())
                .append(" minutos\n");

        // Clase Entrega, metodo obtenerRuta().
            // Obtiene el recorrido calculado por el planificador.
        ListaEnlazada<String> ruta = entrega.obtenerRuta();

        respuesta.append("Recorrido: ");

        // Recorre los destinos que forman parte de la ruta.
        for (int i = 0; i < ruta.tamaño(); i++) {

            // Agrega un separador entre los destinos.
            if (i > 0) {

                respuesta.append(" -> ");
            }

            // Clase ListaEnlazada, metodo obtener(int indice).
                // Incorpora el destino de la posicion actual.
            respuesta.append(ruta.obtener(i));
        }

        respuesta.append("\n");

        // Clase Entrega, metodo getPedidos().
            // Obtiene los pedidos asociados al recorrido.
        ListaEnlazada<Pedido> pedidos = entrega.getPedidos();

        respuesta.append("Pedidos asociados: ")
                .append(pedidos.tamaño())
                .append("\n");

        // Recorre los pedidos asociados a la entrega.
        for (int i = 0; i < pedidos.tamaño(); i++) {

            // Clase ListaEnlazada, metodo obtener(int indice).
                // Obtiene el pedido de la posicion actual.
            Pedido pedido = pedidos.obtener(i);

            // Clase Pedido, metodos getId(), getDestino() y getEstado().
                // Incorpora la informacion del pedido a la respuesta.
            respuesta.append("  Pedido: ")
                    .append(pedido.getId())
                    .append(" | Destino: ")
                    .append(pedido.getDestino())
                    .append(" | Estado: ")
                    .append(pedido.getEstado())
                    .append("\n");
        }

        respuesta.append("----------------------------------------\n");
    }


    //**********************************************************************
    // METODO AGREGAR INCIDENCIAS
    //**********************************************************************

    // Permite presentar los problemas identificados
        // por el planificador durante la ultima operacion.
    private void agregarIncidencias(StringBuilder respuesta) {

        // Clase PlanificadorEntregas, metodo obtenerIncidencias().
            // Obtiene la lista de problemas identificados durante la ejecucion de las rutas de entrega.
        ListaEnlazada<String> incidencias =
                planificador.obtenerIncidencias();

        // Finaliza el metodo cuando no existen incidencias.
        if (incidencias.estaVacia()) {

            return;
        }

        respuesta.append("\nINCIDENCIAS\n");
        respuesta.append("----------------------------------------\n");

        // Recorre las incidencias obtenidas.
        for (int i = 0; i < incidencias.tamaño(); i++) {

            // Clase ListaEnlazada, metodo obtener(int indice).
                // Se agrega la descripcion de la incidencia.
            respuesta.append(incidencias.obtener(i))
                    .append("\n");
        }
    }


    //**********************************************************************
    // METODO EJECUTAR ENTREGA
    //**********************************************************************

    // Permite solicitar la ejecucion de una ruta de entrega mediante su id,
    // considerando los horarios de salida establecidos para la distribucion de los pedidos.
    public synchronized String ejecutarEntrega(String idEntrega) {

        // Se verifica que el identificador recibido sea valido.
        if (idEntrega == null || idEntrega.isBlank()) {

            return "ERROR: El id de la entrega no es valido";
        }

        // Elimina espacios innecesarios del identificador.
        idEntrega = idEntrega.trim();

         // Controla el acceso simultaneo a las operaciones de la clase PlanificadorEntregas,
            // evitando que se consulten o ejecuten las rutas de entrega al mismo tiempo
        synchronized (planificador) {

            // Clase PlanificadorEntregas, metodo generarRecorrido().
                // Consulta el recorrido programado.
            ListaEnlazada<Entrega> recorridos = planificador.generarRecorrido();

            // Almacena la referencia de la entrega solicitada.
            Entrega entregaSeleccionada = null;

            // Busca la entrega mediante su identificador.
            for (int i = 0; i < recorridos.tamaño(); i++) {

                // Clase ListaEnlazada, metodo obtener(int indice).
                Entrega entrega = recorridos.obtener(i);

                // Clase Entrega, metodo getId().
                // Compara el identificador de la entrega con el identificador solicitado.
                if (entrega.getId().equals(idEntrega)) {

                    entregaSeleccionada = entrega;

                    break;
                }
            }

            // Modo demo: el id lleva el minuto actual y cambia con el reloj.
                // Si el minuto cambió mientras se escribía, se acepta el
                    // recorrido pendiente de esta misma sede.
            if (entregaSeleccionada == null && planificador.isSalidaInmediata()
                    && !recorridos.estaVacia()
                    && idEntrega.startsWith("ENT-" + sedeLocal.getCodigo() + "-")) {

                entregaSeleccionada = recorridos.obtener(0);
            }

            // Se valida que exista una entrega con ese id.
            if (entregaSeleccionada == null) {

                return "ERROR: La entrega solicitada "
                        + "no se encuentra programada";
            }

            // Clase Entrega, metodo getPedidos().
                // Recupera los pedidos del recorrido seleccionado.
            ListaEnlazada<Pedido> pedidos =
                    entregaSeleccionada.getPedidos();

            // Clase PlanificadorEntregas, metodo ejecutarEntregas().
                // Solicita la ejecucion del recorrido.
                    // El planificador controla los horarios de salida,
                        // las reservas y el registro de las ventas.
            planificador.ejecutarEntregas();

            // Contador de los pedidos que aparecen como entregados.
            int entregados = 0;

            // Recorre los pedidos asociados al recorrido.
            for (int i = 0; i < pedidos.tamaño(); i++) {

                // Clase ListaEnlazada, metodo obtener(int indice).
                Pedido pedido = pedidos.obtener(i);

                // Clase Pedido, metodo getEstado().
                    // Verifica el estado del pedido despues de la solicitud.
                if (pedido.getEstado() == EstadoPedido.ENTREGADO) {

                    entregados++;
                }
            }

            // Construye la respuesta de la operacion.
            StringBuilder respuesta = new StringBuilder();

            respuesta.append("RESULTADO DE LA ENTREGA\n");
            respuesta.append("----------------------------------------\n");

            respuesta.append("Entrega solicitada: ")
                    .append(idEntrega)
                    .append("\n");

            respuesta.append("Pedidos programados: ")
                    .append(pedidos.tamaño())
                    .append("\n");

            respuesta.append("Pedidos en estado entregado: ")
                    .append(entregados)
                    .append("\n");

            // No se confirma una entrega cuando ninguno de sus pedidos aparece como entregado.
            if (entregados == 0) {

                respuesta.append("No se registraron pedidos entregados.\n");

                respuesta.append("Verifique el horario y las incidencias.\n");

            } else if (entregados == pedidos.tamaño()) {

                respuesta.append("Todos los pedidos consultados están entregados.\n");

            } else {

                respuesta.append("Existen pedidos que no fueron entregados.\n");
            }

            // Verifica que todos los pedidos del recorrido hayan sido entregados.
            if (entregados > 0 && entregados == pedidos.tamaño()) {

                // Clase EstadisticasVentas, metodo registrarEntrega(Entrega entrega).
                 // Registra la entrega y su tiempo de traslado programado
                    // para calcular el rendimiento de los pedidos.
                boolean registrada =
                        estadisticasVentas.registrarEntrega(entregaSeleccionada);

                // Verifica que la entrega haya sido registrada correctamente.
                if (registrada) {

                    respuesta.append(
                            "Entrega registrada correctamente en las estadisticas.\n");

                } else {

                    respuesta.append(
                            "ADVERTENCIA: No fue posible registrar la entrega "
                                    + "en las estadisticas.\n");
                }

            } else {

                // Informa que no se registra el recorrido completo
                // cuando existen pedidos que no fueron entregados.
                respuesta.append(
                        "No se registro el recorrido completo en las estadisticas.\n");
            }

            // Clase ServicioWeb, metodo agregarIncidencias().
            // Presenta las incidencias disponibles.
            agregarIncidencias(respuesta);

            return respuesta.toString();
        }
    }


    /**
     * Invocado periódicamente por la aplicación. No fuerza ejecuciones fuera
     * de las horas de salida y reutiliza la misma operación que registra
     * ventas, entregas y tiempos en las estadísticas de la sede.
     */
    public synchronized void ejecutarSalidaAutomatica() {
        synchronized (planificador) {
            if (!planificador.esMinutoDeSalida()) {
                return;
            }
            ListaEnlazada<Entrega> recorridos = planificador.generarRecorrido();
            if (recorridos.estaVacia()) {
                planificador.ejecutarEntregas();
                return;
            }
            String idEntrega = recorridos.obtener(0).getId();
            String resultado = ejecutarEntrega(idEntrega);
            if (resultado.startsWith("ERROR")) {
                System.err.println("[ConviTEC] La salida automática no se ejecutó: " + resultado);
            }
        }
    }

    //**********************************************************************
    // METODO CONSULTAR ESTADISTICAS
    //**********************************************************************

    // Permite consultar las estadisticas de ventas de la sede,
    public String consultarEstadisticas() {

        // Clase EstadisticasVentas, metodo generarReporte().
        // Recupera el reporte generado con la informacion existente.
        return estadisticasVentas.generarReporte();
    }
}