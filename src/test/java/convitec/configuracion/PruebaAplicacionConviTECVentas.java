
package convitec.configuracion;

import convitec.estructuras.ArbolAVL;
import convitec.inventario.ExistenciaProducto;
import convitec.modelo.Producto;
import convitec.modelo.Sede;
import convitec.modelo.Pedido;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.pedidos.GestorPedidos;
import convitec.persistencia.GestorArchivos;
import convitec.web.ServicioWeb;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;


// Clase encargada de verificar el comportamiento de ConviTEC
// durante las solicitudes de entrega, el control de horarios,
// la generación de ventas y la persistencia de las transacciones.
public class PruebaAplicacionConviTECVentas {

    //**********************************************************************
    // CONTADORES DE LAS PRUEBAS
    //**********************************************************************

    private static int pruebasEjecutadas = 0;
    private static int pruebasExitosas = 0;
    private static int pruebasFallidas = 0;

    private static int escenariosEjecutados = 0;
    private static int escenariosExitosos = 0;
    private static int escenariosFallidos = 0;
    private static int escenariosNoConcluyentes = 0;

    private static int solicitudesAutorizadas = 0;
    private static int solicitudesFueraHorario = 0;

    private static boolean escenarioAbierto = false;

    private static final String RUTA_GRAFO =
            "src/main/resources/rutas.json";

    private static final ZoneId ZONA_HORARIA =
            ZoneId.of("America/Costa_Rica");

    private static final LocalTime SALIDA_MANANA =
            LocalTime.of(11, 0);

    private static final LocalTime SALIDA_TARDE =
            LocalTime.of(15, 0);

    private static final String[] CODIGOS = {
            "P001", "P002", "P003", "P004", "P005"
    };

    private static final String[] NOMBRES = {
            "Computadora", "Teclado", "Monitor",
            "Mouse", "Impresora"
    };

    private static final String[] PRECIOS = {
            "350000", "15000", "85000", "8000", "95000"
    };

    private static final int[] CANTIDADES = {
            20, 15, 10, 25, 5
    };

    private static final String[] ARCHIVOS = {
            GestorArchivos.ARCHIVO_CATALOGO,
            GestorArchivos.ARCHIVO_INVENTARIO,
            GestorArchivos.ARCHIVO_PEDIDOS,
            GestorArchivos.ARCHIVO_RESERVAS,
            GestorArchivos.ARCHIVO_VENTAS
    };


    //**********************************************************************
    // MÉTODO PRINCIPAL
    //**********************************************************************

    public static void main(String[] args) {

        mostrarTitulo(
                "PRUEBAS DE HORARIOS, ENTREGAS Y PERSISTENCIA DE VENTAS"
        );

        AplicacionConviTEC aplicacion = null;

        boolean iniciada = false;

        int escenarioActual = 9;

        int fallosIniciales = 0;

        boolean primeraEntregaEsperada = false;

        boolean segundaEntregaEsperada = false;

        try {

            //**************************************************************
            // ESCENARIO 9 - REGISTRO DE LOS PRIMEROS PEDIDOS
            //**************************************************************

            fallosIniciales = iniciarEscenario(
                    "ESCENARIO 9 - REGISTRO DE MULTIPLES PEDIDOS"
            );


            // 1. PREPARACIÓN DE LOS DATOS

            ConfiguracionSede config = crearConfiguracion();

            Path carpetaSede = prepararDatos(config);

            verificarArchivos(carpetaSede);


            // 2. INICIO DE CONVITEC

            // Clase AplicacionConviTEC, constructor AplicacionConviTEC().
            aplicacion = new AplicacionConviTEC(config);

            verificarServicioNoDisponible(aplicacion);

            // Clase AplicacionConviTEC, método iniciar().
            aplicacion.iniciar();

            iniciada = true;

            // Clase AplicacionConviTEC, método obtenerServicioWeb().
            ServicioWeb servicio = aplicacion.obtenerServicioWeb();

            verificar(
                    "Disponibilidad del servicio web",
                    true,
                    servicio != null
            );


            // 3. VALIDACIÓN DEL INVENTARIO INICIAL

            verificarInventario(
                    servicio,
                    new int[]{20, 15, 10, 25, 5},
                    new int[]{0, 0, 0, 0, 0}
            );

            verificarHistorial(servicio, 0, 0);


            // 4. REGISTRO DE TRES PEDIDOS CON MÚLTIPLES PRODUCTOS

            Pedido pedido1 = crearPedido(
                    "VENT-PED-001",
                    "Heredia",
                    new int[]{0, 1},
                    new int[]{5, 3}
            );

            Pedido pedido2 = crearPedido(
                    "VENT-PED-002",
                    "Cartago",
                    new int[]{0, 2, 3},
                    new int[]{4, 2, 5}
            );

            Pedido pedido3 = crearPedido(
                    "VENT-PED-003",
                    "San José",
                    new int[]{1, 3, 4},
                    new int[]{4, 6, 2}
            );

            registrarPedido(
                    servicio,
                    pedido1,
                    EstadoPedido.CONFIRMADO
            );

            registrarPedido(
                    servicio,
                    pedido2,
                    EstadoPedido.CONFIRMADO
            );

            registrarPedido(
                    servicio,
                    pedido3,
                    EstadoPedido.CONFIRMADO
            );


            // 5. VALIDACIÓN DE LAS RESERVAS

            verificarInventario(
                    servicio,
                    new int[]{20, 15, 10, 25, 5},
                    new int[]{9, 7, 2, 11, 2}
            );

            verificarHistorial(servicio, 3, 0);

            finalizarEscenario(9, fallosIniciales);


            //**************************************************************
            // ESCENARIO 10 - CONTROL DEL HORARIO DE ENTREGA
            //**************************************************************

            escenarioActual = 10;

            fallosIniciales = iniciarEscenario(
                    "ESCENARIO 10 - CONTROL DEL HORARIO DE ENTREGA"
            );


            // 1. CONSERVACIÓN DEL ESTADO ANTERIOR A LA SOLICITUD

            String inventarioAntes =
                    servicio.consultarInventario();

            String pedidosAntes =
                    servicio.consultarHistorialPedidos();

            String ventasAntes =
                    servicio.consultarHistorialVentas();


            // 2. SOLICITUD DE ENTREGA SEGÚN LA HORA REAL

            // El resultado esperado se determina antes de solicitar
            // la entrega y no a partir de la respuesta del sistema.
            int resultadoEntrega = solicitarEntrega(
                    servicio,
                    3
            );

            // -1 indica que cambió el minuto durante la operación.
            // -2 indica que no fue posible localizar la ruta esperada.
            //  0 indica que la entrega debía rechazarse.
            //  1 indica que la entrega debía realizarse.

            if (resultadoEntrega == -1) {

                finalizarNoConcluyente(
                        escenarioActual,
                        fallosIniciales
                );

                return;
            }

            if (resultadoEntrega == -2) {

                finalizarEscenario(
                        escenarioActual,
                        fallosIniciales
                );

                return;
            }

            primeraEntregaEsperada = resultadoEntrega == 1;


            // 3. VALIDACIÓN DE LOS ESTADOS DE LOS PEDIDOS

            EstadoPedido estadoEsperado;

            if (primeraEntregaEsperada) {

                estadoEsperado = EstadoPedido.ENTREGADO;

            } else {

                estadoEsperado = EstadoPedido.CONFIRMADO;
            }

            verificar(
                    "Estado del pedido VENT-PED-001",
                    estadoEsperado,
                    pedido1.getEstado()
            );

            verificar(
                    "Estado del pedido VENT-PED-002",
                    estadoEsperado,
                    pedido2.getEstado()
            );

            verificar(
                    "Estado del pedido VENT-PED-003",
                    estadoEsperado,
                    pedido3.getEstado()
            );


            // 4. VALIDACIÓN DE LA INFORMACIÓN FUERA DEL HORARIO

            if (!primeraEntregaEsperada) {

                verificar(
                        "El inventario no debe modificarse",
                        inventarioAntes,
                        servicio.consultarInventario()
                );

                verificar(
                        "Los pedidos deben conservar su estado",
                        pedidosAntes,
                        servicio.consultarHistorialPedidos()
                );

                verificar(
                        "No deben generarse nuevas ventas",
                        ventasAntes,
                        servicio.consultarHistorialVentas()
                );
            }

            finalizarEscenario(10, fallosIniciales);


            //**************************************************************
            // ESCENARIO 11 - CONSISTENCIA DE INVENTARIO Y VENTAS
            //**************************************************************

            escenarioActual = 11;

            fallosIniciales = iniciarEscenario(
                    "ESCENARIO 11 - CONSISTENCIA DEL INVENTARIO Y VENTAS"
            );


            // 1. VALIDACIÓN SEGÚN EL HORARIO AUTORIZADO

            if (primeraEntregaEsperada) {

                mostrarTitulo("ENTREGA DENTRO DEL HORARIO AUTORIZADO");

                verificarInventario(
                        servicio,
                        new int[]{11, 8, 8, 14, 3},
                        new int[]{0, 0, 0, 0, 0}
                );

                verificarHistorial(servicio, 3, 3);

                verificarPrimerGrupoVentas(servicio);

                verificarMontoTotalVentas(
                        servicio,
                        "3703000"
                );

            } else {

                mostrarTitulo("SOLICITUD FUERA DEL HORARIO AUTORIZADO");

                verificarInventario(
                        servicio,
                        new int[]{20, 15, 10, 25, 5},
                        new int[]{9, 7, 2, 11, 2}
                );

                verificarHistorial(servicio, 3, 0);

                verificarMontoTotalVentas(servicio, "0");

                verificarSinVenta(
                        servicio, "VENT-PED-001"
                );

                verificarSinVenta(
                        servicio, "VENT-PED-002"
                );

                verificarSinVenta(
                        servicio, "VENT-PED-003"
                );
            }

            finalizarEscenario(11, fallosIniciales);


            //**************************************************************
            // ESCENARIO 12 - CONTROL DE TRANSACCIONES INVÁLIDAS
            //**************************************************************

            escenarioActual = 12;

            fallosIniciales = iniciarEscenario(
                    "ESCENARIO 12 - CONTROL DE TRANSACCIONES INVALIDAS"
            );

            inventarioAntes = servicio.consultarInventario();

            pedidosAntes = servicio.consultarHistorialPedidos();

            ventasAntes = servicio.consultarHistorialVentas();


            // 1. SOLICITUD DE UNA ENTREGA INEXISTENTE

            String respuesta = servicio.ejecutarEntrega(
                    "ENTREGA-INEXISTENTE"
            );

            System.out.println(respuesta);

            verificar(
                    "Rechazo de una entrega inexistente",
                    true,
                    respuesta.startsWith("ERROR:")
            );


            // 2. SOLICITUD DE ENTREGA CON IDENTIFICADOR NULO

            respuesta = servicio.ejecutarEntrega(null);

            System.out.println(respuesta);

            verificar(
                    "Rechazo de un identificador nulo",
                    true,
                    respuesta.startsWith("ERROR:")
            );


            // 3. SOLICITUD DE ENTREGA CON IDENTIFICADOR VACÍO

            respuesta = servicio.ejecutarEntrega("");

            System.out.println(respuesta);

            verificar(
                    "Rechazo de un identificador vacío",
                    true,
                    respuesta.startsWith("ERROR:")
            );


            // 4. SOLICITUD DE ENTREGA CON IDENTIFICADOR EN BLANCO

            respuesta = servicio.ejecutarEntrega("   ");

            System.out.println(respuesta);

            verificar(
                    "Rechazo de un identificador en blanco",
                    true,
                    respuesta.startsWith("ERROR:")
            );


            // 5. INTENTO DE REGISTRAR UN PEDIDO DUPLICADO

            Pedido duplicado = crearPedido(
                    "VENT-PED-001",
                    "Cartago",
                    new int[]{4},
                    new int[]{1}
            );

            respuesta = servicio.registrarPedido(duplicado);

            System.out.println(respuesta);

            verificar(
                    "Rechazo del pedido duplicado",
                    true,
                    respuesta.startsWith("ERROR:")
            );


            // 6. VALIDACIÓN DE QUE LAS SOLICITUDES INVÁLIDAS
            // NO MODIFICARON LAS TRANSACCIONES ANTERIORES

            verificar(
                    "Conservación del inventario",
                    inventarioAntes,
                    servicio.consultarInventario()
            );

            verificar(
                    "Conservación del historial de pedidos",
                    pedidosAntes,
                    servicio.consultarHistorialPedidos()
            );

            verificar(
                    "Conservación del historial de ventas",
                    ventasAntes,
                    servicio.consultarHistorialVentas()
            );


            // 7. REGISTRO DE UN PEDIDO SIN EXISTENCIAS SUFICIENTES

            // En ambos casos existen únicamente 11 computadoras
            // disponibles. Se solicitan 12 para provocar el rechazo
            // de la confirmación del pedido.
            Pedido pedido4 = crearPedido(
                    "VENT-PED-004",
                    "Heredia",
                    new int[]{0},
                    new int[]{12}
            );

            registrarPedido(
                    servicio,
                    pedido4,
                    EstadoPedido.PENDIENTE
            );


            // 8. PEDIDO CON DISPONIBILIDAD PARCIAL

            // Existen teclados disponibles, pero no hay cuatro
            // impresoras disponibles. No deben quedar reservas
            // parciales correspondientes a este pedido.
            Pedido pedido5 = crearPedido(
                    "VENT-PED-005",
                    "Cartago",
                    new int[]{1, 4},
                    new int[]{2, 4}
            );

            registrarPedido(
                    servicio,
                    pedido5,
                    EstadoPedido.PENDIENTE
            );

            verificar(
                    "Los pedidos pendientes no alteran el inventario",
                    inventarioAntes,
                    servicio.consultarInventario()
            );

            verificar(
                    "Los pedidos pendientes no generan ventas",
                    ventasAntes,
                    servicio.consultarHistorialVentas()
            );

            verificarHistorial(
                    servicio,
                    5,
                    primeraEntregaEsperada ? 3 : 0
            );

            finalizarEscenario(12, fallosIniciales);


            //**************************************************************
            // ESCENARIO 13 - PRIMER CIERRE Y REINICIO
            //**************************************************************

            escenarioActual = 13;

            fallosIniciales = iniciarEscenario(
                    "ESCENARIO 13 - PRIMER CIERRE Y REINICIO"
            );


            // 1. CONSERVACIÓN DE LA INFORMACIÓN ANTES DEL CIERRE

            String inventarioPrimerCiclo =
                    servicio.consultarInventario();

            String pedidosPrimerCiclo =
                    servicio.consultarHistorialPedidos();

            String ventasPrimerCiclo =
                    servicio.consultarHistorialVentas();


            // 2. CIERRE DE CONVITEC

            // Clase AplicacionConviTEC, método detener().
            aplicacion.detener();

            iniciada = false;

            verificarArchivos(carpetaSede);

            verificarServicioNoDisponible(aplicacion);

            verificarCierreNoPermitido(aplicacion);


            // 3. REINICIO DE LA MISMA INSTANCIA

            aplicacion.iniciar();

            iniciada = true;

            ServicioWeb servicioReiniciado =
                    aplicacion.obtenerServicioWeb();

            verificar(
                    "Creación de un nuevo servicio web",
                    true,
                    servicioReiniciado != servicio
            );

            servicio = servicioReiniciado;


            // 4. RECUPERACIÓN DE LA INFORMACIÓN HISTÓRICA

            verificar(
                    "Recuperación del inventario",
                    inventarioPrimerCiclo,
                    servicio.consultarInventario()
            );

            verificar(
                    "Recuperación de los pedidos",
                    pedidosPrimerCiclo,
                    servicio.consultarHistorialPedidos()
            );

            verificar(
                    "Recuperación de las ventas",
                    ventasPrimerCiclo,
                    servicio.consultarHistorialVentas()
            );

            verificarHistorial(
                    servicio,
                    5,
                    primeraEntregaEsperada ? 3 : 0
            );


            // 5. VALIDACIÓN DE LOS ESTADOS RECUPERADOS

            for (int i = 1; i <= 3; i++) {

                verificarEstadoPedido(
                        servicio,
                        "VENT-PED-00" + i,
                        primeraEntregaEsperada
                                ? EstadoPedido.ENTREGADO
                                : EstadoPedido.CONFIRMADO
                );
            }

            verificarEstadoPedido(
                    servicio,
                    "VENT-PED-004",
                    EstadoPedido.PENDIENTE
            );

            verificarEstadoPedido(
                    servicio,
                    "VENT-PED-005",
                    EstadoPedido.PENDIENTE
            );


            // 6. RECUPERACIÓN DE LOS PEDIDOS PROGRAMADOS

            String rutas = servicio.obtenerRutas();

            System.out.println(rutas);

            if (!primeraEntregaEsperada) {

                verificar(
                        "Reconstrucción de la ruta pendiente",
                        true,
                        !obtenerValorLinea(
                                rutas, "Entrega: "
                        ).isEmpty()
                );

            } else {

                verificar(
                        "Los pedidos entregados no deben "
                                + "programarse nuevamente",
                        true,
                        obtenerValorLinea(
                                rutas, "Entrega: "
                        ).isEmpty()
                );
            }

            finalizarEscenario(13, fallosIniciales);


            //**************************************************************
            // ESCENARIO 14 - NUEVOS PEDIDOS DESPUÉS DEL REINICIO
            //**************************************************************

            escenarioActual = 14;

            fallosIniciales = iniciarEscenario(
                    "ESCENARIO 14 - NUEVAS TRANSACCIONES Y ENTREGAS"
            );


            // 1. REGISTRO DE TRES PEDIDOS ADICIONALES

            Pedido pedido6 = crearPedido(
                    "VENT-PED-006",
                    "Heredia",
                    new int[]{0, 1, 2},
                    new int[]{6, 2, 3}
            );

            Pedido pedido7 = crearPedido(
                    "VENT-PED-007",
                    "Cartago",
                    new int[]{0, 3, 4},
                    new int[]{5, 4, 2}
            );

            Pedido pedido8 = crearPedido(
                    "VENT-PED-008",
                    "San José",
                    new int[]{1, 2, 3, 4},
                    new int[]{3, 2, 5, 1}
            );

            registrarPedido(
                    servicio,
                    pedido6,
                    EstadoPedido.CONFIRMADO
            );

            registrarPedido(
                    servicio,
                    pedido7,
                    EstadoPedido.CONFIRMADO
            );

            registrarPedido(
                    servicio,
                    pedido8,
                    EstadoPedido.CONFIRMADO
            );


            // 2. VALIDACIÓN DE LAS RESERVAS ACUMULADAS

            if (primeraEntregaEsperada) {

                verificarInventario(
                        servicio,
                        new int[]{11, 8, 8, 14, 3},
                        new int[]{11, 5, 5, 9, 3}
                );

            } else {

                verificarInventario(
                        servicio,
                        new int[]{20, 15, 10, 25, 5},
                        new int[]{20, 12, 7, 20, 5}
                );
            }

            verificarHistorial(
                    servicio,
                    8,
                    primeraEntregaEsperada ? 3 : 0
            );


            // 3. CONSERVACIÓN DEL ESTADO ANTES DE LA ENTREGA

            inventarioAntes = servicio.consultarInventario();

            pedidosAntes = servicio.consultarHistorialPedidos();

            ventasAntes = servicio.consultarHistorialVentas();


            // 4. NUEVA SOLICITUD SEGÚN EL HORARIO VIGENTE

            // Si los primeros tres pedidos no fueron entregados,
            // deben formar parte del nuevo recorrido junto con
            // los tres pedidos registrados después del reinicio.
            int pedidosProgramados =
                    primeraEntregaEsperada ? 3 : 6;

            resultadoEntrega = solicitarEntrega(
                    servicio,
                    pedidosProgramados
            );

            if (resultadoEntrega == -1) {

                finalizarNoConcluyente(
                        escenarioActual,
                        fallosIniciales
                );

                return;
            }

            if (resultadoEntrega == -2) {

                finalizarEscenario(
                        escenarioActual,
                        fallosIniciales
                );

                return;
            }

            segundaEntregaEsperada = resultadoEntrega == 1;


            // 5. VALIDACIÓN DE LA SEGUNDA SOLICITUD

            if (!segundaEntregaEsperada) {

                verificar(
                        "Conservación del inventario fuera del horario",
                        inventarioAntes,
                        servicio.consultarInventario()
                );

                verificar(
                        "Conservación de los pedidos fuera del horario",
                        pedidosAntes,
                        servicio.consultarHistorialPedidos()
                );

                verificar(
                        "Conservación de las ventas fuera del horario",
                        ventasAntes,
                        servicio.consultarHistorialVentas()
                );
            }


            // 6. VALIDACIÓN DE LOS ESTADOS DE LOS NUEVOS PEDIDOS

            estadoEsperado = segundaEntregaEsperada
                    ? EstadoPedido.ENTREGADO
                    : EstadoPedido.CONFIRMADO;

            verificar(
                    "Estado del pedido VENT-PED-006",
                    estadoEsperado,
                    pedido6.getEstado()
            );

            verificar(
                    "Estado del pedido VENT-PED-007",
                    estadoEsperado,
                    pedido7.getEstado()
            );

            verificar(
                    "Estado del pedido VENT-PED-008",
                    estadoEsperado,
                    pedido8.getEstado()
            );


            // 7. VALIDACIÓN DE TODAS LAS TRANSACCIONES

            verificarResultadoAcumulado(
                    servicio,
                    primeraEntregaEsperada,
                    segundaEntregaEsperada
            );


            // 8. INTENTO DE RESERVAR PRODUCTOS SIN DISPONIBILIDAD

            inventarioAntes = servicio.consultarInventario();

            ventasAntes = servicio.consultarHistorialVentas();

            Pedido pedido9 = crearPedido(
                    "VENT-PED-009",
                    "Heredia",
                    new int[]{0},
                    new int[]{1}
            );

            registrarPedido(
                    servicio,
                    pedido9,
                    EstadoPedido.PENDIENTE
            );

            Pedido pedido10 = crearPedido(
                    "VENT-PED-010",
                    "Cartago",
                    new int[]{4},
                    new int[]{1}
            );

            registrarPedido(
                    servicio,
                    pedido10,
                    EstadoPedido.PENDIENTE
            );

            verificar(
                    "No se permite reservar computadoras "
                            + "ni impresoras sin disponibilidad",
                    inventarioAntes,
                    servicio.consultarInventario()
            );

            verificar(
                    "Los pedidos sin disponibilidad no generan ventas",
                    ventasAntes,
                    servicio.consultarHistorialVentas()
            );

            verificarHistorial(
                    servicio,
                    10,
                    obtenerCantidadVentasEsperadas(
                            primeraEntregaEsperada,
                            segundaEntregaEsperada
                    )
            );

            finalizarEscenario(14, fallosIniciales);


            //**************************************************************
            // ESCENARIO 15 - CIERRE FINAL Y NUEVA INSTANCIA
            //**************************************************************

            escenarioActual = 15;

            fallosIniciales = iniciarEscenario(
                    "ESCENARIO 15 - RECUPERACION EN UNA NUEVA INSTANCIA"
            );


            // 1. CONSERVACIÓN DE LA INFORMACIÓN FINAL

            String inventarioFinal =
                    servicio.consultarInventario();

            String pedidosFinal =
                    servicio.consultarHistorialPedidos();

            String ventasFinal =
                    servicio.consultarHistorialVentas();


            // 2. CIERRE DE LA APLICACIÓN

            aplicacion.detener();

            iniciada = false;

            verificarArchivos(carpetaSede);

            verificarServicioNoDisponible(aplicacion);

            String[] archivosAntes =
                    obtenerContenidoArchivos(carpetaSede);


            // 3. CREACIÓN DE UNA NUEVA INSTANCIA

            AplicacionConviTEC aplicacionAnterior = aplicacion;

            aplicacion = new AplicacionConviTEC(config);

            verificar(
                    "Creación de una instancia independiente",
                    true,
                    aplicacion != aplicacionAnterior
            );

            aplicacion.iniciar();

            iniciada = true;

            servicio = aplicacion.obtenerServicioWeb();

            verificarServicioNoDisponible(aplicacionAnterior);


            // 4. RECUPERACIÓN DE TODA LA INFORMACIÓN

            verificar(
                    "Recuperación del inventario final",
                    inventarioFinal,
                    servicio.consultarInventario()
            );

            verificar(
                    "Recuperación de todos los pedidos",
                    pedidosFinal,
                    servicio.consultarHistorialPedidos()
            );

            verificar(
                    "Recuperación de todas las ventas",
                    ventasFinal,
                    servicio.consultarHistorialVentas()
            );

            verificarHistorial(
                    servicio,
                    10,
                    obtenerCantidadVentasEsperadas(
                            primeraEntregaEsperada,
                            segundaEntregaEsperada
                    )
            );

            verificarResultadoAcumulado(
                    servicio,
                    primeraEntregaEsperada,
                    segundaEntregaEsperada
            );


            // 5. VALIDACIÓN DE LOS PEDIDOS SIN CONFIRMAR

            String[] pedidosPendientes = {
                    "VENT-PED-004",
                    "VENT-PED-005",
                    "VENT-PED-009",
                    "VENT-PED-010"
            };

            for (int i = 0; i < pedidosPendientes.length; i++) {

                verificarEstadoPedido(
                        servicio,
                        pedidosPendientes[i],
                        EstadoPedido.PENDIENTE
                );

                verificarSinVenta(
                        servicio,
                        pedidosPendientes[i]
                );
            }


            // 6. VALIDACIÓN DE LOS PEDIDOS DUPLICADOS

            duplicado = crearPedido(
                    "VENT-PED-006",
                    "Heredia",
                    new int[]{1},
                    new int[]{1}
            );

            respuesta = servicio.registrarPedido(duplicado);

            System.out.println(respuesta);

            verificar(
                    "Rechazo del pedido duplicado después del reinicio",
                    true,
                    respuesta.startsWith("ERROR:")
            );

            verificar(
                    "El pedido duplicado no modifica el inventario",
                    inventarioFinal,
                    servicio.consultarInventario()
            );

            verificar(
                    "El pedido duplicado no modifica los pedidos",
                    pedidosFinal,
                    servicio.consultarHistorialPedidos()
            );

            verificar(
                    "El pedido duplicado no modifica las ventas",
                    ventasFinal,
                    servicio.consultarHistorialVentas()
            );


            // 7. CIERRE FINAL DE CONVITEC

            aplicacion.detener();

            iniciada = false;

            verificarServicioNoDisponible(aplicacion);

            verificarCierreNoPermitido(aplicacion);

            verificarArchivos(carpetaSede);


            // 8. CONSERVACIÓN DE LOS ARCHIVOS SIN NUEVAS TRANSACCIONES

            String[] archivosDespues =
                    obtenerContenidoArchivos(carpetaSede);

            for (int i = 0; i < ARCHIVOS.length; i++) {

                verificar(
                        "Conservación del archivo " + ARCHIVOS[i],
                        archivosAntes[i],
                        archivosDespues[i]
                );
            }

            finalizarEscenario(15, fallosIniciales);

        } catch (Exception e) {

            verificar(
                    "Ejecución sin excepciones inesperadas",
                    true,
                    false
            );

            System.out.println(
                    "Motivo del error: " + e.getMessage()
            );

            e.printStackTrace();

            if (escenarioAbierto) {

                finalizarEscenario(
                        escenarioActual,
                        fallosIniciales
                );
            }

        } finally {

            // Se intenta cerrar la aplicación si permanece
            // en funcionamiento después de finalizar las pruebas.
            if (aplicacion != null && iniciada) {

                try {

                    aplicacion.detener();

                } catch (RuntimeException e) {

                    verificar(
                            "Cierre final de la aplicación",
                            true,
                            false
                    );

                    System.out.println(
                            "Motivo del error: " + e.getMessage()
                    );
                }
            }

            mostrarResumen();
        }
    }


    //**********************************************************************
    // MÉTODO SOLICITAR ENTREGA
    //**********************************************************************

    // Determina el resultado esperado de una solicitud utilizando
    // la hora real de Costa Rica y los horarios de distribución.
    // No modifica el reloj ni las condiciones del planificador.
    private static int solicitarEntrega(
            ServicioWeb servicio,
            int pedidosProgramados) {

        mostrarTitulo("SOLICITUD DE ENTREGA");

        // Clase LocalDateTime, método now().
        // Se obtiene la hora antes de consultar el recorrido.
        LocalDateTime horaAntes = obtenerHoraActual();

        // Clase ServicioWeb, método obtenerRutas().
        String rutas = servicio.obtenerRutas();

        System.out.println(rutas);

        String idEntrega = obtenerValorLinea(
                rutas,
                "Entrega: "
        );

        // Se determina el resultado esperado antes de ejecutar
        // la entrega, independientemente de la respuesta obtenida.
        boolean horarioAutorizado =
                esHorarioAutorizado(horaAntes.toLocalTime());

        System.out.println("Hora de solicitud: " + horaAntes);

        System.out.println("Horarios autorizados: 11:00 y 15:00");

        System.out.println(
                "Horario autorizado: " + horarioAutorizado
        );

        System.out.println(
                "Resultado esperado: "
                        + (horarioAutorizado
                        ? "Entrega realizada"
                        : "Entrega no realizada")
        );


        // Se verifica que no haya cambiado el minuto
        // mientras se consultaba el recorrido.
        if (!horaAntes.equals(obtenerHoraActual())) {

            System.out.println(
                    "El minuto cambió durante la consulta de rutas."
            );

            return -1;
        }

        verificar(
                "Existencia de una ruta programada",
                true,
                !idEntrega.isEmpty()
        );

        if (idEntrega.isEmpty()) {

            return -2;
        }


        // Clase ServicioWeb, método ejecutarEntrega().
        // Se solicita la entrega mediante el servicio existente.
        String respuesta = servicio.ejecutarEntrega(idEntrega);

        LocalDateTime horaDespues = obtenerHoraActual();

        System.out.println(respuesta);

        System.out.println(
                "Hora después de la solicitud: " + horaDespues
        );


        // Si la operación atraviesa un cambio de minuto,
        // no se puede determinar con certeza qué hora utilizó
        // el planificador durante la ejecución.
        if (!horaAntes.equals(horaDespues)) {

            System.out.println(
                    "La solicitud atravesó un cambio de minuto."
            );

            System.out.println(
                    "El resultado del horario no es concluyente."
            );

            return -1;
        }


        // Se comprueba que el recorrido incluya
        // la cantidad esperada de pedidos.
        verificarContenido(
                "Cantidad de pedidos programados",
                respuesta,
                "Pedidos programados: " + pedidosProgramados
        );


        if (horarioAutorizado) {

            solicitudesAutorizadas++;

            verificarContenido(
                    "Cantidad de pedidos entregados",
                    respuesta,
                    "Pedidos en estado entregado: "
                            + pedidosProgramados
            );

            verificarContenido(
                    "Notificación de entrega exitosa",
                    respuesta,
                    "Todos los pedidos consultados están entregados."
            );

            verificar(
                    "La respuesta no debe indicar un error",
                    false,
                    respuesta.startsWith("ERROR:")
            );

            return 1;

        } else {

            solicitudesFueraHorario++;

            verificarContenido(
                    "No se permiten entregas fuera del horario",
                    respuesta,
                    "Pedidos en estado entregado: 0"
            );

            verificarContenido(
                    "Notificación de entrega no realizada",
                    respuesta,
                    "No se registraron pedidos entregados."
            );

            verificarContenido(
                    "Notificación relacionada con el horario",
                    respuesta,
                    "Verifique el horario y las incidencias."
            );

            verificarContenido(
                    "No se registra una entrega inexistente "
                            + "en las estadísticas",
                    respuesta,
                    "No se registro el recorrido completo "
                            + "en las estadisticas."
            );

            verificar(
                    "No se debe informar una entrega exitosa",
                    false,
                    respuesta.contains(
                            "Todos los pedidos consultados están entregados."
                    )
            );

            return 0;
        }
    }


    //**********************************************************************
    // MÉTODO OBTENER HORA ACTUAL
    //**********************************************************************

    private static LocalDateTime obtenerHoraActual() {

        // Clase LocalDateTime, método now().
        // Obtiene la fecha y hora reales de Costa Rica.
        return LocalDateTime.now(ZONA_HORARIA)
                .truncatedTo(ChronoUnit.MINUTES);
    }


    //**********************************************************************
    // MÉTODO VALIDAR HORARIO AUTORIZADO
    //**********************************************************************

    // Establece el resultado esperado de la prueba
    // según los horarios de distribución definidos.
    private static boolean esHorarioAutorizado(LocalTime hora) {

        return hora.equals(SALIDA_MANANA)
                || hora.equals(SALIDA_TARDE);
    }


    //**********************************************************************
    // MÉTODO VERIFICAR RESULTADO ACUMULADO
    //**********************************************************************

    private static void verificarResultadoAcumulado(
            ServicioWeb servicio,
            boolean primeraEntregaEsperada,
            boolean segundaEntregaEsperada) {

        // 1. AMBOS GRUPOS DE PEDIDOS FUERON ENTREGADOS

        if (segundaEntregaEsperada) {

            verificarInventario(
                    servicio,
                    new int[]{0, 3, 3, 5, 0},
                    new int[]{0, 0, 0, 0, 0}
            );

            verificarPrimerGrupoVentas(servicio);

            verificarSegundoGrupoVentas(servicio);

            verificarMontoTotalVentas(
                    servicio,
                    "8410000"
            );


            // 2. ÚNICAMENTE EL PRIMER GRUPO FUE ENTREGADO

        } else if (primeraEntregaEsperada) {

            verificarInventario(
                    servicio,
                    new int[]{11, 8, 8, 14, 3},
                    new int[]{11, 5, 5, 9, 3}
            );

            verificarPrimerGrupoVentas(servicio);

            verificarSinVenta(
                    servicio, "VENT-PED-006"
            );

            verificarSinVenta(
                    servicio, "VENT-PED-007"
            );

            verificarSinVenta(
                    servicio, "VENT-PED-008"
            );

            verificarMontoTotalVentas(
                    servicio,
                    "3703000"
            );


            // 3. NINGUNO DE LOS DOS GRUPOS FUE ENTREGADO

        } else {

            verificarInventario(
                    servicio,
                    new int[]{20, 15, 10, 25, 5},
                    new int[]{20, 12, 7, 20, 5}
            );

            String[] pedidos = {
                    "VENT-PED-001",
                    "VENT-PED-002",
                    "VENT-PED-003",
                    "VENT-PED-006",
                    "VENT-PED-007",
                    "VENT-PED-008"
            };

            for (int i = 0; i < pedidos.length; i++) {

                verificarSinVenta(
                        servicio,
                        pedidos[i]
                );
            }

            verificarMontoTotalVentas(servicio, "0");
        }


        // 4. VALIDACIÓN DE LOS ESTADOS DEL PRIMER GRUPO

        EstadoPedido estadoPrimerGrupo =
                primeraEntregaEsperada || segundaEntregaEsperada
                        ? EstadoPedido.ENTREGADO
                        : EstadoPedido.CONFIRMADO;

        for (int i = 1; i <= 3; i++) {

            verificarEstadoPedido(
                    servicio,
                    "VENT-PED-00" + i,
                    estadoPrimerGrupo
            );
        }


        // 5. VALIDACIÓN DE LOS ESTADOS DEL SEGUNDO GRUPO

        EstadoPedido estadoSegundoGrupo =
                segundaEntregaEsperada
                        ? EstadoPedido.ENTREGADO
                        : EstadoPedido.CONFIRMADO;

        for (int i = 6; i <= 8; i++) {

            verificarEstadoPedido(
                    servicio,
                    "VENT-PED-00" + i,
                    estadoSegundoGrupo
            );
        }

        verificarCampo(
                "Cantidad acumulada de ventas",
                servicio.consultarHistorialVentas(),
                "Cantidad de ventas: ",
                obtenerCantidadVentasEsperadas(
                        primeraEntregaEsperada,
                        segundaEntregaEsperada
                )
        );
    }


    //**********************************************************************
    // MÉTODO OBTENER CANTIDAD DE VENTAS ESPERADAS
    //**********************************************************************

    private static int obtenerCantidadVentasEsperadas(
            boolean primeraEntregaEsperada,
            boolean segundaEntregaEsperada) {

        if (segundaEntregaEsperada) {

            return 6;
        }

        if (primeraEntregaEsperada) {

            return 3;
        }

        return 0;
    }


    //**********************************************************************
    // MÉTODO VERIFICAR PRIMER GRUPO DE VENTAS
    //**********************************************************************

    private static void verificarPrimerGrupoVentas(
            ServicioWeb servicio) {

        verificarVenta(
                servicio, "VENT-PED-001", "1795000"
        );

        verificarVenta(
                servicio, "VENT-PED-002", "1610000"
        );

        verificarVenta(
                servicio, "VENT-PED-003", "298000"
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR SEGUNDO GRUPO DE VENTAS
    //**********************************************************************

    private static void verificarSegundoGrupoVentas(
            ServicioWeb servicio) {

        verificarVenta(
                servicio, "VENT-PED-006", "2385000"
        );

        verificarVenta(
                servicio, "VENT-PED-007", "1972000"
        );

        verificarVenta(
                servicio, "VENT-PED-008", "350000"
        );
    }


    //**********************************************************************
    // MÉTODO CREAR CONFIGURACIÓN
    //**********************************************************************

    private static ConfiguracionSede crearConfiguracion()
            throws Exception {

        // Clase Files, método createTempDirectory().
        // Crea una carpeta independiente para no modificar
        // la información utilizada por las sedes reales.
        Path carpeta = Files.createTempDirectory(
                "PruebaConviTECVentas_"
        );

        String codigo =
                "PRUEBA_VENTAS_" + System.nanoTime();

        System.out.println("Código de sede: " + codigo);

        System.out.println("Carpeta de prueba: " + carpeta);

        // Clase ConfiguracionSede, constructor ConfiguracionSede().
        return new ConfiguracionSede(
                codigo,
                "Alajuela",
                "localhost",
                5672,
                "guest",
                "guest",
                8080,
                carpeta.toString(),
                RUTA_GRAFO,
                "Alajuela"
        );
    }


    //**********************************************************************
    // MÉTODO PREPARAR DATOS
    //**********************************************************************

    private static Path prepararDatos(
            ConfiguracionSede config) {

        mostrarTitulo("PREPARACION DEL INVENTARIO INICIAL");

        // Clase Sede, constructor Sede().
        Sede sede = new Sede(
                config.getCodigoSede(),
                config.getNombreSede()
        );

        // Clase ArbolAVL, constructor ArbolAVL().
        ArbolAVL<Producto> catalogo = new ArbolAVL<>();


        // Se registran los cinco productos de prueba
        // utilizando las estructuras existentes.
        for (int i = 0; i < CODIGOS.length; i++) {

            // Clase Producto, constructor Producto().
            Producto producto = new Producto(
                    CODIGOS[i],
                    NOMBRES[i],
                    "Producto de prueba " + NOMBRES[i],
                    "Tecnologia",
                    new BigDecimal(PRECIOS[i])
            );

            verificar(
                    "Registro en catálogo: " + CODIGOS[i],
                    true,
                    catalogo.insertar(producto)
            );

            // Clase ExistenciaProducto, constructor ExistenciaProducto().
            ExistenciaProducto existencia =
                    new ExistenciaProducto(
                            CODIGOS[i],
                            CANTIDADES[i]
                    );

            verificar(
                    "Registro en inventario: " + CODIGOS[i],
                    true,
                    sede.getInventario().registrarProducto(existencia)
            );
        }

        // Clase GestorPedidos, constructor GestorPedidos().
        GestorPedidos gestorPedidos = new GestorPedidos(sede);

        // Clase GestorArchivos, constructor GestorArchivos().
        GestorArchivos gestorArchivos = new GestorArchivos(
                config.getRutaDatos(),
                sede,
                gestorPedidos
        );

        // Clase GestorArchivos, método guardarCatalogo().
        gestorArchivos.guardarCatalogo(catalogo);

        // Clase GestorArchivos, método guardarTodo().
        gestorArchivos.guardarTodo();

        return gestorArchivos.getCarpetaSede();
    }


    //**********************************************************************
    // MÉTODO CREAR PEDIDO
    //**********************************************************************

    private static Pedido crearPedido(
            String id,
            String destino,
            int[] productos,
            int[] cantidades) {

        // Clase Pedido, constructor Pedido().
        Pedido pedido = new Pedido(id, destino);

        for (int i = 0; i < productos.length; i++) {

            int posicion = productos[i];

            // Clase DetallePedido, constructor DetallePedido().
            DetallePedido detalle = new DetallePedido(
                    CODIGOS[posicion],
                    cantidades[i],
                    new BigDecimal(PRECIOS[posicion])
            );

            // Clase Pedido, método agregarDetalle().
            pedido.agregarDetalle(detalle);
        }

        return pedido;
    }


    //**********************************************************************
    // MÉTODO REGISTRAR PEDIDO
    //**********************************************************************

    private static void registrarPedido(
            ServicioWeb servicio,
            Pedido pedido,
            EstadoPedido estadoEsperado) {

        // Clase ServicioWeb, método registrarPedido().
        String respuesta = servicio.registrarPedido(pedido);

        System.out.println(respuesta);

        verificar(
                "Estado del pedido " + pedido.getId(),
                estadoEsperado,
                pedido.getEstado()
        );

        String mensajeEsperado;

        if (estadoEsperado == EstadoPedido.CONFIRMADO) {

            mensajeEsperado = "PEDIDO CONFIRMADO: ";

        } else {

            mensajeEsperado = "PEDIDO PENDIENTE: ";
        }

        verificar(
                "Respuesta del pedido " + pedido.getId(),
                true,
                respuesta.startsWith(
                        mensajeEsperado + pedido.getId()
                )
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR INVENTARIO
    //**********************************************************************

    private static void verificarInventario(
            ServicioWeb servicio,
            int[] totales,
            int[] reservadas) {

        // Clase ServicioWeb, método consultarInventario().
        String inventario = servicio.consultarInventario();

        System.out.println(inventario);

        for (int i = 0; i < CODIGOS.length; i++) {

            String bloque = obtenerBloque(
                    inventario,
                    "Codigo: " + CODIGOS[i]
            );

            verificar(
                    "Existencia del producto " + CODIGOS[i],
                    true,
                    !bloque.isEmpty()
            );

            verificarContenido(
                    "Nombre de " + CODIGOS[i],
                    bloque,
                    "Nombre: " + NOMBRES[i]
            );

            verificarContenido(
                    "Precio de " + CODIGOS[i],
                    bloque,
                    "Precio unitario (CRC): " + PRECIOS[i]
            );

            verificarCampo(
                    "Cantidad total de " + CODIGOS[i],
                    bloque,
                    "Cantidad total: ",
                    totales[i]
            );

            verificarCampo(
                    "Cantidad reservada de " + CODIGOS[i],
                    bloque,
                    "Cantidad reservada: ",
                    reservadas[i]
            );

            verificarCampo(
                    "Cantidad disponible de " + CODIGOS[i],
                    bloque,
                    "Cantidad disponible: ",
                    totales[i] - reservadas[i]
            );
        }
    }


    //**********************************************************************
    // MÉTODO VERIFICAR HISTORIAL
    //**********************************************************************

    private static void verificarHistorial(
            ServicioWeb servicio,
            int pedidosEsperados,
            int ventasEsperadas) {

        String pedidos =
                servicio.consultarHistorialPedidos();

        String ventas =
                servicio.consultarHistorialVentas();

        System.out.println(pedidos);

        System.out.println(ventas);

        verificarCampo(
                "Cantidad de pedidos registrados",
                pedidos,
                "Cantidad de pedidos: ",
                pedidosEsperados
        );

        verificarCampo(
                "Cantidad de ventas registradas",
                ventas,
                "Cantidad de ventas: ",
                ventasEsperadas
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR ESTADO DEL PEDIDO
    //**********************************************************************

    private static void verificarEstadoPedido(
            ServicioWeb servicio,
            String idPedido,
            EstadoPedido estadoEsperado) {

        String historial =
                servicio.consultarHistorialPedidos();

        String bloque = obtenerBloque(
                historial,
                "Pedido: " + idPedido
        );

        verificar(
                "Existencia del pedido " + idPedido,
                true,
                !bloque.isEmpty()
        );

        verificarContenido(
                "Estado histórico del pedido " + idPedido,
                bloque,
                "Estado: " + estadoEsperado
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR VENTA
    //**********************************************************************

    private static void verificarVenta(
            ServicioWeb servicio,
            String idPedido,
            String montoEsperado) {

        String historial =
                servicio.consultarHistorialVentas()
                        .replace("\r\n", "\n");

        String identificador =
                "Pedido asociado: " + idPedido + "\n";

        int inicio = historial.indexOf(identificador);

        verificar(
                "Existencia de la venta del pedido " + idPedido,
                true,
                inicio >= 0
        );

        if (inicio == -1) {

            return;
        }

        int fin = historial.indexOf(
                "----------------------------------------",
                inicio
        );

        if (fin == -1) {

            fin = historial.length();
        }

        String bloque = historial.substring(inicio, fin);

        String montoObtenido = obtenerValorLinea(
                bloque,
                "Monto total (CRC): "
        );

        if (montoObtenido.isEmpty()) {

            verificar(
                    "Monto de la venta del pedido " + idPedido,
                    montoEsperado,
                    "Monto no encontrado"
            );

        } else {

            BigDecimal esperado =
                    new BigDecimal(montoEsperado);

            BigDecimal obtenido =
                    new BigDecimal(montoObtenido);

            verificar(
                    "Monto de la venta del pedido " + idPedido,
                    0,
                    esperado.compareTo(obtenido)
            );
        }

        verificar(
                "Una única venta asociada al pedido " + idPedido,
                -1,
                historial.indexOf(
                        identificador,
                        inicio + identificador.length()
                )
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR AUSENCIA DE VENTA
    //**********************************************************************

    private static void verificarSinVenta(
            ServicioWeb servicio,
            String idPedido) {

        String historial =
                servicio.consultarHistorialVentas()
                        .replace("\r\n", "\n");

        verificar(
                "No existe una venta asociada al pedido " + idPedido,
                false,
                historial.contains(
                        "Pedido asociado: " + idPedido + "\n"
                )
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR MONTO TOTAL DE VENTAS
    //**********************************************************************

    private static void verificarMontoTotalVentas(
            ServicioWeb servicio,
            String montoEsperado) {

        String historial =
                servicio.consultarHistorialVentas();

        String[] lineas = historial.split("\n");

        BigDecimal montoTotal = BigDecimal.ZERO;

        String prefijo = "Monto total (CRC): ";

        for (int i = 0; i < lineas.length; i++) {

            if (lineas[i].startsWith(prefijo)) {

                String valor = lineas[i].substring(
                        prefijo.length()
                ).trim();

                montoTotal = montoTotal.add(
                        new BigDecimal(valor)
                );
            }
        }

        BigDecimal esperado = new BigDecimal(montoEsperado);

        System.out.println(
                "Monto acumulado esperado: CRC "
                        + esperado.toPlainString()
        );

        System.out.println(
                "Monto acumulado obtenido: CRC "
                        + montoTotal.toPlainString()
        );

        verificar(
                "Monto acumulado de las ventas",
                0,
                esperado.compareTo(montoTotal)
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR ARCHIVOS
    //**********************************************************************

    private static void verificarArchivos(
            Path carpetaSede) throws Exception {

        for (int i = 0; i < ARCHIVOS.length; i++) {

            Path archivo = carpetaSede.resolve(ARCHIVOS[i]);

            boolean existe = Files.isRegularFile(archivo);

            verificar(
                    "Existencia de " + ARCHIVOS[i],
                    true,
                    existe
            );

            verificar(
                    "Contenido de " + ARCHIVOS[i],
                    true,
                    existe && Files.size(archivo) > 0
            );
        }
    }


    //**********************************************************************
    // MÉTODO OBTENER CONTENIDO DE LOS ARCHIVOS
    //**********************************************************************

    private static String[] obtenerContenidoArchivos(
            Path carpetaSede) throws Exception {

        String[] contenido = new String[ARCHIVOS.length];

        for (int i = 0; i < ARCHIVOS.length; i++) {

            // Clase Files, método readString().
            contenido[i] = Files.readString(
                    carpetaSede.resolve(ARCHIVOS[i])
            );
        }

        return contenido;
    }


    //**********************************************************************
    // MÉTODO VERIFICAR SERVICIO NO DISPONIBLE
    //**********************************************************************

    private static void verificarServicioNoDisponible(
            AplicacionConviTEC aplicacion) {

        boolean excepcionDetectada = false;

        try {

            aplicacion.obtenerServicioWeb();

        } catch (IllegalStateException e) {

            excepcionDetectada = true;

            System.out.println(
                    "Excepción controlada: " + e.getMessage()
            );
        }

        verificar(
                "Rechazo del acceso a una aplicación detenida",
                true,
                excepcionDetectada
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR CIERRE NO PERMITIDO
    //**********************************************************************

    private static void verificarCierreNoPermitido(
            AplicacionConviTEC aplicacion) {

        boolean excepcionDetectada = false;

        try {

            aplicacion.detener();

        } catch (IllegalStateException e) {

            excepcionDetectada = true;

            System.out.println(
                    "Excepción controlada: " + e.getMessage()
            );
        }

        verificar(
                "Rechazo del cierre de una aplicación detenida",
                true,
                excepcionDetectada
        );
    }


    //**********************************************************************
    // MÉTODO OBTENER VALOR DE UNA LÍNEA
    //**********************************************************************

    private static String obtenerValorLinea(
            String contenido,
            String prefijo) {

        String[] lineas = contenido.split("\n");

        for (int i = 0; i < lineas.length; i++) {

            if (lineas[i].startsWith(prefijo)) {

                return lineas[i].substring(
                        prefijo.length()
                ).trim();
            }
        }

        return "";
    }


    //**********************************************************************
    // MÉTODO OBTENER BLOQUE
    //**********************************************************************

    private static String obtenerBloque(
            String respuesta,
            String identificador) {

        respuesta = respuesta.replace("\r\n", "\n");

        int inicio = respuesta.indexOf(
                identificador + "\n"
        );

        if (inicio == -1) {

            return "";
        }

        int fin = respuesta.indexOf(
                "----------------------------------------",
                inicio
        );

        if (fin == -1) {

            fin = respuesta.length();
        }

        return respuesta.substring(inicio, fin);
    }


    //**********************************************************************
    // MÉTODO VERIFICAR CAMPO
    //**********************************************************************

    private static void verificarCampo(
            String descripcion,
            String respuesta,
            String prefijo,
            int esperado) {

        String obtenido = obtenerValorLinea(
                respuesta,
                prefijo
        );

        verificar(
                descripcion,
                String.valueOf(esperado),
                obtenido
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR CONTENIDO
    //**********************************************************************

    private static void verificarContenido(
            String descripcion,
            String respuesta,
            String contenidoEsperado) {

        respuesta = respuesta.replace("\r\n", "\n");

        verificar(
                descripcion,
                true,
                respuesta.contains(contenidoEsperado + "\n")
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR
    //**********************************************************************

    private static void verificar(
            String descripcion,
            Object esperado,
            Object obtenido) {

        pruebasEjecutadas++;

        boolean resultado = esperado.equals(obtenido);

        System.out.println();

        System.out.println(
                "PRUEBA " + pruebasEjecutadas + ": " + descripcion
        );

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


    //**********************************************************************
    // MÉTODO INICIAR ESCENARIO
    //**********************************************************************

    private static int iniciarEscenario(String titulo) {

        escenariosEjecutados++;

        escenarioAbierto = true;

        mostrarTitulo(titulo);

        return pruebasFallidas;
    }


    //**********************************************************************
    // MÉTODO FINALIZAR ESCENARIO
    //**********************************************************************

    private static void finalizarEscenario(
            int numero,
            int fallosIniciales) {

        escenarioAbierto = false;

        if (pruebasFallidas == fallosIniciales) {

            escenariosExitosos++;

            mostrarTitulo(
                    "RESULTADO DEL ESCENARIO " + numero + ": EXITOSO"
            );

        } else {

            escenariosFallidos++;

            mostrarTitulo(
                    "RESULTADO DEL ESCENARIO " + numero + ": FALLIDO"
            );
        }
    }


    //**********************************************************************
    // MÉTODO FINALIZAR ESCENARIO NO CONCLUYENTE
    //**********************************************************************

    private static void finalizarNoConcluyente(
            int numero,
            int fallosIniciales) {

        if (pruebasFallidas > fallosIniciales) {

            finalizarEscenario(numero, fallosIniciales);

        } else {

            escenarioAbierto = false;

            escenariosNoConcluyentes++;

            mostrarTitulo(
                    "RESULTADO DEL ESCENARIO "
                            + numero
                            + ": NO CONCLUYENTE"
            );
        }

        System.out.println(
                "No se ejecutarán los escenarios dependientes."
        );

        System.out.println(
                "Se recomienda repetir la prueba completa."
        );
    }


    //**********************************************************************
    // MÉTODO MOSTRAR TÍTULO
    //**********************************************************************

    private static void mostrarTitulo(String titulo) {

        System.out.println();

        System.out.println("==============================================");

        System.out.println(titulo);

        System.out.println("==============================================");
    }


    //**********************************************************************
    // MÉTODO MOSTRAR RESUMEN
    //**********************************************************************

    private static void mostrarResumen() {

        mostrarTitulo("RESUMEN GENERAL DE RESULTADOS");

        System.out.println("ESCENARIOS");

        System.out.println("Escenarios esperados: 7");

        System.out.println(
                "Escenarios ejecutados: " + escenariosEjecutados
        );

        System.out.println(
                "Escenarios exitosos: " + escenariosExitosos
        );

        System.out.println(
                "Escenarios fallidos: " + escenariosFallidos
        );

        System.out.println(
                "Escenarios no concluyentes: "
                        + escenariosNoConcluyentes
        );

        System.out.println(
                "Escenarios no ejecutados: "
                        + (7 - escenariosEjecutados)
        );

        System.out.println();

        System.out.println("VALIDACIONES");

        System.out.println(
                "Pruebas ejecutadas: " + pruebasEjecutadas
        );

        System.out.println(
                "Pruebas exitosas: " + pruebasExitosas
        );

        System.out.println(
                "Pruebas fallidas: " + pruebasFallidas
        );

        System.out.println();

        System.out.println("COBERTURA DE HORARIOS");

        System.out.println(
                "Solicitudes dentro del horario: "
                        + solicitudesAutorizadas
        );

        System.out.println(
                "Solicitudes fuera del horario: "
                        + solicitudesFueraHorario
        );

        if (solicitudesAutorizadas == 0) {

            System.out.println(
                    "PENDIENTE: Validar la generación efectiva "
                            + "de ventas dentro del horario autorizado."
            );
        }

        if (solicitudesFueraHorario == 0) {

            System.out.println(
                    "PENDIENTE: Validar el rechazo de entregas "
                            + "fuera del horario autorizado."
            );
        }

        System.out.println();

        if (pruebasFallidas > 0) {

            System.out.println(
                    "RESULTADO GENERAL: EXISTEN PRUEBAS FALLIDAS"
            );

        } else if (escenariosExitosos == 7) {

            System.out.println(
                    "RESULTADO GENERAL: PRUEBAS EXITOSAS"
            );

        } else {

            System.out.println(
                    "RESULTADO GENERAL: PRUEBAS INCOMPLETAS"
            );
        }

        System.out.println("==============================================");
    }
}
