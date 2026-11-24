package convitec.inventario;

import convitec.mensajeria.GestorMensajeria;
import convitec.mensajeria.MensajeInventario;
import convitec.mensajeria.MensajeInventario.TipoMensaje;
import convitec.modelo.Sede;

// Pruebas de InventarioGlobal SIN necesitar RabbitMQ.
// Los gestores se crean sin conectar, así que todo lo que envían queda en
// su lista de pendientes. Un hilo "cartero" toma esos pendientes y los
// entrega a la otra sede con procesarMensaje(), igual que haría
// RabbitMQ. Así se prueba el protocolo completo entre dos sedes.
public class InventarioGlobalTest {

    private static int pasadas = 0;
    private static int fallidas = 0;

    ////////////////////////////////////////////////////////////

    public static void main(String[] args) throws Exception {

        System.out.println("=== Pruebas de InventarioGlobal ===");

        probarConstructor();
        probarRegistrarSede();
        probarOperacionesLocales();
        probarReplicas();
        probarConsultas();
        probarDosSedesConCartero();
        probarReservaSinRespuestaYConfirmacionTardia();
        probarLiberacionInvalidaRemota();

        System.out.println("\nResultado: " + pasadas + " pasadas, " + fallidas + " fallidas.");
        if (fallidas > 0) {
            System.exit(1);
        }
    }

    ////////////////////////////////////////////////////////////

    // Crea una sede con productos iniciales: codigos[i] con cantidades[i].
    private static Sede crearSede(String codigo, String[] codigos, int[] cantidades) {
        Sede sede = new Sede(codigo, "Sede " + codigo);
        for (int i = 0; i < codigos.length; i++) {
            sede.getInventario().registrarProducto(new ExistenciaProducto(codigos[i], cantidades[i]));
        }
        return sede;
    }

    // Último mensaje que la sede dejó pendiente de envío.
    private static MensajeInventario ultimoEnviado(GestorMensajeria g) {
        return g.obtenerPendiente(g.getCantidadPendientes() - 1);
    }

    ////////////////////////////////////////////////////////////

    private static void probarConstructor() {
        Sede liberia = new Sede("LIBERIA", "Liberia");
        lanza("sede null", () -> new InventarioGlobal(null, new GestorMensajeria("LIBERIA")));
        lanza("gestor null", () -> new InventarioGlobal(liberia, null));
        lanza("gestor de otra sede", () -> new InventarioGlobal(liberia, new GestorMensajeria("LIMON")));
        lanza("espera no positiva", () -> new InventarioGlobal(liberia, new GestorMensajeria("LIBERIA"), 0));

        InventarioGlobal g = new InventarioGlobal(liberia, new GestorMensajeria("LIBERIA"));
        verificar("al crear solo existe la sede local", g.getCantidadSedes() == 1);
        verificar("getSedeLocal", g.getSedeLocal() == liberia);
    }

    ////////////////////////////////////////////////////////////

    private static void probarRegistrarSede() {
        InventarioGlobal g = new InventarioGlobal(new Sede("LIBERIA", "Liberia"),
                new GestorMensajeria("LIBERIA"));

        verificar("registrar null devuelve false", !g.registrarSede(null));
        verificar("registrar réplica de Limón", g.registrarSede(new Sede("LIMON", "Limón")));
        verificar("código duplicado devuelve false", !g.registrarSede(new Sede("LIMON", "Otra")));
        verificar("no se puede registrar otra con el código local", !g.registrarSede(new Sede("LIBERIA", "X")));
        verificar("quedan 2 sedes", g.getCantidadSedes() == 2);
    }

    ////////////////////////////////////////////////////////////

    private static void probarOperacionesLocales() {
        GestorMensajeria gestor = new GestorMensajeria("LIBERIA");
        InventarioGlobal g = new InventarioGlobal(
                crearSede("LIBERIA", new String[]{"P1"}, new int[]{10}), gestor);

        verificar("disponibles locales iniciales", g.consultarDisponibles("LIBERIA", "P1") == 10);
        verificar("reservar 3 en la sede local", g.reservarEnSede("LIBERIA", "P1", 3));
        verificar("quedan 7 disponibles", g.consultarDisponibles("LIBERIA", "P1") == 7);

        MensajeInventario aviso = ultimoEnviado(gestor);
        verificar("tras reservar se difunde SINCRONIZACION con 7",
                aviso.getTipo() == TipoMensaje.SINCRONIZACION && aviso.esDifusion()
                        && aviso.getCantidad() == 7);

        int enviadosAntes = gestor.getCantidadPendientes();
        verificar("reservar más de lo disponible devuelve false", !g.reservarEnSede("LIBERIA", "P1", 8));
        verificar("reservar 0 devuelve false", !g.reservarEnSede("LIBERIA", "P1", 0));
        verificar("reservar negativo devuelve false", !g.reservarEnSede("LIBERIA", "P1", -2));
        verificar("producto inexistente devuelve false", !g.reservarEnSede("LIBERIA", "NO", 1));
        verificar("producto null devuelve false", !g.reservarEnSede("LIBERIA", null, 1));
        verificar("sede inexistente devuelve false", !g.reservarEnSede("CARTAGO", "P1", 1));
        verificar("una reserva fallida no envía mensajes", gestor.getCantidadPendientes() == enviadosAntes);

        g.liberarEnSede("LIBERIA", "P1", 2);
        verificar("liberar 2 deja 9 disponibles", g.consultarDisponibles("LIBERIA", "P1") == 9);
        verificar("tras liberar se difunde SINCRONIZACION con 9", ultimoEnviado(gestor).getCantidad() == 9);

        lanza("liberar más de lo reservado", () -> g.liberarEnSede("LIBERIA", "P1", 5));
        lanza("liberar 0", () -> g.liberarEnSede("LIBERIA", "P1", 0));
        lanza("liberar en sede inexistente", () -> g.liberarEnSede("CARTAGO", "P1", 1));
        lanza("liberar producto vacío", () -> g.liberarEnSede("LIBERIA", " ", 1));
    }

    ////////////////////////////////////////////////////////////

    private static void probarReplicas() {
        GestorMensajeria gestor = new GestorMensajeria("LIBERIA");
        InventarioGlobal g = new InventarioGlobal(
                crearSede("LIBERIA", new String[]{"P1"}, new int[]{10}), gestor);
        g.registrarSede(new Sede("LIMON", "Limón"));

        verificar("réplica vacía responde 0", g.consultarDisponibles("LIMON", "P1") == 0);

        gestor.procesarMensaje(sincronizacion("LIMON", "P1", 5));
        verificar("SINCRONIZACION crea el producto en la réplica", g.consultarDisponibles("LIMON", "P1") == 5);

        gestor.procesarMensaje(sincronizacion("LIMON", "P1", 2));
        verificar("SINCRONIZACION que baja la cantidad", g.consultarDisponibles("LIMON", "P1") == 2);

        gestor.procesarMensaje(sincronizacion("LIMON", "P1", 8));
        verificar("SINCRONIZACION que sube la cantidad", g.consultarDisponibles("LIMON", "P1") == 8);

        gestor.procesarMensaje(sincronizacion("LIMON", "P1", 0));
        verificar("SINCRONIZACION con producto agotado", g.consultarDisponibles("LIMON", "P1") == 0);

        gestor.procesarMensaje(sincronizacion("LIMON", "P1", 8));
        verificar("disponibilidad global = local + réplica", g.consultarDisponiblesGlobal("P1") == 18);
        verificar("la réplica no modifica el inventario local", g.consultarDisponibles("LIBERIA", "P1") == 10);

        gestor.procesarMensaje(sincronizacion("SANJOSE", "P1", 4));
        verificar("una sede desconocida se registra al sincronizar", g.getCantidadSedes() == 3);
        verificar("y su réplica queda con el valor recibido", g.consultarDisponibles("SANJOSE", "P1") == 4);
        verificar("global con tres sedes", g.consultarDisponiblesGlobal("P1") == 22);
    }

    private static MensajeInventario sincronizacion(String origen, String producto, int cantidad) {
        return new MensajeInventario(TipoMensaje.SINCRONIZACION, origen,
                MensajeInventario.DESTINO_TODAS, producto, cantidad, "");
    }

    ////////////////////////////////////////////////////////////

    private static void probarConsultas() {
        GestorMensajeria gestor = new GestorMensajeria("LIBERIA");
        new InventarioGlobal(crearSede("LIBERIA", new String[]{"P1", "P2"}, new int[]{10, 3}), gestor);

        gestor.procesarMensaje(new MensajeInventario(TipoMensaje.CONSULTA, "LIMON", "LIBERIA", "P2", 0, ""));
        MensajeInventario r = ultimoEnviado(gestor);
        verificar("CONSULTA de un producto se responde con RESPUESTA_CONSULTA",
                r.getTipo() == TipoMensaje.RESPUESTA_CONSULTA && r.getSedeDestino().equals("LIMON")
                        && r.getCantidad() == 3);

        int antes = gestor.getCantidadPendientes();
        gestor.procesarMensaje(new MensajeInventario(TipoMensaje.CONSULTA, "LIMON", "TODAS", null, 0, ""));
        verificar("CONSULTA sin producto se responde con una SINCRONIZACION por producto",
                gestor.getCantidadPendientes() == antes + 2
                        && ultimoEnviado(gestor).getTipo() == TipoMensaje.SINCRONIZACION
                        && ultimoEnviado(gestor).getSedeDestino().equals("LIMON"));
    }

    ////////////////////////////////////////////////////////////

    private static void probarDosSedesConCartero() throws Exception {
        GestorMensajeria gestorA = new GestorMensajeria("LIBERIA");
        GestorMensajeria gestorB = new GestorMensajeria("LIMON");

        Sede liberia = crearSede("LIBERIA", new String[]{"P1"}, new int[]{10});
        Sede limon = crearSede("LIMON", new String[]{"P1", "P2"}, new int[]{4, 6});

        InventarioGlobal a = new InventarioGlobal(liberia, gestorA, 2000);
        InventarioGlobal b = new InventarioGlobal(limon, gestorB, 2000);
        a.registrarSede(new Sede("LIMON", "Limón"));
        b.registrarSede(new Sede("LIBERIA", "Liberia"));

        Cartero cartero = new Cartero(new GestorMensajeria[]{gestorA, gestorB});
        cartero.start();

        // Arranque: cada sede difunde su inventario y pide el de las demás.
        a.sincronizar();
        b.sincronizar();
        cartero.esperarCalma();
        verificar("A conoce el P2 de Limón tras sincronizar", a.consultarDisponibles("LIMON", "P2") == 6);
        verificar("B conoce el P1 de Liberia tras sincronizar", b.consultarDisponibles("LIBERIA", "P1") == 10);
        verificar("disponibilidad global de P1 vista desde A", a.consultarDisponiblesGlobal("P1") == 14);

        // Reserva remota aceptada.
        verificar("A reserva 4 de P2 en Limón", a.reservarEnSede("LIMON", "P2", 4));
        cartero.esperarCalma();
        verificar("el inventario REAL de Limón quedó con 4 reservadas",
                limon.getInventario().consultarCantidadReservada("P2") == 4);
        verificar("la réplica de A se actualizó a 2", a.consultarDisponibles("LIMON", "P2") == 2);

        // Reserva remota rechazada por falta de unidades.
        verificar("A no puede reservar 3 de P2 (solo hay 2)", !a.reservarEnSede("LIMON", "P2", 3));
        verificar("A no puede reservar un producto que Limón no tiene", !a.reservarEnSede("LIMON", "P9", 1));
        verificar("los rechazos no cambian las reservas reales",
                limon.getInventario().consultarCantidadReservada("P2") == 4);

        // Liberación remota.
        a.liberarEnSede("LIMON", "P2", 4);
        cartero.esperarCalma();
        verificar("liberación remota deja 0 reservadas en Limón",
                limon.getInventario().consultarCantidadReservada("P2") == 0);
        verificar("la réplica de A vuelve a 6", a.consultarDisponibles("LIMON", "P2") == 6);

        // Reserva local en B, se refleja en A.
        verificar("B reserva 1 de P1 en su propia sede", b.reservarEnSede("LIMON", "P1", 1));
        cartero.esperarCalma();
        verificar("A ve el cambio de Limón en P1", a.consultarDisponibles("LIMON", "P1") == 3);

        cartero.detener();
    }

    ////////////////////////////////////////////////////////////

    private static void probarReservaSinRespuestaYConfirmacionTardia() {
        GestorMensajeria gestor = new GestorMensajeria("LIBERIA");
        InventarioGlobal g = new InventarioGlobal(
                crearSede("LIBERIA", new String[]{"P1"}, new int[]{10}), gestor, 200);
        g.registrarSede(new Sede("LIMON", "Limón"));

        long inicio = System.currentTimeMillis();
        boolean resultado = g.reservarEnSede("LIMON", "P1", 2);
        long duracion = System.currentTimeMillis() - inicio;

        verificar("sin respuesta, la reserva remota devuelve false", !resultado);
        verificar("y no espera más de lo configurado", duracion >= 190 && duracion < 1500);

        MensajeInventario reserva = ultimoEnviado(gestor);
        verificar("se envió una RESERVA a Limón",
                reserva.getTipo() == TipoMensaje.RESERVA && reserva.getSedeDestino().equals("LIMON"));

        // Llega tarde la confirmación de esa reserva.
        gestor.procesarMensaje(new MensajeInventario(TipoMensaje.CONFIRMACION, "LIMON", "LIBERIA",
                "P1", 2, reserva.getId()));

        MensajeInventario compensa = ultimoEnviado(gestor);
        verificar("una CONFIRMACION tardía genera una LIBERACION compensatoria",
                compensa.getTipo() == TipoMensaje.LIBERACION && compensa.getSedeDestino().equals("LIMON")
                        && compensa.getCodigoProducto().equals("P1") && compensa.getCantidad() == 2);

        int antes = gestor.getCantidadPendientes();
        gestor.procesarMensaje(new MensajeInventario(TipoMensaje.RECHAZO, "LIMON", "LIBERIA",
                "P1", 2, "otro-id"));
        verificar("un RECHAZO tardío no genera mensajes", gestor.getCantidadPendientes() == antes);
    }

    ////////////////////////////////////////////////////////////

    private static void probarLiberacionInvalidaRemota() {
        GestorMensajeria gestor = new GestorMensajeria("LIMON");
        Sede limon = crearSede("LIMON", new String[]{"P1"}, new int[]{5});
        new InventarioGlobal(limon, gestor);

        boolean sinCaida = true;
        try {
            gestor.procesarMensaje(new MensajeInventario(TipoMensaje.LIBERACION, "LIBERIA", "LIMON", "P1", 3, ""));
            gestor.procesarMensaje(new MensajeInventario(TipoMensaje.LIBERACION, "LIBERIA", "LIMON", "NO", 1, ""));
        } catch (RuntimeException e) {
            sinCaida = false;
        }
        verificar("una LIBERACION inválida recibida no tumba la sede", sinCaida);
        verificar("y no altera el inventario", limon.getInventario().consultarDisponibles("P1") == 5);
    }

    ////////////////////////////////////////////////////////////

    // Hilo que simula a RabbitMQ entre gestores sin conexión: revisa los
    // pendientes de cada gestor y entrega los nuevos a su destino.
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
                    dormir(5);
                }
            }
        }

        // Entrega los mensajes nuevos. Devuelve true si entregó alguno.
        private synchronized boolean repartir() {
            boolean huboEntregas = false;
            for (int i = 0; i < gestores.length; i++) {
                while (entregados[i] < gestores[i].getCantidadPendientes()) {
                    MensajeInventario m = gestores[i].obtenerPendiente(entregados[i]);
                    entregados[i]++;
                    huboEntregas = true;
                    for (int j = 0; j < gestores.length; j++) {
                        if (j != i) {
                            // procesarMensaje descarta lo que no es para esa sede.
                            gestores[j].procesarMensaje(m);
                        }
                    }
                }
            }
            return huboEntregas;
        }

        // Espera hasta que no queden mensajes por entregar.
        void esperarCalma() {
            for (int intento = 0; intento < 400; intento++) {
                boolean calma = true;
                synchronized (this) {
                    for (int i = 0; i < gestores.length; i++) {
                        if (entregados[i] < gestores[i].getCantidadPendientes()) {
                            calma = false;
                        }
                    }
                }
                if (calma) {
                    return;
                }
                dormir(5);
            }
        }

        void detener() {
            activo = false;
        }

        private static void dormir(long ms) {
            try {
                Thread.sleep(ms);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    ////////////////////////////////////////////////////////////

    // Utilidades de prueba.

    private static void verificar(String nombre, boolean condicion) {
        if (condicion) {
            pasadas++;
            System.out.println("OK    " + nombre);
        } else {
            fallidas++;
            System.out.println("FALLO " + nombre);
        }
    }

    private static void lanza(String nombre, Runnable accion) {
        try {
            accion.run();
            verificar(nombre + " lanza excepción", false);
        } catch (IllegalArgumentException e) {
            verificar(nombre + " lanza excepción", true);
        }
    }
}
