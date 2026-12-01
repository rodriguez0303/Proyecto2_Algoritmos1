package convitec.coordinacion;

import convitec.estructuras.ListaEnlazada;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;
import convitec.inventario.InventarioGlobal;
import convitec.mensajeria.GestorMensajeria;
import convitec.mensajeria.MensajeInventario;
import convitec.mensajeria.MensajeInventario.TipoMensaje;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Reserva;
import convitec.modelo.Reserva.EstadoReserva;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;
import convitec.rutas.GrafoDistribucion;
import convitec.rutas.PlanificadorEntregas;

import java.math.BigDecimal;

// Pruebas de la Etapa 4 (Integrante 1): Asignacion, AsignacionInventario,
// CoordinadorAbastecimiento y CoordinadorReservas. SIN RabbitMQ y sin JUnit.
// Igual que InventarioGlobalTest: los GestorMensajeria no se conectan, todo
// lo que envían queda en "pendientes" y un hilo "cartero" lo entrega a las
// demás sedes con procesarMensaje(), como haría RabbitMQ.
// El coordinador de prueba usa un CoordinadorAbastecimiento que "cree" que
// hay conexión (hayConexion() devuelve true), porque el cartero la simula.
public class CoordinacionTest {

    private static int pasadas = 0;
    private static int fallidas = 0;

    private static final BigDecimal PRECIO = new BigDecimal("1000.00");

    ////////////////////////////////////////////////////////////////////////////////////////////////

    public static void main(String[] args) throws Exception {

        System.out.println("=== Pruebas de coordinación y reservas (Etapa 4) ===");

        probarAsignacion();
        probarAgregarAsignacion();
        probarMensajeDescuento();
        probarInventarioGlobalNuevo();

        probarConstructores();
        probarPlanVoraz();
        probarPedidoSoloLocal();
        probarPedidoConVariasSedes();
        probarProductoQueSoloTieneOtraSede();
        probarExistenciasInsuficientes();
        probarRechazoDeSedeRemota();
        probarRutaInalcanzable();
        probarCancelarPendiente();
        probarCancelarConfirmada();
        probarPedidoModificadoAntesDeConfirmar();
        probarSinConexion();
        probarCancelarPendientesAlApagar();
        probarPedidosInvalidos();

        System.out.println("\nResultado: " + pasadas + " pasadas, " + fallidas + " fallidas.");
        if (fallidas > 0) {
            System.exit(1);
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////
    // ESCENARIO DE TRES SEDES
    ////////////////////////////////////////////////////////////////////////////////////////////////

    // Liberia es la sede local. San José y Limón son remotas.
    // P1: Liberia 5, San José 10, Limón 3
    // P2: Liberia 0, San José 4,  Limón 8
    // P9: solo San José (6)
    private static class Red {
        Sede liberia, sanJose, limon;
        GestorMensajeria gL, gS, gM;
        InventarioGlobal igL, igS, igM;
        GestorPedidos pedidosL;
        CoordinadorReservas coord;
        Cartero cartero;

        Red() throws Exception {
            liberia = crearSede("LIBERIA", new String[]{"P1", "P2"}, new int[]{5, 0});
            sanJose = crearSede("SANJOSE", new String[]{"P1", "P2", "P9"}, new int[]{10, 4, 6});
            limon = crearSede("LIMON", new String[]{"P1", "P2"}, new int[]{3, 8});

            gL = new GestorMensajeria("LIBERIA");
            gS = new GestorMensajeria("SANJOSE");
            gM = new GestorMensajeria("LIMON");

            // Espera corta: si una sede no responde, la prueba no tarda 5 s.
            igL = new InventarioGlobal(liberia, gL, 1500);
            igS = new InventarioGlobal(sanJose, gS, 1500);
            igM = new InventarioGlobal(limon, gM, 1500);

            cartero = new Cartero(new GestorMensajeria[]{gL, gS, gM});
            cartero.start();

            // Cada sede anuncia su inventario y pide el de las demás.
            igL.sincronizar();
            igS.sincronizar();
            igM.sincronizar();
            cartero.esperarCalma();

            pedidosL = new GestorPedidos(liberia);
            CoordinadorAbastecimiento ab = new CoordinadorAbastecimiento(igL, gL) {
                @Override
                boolean hayConexion() {
                    return true;
                }
            };
            coord = new CoordinadorReservas(pedidosL, igL, gL, ab);
        }

        Pedido pedido(String id, String[] codigos, int[] cantidades) {
            Pedido p = new Pedido(id, "Destino");
            for (int i = 0; i < codigos.length; i++) {
                p.agregarDetalle(new DetallePedido(codigos[i], cantidades[i], PRECIO));
            }
            pedidosL.registrarPedido(p);
            return p;
        }

        void cerrar() {
            cartero.detener();
        }
    }

    private static Sede crearSede(String codigo, String[] codigos, int[] cantidades) {
        Sede sede = new Sede(codigo, "Sede " + codigo);
        for (int i = 0; i < codigos.length; i++) {
            sede.getInventario().registrarProducto(new ExistenciaProducto(codigos[i], cantidades[i]));
        }
        return sede;
    }

    private static int disp(Sede s, String p) {
        return s.getInventario().consultarDisponibles(p);
    }

    private static int total(Sede s, String p) {
        return s.getInventario().consultarCantidadTotal(p);
    }

    private static int res(Sede s, String p) {
        return s.getInventario().consultarCantidadReservada(p);
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////
    // CLASES DE APOYO
    ////////////////////////////////////////////////////////////////////////////////////////////////

    private static void probarAsignacion() {
        Asignacion a = new Asignacion(" P1 ", " SANJOSE ", 3);
        verificar("Asignacion recorta el código", a.getCodigoProducto().equals("P1"));
        verificar("Asignacion recorta la sede", a.getSede().equals("SANJOSE"));
        verificar("Asignacion guarda la cantidad", a.getCantidad() == 3);
        lanza("Asignacion cantidad 0", () -> new Asignacion("P1", "S", 0));
        lanza("Asignacion cantidad negativa", () -> new Asignacion("P1", "S", -2));
        lanza("Asignacion producto vacío", () -> new Asignacion(" ", "S", 1));
        lanza("Asignacion sede null", () -> new Asignacion("P1", null, 1));
    }

    private static void probarAgregarAsignacion() {
        AsignacionInventario asig = new AsignacionInventario("PED-1");
        verificar("asignación nace PENDIENTE", asig.getEstado() == EstadoReserva.PENDIENTE);
        asig.agregarAsignacion("P1", "LIBERIA", 2);
        asig.agregarAsignacion("P1", "SANJOSE", 3);
        asig.agregarAsignacion("P1", "LIBERIA", 4);
        verificar("misma pareja producto-sede se suma", asig.getCantidadAsignaciones() == 2);
        verificar("cantidad asignada de P1 = 9", asig.cantidadAsignada("P1") == 9);

        ListaEnlazada<Asignacion> copia = asig.obtenerAsignaciones();
        copia.agregar(new Asignacion("X", "Y", 1));
        verificar("obtenerAsignaciones devuelve copia", asig.getCantidadAsignaciones() == 2);

        asig.confirmar();
        lanza("no se agrega a una asignación confirmada", () -> asig.agregarAsignacion("P2", "LIMON", 1));
        lanza("no se confirma dos veces", asig::confirmar);
        asig.cancelar("prueba");
        verificar("cancelar desde CONFIRMADA", asig.getEstado() == EstadoReserva.CANCELADA);
        verificar("motivo guardado", asig.getMotivo().equals("prueba"));
        asig.cancelar("otro");
        verificar("cancelar dos veces conserva el primer motivo", asig.getMotivo().equals("prueba"));
        lanza("id de pedido vacío", () -> new AsignacionInventario(""));
    }

    private static void probarMensajeDescuento() {
        MensajeInventario m = new MensajeInventario(TipoMensaje.DESCUENTO, "LIBERIA", "SANJOSE", "P1", 4, "");
        MensajeInventario copia = MensajeInventario.desdeTexto(m.toTexto());
        verificar("DESCUENTO se serializa", copia.getTipo() == TipoMensaje.DESCUENTO && copia.getCantidad() == 4);
        lanza("DESCUENTO sin producto", () ->
                new MensajeInventario(TipoMensaje.DESCUENTO, "A", "B", null, 1, ""));
        lanza("DESCUENTO con cantidad 0", () ->
                new MensajeInventario(TipoMensaje.DESCUENTO, "A", "B", "P1", 0, ""));
    }

    private static void probarInventarioGlobalNuevo() {
        Sede s = crearSede("LIBERIA", new String[]{"P1"}, new int[]{10});
        GestorMensajeria g = new GestorMensajeria("LIBERIA");
        InventarioGlobal ig = new InventarioGlobal(s, g);
        ig.registrarSede(new Sede("LIMON", "Limón"));

        String[] codigos = ig.obtenerCodigosSedes();
        verificar("obtenerCodigosSedes: local primero",
                codigos.length == 2 && codigos[0].equals("LIBERIA") && codigos[1].equals("LIMON"));

        s.getInventario().reservarProducto("P1", 4);
        ig.descontarEnSede("LIBERIA", "P1", 3);
        verificar("descontarEnSede local baja total y reservadas",
                total(s, "P1") == 7 && res(s, "P1") == 1);

        int antes = g.getCantidadPendientes();
        ig.descontarEnSede("LIMON", "P1", 2);
        MensajeInventario ultimo = g.obtenerPendiente(g.getCantidadPendientes() - 1);
        verificar("descontarEnSede remoto envía DESCUENTO",
                g.getCantidadPendientes() == antes + 1 && ultimo.getTipo() == TipoMensaje.DESCUENTO
                        && ultimo.getSedeDestino().equals("LIMON"));
        lanza("descontarEnSede sede desconocida", () -> ig.descontarEnSede("CARTAGO", "P1", 1));
        lanza("descontarEnSede cantidad 0", () -> ig.descontarEnSede("LIBERIA", "P1", 0));
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////
    // COORDINADOR
    ////////////////////////////////////////////////////////////////////////////////////////////////

    private static void probarConstructores() {
        Sede lib = new Sede("LIBERIA", "Liberia");
        GestorMensajeria g = new GestorMensajeria("LIBERIA");
        InventarioGlobal ig = new InventarioGlobal(lib, g);
        GestorPedidos gp = new GestorPedidos(lib);

        lanza("coordinador sin gestor de pedidos", () -> new CoordinadorReservas(null, ig, g));
        lanza("coordinador sin inventario global", () -> new CoordinadorReservas(gp, null, g));
        lanza("coordinador sin mensajería", () -> new CoordinadorReservas(gp, ig, null));
        lanza("coordinador con pedidos de otra sede",
                () -> new CoordinadorReservas(new GestorPedidos(new Sede("LIMON", "L")), ig, g));
        lanza("abastecimiento con mensajería de otra sede",
                () -> new CoordinadorAbastecimiento(ig, new GestorMensajeria("LIMON")));
        verificar("coordinador válido se crea", new CoordinadorReservas(gp, ig, g).getCantidadAsignaciones() == 0);
    }

    private static void probarPlanVoraz() throws Exception {
        Red r = new Red();
        verificar("réplica de San José sincronizada", r.igL.consultarDisponibles("SANJOSE", "P1") == 10);

        // P1 x12: 5 de Liberia (local primero) y 7 de San José (la remota con más).
        // P2 x10: 8 de Limón (tiene más) y 2 de San José.
        Pedido p = new Pedido("PLAN", "Destino");
        p.agregarDetalle(new DetallePedido("P1", 12, PRECIO));
        p.agregarDetalle(new DetallePedido("P2", 10, PRECIO));
        AsignacionInventario asig = new AsignacionInventario("PLAN");
        asig.calcularAsignacion(p, r.igL);

        verificar("plan completo", asig.estaCompleta());
        verificar("plan cubre el pedido", asig.cubrePedido(p));
        verificar("plan tiene 4 filas", asig.getCantidadAsignaciones() == 4);
        ListaEnlazada<Asignacion> plan = asig.obtenerAsignaciones();
        verificar("1) P1 x5 de LIBERIA", es(plan.obtener(0), "P1", "LIBERIA", 5));
        verificar("2) P1 x7 de SANJOSE", es(plan.obtener(1), "P1", "SANJOSE", 7));
        verificar("3) P2 x8 de LIMON (mayor disponibilidad)", es(plan.obtener(2), "P2", "LIMON", 8));
        verificar("4) P2 x2 de SANJOSE", es(plan.obtener(3), "P2", "SANJOSE", 2));
        verificar("calcular no reserva nada", res(r.liberia, "P1") == 0);

        Pedido grande = new Pedido("PLAN2", "Destino");
        grande.agregarDetalle(new DetallePedido("P1", 30, PRECIO));
        AsignacionInventario a2 = new AsignacionInventario("PLAN2");
        a2.calcularAsignacion(grande, r.igL);
        verificar("plan incompleto si no alcanza", !a2.estaCompleta());
        verificar("motivo indica faltantes", a2.getMotivo().contains("P1 (faltan 12)"));
        lanza("calcular con pedido de otro id", () -> a2.calcularAsignacion(p, r.igL));

        p.agregarDetalle(new DetallePedido("P9", 1, PRECIO));
        verificar("cubrePedido detecta un producto nuevo", !asig.cubrePedido(p));
        r.cerrar();
    }

    private static void probarPedidoSoloLocal() throws Exception {
        Red r = new Red();
        Pedido p = r.pedido("L1", new String[]{"P1"}, new int[]{3});

        verificar("procesar pedido local", r.coord.procesarReserva(p));
        verificar("reserva PENDIENTE", r.coord.consultarEstado("L1") == EstadoReserva.PENDIENTE);
        verificar("3 unidades apartadas en Liberia", res(r.liberia, "P1") == 3);
        Reserva rc = r.coord.consultarEstadoReserva("L1");
        verificar("Reserva RC creada", rc != null && rc.getId().equals("RC-L1-1")
                && rc.getSedeOrigen().equals("LIBERIA") && rc.getEstado() == EstadoReserva.PENDIENTE);
        verificar("no se procesa dos veces", !r.coord.procesarReserva(p));

        r.coord.confirmarReserva("L1");
        r.cartero.esperarCalma();
        verificar("pedido CONFIRMADO", p.getEstado() == EstadoPedido.CONFIRMADO);
        verificar("reserva CONFIRMADA", r.coord.consultarEstado("L1") == EstadoReserva.CONFIRMADA);
        verificar("Reserva RC confirmada", rc.getEstado() == EstadoReserva.CONFIRMADA);
        verificar("Liberia: 3 reservadas por GestorPedidos, total 5",
                res(r.liberia, "P1") == 3 && total(r.liberia, "P1") == 5);
        verificar("sin unidades en curso", r.coord.getAbastecimiento().getCantidadEnCurso() == 0);
        lanza("no se confirma dos veces", () -> r.coord.confirmarReserva("L1"));

        // El flujo normal de entrega y venta sigue funcionando.
        verificar("iniciar entrega", r.pedidosL.iniciarEntrega("L1"));
        verificar("completar entrega", r.pedidosL.completarEntrega("L1", "V-1"));
        verificar("venta registrada", r.pedidosL.buscarVenta("V-1") != null);
        verificar("Liberia: total 2 y 0 reservadas", total(r.liberia, "P1") == 2 && res(r.liberia, "P1") == 0);
        lanza("no se cancela un pedido entregado", () -> r.coord.cancelarReserva("L1"));
        r.cerrar();
    }

    private static void probarPedidoConVariasSedes() throws Exception {
        Red r = new Red();
        Pedido p = r.pedido("M1", new String[]{"P1", "P2"}, new int[]{8, 6});
        // Plan: P1 5 LIBERIA + 3 SANJOSE ; P2 6 LIMON

        verificar("procesar pedido de varias sedes", r.coord.procesarReserva(p));
        r.cartero.esperarCalma();
        verificar("San José apartó 3 de P1", res(r.sanJose, "P1") == 3);
        verificar("Limón apartó 6 de P2", res(r.limon, "P2") == 6);
        verificar("Liberia apartó 5 de P1", res(r.liberia, "P1") == 5);
        verificar("se registran 3 reservas RC", r.coord.obtenerReservas("M1").tamaño() == 3);
        verificar("réplica de Limón actualizada", r.igL.consultarDisponibles("LIMON", "P2") == 2);

        r.coord.confirmarReserva("M1");
        r.cartero.esperarCalma();
        verificar("pedido CONFIRMADO", p.getEstado() == EstadoPedido.CONFIRMADO);
        verificar("Liberia recibe 3 de P1 (total 8, todo reservado)",
                total(r.liberia, "P1") == 8 && res(r.liberia, "P1") == 8);
        verificar("Liberia recibe 6 de P2 (total 6, todo reservado)",
                total(r.liberia, "P2") == 6 && res(r.liberia, "P2") == 6);
        verificar("San José rebajó 3 (total 7, 0 reservadas)",
                total(r.sanJose, "P1") == 7 && res(r.sanJose, "P1") == 0);
        verificar("Limón rebajó 6 (total 2, 0 reservadas)",
                total(r.limon, "P2") == 2 && res(r.limon, "P2") == 0);
        verificar("réplica de San José en Liberia", r.igL.consultarDisponibles("SANJOSE", "P1") == 7);

        verificar("iniciar entrega", r.pedidosL.iniciarEntrega("M1"));
        verificar("completar entrega", r.pedidosL.completarEntrega("M1", "V-M1"));
        verificar("Liberia queda en 0 de P1 y P2", total(r.liberia, "P1") == 0 && total(r.liberia, "P2") == 0);
        int global = r.igL.consultarDisponiblesGlobal("P1");
        verificar("unidades globales de P1 = 18 - 8 = 10", global == 10);
        r.cerrar();
    }

    private static void probarProductoQueSoloTieneOtraSede() throws Exception {
        Red r = new Red();
        verificar("Liberia no tiene P9", !r.liberia.getInventario().contieneProducto("P9"));
        Pedido p = r.pedido("S9", new String[]{"P9"}, new int[]{2});
        verificar("procesar P9", r.coord.procesarReserva(p));
        r.coord.confirmarReserva("S9");
        r.cartero.esperarCalma();
        verificar("P9 queda registrado en Liberia con 2 reservadas",
                total(r.liberia, "P9") == 2 && res(r.liberia, "P9") == 2);
        verificar("San José queda con 4 de P9", total(r.sanJose, "P9") == 4);
        r.cerrar();
    }

    private static void probarExistenciasInsuficientes() throws Exception {
        Red r = new Red();
        Pedido p = r.pedido("X1", new String[]{"P1"}, new int[]{50});
        verificar("pedido imposible devuelve false", !r.coord.procesarReserva(p));
        verificar("pedido CANCELADO", p.getEstado() == EstadoPedido.CANCELADO);
        verificar("reserva CANCELADA", r.coord.consultarEstado("X1") == EstadoReserva.CANCELADA);
        verificar("motivo de insuficiencia", r.coord.consultarMotivo("X1").contains("insuficientes"));
        verificar("no queda nada apartado", res(r.liberia, "P1") == 0);
        verificar("no hay Reserva RC", r.coord.consultarEstadoReserva("X1") == null);
        r.cerrar();
    }

    private static void probarRechazoDeSedeRemota() throws Exception {
        Red r = new Red();
        // San José vende 9 de P1 por su cuenta SIN avisar: la réplica de
        // Liberia sigue creyendo que tiene 10.
        r.sanJose.getInventario().reservarProducto("P1", 9);
        verificar("réplica desactualizada", r.igL.consultarDisponibles("SANJOSE", "P1") == 10);

        Pedido p = r.pedido("R1", new String[]{"P1"}, new int[]{12}); // 5 local + 7 San José
        verificar("San José rechaza y procesar devuelve false", !r.coord.procesarReserva(p));
        r.cartero.esperarCalma();
        verificar("motivo menciona a San José", r.coord.consultarMotivo("R1").contains("SANJOSE"));
        verificar("compensación: Liberia liberó sus 5", res(r.liberia, "P1") == 0);
        verificar("San José solo tiene sus 9 propias", res(r.sanJose, "P1") == 9);
        verificar("pedido CANCELADO", p.getEstado() == EstadoPedido.CANCELADO);
        r.cerrar();
    }

    private static void probarRutaInalcanzable() throws Exception {
        Red r = new Red();
        GrafoDistribucion grafo = new GrafoDistribucion();
        grafo.agregarVertice("LIBERIA");
        grafo.agregarVertice("Cañas");
        grafo.agregarVertice("Heredia");
        grafo.agregarConexion(0, 1, 65); // Heredia queda aislado de Liberia.
        r.coord.configurarValidacionRuta(new PlanificadorEntregas(grafo, r.pedidosL, "LIBERIA"));

        Pedido malo = new Pedido("G1", "Heredia");
        malo.agregarDetalle(new DetallePedido("P1", 1, PRECIO));
        r.pedidosL.registrarPedido(malo);
        verificar("destino inalcanzable devuelve false", !r.coord.procesarReserva(malo));
        verificar("pedido cancelado por ruta", malo.getEstado() == EstadoPedido.CANCELADO);
        verificar("motivo de ruta", r.coord.consultarMotivo("G1").contains("inalcanzable"));
        verificar("no se apartó nada", res(r.liberia, "P1") == 0);

        Pedido bueno = new Pedido("G2", "Cañas");
        bueno.agregarDetalle(new DetallePedido("P1", 1, PRECIO));
        r.pedidosL.registrarPedido(bueno);
        verificar("destino alcanzable se procesa", r.coord.procesarReserva(bueno));
        r.cerrar();
    }

    private static void probarCancelarPendiente() throws Exception {
        Red r = new Red();
        Pedido p = r.pedido("C1", new String[]{"P1"}, new int[]{9}); // 5 local + 4 San José
        r.coord.procesarReserva(p);
        r.cartero.esperarCalma();
        verificar("antes: San José apartó 4", res(r.sanJose, "P1") == 4);

        r.coord.cancelarReserva("C1");
        r.cartero.esperarCalma();
        verificar("cancelar devuelve las locales", res(r.liberia, "P1") == 0);
        verificar("cancelar devuelve las remotas (LIBERACION)", res(r.sanJose, "P1") == 0);
        verificar("pedido CANCELADO", p.getEstado() == EstadoPedido.CANCELADO);
        verificar("reservas RC canceladas",
                r.coord.consultarEstadoReserva("C1").getEstado() == EstadoReserva.CANCELADA);
        r.coord.cancelarReserva("C1");
        verificar("cancelar dos veces no falla", r.coord.consultarEstado("C1") == EstadoReserva.CANCELADA);
        lanza("cancelar pedido sin reserva", () -> r.coord.cancelarReserva("NO-EXISTE"));
        lanza("confirmar una cancelada", () -> r.coord.confirmarReserva("C1"));
        r.cerrar();
    }

    private static void probarCancelarConfirmada() throws Exception {
        Red r = new Red();
        Pedido p = r.pedido("C2", new String[]{"P1"}, new int[]{7}); // 5 local + 2 San José
        r.coord.procesarReserva(p);
        r.coord.confirmarReserva("C2");
        r.cartero.esperarCalma();

        r.coord.cancelarReserva("C2");
        verificar("pedido confirmado se cancela", p.getEstado() == EstadoPedido.CANCELADO);
        verificar("las 7 unidades quedan disponibles en Liberia",
                disp(r.liberia, "P1") == 7 && res(r.liberia, "P1") == 0);
        verificar("estado CANCELADA", r.coord.consultarEstado("C2") == EstadoReserva.CANCELADA);
        r.cerrar();
    }

    private static void probarPedidoModificadoAntesDeConfirmar() throws Exception {
        Red r = new Red();
        Pedido p = r.pedido("D1", new String[]{"P1"}, new int[]{7});
        r.coord.procesarReserva(p);
        p.agregarDetalle(new DetallePedido("P2", 1, PRECIO)); // cambia después del plan

        lanza("confirmar un pedido modificado", () -> r.coord.confirmarReserva("D1"));
        r.cartero.esperarCalma();
        verificar("se cancela la reserva", r.coord.consultarEstado("D1") == EstadoReserva.CANCELADA);
        verificar("se devuelven las unidades", res(r.liberia, "P1") == 0 && res(r.sanJose, "P1") == 0);
        verificar("pedido CANCELADO", p.getEstado() == EstadoPedido.CANCELADO);
        r.cerrar();
    }

    private static void probarSinConexion() throws Exception {
        Red r = new Red();
        // Coordinador REAL: el gestor no está conectado a RabbitMQ.
        CoordinadorReservas real = new CoordinadorReservas(r.pedidosL, r.igL, r.gL);

        Pedido local = r.pedido("N1", new String[]{"P1"}, new int[]{2});
        verificar("sin conexión, un pedido solo local sí se procesa", real.procesarReserva(local));

        Pedido remoto = r.pedido("N2", new String[]{"P2"}, new int[]{2});
        long inicio = System.currentTimeMillis();
        verificar("sin conexión, uno que requiere otra sede falla", !real.procesarReserva(remoto));
        verificar("falla de inmediato (sin esperar respuesta)", System.currentTimeMillis() - inicio < 1000);
        verificar("motivo de conexión", real.consultarMotivo("N2").contains("conexión"));
        r.cerrar();
    }

    private static void probarCancelarPendientesAlApagar() throws Exception {
        Red r = new Red();
        r.coord.procesarReserva(r.pedido("A1", new String[]{"P1"}, new int[]{2}));
        r.coord.procesarReserva(r.pedido("A2", new String[]{"P2"}, new int[]{3}));
        Pedido p3 = r.pedido("A3", new String[]{"P1"}, new int[]{1});
        r.coord.procesarReserva(p3);
        r.coord.confirmarReserva("A3");
        r.cartero.esperarCalma();

        verificar("cancelarPendientes cancela 2", r.coord.cancelarPendientes() == 2);
        r.cartero.esperarCalma();
        verificar("la confirmada se conserva", p3.getEstado() == EstadoPedido.CONFIRMADO);
        verificar("Liberia solo conserva la reserva de A3", res(r.liberia, "P1") == 1);
        verificar("Limón no conserva unidades apartadas", res(r.limon, "P2") == 0);
        r.cerrar();
    }

    private static void probarPedidosInvalidos() throws Exception {
        Red r = new Red();
        verificar("pedido null", !r.coord.procesarReserva(null));
        Pedido suelto = new Pedido("Z1", "Destino");
        suelto.agregarDetalle(new DetallePedido("P1", 1, PRECIO));
        verificar("pedido no registrado en el gestor", !r.coord.procesarReserva(suelto));
        Pedido vacio = r.pedido("Z2", new String[]{}, new int[]{});
        verificar("pedido sin productos", !r.coord.procesarReserva(vacio));
        verificar("estado de un pedido nunca procesado es null", r.coord.consultarEstado("Z9") == null);
        lanza("confirmar pedido sin reserva", () -> r.coord.confirmarReserva("Z9"));
        r.cerrar();
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////
    // AUXILIARES
    ////////////////////////////////////////////////////////////////////////////////////////////////

    private static boolean es(Asignacion a, String p, String s, int c) {
        return a.getCodigoProducto().equals(p) && a.getSede().equals(s) && a.getCantidad() == c;
    }

    private static void verificar(String nombre, boolean condicion) {
        if (condicion) {
            pasadas++;
            System.out.println("  OK    " + nombre);
        } else {
            fallidas++;
            System.out.println("  FALLA " + nombre);
        }
    }

    private static void lanza(String nombre, Runnable accion) {
        try {
            accion.run();
            verificar(nombre + " (debía lanzar excepción)", false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            verificar(nombre, true);
        }
    }

    ////////////////////////////////////////////////////////////////////////////////////////////////

    // Hilo que simula a RabbitMQ: entrega los pendientes de cada gestor a
    // las demás sedes (misma idea que en InventarioGlobalTest).
    private static class Cartero extends Thread {

        private final GestorMensajeria[] gestores;
        private final int[] entregados;
        private volatile boolean activo = true;

        Cartero(GestorMensajeria[] gestores) {
            this.gestores = gestores;
            this.entregados = new int[gestores.length];
            setDaemon(true);
        }

        @Override
        public void run() {
            while (activo) {
                if (!repartir()) {
                    try {
                        Thread.sleep(2);
                    } catch (InterruptedException e) {
                        return;
                    }
                }
            }
        }

        private boolean repartir() {
            boolean hubo = false;
            for (int i = 0; i < gestores.length; i++) {
                while (entregados[i] < gestores[i].getCantidadPendientes()) {
                    MensajeInventario m = gestores[i].obtenerPendiente(entregados[i]);
                    entregados[i]++;
                    hubo = true;
                    for (int j = 0; j < gestores.length; j++) {
                        if (j != i) {
                            gestores[j].procesarMensaje(m);
                        }
                    }
                }
            }
            return hubo;
        }

        // Espera hasta que todo lo enviado se haya entregado (y un poco más
        // para que terminen las respuestas en cadena).
        void esperarCalma() throws InterruptedException {
            for (int intento = 0; intento < 500; intento++) {
                boolean calma = true;
                for (int i = 0; i < gestores.length; i++) {
                    if (entregados[i] < gestores[i].getCantidadPendientes()) {
                        calma = false;
                    }
                }
                if (calma) {
                    Thread.sleep(20);
                    boolean sigue = true;
                    for (int i = 0; i < gestores.length; i++) {
                        if (entregados[i] < gestores[i].getCantidadPendientes()) {
                            sigue = false;
                        }
                    }
                    if (sigue) {
                        return;
                    }
                }
                Thread.sleep(5);
            }
        }

        void detener() {
            activo = false;
        }
    }
}
