package convitec.web;

// Permite utilizar el arbol AVL desarrollado en el proyecto.
import convitec.estructuras.ArbolAVL;

// Permite utilizar la lista enlazada desarrollada en el proyecto.
import convitec.estructuras.ListaEnlazada;

// Permite registrar las existencias de los productos.
import convitec.inventario.ExistenciaProducto;

// Permite consultar el inventario global.
import convitec.inventario.InventarioGlobal;

// Permite utilizar la mensajeria entre sedes.
import convitec.mensajeria.GestorMensajeria;

// Permite utilizar los mensajes de sincronizacion.
import convitec.mensajeria.MensajeInventario;

// Permite crear las sedes.
import convitec.modelo.Sede;

// Permite crear los productos.
import convitec.modelo.Producto;

// Permite crear los pedidos.
import convitec.modelo.Pedido;

// Permite registrar los detalles de los pedidos.
import convitec.modelo.DetallePedido;

// Permite consultar los estados de los pedidos.
import convitec.modelo.EstadoPedido;

// Permite consultar las ventas realizadas.
import convitec.modelo.Venta;

// Permite administrar los pedidos.
import convitec.pedidos.GestorPedidos;

// Permite consultar las ventas.
import convitec.ventas.GestorVentas;

// Permite consultar las estadisticas.
import convitec.ventas.EstadisticasVentas;

// Permite utilizar el grafo de distribucion.
import convitec.rutas.GrafoDistribucion;

// Permite utilizar el planificador de entregas.
import convitec.rutas.PlanificadorEntregas;

// Permite consultar las entregas.
import convitec.rutas.Entrega;

// Permite representar los montos monetarios.
import java.math.BigDecimal;

// Permite establecer horarios controlados.
import java.time.Clock;

// Permite establecer la fecha y hora.
import java.time.LocalDateTime;

// Permite establecer la hora de salida.
import java.time.LocalTime;

// Permite utilizar la zona horaria de Costa Rica.
import java.time.ZoneId;


// Clase encargada de realizar pruebas avanzadas de ServicioWeb,
// verificando la informacion que proporciona a la interfaz web,
// mediante las clases existentes desarrolladas por el equipo.
public class PruebaServicioWebAvanzada {

    // Almacena el numero de la prueba actual.
    private static int numeroPrueba = 30;

    // Almacena la cantidad de pruebas ejecutadas.
    private static int pruebas = 0;

    // Almacena la cantidad de pruebas superadas.
    private static int pruebasSuperadas = 0;

    // Almacena la cantidad de verificaciones realizadas.
    private static int verificaciones = 0;

    // Almacena la cantidad de verificaciones correctas.
    private static int verificacionesCorrectas = 0;

    // Almacena la cantidad de errores encontrados.
    private static int errores = 0;

    // Almacena los errores existentes al iniciar una prueba.
    private static int erroresIniciales = 0;

    // Almacena los codigos de las cuatro sedes.
    private static final String[] CODIGOS_SEDES = {
            "ALA", "SJO", "LIM", "LIB"
    };

    // Almacena los nombres de las cuatro sedes.
    private static final String[] NOMBRES_SEDES = {
            "Alajuela", "San Jose", "Limon", "Liberia"
    };

    // Almacena los codigos de los productos.
    private static final String[] CODIGOS_PRODUCTOS = {
            "P001", "P002", "P003", "P004", "P005"
    };

    // Almacena los nombres de los productos.
    private static final String[] NOMBRES_PRODUCTOS = {
            "Computadora", "Teclado", "Monitor",
            "Mouse", "Impresora"
    };

    // Almacena las categorias de los productos.
    private static final String[] CATEGORIAS_PRODUCTOS = {
            "Computacion", "Accesorios", "Computacion",
            "Accesorios", "Impresion"
    };

    // Almacena los precios de los productos.
    private static final String[] PRECIOS_PRODUCTOS = {
            "200000", "20000", "100000", "10000", "90000"
    };

    // Almacena las existencias iniciales de cada sede,
    // donde cada fila corresponde a una sede
    // y cada columna corresponde a un producto.
    private static final int[][] EXISTENCIAS = {
            {20, 15, 10, 25, 5},
            {30, 40, 15, 50, 10},
            {10, 20, 30, 40, 15},
            {5, 10, 8, 15, 20}
    };

    // Almacena las cuatro sedes independientes.
    private static Sede[] sedes;

    // Almacena los catalogos de las cuatro sedes.
    private static ListaEnlazada<ArbolAVL<Producto>> catalogos;

    // Almacena los inventarios globales de las cuatro sedes.
    private static InventarioGlobal[] inventariosGlobales;

    // Almacena los gestores de mensajeria.
    private static GestorMensajeria[] mensajerias;

    // Almacena los gestores de pedidos.
    private static GestorPedidos[] gestoresPedidos;

    // Almacena los gestores de ventas.
    private static GestorVentas[] gestoresVentas;

    // Almacena las estadisticas de cada sede.
    private static EstadisticasVentas[] estadisticas;

    // Almacena los planificadores de entregas.
    private static PlanificadorEntregas[] planificadores;

    // Almacena las cuatro instancias de ServicioWeb.
    private static ServicioWeb[] serviciosWeb;

    // Almacena el grafo de distribucion.
    private static GrafoDistribucion grafo;


    //**********************************************************************
    // METODO PRINCIPAL
    //**********************************************************************

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("PRUEBAS AVANZADAS DE SERVICIO WEB");
        System.out.println("========================================");

        prueba31();
        prueba32();
        prueba33();
        prueba34();
        prueba35();

        prueba36();
        prueba37();
        prueba38();
        prueba39();
        prueba40();

        prueba41();
        prueba42();
        prueba43();
        prueba44();
        prueba45();

        prueba46();
        prueba47();
        prueba48();
        prueba49();
        prueba50();
        prueba51();

        mostrarResumen();

        if (errores > 0) {

            throw new AssertionError(
                    "Se encontraron funcionalidades que requieren revision");
        }
    }


    //**********************************************************************
    // METODO PREPARAR DATOS
    //**********************************************************************

    // Crea cuatro instancias independientes de ServicioWeb,
    // utilizando las clases existentes del proyecto.
    private static void prepararDatos(int hora, int minuto) {

        sedes = new Sede[4];

        catalogos = new ListaEnlazada<>();

        inventariosGlobales = new InventarioGlobal[4];

        mensajerias = new GestorMensajeria[4];

        gestoresPedidos = new GestorPedidos[4];

        gestoresVentas = new GestorVentas[4];

        estadisticas = new EstadisticasVentas[4];

        planificadores = new PlanificadorEntregas[4];

        serviciosWeb = new ServicioWeb[4];

        prepararGrafo();

        // Establece una fecha y hora controlada.
        ZoneId zona = ZoneId.of("America/Costa_Rica");

        LocalDateTime fechaHora = LocalDateTime.of(
                2026, 11, 28, hora, minuto);

        Clock reloj = Clock.fixed(
                fechaHora.atZone(zona).toInstant(), zona);

        // Crea los objetos independientes de cada sede.
        for (int i = 0; i < sedes.length; i++) {

            // Clase Sede, constructor.
            sedes[i] = new Sede(
                    CODIGOS_SEDES[i], NOMBRES_SEDES[i]);

            // Clase ArbolAVL, constructor.
            ArbolAVL<Producto> catalogo = new ArbolAVL<>();

            // Registra los cinco productos de cada sede.
            for (int j = 0; j < CODIGOS_PRODUCTOS.length; j++) {

                Producto producto = new Producto(
                        CODIGOS_PRODUCTOS[j],
                        NOMBRES_PRODUCTOS[j],
                        "Descripcion de " + NOMBRES_PRODUCTOS[j],
                        CATEGORIAS_PRODUCTOS[j],
                        new BigDecimal(PRECIOS_PRODUCTOS[j]));

                // Clase ArbolAVL, metodo insertar().
                catalogo.insertar(producto);

                ExistenciaProducto existencia =
                        new ExistenciaProducto(
                                CODIGOS_PRODUCTOS[j],
                                EXISTENCIAS[i][j]);

                // Clase Inventario, metodo registrarProducto().
                sedes[i].getInventario()
                        .registrarProducto(existencia);
            }

            // Clase ListaEnlazada, metodo agregar().
            catalogos.agregar(catalogo);

            // Clase GestorMensajeria, constructor.
            mensajerias[i] = new GestorMensajeria(
                    CODIGOS_SEDES[i]);

            // Clase InventarioGlobal, constructor.
            inventariosGlobales[i] = new InventarioGlobal(
                    sedes[i], mensajerias[i]);

            // Clase GestorPedidos, constructor.
            gestoresPedidos[i] = new GestorPedidos(sedes[i]);

            // Clase GestorVentas, constructor.
            gestoresVentas[i] = new GestorVentas(
                    gestoresPedidos[i]);

            // Clase EstadisticasVentas, constructor.
            estadisticas[i] = new EstadisticasVentas(
                    gestoresVentas[i],
                    catalogo,
                    gestoresPedidos[i]);

            // Clase PlanificadorEntregas, constructor.
            planificadores[i] = new PlanificadorEntregas(
                    grafo,
                    gestoresPedidos[i],
                    NOMBRES_SEDES[i],
                    reloj);

            // Clase ServicioWeb, constructor.
            serviciosWeb[i] = new ServicioWeb(
                    sedes[i],
                    catalogo,
                    inventariosGlobales[i],
                    gestoresPedidos[i],
                    gestoresVentas[i],
                    estadisticas[i],
                    planificadores[i]);
        }

        // Registra las replicas de las otras sedes.
        for (int i = 0; i < sedes.length; i++) {

            for (int j = 0; j < sedes.length; j++) {

                if (i != j) {

                    inventariosGlobales[i].registrarSede(
                            new Sede(
                                    CODIGOS_SEDES[j],
                                    NOMBRES_SEDES[j]));

                    // Registra la disponibilidad remota inicial.
                    for (int k = 0;
                         k < CODIGOS_PRODUCTOS.length; k++) {

                        sincronizarProducto(
                                i,
                                j,
                                CODIGOS_PRODUCTOS[k],
                                EXISTENCIAS[j][k]);
                    }
                }
            }
        }
    }


    //**********************************************************************
    // METODO SINCRONIZAR PRODUCTO
    //**********************************************************************

    // Procesa localmente un mensaje de sincronizacion,
    // utilizando las clases reales de mensajeria,
    // sin establecer una conexion con RabbitMQ.
    private static void sincronizarProducto(
            int receptor,
            int emisor,
            String codigoProducto,
            int cantidad) {

        MensajeInventario mensaje = new MensajeInventario(
                MensajeInventario.TipoMensaje.SINCRONIZACION,
                CODIGOS_SEDES[emisor],
                CODIGOS_SEDES[receptor],
                codigoProducto,
                cantidad,
                "");

        // Clase GestorMensajeria, metodo procesarMensaje().
        mensajerias[receptor].procesarMensaje(mensaje);
    }


    //**********************************************************************
    // METODO PREPARAR GRAFO
    //**********************************************************************

    // Registra los destinos y las quince conexiones
    // correspondientes al grafo del proyecto.
    private static void prepararGrafo() {

        grafo = new GrafoDistribucion();

        String[] destinos = {
                "Liberia",
                "Canas",
                "Puntarenas",
                "Orotina",
                "Alajuela",
                "San Jose",
                "Heredia",
                "Cartago",
                "Paraiso",
                "Turrialba",
                "Guapiles",
                "Siquirres",
                "Limon"
        };

        for (int i = 0; i < destinos.length; i++) {

            grafo.agregarVertice(destinos[i]);
        }

        conectar("Liberia", "Canas", 65);

        conectar("Puntarenas", "Orotina", 45);

        conectar("Puntarenas", "Alajuela", 80);

        conectar("Orotina", "Alajuela", 55);

        conectar("Alajuela", "San Jose", 35);

        conectar("Alajuela", "Heredia", 20);

        conectar("San Jose", "Heredia", 20);

        conectar("San Jose", "Cartago", 45);

        conectar("Cartago", "Paraiso", 15);

        conectar("Paraiso", "Turrialba", 45);

        conectar("San Jose", "Guapiles", 70);

        conectar("Guapiles", "Siquirres", 55);

        conectar("Siquirres", "Limon", 65);

        conectar("Turrialba", "Limon", 75);

        conectar("Guapiles", "Turrialba", 80);
    }


    //**********************************************************************
    // METODO CONECTAR
    //**********************************************************************

    // Registra una conexion utilizando el grafo existente.
    private static void conectar(
            String origen, String destino, int tiempo) {

        int indiceOrigen = grafo.buscarIndiceVertice(origen);

        int indiceDestino = grafo.buscarIndiceVertice(destino);

        // Clase GrafoDistribucion, metodo agregarConexion().
        grafo.agregarConexion(
                indiceOrigen, indiceDestino, tiempo);
    }


    //**********************************************************************
    // METODO CREAR PEDIDO
    //**********************************************************************

    // Crea un pedido utilizando los precios del catalogo
    // correspondiente a la sede indicada.
    private static Pedido crearPedido(
            int sede,
            String id,
            String destino,
            String codigoProducto,
            int cantidad) {

        Pedido pedido = new Pedido(id, destino);

        // Clase ListaEnlazada, metodo obtener().
        ArbolAVL<Producto> catalogo = catalogos.obtener(sede);

        // Clase ArbolAVL, metodo buscar().
        Producto producto = catalogo.buscar(codigoProducto);

        pedido.agregarDetalle(new DetallePedido(
                codigoProducto,
                cantidad,
                producto.getPrecio()));

        return pedido;
    }


    //**********************************************************************
    // METODO AGREGAR DETALLE
    //**********************************************************************

    // Agrega otro producto a un pedido existente.
    private static void agregarDetalle(
            int sede,
            Pedido pedido,
            String codigoProducto,
            int cantidad) {

        Producto producto = catalogos.obtener(sede)
                .buscar(codigoProducto);

        pedido.agregarDetalle(new DetallePedido(
                codigoProducto,
                cantidad,
                producto.getPrecio()));
    }


    //**********************************************************************
    // METODO INICIAR PRUEBA
    //**********************************************************************

    private static void iniciarPrueba(String titulo) {

        numeroPrueba++;
        pruebas++;
        erroresIniciales = errores;

        System.out.println();
        System.out.println("========================================");
        System.out.println("PRUEBA " + numeroPrueba);
        System.out.println(titulo);
        System.out.println("========================================");
    }


    //**********************************************************************
    // METODO MOSTRAR RESPUESTA
    //**********************************************************************

    // Presenta la informacion proporcionada por ServicioWeb.
    private static void mostrarRespuesta(
            String titulo, String respuesta) {

        System.out.println();
        System.out.println("----------------------------------------");
        System.out.println(titulo);
        System.out.println("----------------------------------------");
        System.out.println(respuesta);
    }


    //**********************************************************************
    // METODO VERIFICAR
    //**********************************************************************

    // Compara el resultado esperado con el resultado obtenido.
    private static void verificar(
            String descripcion,
            Object esperado,
            Object obtenido) {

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

    // Comprueba que la respuesta de ServicioWeb
    // contenga la informacion esperada.
    private static void verificarContenido(
            String descripcion,
            String esperado,
            String respuesta) {

        boolean encontrado = respuesta != null
                && respuesta.contains(esperado);

        verificar(
                descripcion + " [" + esperado + "]",
                true,
                encontrado);
    }


    //**********************************************************************
    // METODO VERIFICAR AUSENCIA
    //**********************************************************************

    // Comprueba que ServicioWeb no muestre informacion
    // que no corresponde a la consulta realizada.
    private static void verificarAusencia(
            String descripcion,
            String contenido,
            String respuesta) {

        boolean ausente = respuesta != null
                && !respuesta.contains(contenido);

        verificar(
                descripcion + " [" + contenido + "]",
                true,
                ausente);
    }


    //**********************************************************************
    // METODO OBTENER BLOQUE
    //**********************************************************************

    // Recupera el bloque de informacion de un producto o pedido,
    // evitando comparar datos pertenecientes a otros registros.
    private static String obtenerBloque(
            String respuesta,
            String encabezado) {

        if (respuesta == null) {

            return "";
        }

        int inicio = respuesta.indexOf(encabezado + "\n");

        if (inicio == -1) {

            return "";
        }

        int fin = respuesta.indexOf(
                "----------------------------------------",
                inicio);

        if (fin == -1) {

            fin = respuesta.length();
        }

        return respuesta.substring(inicio, fin);
    }


    //**********************************************************************
    // METODO OBTENER SECCION
    //**********************************************************************

    // Recupera una seccion especifica del reporte de estadisticas.
    private static String obtenerSeccion(
            String respuesta,
            String inicioSeccion,
            String finSeccion) {

        if (respuesta == null) {

            return "";
        }

        int inicio = respuesta.indexOf(inicioSeccion);

        if (inicio == -1) {

            return "";
        }

        int fin = respuesta.length();

        if (finSeccion != null) {

            int posicion = respuesta.indexOf(
                    finSeccion,
                    inicio + inicioSeccion.length());

            if (posicion != -1) {

                fin = posicion;
            }
        }

        return respuesta.substring(inicio, fin);
    }


    //**********************************************************************
    // METODO VERIFICAR CAMPO NUMERICO
    //**********************************************************************

    // Comprueba un campo numerico completo,
    // evitando aceptar cantidades que solamente
    // contienen una parte del valor esperado.
    private static void verificarCampo(
            String descripcion,
            String campo,
            int esperado,
            String respuesta) {

        String textoEsperado = campo + esperado + "\n";

        verificarContenido(
                descripcion,
                textoEsperado,
                respuesta);
    }


    //**********************************************************************
    // METODO VERIFICAR PRODUCTO
    //**********************************************************************

    // Comprueba las cantidades y los datos de un producto
    // dentro de su propio bloque de informacion.
    private static void verificarProducto(
            String respuesta,
            int producto,
            int total,
            int reservadas,
            int disponibles) {

        String codigo = CODIGOS_PRODUCTOS[producto];

        String bloque = obtenerBloque(
                respuesta, "Codigo: " + codigo);

        verificar(
                "Existencia del bloque " + codigo,
                true,
                !bloque.isEmpty());

        verificarContenido(
                codigo + " nombre",
                "Nombre: " + NOMBRES_PRODUCTOS[producto],
                bloque);

        verificarContenido(
                codigo + " categoria",
                "Categoria: " + CATEGORIAS_PRODUCTOS[producto],
                bloque);

        verificarContenido(
                codigo + " precio",
                "Precio unitario (CRC): "
                        + PRECIOS_PRODUCTOS[producto],
                bloque);

        verificarCampo(
                codigo + " cantidad total",
                "Cantidad total: ",
                total,
                bloque);

        verificarCampo(
                codigo + " cantidad reservada",
                "Cantidad reservada: ",
                reservadas,
                bloque);

        verificarCampo(
                codigo + " cantidad disponible",
                "Cantidad disponible: ",
                disponibles,
                bloque);
    }


    //**********************************************************************
    // METODO EJECUTAR RECORRIDO
    //**********************************************************************

    // Recupera el identificador de la entrega programada,
    // para solicitar su ejecucion mediante ServicioWeb.
    private static String ejecutarRecorrido(int sede) {

        ListaEnlazada<Entrega> recorridos =
                planificadores[sede].generarRecorrido();

        verificar(
                "Existencia de entrega programada",
                false,
                recorridos.estaVacia());

        if (recorridos.estaVacia()) {

            return "";
        }

        String idEntrega = recorridos.obtener(0).getId();

        return serviciosWeb[sede].ejecutarEntrega(idEntrega);
    }


    //**********************************************************************
    // METODO PREPARAR VENTA
    //**********************************************************************

    // Prepara una venta utilizando las clases existentes,
    // para comprobar posteriormente la informacion
    // que devuelve ServicioWeb en sus consultas.
    private static Pedido prepararVenta(
            int sede,
            String id,
            String destino,
            String codigoProducto,
            int cantidad) {

        Pedido pedido = crearPedido(
                sede,
                id,
                destino,
                codigoProducto,
                cantidad);

        boolean registrado =
                gestoresPedidos[sede].registrarPedido(pedido);

        verificar(
                "Preparacion del pedido " + id,
                true,
                registrado);

        if (!registrado) {

            return pedido;
        }

        boolean confirmado =
                gestoresPedidos[sede].confirmarPedido(id);

        verificar(
                "Preparacion de reserva " + id,
                true,
                confirmado);

        if (!confirmado) {

            return pedido;
        }

        boolean iniciado =
                gestoresPedidos[sede].iniciarEntrega(id);

        verificar(
                "Preparacion de entrega " + id,
                true,
                iniciado);

        if (!iniciado) {

            return pedido;
        }

        boolean completado =
                gestoresPedidos[sede].completarEntrega(
                        id, "V-" + id);

        verificar(
                "Preparacion de venta " + id,
                true,
                completado);

        return pedido;
    }


    //**********************************************************************
    // METODO REGISTRAR TIEMPO CONTROLADO
    //**********************************************************************

    // Registra un tiempo conocido para preparar las estadisticas,
    // debido a que la integracion automatica de los tiempos
    // de entrega todavia se encuentra pendiente.
    private static void registrarTiempoControlado(
            int sede,
            Pedido pedido,
            int tiempo) {

        ListaEnlazada<String> ruta = new ListaEnlazada<>();

        ruta.agregar(NOMBRES_SEDES[sede]);

        if (!NOMBRES_SEDES[sede].equals(pedido.getDestino())) {

            ruta.agregar(pedido.getDestino());
        }

        Entrega entrega = new Entrega(
                "ENT-" + pedido.getId(),
                ruta,
                LocalTime.of(11, 0),
                tiempo);

        entrega.agregarPedido(pedido);

        boolean registrado =
                estadisticas[sede].registrarEntrega(entrega);

        verificar(
                "Preparacion del tiempo de " + pedido.getId(),
                true,
                registrado);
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
    // PRUEBA 31 - INFORMACION DETALLADA DEL INVENTARIO
    //**********************************************************************

    private static void prueba31() {

        iniciarPrueba(
                "INFORMACION DETALLADA DEL INVENTARIO");

        prepararDatos(10, 0);

        // Prepara diferentes cantidades reservadas.
        sedes[0].getInventario().reservarProducto("P001", 8);

        sedes[0].getInventario().reservarProducto("P002", 5);

        sedes[0].getInventario().reservarProducto("P004", 25);

        sedes[0].getInventario().reservarProducto("P005", 2);

        // Clase ServicioWeb, metodo consultarInventario().
        String respuesta = serviciosWeb[0].consultarInventario();

        mostrarRespuesta("INVENTARIO DE ALAJUELA", respuesta);

        verificarContenido(
                "Sede consultada",
                "Sede: Alajuela",
                respuesta);

        verificarProducto(respuesta, 0, 20, 8, 12);

        verificarProducto(respuesta, 1, 15, 5, 10);

        verificarProducto(respuesta, 2, 10, 0, 10);

        verificarProducto(respuesta, 3, 25, 25, 0);

        verificarProducto(respuesta, 4, 5, 2, 3);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 32 - PRODUCTOS AGOTADOS Y RESERVADOS
    //**********************************************************************

    private static void prueba32() {

        iniciarPrueba(
                "PRODUCTOS AGOTADOS Y COMPLETAMENTE RESERVADOS");

        prepararDatos(11, 0);

        // Prepara una venta de todas las impresoras.
        prepararVenta(
                0, "AGO-001", "Heredia", "P005", 5);

        // Reserva todos los mouse sin realizar su venta.
        sedes[0].getInventario().reservarProducto("P004", 25);

        String respuesta = serviciosWeb[0].consultarInventario();

        mostrarRespuesta(
                "PRODUCTOS SIN DISPONIBILIDAD", respuesta);

        // La impresora no tiene existencias.
        verificarProducto(respuesta, 4, 0, 0, 0);

        // El mouse tiene existencias completamente reservadas.
        verificarProducto(respuesta, 3, 25, 25, 0);

        // Los demas productos conservan sus existencias.
        verificarProducto(respuesta, 0, 20, 0, 20);

        verificarProducto(respuesta, 1, 15, 0, 15);

        verificarProducto(respuesta, 2, 10, 0, 10);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 33 - INDEPENDENCIA DE INVENTARIOS
    //**********************************************************************

    private static void prueba33() {

        iniciarPrueba(
                "INDEPENDENCIA DE INVENTARIOS DE CUATRO SEDES");

        prepararDatos(10, 0);

        // Registra un producto exclusivo de cada sede,
        // para comprobar que no aparezca en las demas.
        for (int i = 0; i < sedes.length; i++) {

            String codigo = "EXC-" + CODIGOS_SEDES[i];

            Producto producto = new Producto(
                    codigo,
                    "Producto exclusivo " + CODIGOS_SEDES[i],
                    "Producto de prueba",
                    "Oficina",
                    new BigDecimal("5000"));

            catalogos.obtener(i).insertar(producto);

            sedes[i].getInventario().registrarProducto(
                    new ExistenciaProducto(codigo, 10 + i));
        }

        for (int i = 0; i < serviciosWeb.length; i++) {

            String respuesta =
                    serviciosWeb[i].consultarInventario();

            mostrarRespuesta(
                    "INVENTARIO DE " + NOMBRES_SEDES[i],
                    respuesta);

            verificarContenido(
                    "Nombre de la sede consultada",
                    "Sede: " + NOMBRES_SEDES[i],
                    respuesta);

            for (int j = 0; j < CODIGOS_PRODUCTOS.length; j++) {

                verificarProducto(
                        respuesta,
                        j,
                        EXISTENCIAS[i][j],
                        0,
                        EXISTENCIAS[i][j]);
            }

            verificarContenido(
                    "Producto exclusivo de la sede",
                    "Codigo: EXC-" + CODIGOS_SEDES[i],
                    respuesta);

            for (int j = 0; j < sedes.length; j++) {

                if (i != j) {

                    verificarAusencia(
                            "Producto exclusivo de otra sede",
                            "Codigo: EXC-" + CODIGOS_SEDES[j],
                            respuesta);

                    verificarAusencia(
                            "Encabezado de otra sede",
                            "Sede: " + NOMBRES_SEDES[j],
                            respuesta);
                }
            }
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 34 - DISPONIBILIDAD LOCAL Y GLOBAL
    //**********************************************************************

    private static void prueba34() {

        iniciarPrueba(
                "DISPONIBILIDAD LOCAL Y GLOBAL POR PRODUCTO");

        prepararDatos(10, 0);

        // Totales esperados de las cuatro sedes.
        int[] totalesGlobales = {
                65, 85, 63, 130, 50
        };

        for (int i = 0; i < serviciosWeb.length; i++) {

            String respuesta =
                    serviciosWeb[i].consultarCatalogoGlobal();

            mostrarRespuesta(
                    "CATALOGO GLOBAL DESDE " + NOMBRES_SEDES[i],
                    respuesta);

            verificarContenido(
                    "Encabezado del catalogo",
                    "CATALOGO GLOBAL DE PRODUCTOS",
                    respuesta);

            for (int j = 0; j < CODIGOS_PRODUCTOS.length; j++) {

                String bloque = obtenerBloque(
                        respuesta,
                        "Codigo: " + CODIGOS_PRODUCTOS[j]);

                verificarContenido(
                        "Nombre del producto",
                        NOMBRES_PRODUCTOS[j],
                        bloque);

                verificarCampo(
                        "Disponibilidad local "
                                + CODIGOS_PRODUCTOS[j],
                        "Disponibles en sede local: ",
                        EXISTENCIAS[i][j],
                        bloque);

                verificarCampo(
                        "Disponibilidad global "
                                + CODIGOS_PRODUCTOS[j],
                        "Disponibles globalmente: ",
                        totalesGlobales[j],
                        bloque);
            }
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 35 - ACTUALIZACION CON RESERVAS EXISTENTES
    //**********************************************************************

    private static void prueba35() {

        iniciarPrueba(
                "ACTUALIZACION DEL INVENTARIO CON RESERVAS");

        prepararDatos(10, 0);

        sedes[0].getInventario().reservarProducto("P001", 8);

        String antes = serviciosWeb[0].consultarInventario();

        mostrarRespuesta("INVENTARIO ANTES", antes);

        verificarProducto(antes, 0, 20, 8, 12);

        String resultado =
                serviciosWeb[0].agregarUnidades("P001", 10);

        mostrarRespuesta("RESPUESTA DEL INGRESO", resultado);

        verificarContenido(
                "Cantidad agregada",
                "UNIDADES AGREGADAS: 10",
                resultado);

        verificarContenido(
                "Producto actualizado",
                "Producto: P001",
                resultado);

        String despues = serviciosWeb[0].consultarInventario();

        mostrarRespuesta("INVENTARIO DESPUES", despues);

        verificarProducto(despues, 0, 30, 8, 22);

        verificarProducto(despues, 1, 15, 0, 15);

        // Consulta el inventario de otra sede.
        String otraSede = serviciosWeb[1].consultarInventario();

        mostrarRespuesta("INVENTARIO DE SAN JOSE", otraSede);

        verificarProducto(otraSede, 0, 30, 0, 30);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 36 - PEDIDO CON CINCO PRODUCTOS
    //**********************************************************************

    private static void prueba36() {

        iniciarPrueba(
                "REGISTRO DE UN PEDIDO CON CINCO PRODUCTOS");

        prepararDatos(10, 0);

        Pedido pedido = crearPedido(
                0, "MULTI-001", "Cartago", "P001", 2);

        agregarDetalle(0, pedido, "P002", 3);

        agregarDetalle(0, pedido, "P003", 2);

        agregarDetalle(0, pedido, "P004", 5);

        agregarDetalle(0, pedido, "P005", 1);

        String respuesta = serviciosWeb[0].registrarPedido(pedido);

        mostrarRespuesta("RESPUESTA DEL PEDIDO", respuesta);

        verificarContenido(
                "Confirmacion del pedido",
                "PEDIDO CONFIRMADO: MULTI-001",
                respuesta);

        verificarContenido(
                "Destino del pedido",
                "Destino: Cartago",
                respuesta);

        // 400000 + 60000 + 200000 + 50000 + 90000.
        verificarContenido(
                "Monto total del pedido",
                "Monto total (CRC): 800000",
                respuesta);

        String historial =
                serviciosWeb[0].consultarHistorialPedidos();

        mostrarRespuesta("HISTORIAL DE PEDIDOS", historial);

        String bloque = obtenerBloque(
                historial, "Pedido: MULTI-001");

        for (int i = 0; i < CODIGOS_PRODUCTOS.length; i++) {

            verificarContenido(
                    "Producto incluido en el pedido",
                    CODIGOS_PRODUCTOS[i],
                    bloque);
        }

        verificarContenido(
                "Estado del pedido",
                "Estado: CONFIRMADO",
                bloque);

        String inventario =
                serviciosWeb[0].consultarInventario();

        verificarProducto(inventario, 0, 20, 2, 18);

        verificarProducto(inventario, 1, 15, 3, 12);

        verificarProducto(inventario, 2, 10, 2, 8);

        verificarProducto(inventario, 3, 25, 5, 20);

        verificarProducto(inventario, 4, 5, 1, 4);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 37 - RESPUESTAS DE PEDIDOS CONSECUTIVOS
    //**********************************************************************

    private static void prueba37() {

        iniciarPrueba(
                "RESPUESTAS DE PEDIDOS ACEPTADOS Y NO CONFIRMADOS");

        prepararDatos(10, 0);

        Pedido primero = crearPedido(
                0, "SEC-001", "Heredia", "P001", 8);

        Pedido segundo = crearPedido(
                0, "SEC-002", "San Jose", "P001", 7);

        Pedido tercero = crearPedido(
                0, "SEC-003", "Cartago", "P001", 100);

        Pedido cuarto = crearPedido(
                0, "SEC-004", "Heredia", "P001", 5);

        String respuesta1 =
                serviciosWeb[0].registrarPedido(primero);

        String respuesta2 =
                serviciosWeb[0].registrarPedido(segundo);

        String respuesta3 =
                serviciosWeb[0].registrarPedido(tercero);

        String respuesta4 =
                serviciosWeb[0].registrarPedido(cuarto);

        mostrarRespuesta("PEDIDO 1", respuesta1);

        mostrarRespuesta("PEDIDO 2", respuesta2);

        mostrarRespuesta("PEDIDO 3", respuesta3);

        mostrarRespuesta("PEDIDO 4", respuesta4);

        verificarContenido(
                "Primer pedido confirmado",
                "PEDIDO CONFIRMADO: SEC-001",
                respuesta1);

        verificarContenido(
                "Segundo pedido confirmado",
                "PEDIDO CONFIRMADO: SEC-002",
                respuesta2);

        verificarAusencia(
                "Tercer pedido no confirmado",
                "PEDIDO CONFIRMADO:",
                respuesta3);

        verificarContenido(
                "Cuarto pedido confirmado",
                "PEDIDO CONFIRMADO: SEC-004",
                respuesta4);

        String inventario =
                serviciosWeb[0].consultarInventario();

        mostrarRespuesta("INVENTARIO FINAL", inventario);

        verificarProducto(inventario, 0, 20, 20, 0);

        String historial =
                serviciosWeb[0].consultarHistorialPedidos();

        String bloque = obtenerBloque(
                historial, "Pedido: SEC-003");

        // Valida el comportamiento actual de ServicioWeb.
        verificarContenido(
                "Estado informado del pedido sin existencias",
                "Estado: PENDIENTE",
                bloque);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 38 - PEDIDO HACIA UN DESTINO AISLADO
    //**********************************************************************

    private static void prueba38() {

        iniciarPrueba(
                "ADVERTENCIA DE PEDIDO HACIA UN DESTINO AISLADO");

        prepararDatos(10, 0);

        Pedido pedido = crearPedido(
                0, "AIS-001", "Liberia", "P001", 3);

        String respuesta =
                serviciosWeb[0].registrarPedido(pedido);

        mostrarRespuesta(
                "RESPUESTA DEL PEDIDO HACIA LIBERIA",
                respuesta);

        // Comprueba el comportamiento requerido por el proyecto,
        // no solamente el comportamiento actual de la clase.
        verificarAusencia(
                "El pedido inalcanzable no debe confirmarse",
                "PEDIDO CONFIRMADO:",
                respuesta);

        String mensaje = respuesta.toLowerCase();

        boolean advertencia =
                mensaje.contains("inalcanzable")
                        || mensaje.contains("no es posible")
                        || mensaje.contains("no se puede")
                        || mensaje.contains("no existe una ruta")
                        || mensaje.contains("aislado");

        verificar(
                "Advertencia de destino inalcanzable",
                true,
                advertencia);

        verificar(
                "Estado esperado del pedido",
                EstadoPedido.CANCELADO,
                pedido.getEstado());

        String inventario =
                serviciosWeb[0].consultarInventario();

        mostrarRespuesta(
                "INVENTARIO DESPUES DEL PEDIDO",
                inventario);

        verificarProducto(inventario, 0, 20, 0, 20);

        String rutas = serviciosWeb[0].obtenerRutas();

        mostrarRespuesta("RUTAS E INCIDENCIAS", rutas);

        verificarAusencia(
                "El pedido no debe formar parte de una entrega",
                "Pedido: AIS-001 | Destino:",
                rutas);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 39 - HISTORIAL CON TODOS LOS ESTADOS
    //**********************************************************************

    private static void prueba39() {

        iniciarPrueba(
                "HISTORIAL DE PEDIDOS CON TODOS LOS ESTADOS");

        prepararDatos(10, 0);

        Pedido pendiente = crearPedido(
                0, "EST-001", "Heredia", "P001", 100);

        Pedido confirmado = crearPedido(
                0, "EST-002", "San Jose", "P002", 2);

        Pedido enEntrega = crearPedido(
                0, "EST-003", "Cartago", "P003", 1);

        Pedido cancelado = crearPedido(
                0, "EST-004", "Heredia", "P004", 3);

        serviciosWeb[0].registrarPedido(pendiente);

        serviciosWeb[0].registrarPedido(confirmado);

        serviciosWeb[0].registrarPedido(enEntrega);

        serviciosWeb[0].registrarPedido(cancelado);

        gestoresPedidos[0].iniciarEntrega("EST-003");

        gestoresPedidos[0].cancelarPedido("EST-004");

        prepararVenta(
                0, "EST-005", "Heredia", "P005", 1);

        String respuesta =
                serviciosWeb[0].consultarHistorialPedidos();

        mostrarRespuesta("HISTORIAL COMPLETO", respuesta);

        String[] identificadores = {
                "EST-001", "EST-002", "EST-003",
                "EST-004", "EST-005"
        };

        String[] estados = {
                "PENDIENTE",
                "CONFIRMADO",
                "EN_ENTREGA",
                "CANCELADO",
                "ENTREGADO"
        };

        verificarCampo(
                "Cantidad de pedidos",
                "Cantidad de pedidos: ",
                5,
                respuesta);

        for (int i = 0; i < identificadores.length; i++) {

            String bloque = obtenerBloque(
                    respuesta,
                    "Pedido: " + identificadores[i]);

            verificarContenido(
                    "Estado de " + identificadores[i],
                    "Estado: " + estados[i],
                    bloque);

            verificarContenido(
                    "Fecha de registro",
                    "Fecha de registro:",
                    bloque);
        }

        String pendientes =
                serviciosWeb[0].consultarPedidosPendientes();

        mostrarRespuesta("PEDIDOS PENDIENTES", pendientes);

        verificarContenido(
                "Pedido pendiente incluido",
                "EST-001",
                pendientes);

        verificarContenido("Pedido confirmado aún no entregado", "EST-002", pendientes);
        verificarContenido("Pedido en entrega aún no entregado", "EST-003", pendientes);
        verificarAusencia("Pedido cancelado no pendiente", "EST-004", pendientes);
        verificarAusencia("Pedido entregado no pendiente", "EST-005", pendientes);

        String entregas =
                serviciosWeb[0].consultarEntregasPendientes();

        mostrarRespuesta("ENTREGAS PENDIENTES", entregas);

        verificarContenido(
                "Pedido confirmado",
                "EST-002",
                entregas);

        verificarContenido(
                "Pedido en entrega",
                "EST-003",
                entregas);

        verificarAusencia(
                "Pedido pendiente de confirmacion",
                "EST-001",
                entregas);

        verificarAusencia(
                "Pedido cancelado",
                "EST-004",
                entregas);

        verificarAusencia(
                "Pedido entregado",
                "EST-005",
                entregas);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 40 - INDEPENDENCIA DE HISTORIALES DE PEDIDOS
    //**********************************************************************

    private static void prueba40() {

        iniciarPrueba(
                "INDEPENDENCIA DE HISTORIALES DE PEDIDOS");

        prepararDatos(10, 0);

        for (int i = 0; i < sedes.length; i++) {

            for (int j = 1; j <= 3; j++) {

                Pedido pedido = crearPedido(
                        i,
                        "PED-" + CODIGOS_SEDES[i] + "-" + j,
                        NOMBRES_SEDES[i],
                        "P002",
                        j);

                serviciosWeb[i].registrarPedido(pedido);
            }
        }

        for (int i = 0; i < serviciosWeb.length; i++) {

            String respuesta =
                    serviciosWeb[i].consultarHistorialPedidos();

            mostrarRespuesta(
                    "PEDIDOS DE " + NOMBRES_SEDES[i],
                    respuesta);

            verificarCampo(
                    "Cantidad de pedidos locales",
                    "Cantidad de pedidos: ",
                    3,
                    respuesta);

            for (int j = 1; j <= 3; j++) {

                verificarContenido(
                        "Pedido local incluido",
                        "PED-" + CODIGOS_SEDES[i] + "-" + j,
                        respuesta);
            }

            for (int j = 0; j < sedes.length; j++) {

                if (i != j) {

                    verificarAusencia(
                            "Pedidos pertenecientes a otra sede",
                            "PED-" + CODIGOS_SEDES[j] + "-",
                            respuesta);
                }
            }
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 41 - RUTAS DESDE LAS CUATRO SEDES
    //**********************************************************************

    private static void prueba41() {

        iniciarPrueba(
                "CONSULTA DE RUTAS DESDE LAS CUATRO SEDES");

        prepararDatos(10, 0);

        String[] destinos = {
                "San Jose",
                "Alajuela",
                "San Jose",
                "Canas"
        };

        String[] rutasEsperadas = {
                "Alajuela -> San Jose",
                "San Jose -> Alajuela",
                "Limon -> Turrialba -> Paraiso -> Cartago -> San Jose",
                "Liberia -> Canas"
        };

        int[] tiemposEsperados = {
                35, 35, 180, 65
        };

        for (int i = 0; i < sedes.length; i++) {

            Pedido pedido = crearPedido(
                    i,
                    "RUT-" + CODIGOS_SEDES[i],
                    destinos[i],
                    "P002",
                    1);

            serviciosWeb[i].registrarPedido(pedido);

            String respuesta = serviciosWeb[i].obtenerRutas();

            mostrarRespuesta(
                    "RUTA DESDE " + NOMBRES_SEDES[i],
                    respuesta);

            verificarContenido(
                    "Recorrido esperado",
                    rutasEsperadas[i],
                    respuesta);

            verificarContenido(
                    "Tiempo de traslado",
                    "Tiempo de traslado: "
                            + tiemposEsperados[i] + " minutos",
                    respuesta);

            verificarContenido(
                    "Pedido correspondiente a la sede",
                    "RUT-" + CODIGOS_SEDES[i],
                    respuesta);

            String siguiente =
                    serviciosWeb[i].consultarSiguienteDestino();

            mostrarRespuesta("SIGUIENTE DESTINO", siguiente);

            verificarContenido(
                    "Destino seleccionado",
                    "Destino: " + destinos[i],
                    siguiente);
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 42 - RUTA CON MULTIPLES DESTINOS
    //**********************************************************************

    private static void prueba42() {

        iniciarPrueba(
                "RECORRIDO CON MULTIPLES DESTINOS");

        prepararDatos(10, 0);

        String[] destinos = {
                "Limon",
                "Cartago",
                "Heredia",
                "San Jose",
                "Turrialba"
        };

        for (int i = 0; i < destinos.length; i++) {

            Pedido pedido = crearPedido(
                    0,
                    "REC-00" + (i + 1),
                    destinos[i],
                    "P002",
                    1);

            serviciosWeb[0].registrarPedido(pedido);
        }

        String respuesta = serviciosWeb[0].obtenerRutas();

        mostrarRespuesta("RECORRIDO COMPLETO", respuesta);

        verificarContenido(
                "Orden completo del recorrido",
                "Alajuela -> Heredia -> San Jose -> Cartago"
                        + " -> Paraiso -> Turrialba -> Limon",
                respuesta);

        // 20 + 20 + 45 + 15 + 45 + 75.
        verificarContenido(
                "Tiempo total del recorrido",
                "Tiempo de traslado: 220 minutos",
                respuesta);

        verificarContenido(
                "Hora de salida",
                "Hora de salida: 11:00",
                respuesta);

        verificarContenido(
                "Hora estimada de llegada",
                "Hora estimada de llegada: 14:40",
                respuesta);

        verificarContenido(
                "Cantidad de pedidos",
                "Pedidos asociados: 5",
                respuesta);

        for (int i = 0; i < destinos.length; i++) {

            verificarContenido(
                    "Pedido y destino asociados",
                    "Pedido: REC-00" + (i + 1)
                            + " | Destino: " + destinos[i],
                    respuesta);
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 43 - CONSOLIDACION DE PEDIDOS
    //**********************************************************************

    private static void prueba43() {

        iniciarPrueba(
                "CONSOLIDACION DE DIEZ PEDIDOS");

        prepararDatos(10, 0);

        // Registra cuatro pedidos para Heredia,
        // tres para San Jose y tres para Cartago.
        for (int i = 0; i < 10; i++) {

            String destino;

            if (i < 4) {

                destino = "Heredia";

            } else if (i < 7) {

                destino = "San Jose";

            } else {

                destino = "Cartago";
            }

            Pedido pedido = crearPedido(
                    0,
                    "CON-" + (i + 1),
                    destino,
                    "P004",
                    1);

            serviciosWeb[0].registrarPedido(pedido);
        }

        String respuesta = serviciosWeb[0].obtenerRutas();

        mostrarRespuesta("RUTA CONSOLIDADA", respuesta);

        verificarContenido(
                "Recorrido consolidado",
                "Recorrido: Alajuela -> Heredia"
                        + " -> San Jose -> Cartago\n",
                respuesta);

        verificarContenido(
                "Tiempo total sin repetir destinos",
                "Tiempo de traslado: 85 minutos",
                respuesta);

        verificarContenido(
                "Cantidad de pedidos consolidados",
                "Pedidos asociados: 10",
                respuesta);

        for (int i = 0; i < 10; i++) {

            String destino;

            if (i < 4) {

                destino = "Heredia";

            } else if (i < 7) {

                destino = "San Jose";

            } else {

                destino = "Cartago";
            }

            verificarContenido(
                    "Pedido consolidado " + (i + 1),
                    "Pedido: CON-" + (i + 1)
                            + " | Destino: " + destino,
                    respuesta);
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 44 - HORARIOS DE ENTREGA
    //**********************************************************************

    private static void prueba44() {

        iniciarPrueba(
                "CONSULTA DE HORARIOS DE SALIDA Y LLEGADA");

        int[] horas = {10, 11, 11, 14, 15, 15};

        int[] minutos = {0, 0, 1, 0, 0, 1};

        String[] salidas = {
                "11:00", "11:00", "15:00",
                "15:00", "15:00", "11:00"
        };

        String[] llegadas = {
                "11:20", "11:20", "15:20",
                "15:20", "15:20", "11:20"
        };

        for (int i = 0; i < horas.length; i++) {

            prepararDatos(horas[i], minutos[i]);

            Pedido pedido = crearPedido(
                    0,
                    "HOR-" + i,
                    "Heredia",
                    "P001",
                    1);

            serviciosWeb[0].registrarPedido(pedido);

            String respuesta =
                    serviciosWeb[0].obtenerRutas();

            mostrarRespuesta(
                    "CONSULTA A LAS "
                            + horas[i] + ":" + minutos[i],
                    respuesta);

            verificarContenido(
                    "Hora de salida programada",
                    "Hora de salida: " + salidas[i],
                    respuesta);

            verificarContenido(
                    "Hora estimada de llegada",
                    "Hora estimada de llegada: " + llegadas[i],
                    respuesta);

            verificarContenido(
                    "Tiempo de traslado",
                    "Tiempo de traslado: 20 minutos",
                    respuesta);
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 45 - RESPUESTA DE EJECUCION DE ENTREGAS
    //**********************************************************************

    private static void prueba45() {

        iniciarPrueba(
                "RESPUESTA DE EJECUCION DE ENTREGAS");

        prepararDatos(11, 0);

        for (int i = 1; i <= 4; i++) {

            Pedido pedido = crearPedido(
                    0,
                    "EJE-00" + i,
                    "Heredia",
                    "P002",
                    i);

            serviciosWeb[0].registrarPedido(pedido);
        }

        String respuesta = ejecutarRecorrido(0);

        mostrarRespuesta("RESULTADO DE LA ENTREGA", respuesta);

        verificarContenido(
                "Encabezado de la ejecucion",
                "RESULTADO DE LA ENTREGA",
                respuesta);

        verificarCampo(
                "Cantidad de pedidos programados",
                "Pedidos programados: ",
                4,
                respuesta);

        verificarCampo(
                "Cantidad de pedidos entregados",
                "Pedidos en estado entregado: ",
                4,
                respuesta);

        verificarContenido(
                "Confirmacion de entrega completa",
                "Todos los pedidos consultados están entregados",
                respuesta);

        String historial =
                serviciosWeb[0].consultarHistorialPedidos();

        for (int i = 1; i <= 4; i++) {

            String bloque = obtenerBloque(
                    historial, "Pedido: EJE-00" + i);

            verificarContenido(
                    "Estado informado del pedido " + i,
                    "Estado: ENTREGADO",
                    bloque);
        }

        String pendientes =
                serviciosWeb[0].consultarEntregasPendientes();

        verificarContenido(
                "Ausencia de entregas pendientes",
                "No existen entregas pendientes",
                pendientes);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 46 - HISTORIAL DETALLADO DE VENTAS
    //**********************************************************************

    private static void prueba46() {

        iniciarPrueba(
                "INFORMACION DETALLADA DE LAS VENTAS");

        prepararDatos(11, 0);

        prepararVenta(
                0, "VEN-001", "Heredia", "P001", 2);

        prepararVenta(
                0, "VEN-002", "Cartago", "P002", 3);

        prepararVenta(
                0, "VEN-003", "San Jose", "P003", 1);

        String respuesta =
                serviciosWeb[0].consultarHistorialVentas();

        mostrarRespuesta("HISTORIAL DE VENTAS", respuesta);

        verificarCampo(
                "Cantidad de ventas",
                "Cantidad de ventas: ",
                3,
                respuesta);

        String[] ids = {
                "VEN-001", "VEN-002", "VEN-003"
        };

        int[] cantidades = {2, 3, 1};

        String[] montos = {
                "400000", "60000", "100000"
        };

        for (int i = 0; i < ids.length; i++) {

            String bloque = obtenerBloque(
                    respuesta, "Venta: V-" + ids[i]);

            verificarContenido(
                    "Pedido asociado a la venta",
                    "Pedido asociado: " + ids[i],
                    bloque);

            verificarContenido(
                    "Sede propietaria de la venta",
                    "Sede: ALA",
                    bloque);

            verificarContenido(
                    "Codigo del producto vendido",
                    "Codigo: " + CODIGOS_PRODUCTOS[i],
                    bloque);

            verificarContenido(
                    "Nombre del producto vendido",
                    "Nombre: " + NOMBRES_PRODUCTOS[i],
                    bloque);

            verificarCampo(
                    "Cantidad vendida",
                    "Cantidad: ",
                    cantidades[i],
                    bloque);

            verificarContenido(
                    "Precio unitario",
                    "Precio unitario (CRC): "
                            + PRECIOS_PRODUCTOS[i],
                    bloque);

            verificarContenido(
                    "Subtotal",
                    "Subtotal (CRC): " + montos[i],
                    bloque);

            verificarContenido(
                    "Monto total",
                    "Monto total (CRC): " + montos[i],
                    bloque);

            Venta venta = gestoresVentas[0].buscarVenta(
                    "V-" + ids[i]);

            verificar(
                    "Existencia de la venta preparada",
                    true,
                    venta != null);

            if (venta != null) {

                verificarContenido(
                        "Fecha de venta informada",
                        "Fecha de venta: " + venta.getFecha(),
                        bloque);
            }
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 47 - INDEPENDENCIA DE HISTORIALES DE VENTAS
    //**********************************************************************

    private static void prueba47() {

        iniciarPrueba(
                "INDEPENDENCIA DE HISTORIALES DE VENTAS");

        prepararDatos(11, 0);

        // Prepara una cantidad diferente de ventas por sede.
        for (int i = 0; i < sedes.length; i++) {

            for (int j = 1; j <= i + 1; j++) {

                prepararVenta(
                        i,
                        "VTA-" + CODIGOS_SEDES[i] + "-" + j,
                        NOMBRES_SEDES[i],
                        "P004",
                        j);
            }
        }

        for (int i = 0; i < serviciosWeb.length; i++) {

            String respuesta =
                    serviciosWeb[i].consultarHistorialVentas();

            mostrarRespuesta(
                    "VENTAS DE " + NOMBRES_SEDES[i],
                    respuesta);

            verificarCampo(
                    "Cantidad de ventas locales",
                    "Cantidad de ventas: ",
                    i + 1,
                    respuesta);

            for (int j = 1; j <= i + 1; j++) {

                verificarContenido(
                        "Venta local incluida",
                        "Pedido asociado: VTA-"
                                + CODIGOS_SEDES[i] + "-" + j,
                        respuesta);
            }

            for (int j = 0; j < sedes.length; j++) {

                if (i != j) {

                    verificarAusencia(
                            "Ventas pertenecientes a otra sede",
                            "VTA-" + CODIGOS_SEDES[j] + "-",
                            respuesta);
                }
            }
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 48 - PRODUCTOS ESTRELLA POR SEDE
    //**********************************************************************

    private static void prueba48() {

        iniciarPrueba(
                "PRODUCTOS ESTRELLA POR SEDE CON EMPATES");

        prepararDatos(11, 0);

        // ALAJUELA:
        // Computadora: 600000.
        // Monitor: 600000.
        // Teclado: 100000.
        // Mouse: 50000.
        // Impresora: 180000.
        prepararVenta(0, "PE-ALA-01", "Heredia", "P001", 3);

        prepararVenta(0, "PE-ALA-02", "Heredia", "P003", 6);

        prepararVenta(0, "PE-ALA-03", "Heredia", "P002", 5);

        prepararVenta(0, "PE-ALA-04", "Heredia", "P004", 5);

        prepararVenta(0, "PE-ALA-05", "Heredia", "P005", 2);

        // SAN JOSE:
        // Computadora: 400000.
        // Teclado: 400000.
        // Monitor: 300000.
        prepararVenta(1, "PE-SJO-01", "Heredia", "P001", 2);

        prepararVenta(1, "PE-SJO-02", "Heredia", "P002", 20);

        prepararVenta(1, "PE-SJO-03", "Heredia", "P003", 3);

        // LIMON:
        // Computadora: 200000.
        // Monitor: 200000.
        // Mouse: 200000.
        // Teclado: 100000.
        prepararVenta(2, "PE-LIM-01", "Siquirres", "P001", 1);

        prepararVenta(2, "PE-LIM-02", "Siquirres", "P003", 2);

        prepararVenta(2, "PE-LIM-03", "Siquirres", "P004", 20);

        prepararVenta(2, "PE-LIM-04", "Siquirres", "P002", 5);

        // LIBERIA:
        // No se registran ventas.

        String alajuela =
                serviciosWeb[0].consultarEstadisticas();

        String sanJose =
                serviciosWeb[1].consultarEstadisticas();

        String limon =
                serviciosWeb[2].consultarEstadisticas();

        String liberia =
                serviciosWeb[3].consultarEstadisticas();

        mostrarRespuesta("ESTADISTICAS ALAJUELA", alajuela);

        mostrarRespuesta("ESTADISTICAS SAN JOSE", sanJose);

        mostrarRespuesta("ESTADISTICAS LIMON", limon);

        mostrarRespuesta("ESTADISTICAS LIBERIA", liberia);

        String estrellaALA = obtenerSeccion(
                alajuela,
                "PRODUCTOS ESTRELLA",
                "PEDIDOS CON MENOR RENDIMIENTO");

        String estrellaSJO = obtenerSeccion(
                sanJose,
                "PRODUCTOS ESTRELLA",
                "PEDIDOS CON MENOR RENDIMIENTO");

        String estrellaLIM = obtenerSeccion(
                limon,
                "PRODUCTOS ESTRELLA",
                "PEDIDOS CON MENOR RENDIMIENTO");

        String estrellaLIB = obtenerSeccion(
                liberia,
                "PRODUCTOS ESTRELLA",
                "PEDIDOS CON MENOR RENDIMIENTO");

        // Comprueba los dos productos estrella de Alajuela.
        verificarContenido(
                "Alajuela - Computadora",
                "Computadora",
                estrellaALA);

        verificarContenido(
                "Alajuela - Monitor",
                "Monitor",
                estrellaALA);

        verificarContenido(
                "Alajuela - Ingresos empatados",
                "600000",
                estrellaALA);

        verificarAusencia(
                "Alajuela - Teclado no es estrella",
                "Teclado",
                estrellaALA);

        verificarAusencia(
                "Alajuela - Mouse no es estrella",
                "Mouse",
                estrellaALA);

        verificarAusencia(
                "Alajuela - Impresora no es estrella",
                "Impresora",
                estrellaALA);

        // Comprueba los dos productos estrella de San Jose.
        verificarContenido(
                "San Jose - Computadora",
                "Computadora",
                estrellaSJO);

        verificarContenido(
                "San Jose - Teclado",
                "Teclado",
                estrellaSJO);

        verificarContenido(
                "San Jose - Ingresos empatados",
                "400000",
                estrellaSJO);

        verificarAusencia(
                "San Jose - Monitor no es estrella",
                "Monitor",
                estrellaSJO);

        verificarAusencia(
                "San Jose - Mouse no es estrella",
                "Mouse",
                estrellaSJO);

        verificarAusencia(
                "San Jose - Impresora no es estrella",
                "Impresora",
                estrellaSJO);

        // Comprueba los tres productos estrella de Limon.
        verificarContenido(
                "Limon - Computadora",
                "Computadora",
                estrellaLIM);

        verificarContenido(
                "Limon - Monitor",
                "Monitor",
                estrellaLIM);

        verificarContenido(
                "Limon - Mouse",
                "Mouse",
                estrellaLIM);

        verificarContenido(
                "Limon - Ingresos empatados",
                "200000",
                estrellaLIM);

        verificarAusencia(
                "Limon - Teclado no es estrella",
                "Teclado",
                estrellaLIM);

        verificarAusencia(
                "Limon - Impresora no es estrella",
                "Impresora",
                estrellaLIM);

        // Comprueba que Liberia no muestre productos estrella.
        verificar(
                "Existencia de la seccion de productos estrella",
                true,
                !estrellaLIB.isEmpty());

        for (int i = 0; i < NOMBRES_PRODUCTOS.length; i++) {

            verificarAusencia(
                    "Liberia sin producto estrella",
                    NOMBRES_PRODUCTOS[i],
                    estrellaLIB);
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 49 - PEDIDOS CON MENOR RENDIMIENTO
    //**********************************************************************

    private static void prueba49() {

        iniciarPrueba(
                "PEDIDOS CON MENOR RENDIMIENTO Y EMPATES");

        prepararDatos(11, 0);

        // Pedido 1: 20000 / 20 = 1000.
        Pedido primero = prepararVenta(
                0, "REN-001", "Heredia", "P002", 1);

        // Pedido 2: 40000 / 40 = 1000.
        Pedido segundo = prepararVenta(
                0, "REN-002", "San Jose", "P002", 2);

        // Pedido 3: 60000 / 60 = 1000.
        Pedido tercero = prepararVenta(
                0, "REN-003", "Cartago", "P002", 3);

        // Pedido 4: 200000 / 50 = 4000.
        Pedido cuarto = prepararVenta(
                0, "REN-004", "Heredia", "P001", 1);

        // Pedido 5: 90000 / 30 = 3000.
        Pedido quinto = prepararVenta(
                0, "REN-005", "Heredia", "P005", 1);

        // Registra tiempos controlados exclusivamente
        // para preparar los datos de las estadisticas.
        registrarTiempoControlado(0, cuarto, 50);

        registrarTiempoControlado(0, primero, 20);

        registrarTiempoControlado(0, segundo, 40);

        registrarTiempoControlado(0, tercero, 60);

        registrarTiempoControlado(0, quinto, 30);

        // Registra una venta de otra sede con menor rendimiento,
        // que no debe aparecer en las estadisticas de Alajuela.
        Pedido otraSede = prepararVenta(
                1, "REN-SJO-001", "Heredia", "P004", 1);

        registrarTiempoControlado(1, otraSede, 100);

        String respuesta =
                serviciosWeb[0].consultarEstadisticas();

        mostrarRespuesta(
                "RENDIMIENTO DE PEDIDOS DE ALAJUELA",
                respuesta);

        String seccion = obtenerSeccion(
                respuesta,
                "PEDIDOS CON MENOR RENDIMIENTO",
                null);

        verificarContenido(
                "Primer pedido empatado",
                "REN-001",
                seccion);

        verificarContenido(
                "Segundo pedido empatado",
                "REN-002",
                seccion);

        verificarContenido(
                "Tercer pedido empatado",
                "REN-003",
                seccion);

        verificarContenido(
                "Rendimiento esperado",
                "1000.00",
                seccion);

        verificarAusencia(
                "Pedido con rendimiento superior",
                "REN-004",
                seccion);

        verificarAusencia(
                "Pedido con rendimiento superior",
                "REN-005",
                seccion);

        verificarAusencia(
                "Pedido perteneciente a San Jose",
                "REN-SJO-001",
                seccion);

        String respuestaSJO =
                serviciosWeb[1].consultarEstadisticas();

        mostrarRespuesta(
                "RENDIMIENTO DE PEDIDOS DE SAN JOSE",
                respuestaSJO);

        String seccionSJO = obtenerSeccion(
                respuestaSJO,
                "PEDIDOS CON MENOR RENDIMIENTO",
                null);

        verificarContenido(
                "Pedido con menor rendimiento de San Jose",
                "REN-SJO-001",
                seccionSJO);

        verificarContenido(
                "Rendimiento de San Jose",
                "100.00",
                seccionSJO);

        verificarAusencia(
                "Pedido de Alajuela excluido",
                "REN-001",
                seccionSJO);

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 50 - CONSULTA INTEGRAL DEL SERVICIO WEB
    //**********************************************************************

    private static void prueba50() {

        iniciarPrueba(
                "CONSULTA INTEGRAL ANTES Y DESPUES DE ENTREGAR");

        prepararDatos(11, 0);

        // Registra tres pedidos utilizando ServicioWeb.
        Pedido primero = crearPedido(
                0, "INT-001", "Heredia", "P001", 2);

        agregarDetalle(0, primero, "P002", 3);

        Pedido segundo = crearPedido(
                0, "INT-002", "San Jose", "P003", 2);

        Pedido tercero = crearPedido(
                0, "INT-003", "Cartago", "P004", 5);

        mostrarRespuesta(
                "REGISTRO DEL PRIMER PEDIDO",
                serviciosWeb[0].registrarPedido(primero));

        mostrarRespuesta(
                "REGISTRO DEL SEGUNDO PEDIDO",
                serviciosWeb[0].registrarPedido(segundo));

        mostrarRespuesta(
                "REGISTRO DEL TERCER PEDIDO",
                serviciosWeb[0].registrarPedido(tercero));

        // Consulta el inventario antes de realizar las entregas.
        String inventarioAntes =
                serviciosWeb[0].consultarInventario();

        mostrarRespuesta(
                "INVENTARIO ANTES DE ENTREGAR",
                inventarioAntes);

        verificarProducto(inventarioAntes, 0, 20, 2, 18);

        verificarProducto(inventarioAntes, 1, 15, 3, 12);

        verificarProducto(inventarioAntes, 2, 10, 2, 8);

        verificarProducto(inventarioAntes, 3, 25, 5, 20);

        verificarProducto(inventarioAntes, 4, 5, 0, 5);

        // Consulta las ventas antes de realizar las entregas.
        String ventasAntes =
                serviciosWeb[0].consultarHistorialVentas();

        mostrarRespuesta(
                "VENTAS ANTES DE ENTREGAR",
                ventasAntes);

        verificarCampo(
                "Cantidad inicial de ventas",
                "Cantidad de ventas: ",
                0,
                ventasAntes);

        // Consulta las entregas pendientes.
        String pendientes =
                serviciosWeb[0].consultarEntregasPendientes();

        mostrarRespuesta(
                "ENTREGAS PENDIENTES",
                pendientes);

        verificarCampo(
                "Cantidad de pedidos por entregar",
                "Cantidad de pedidos por entregar: ",
                3,
                pendientes);

        // Consulta la ruta programada.
        String ruta = serviciosWeb[0].obtenerRutas();

        mostrarRespuesta("RUTA PROGRAMADA", ruta);

        verificarContenido(
                "Recorrido esperado",
                "Alajuela -> Heredia -> San Jose -> Cartago",
                ruta);

        verificarContenido(
                "Tiempo esperado",
                "Tiempo de traslado: 85 minutos",
                ruta);

        // Ejecuta las entregas utilizando ServicioWeb.
        String resultado = ejecutarRecorrido(0);

        mostrarRespuesta(
                "RESULTADO DE LAS ENTREGAS",
                resultado);

        verificarCampo(
                "Pedidos entregados",
                "Pedidos en estado entregado: ",
                3,
                resultado);

        // Consulta nuevamente el inventario.
        String inventarioDespues =
                serviciosWeb[0].consultarInventario();

        mostrarRespuesta(
                "INVENTARIO DESPUES DE ENTREGAR",
                inventarioDespues);

        verificarProducto(inventarioDespues, 0, 18, 0, 18);

        verificarProducto(inventarioDespues, 1, 12, 0, 12);

        verificarProducto(inventarioDespues, 2, 8, 0, 8);

        verificarProducto(inventarioDespues, 3, 20, 0, 20);

        verificarProducto(inventarioDespues, 4, 5, 0, 5);

        // Consulta el historial actualizado de pedidos.
        String historial =
                serviciosWeb[0].consultarHistorialPedidos();

        mostrarRespuesta(
                "HISTORIAL FINAL DE PEDIDOS",
                historial);

        for (int i = 1; i <= 3; i++) {

            String bloque = obtenerBloque(
                    historial, "Pedido: INT-00" + i);

            verificarContenido(
                    "Estado final del pedido " + i,
                    "Estado: ENTREGADO",
                    bloque);
        }

        // Consulta el historial actualizado de ventas.
        String ventasDespues =
                serviciosWeb[0].consultarHistorialVentas();

        mostrarRespuesta(
                "HISTORIAL FINAL DE VENTAS",
                ventasDespues);

        verificarCampo(
                "Cantidad final de ventas",
                "Cantidad de ventas: ",
                3,
                ventasDespues);

        verificarContenido(
                "Primera venta",
                "Pedido asociado: INT-001",
                ventasDespues);

        verificarContenido(
                "Segunda venta",
                "Pedido asociado: INT-002",
                ventasDespues);

        verificarContenido(
                "Tercera venta",
                "Pedido asociado: INT-003",
                ventasDespues);

        // Consulta las estadisticas actualizadas.
        String reporte =
                serviciosWeb[0].consultarEstadisticas();

        mostrarRespuesta(
                "ESTADISTICAS FINALES",
                reporte);

        // 460000 + 200000 + 50000 = 710000.
        verificarContenido(
                "Ingresos totales",
                "710000",
                reporte);

        String estrella = obtenerSeccion(
                reporte,
                "PRODUCTOS ESTRELLA",
                "PEDIDOS CON MENOR RENDIMIENTO");

        verificarContenido(
                "Producto estrella",
                "Computadora",
                estrella);

        verificarContenido(
                "Ingresos del producto estrella",
                "400000",
                estrella);

        verificarAusencia(
                "Monitor no es producto estrella",
                "Monitor",
                estrella);

        // Comprueba la integracion automatica de los tiempos.
        // No registra manualmente las entregas.
        String rendimiento = obtenerSeccion(
                reporte,
                "PEDIDOS CON MENOR RENDIMIENTO",
                null);

        verificarContenido(
                "Pedido con menor rendimiento registrado",
                "INT-003",
                rendimiento);

        // Comprueba que las otras sedes no hayan recibido
        // las ventas correspondientes a Alajuela.
        for (int i = 1; i < serviciosWeb.length; i++) {

            String otrasVentas =
                    serviciosWeb[i].consultarHistorialVentas();

            mostrarRespuesta(
                    "VENTAS DE " + NOMBRES_SEDES[i],
                    otrasVentas);

            verificarCampo(
                    "Ventas de otra sede",
                    "Cantidad de ventas: ",
                    0,
                    otrasVentas);

            verificarAusencia(
                    "Ventas de Alajuela excluidas",
                    "INT-",
                    otrasVentas);
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // PRUEBA 51 - RENDIMIENTO AUTOMATICO EN LAS CUATRO SEDES
    //**********************************************************************

    private static void prueba51() {

        iniciarPrueba("RENDIMIENTO AUTOMATICO EN LAS CUATRO SEDES");

        prepararDatos(11, 0);

        String[] destinos = {"Heredia", "Heredia", "Turrialba", "Canas"};
        int[] tiempos = {20, 20, 75, 65};
        String[] rendimientos = {"500.00", "500.00", "133.33", "153.85"};

        for (int i = 0; i < sedes.length; i++) {

            String idMayor = "AUTO-" + CODIGOS_SEDES[i] + "-001";
            String idMenor = "AUTO-" + CODIGOS_SEDES[i] + "-002";

            // Crea dos pedidos de un articulo cada uno.
            Pedido mayor = crearPedido(i, idMayor, destinos[i], "P001", 1);
            Pedido menor = crearPedido(i, idMenor, destinos[i], "P004", 1);

            // Clase ServicioWeb, metodo registrarPedido().
                // Confirma los pedidos y reserva los productos.
            verificarContenido("Confirmacion del primer pedido",
                    "PEDIDO CONFIRMADO: " + idMayor,
                    serviciosWeb[i].registrarPedido(mayor));

            verificarContenido("Confirmacion del segundo pedido",
                    "PEDIDO CONFIRMADO: " + idMenor,
                    serviciosWeb[i].registrarPedido(menor));

            String antes = serviciosWeb[i].consultarEstadisticas();
            mostrarRespuesta("ESTADISTICAS ANTES - " + NOMBRES_SEDES[i], antes);
            verificarContenido("Sin rendimiento antes de entregar",
                    "No existen pedidos con rendimiento calculable.", antes);

            String rutas = serviciosWeb[i].obtenerRutas();
            mostrarRespuesta("RUTA PROGRAMADA", rutas);
            verificarContenido("Tiempo calculado por el planificador",
                    "Tiempo de traslado: " + tiempos[i] + " minutos", rutas);

            // Ejecuta la entrega mediante ServicioWeb.
                // No registra manualmente los tiempos de traslado.
            String resultado = ejecutarRecorrido(i);
            mostrarRespuesta("RESULTADO DE LA ENTREGA", resultado);
            verificarCampo("Pedidos entregados",
                    "Pedidos en estado entregado: ", 2, resultado);
            verificar("Estado del primer pedido", EstadoPedido.ENTREGADO,
                    mayor.getEstado());
            verificar("Estado del segundo pedido", EstadoPedido.ENTREGADO,
                    menor.getEstado());

            String ventas = serviciosWeb[i].consultarHistorialVentas();
            mostrarRespuesta("VENTAS DE " + NOMBRES_SEDES[i], ventas);
            verificarCampo("Cantidad de ventas", "Cantidad de ventas: ", 2, ventas);
            verificarContenido("Venta del primer pedido", "Pedido asociado: " + idMayor, ventas);
            verificarContenido("Venta del segundo pedido", "Pedido asociado: " + idMenor, ventas);

            String reporte = serviciosWeb[i].consultarEstadisticas();
            mostrarRespuesta("ESTADISTICAS DESPUES - " + NOMBRES_SEDES[i], reporte);

            String seccion = obtenerSeccion(reporte,
                    "PEDIDOS CON MENOR RENDIMIENTO", null);

            verificarContenido("Pedido con menor rendimiento", idMenor, seccion);
            verificarContenido("Rendimiento calculado", rendimientos[i], seccion);
            verificarAusencia("Pedido con mayor rendimiento", idMayor, seccion);
            verificarAusencia("El rendimiento ya es calculable",
                    "No existen pedidos con rendimiento calculable.", seccion);

            String inventario = serviciosWeb[i].consultarInventario();
            verificarProducto(inventario, 0, EXISTENCIAS[i][0] - 1, 0, EXISTENCIAS[i][0] - 1);
            verificarProducto(inventario, 3, EXISTENCIAS[i][3] - 1, 0, EXISTENCIAS[i][3] - 1);
        }

        finalizarPrueba();
    }


    //**********************************************************************
    // METODO MOSTRAR RESUMEN
    //**********************************************************************

    // Presenta los resultados generales de las pruebas avanzadas.
    private static void mostrarResumen() {

        double porcentaje = 0;

        if (verificaciones > 0) {

            porcentaje =
                    verificacionesCorrectas * 100.0 / verificaciones;
        }

        System.out.println();
        System.out.println("========================================");
        System.out.println("RESUMEN DE PRUEBAS AVANZADAS");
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
                    "RESULTADO GENERAL: FUNCIONALIDADES POR REVISAR");
        }

        System.out.println("========================================");
    }
}
