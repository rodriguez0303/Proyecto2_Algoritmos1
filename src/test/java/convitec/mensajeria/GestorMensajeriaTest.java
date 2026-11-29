package convitec.mensajeria;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.MessageProperties;
import convitec.estructuras.ListaEnlazada;
import convitec.mensajeria.MensajeInventario.TipoMensaje;

import java.nio.charset.StandardCharsets;

// Pruebas de GestorMensajeria en dos partes:
//   1. Sin RabbitMQ: validaciones, mensajes pendientes y filtros de
//        procesarMensaje (eco, ajenos, duplicados).
//   2. Con RabbitMQ real: envío directo, difusión, reenvío de pendientes
//        al conectar, mensajes mal formados y duplicados por la red.
//        Si no hay servidor, esta parte se omite con un aviso.
// Uso: java convitec.mensajeria.GestorMensajeriaTest [host] [puerto] [usuario] [clave]
// (por defecto localhost 5672 guest guest).
public class GestorMensajeriaTest {

    private static int pasadas = 0;
    private static int fallidas = 0;

    ////////////////////////////////////////////////////////////

    public static void main(String[] args) throws Exception {

        String host = args.length > 0 ? args[0] : "localhost";
        int puerto = args.length > 1 ? Integer.parseInt(args[1]) : 5672;
        String usuario = args.length > 2 ? args[2] : "guest";
        String clave = args.length > 3 ? args[3] : "guest";

        System.out.println("=== Parte 1: sin RabbitMQ ===");
        probarConstructor();
        probarPendientesSinConexion();
        probarFiltrosDeProcesarMensaje();
        probarVentanaDeIds();

        System.out.println("\n=== Parte 2: con RabbitMQ en " + host + ":" + puerto + " ===");
        probarConRabbit(host, puerto, usuario, clave);

        System.out.println("\nResultado: " + pasadas + " pasadas, " + fallidas + " fallidas.");
        if (fallidas > 0) {
            System.exit(1);
        }
    }

    ////////////////////////////////////////////////////////////

    private static void probarConstructor() {
        lanza("código null", () -> new GestorMensajeria(null));
        lanza("código vacío", () -> new GestorMensajeria("  "));
        lanza("código reservado TODAS", () -> new GestorMensajeria("TODAS"));

        GestorMensajeria g = new GestorMensajeria("LIBERIA");
        verificar("recién creado no está conectado", !g.estaConectado());
        verificar("nombre de cola", GestorMensajeria.nombreCola("LIBERIA").equals("convitec.LIBERIA"));
        lanza("iniciarEscucha sin conectar", () -> {
            try {
                g.iniciarEscucha();
            } catch (IllegalStateException e) {
                throw new IllegalArgumentException(e);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
    }

    ////////////////////////////////////////////////////////////

    private static void probarPendientesSinConexion() {
        GestorMensajeria g = new GestorMensajeria("LIBERIA");

        g.enviarMensaje(new MensajeInventario(TipoMensaje.CONSULTA, "LIBERIA", "LIMON", null, 0, ""));
        g.enviarMensaje(new MensajeInventario(TipoMensaje.RESERVA, "LIBERIA", "LIMON", "P1", 2, ""));

        verificar("sin conexión los mensajes quedan pendientes", g.getCantidadPendientes() == 2);
        verificar("se conserva el orden de los pendientes",
                g.obtenerPendiente(0).getTipo() == TipoMensaje.CONSULTA
                        && g.obtenerPendiente(1).getTipo() == TipoMensaje.RESERVA);

        lanza("enviar null", () -> g.enviarMensaje(null));
        lanza("enviar en nombre de otra sede", () -> g.enviarMensaje(
                new MensajeInventario(TipoMensaje.CONSULTA, "LIMON", "LIBERIA", null, 0, "")));
        verificar("los envíos inválidos no quedan pendientes", g.getCantidadPendientes() == 2);
    }

    ////////////////////////////////////////////////////////////

    private static void probarFiltrosDeProcesarMensaje() {
        GestorMensajeria g = new GestorMensajeria("LIBERIA");
        ListaEnlazada<MensajeInventario> recibidos = new ListaEnlazada<>();
        g.setReceptor(recibidos::agregar);

        MensajeInventario directo = new MensajeInventario(TipoMensaje.CONSULTA, "LIMON", "LIBERIA", null, 0, "");
        MensajeInventario difusion = new MensajeInventario(TipoMensaje.SINCRONIZACION, "LIMON", "TODAS", "P1", 3, "");
        MensajeInventario eco = new MensajeInventario(TipoMensaje.SINCRONIZACION, "LIBERIA", "TODAS", "P1", 3, "");
        MensajeInventario ajeno = new MensajeInventario(TipoMensaje.CONSULTA, "LIMON", "ALAJUELA", null, 0, "");

        g.procesarMensaje(directo);
        g.procesarMensaje(difusion);
        g.procesarMensaje(eco);
        g.procesarMensaje(ajeno);
        g.procesarMensaje(null);
        g.procesarMensaje(directo);                                          // duplicado (mismo objeto)
        g.procesarMensaje(MensajeInventario.desdeTexto(directo.toTexto()));  // duplicado (copia por red)

        verificar("solo pasan el directo y la difusión", recibidos.tamaño() == 2);
        verificar("el primero recibido es el directo", recibidos.obtener(0) == directo);
        verificar("se descartaron 5 (eco, ajeno, null y 2 duplicados)", g.getCantidadDescartados() == 5);
    }

    ////////////////////////////////////////////////////////////

    private static void probarVentanaDeIds() {
        GestorMensajeria g = new GestorMensajeria("LIBERIA");
        int[] contador = {0};
        g.setReceptor(m -> contador[0]++);

        MensajeInventario primero = new MensajeInventario(TipoMensaje.CONSULTA, "LIMON", "LIBERIA", null, 0, "");
        g.procesarMensaje(primero);

        // Se llenan los 500 espacios con otros ids.
        for (int i = 0; i < 500; i++) {
            g.procesarMensaje(new MensajeInventario(TipoMensaje.CONSULTA, "LIMON", "LIBERIA", null, 0, ""));
        }
        verificar("501 mensajes distintos se procesan", contador[0] == 501);

        // El primero ya salió de la ventana circular: la memoria no crece
        // sin límite, a cambio de recordar solo los últimos 500.
        g.procesarMensaje(primero);
        verificar("un id muy antiguo sale de la ventana", contador[0] == 502);
    }

    ////////////////////////////////////////////////////////////

    private static void probarConRabbit(String host, int puerto, String usuario, String clave)
            throws Exception {

        // Sedes de prueba, para no mezclar con las colas reales.
        GestorMensajeria a = new GestorMensajeria("PRUEBA_A");
        GestorMensajeria b = new GestorMensajeria("PRUEBA_B");

        // Un mensaje enviado ANTES de conectar debe salir al conectar.
        a.enviarMensaje(new MensajeInventario(TipoMensaje.CONSULTA, "PRUEBA_A", "PRUEBA_B", "PREVIO", 0, ""));

        // B se conecta primero para que su cola exista: RabbitMQ descarta
        // los mensajes dirigidos a una cola que todavía no se ha creado.
        try {
            b.conectar(host, puerto, usuario, clave);
            a.conectar(host, puerto, usuario, clave);
        } catch (Exception e) {
            // En CI con broker obligatorio, no permitir aprobaciones falsas.
            if ("true".equalsIgnoreCase(System.getenv("CONVITEC_REQUIERE_RABBITMQ"))) {
                throw e;
            }
            System.out.println("OMITIDO: no se pudo conectar a RabbitMQ (" + e.getMessage() + ").");
            System.out.println("         Levante el servidor y vuelva a ejecutar para probar la parte 2.");
            return;
        }

        verificar("ambos gestores conectados", a.estaConectado() && b.estaConectado());
        verificar("al conectar se envían los pendientes", a.getCantidadPendientes() == 0);

        // RabbitMQ publica de forma asíncrona: basicGet() puede devolver null
        // justo después de conectar aunque el mensaje ya haya sido enviado.
        // Esperar hasta 5 segundos, comprobando la cola sin un sleep fijo largo.
        MensajeInventario previo = null;
        long limite = System.nanoTime() + 5_000_000_000L;
        while (previo == null && System.nanoTime() < limite) {
            MensajeInventario leido = b.recibirMensaje();
            if (leido == null) {
                Thread.sleep(20);
            } else if ("PREVIO".equals(leido.getCodigoProducto())) {
                previo = leido;
            }
        }
        verificar("recibirMensaje obtiene el mensaje enviado antes de conectar", previo != null);
        verificar("recibirMensaje devuelve null con la cola vacía", b.recibirMensaje() == null);

        // Escucha con callback en ambas sedes.
        ListaEnlazada<MensajeInventario> recibidosA = new ListaEnlazada<>();
        ListaEnlazada<MensajeInventario> recibidosB = new ListaEnlazada<>();
        a.setReceptor(m -> agregarSincronizado(recibidosA, m));
        b.setReceptor(m -> agregarSincronizado(recibidosB, m));
        while (a.recibirMensaje() != null) { /* se vacía la cola de A */ }
        a.iniciarEscucha();
        b.iniciarEscucha();

        // Mensaje directo A -> B y difusión de A a todas.
        a.enviarMensaje(new MensajeInventario(TipoMensaje.RESERVA, "PRUEBA_A", "PRUEBA_B", "P1", 2, ""));
        a.enviarMensaje(new MensajeInventario(TipoMensaje.SINCRONIZACION, "PRUEBA_A", "TODAS", "P1", 8, ""));

        esperarTamaño(recibidosB, 2);
        verificar("B recibe el directo y la difusión", tamañoSincronizado(recibidosB) == 2);
        verificar("el orden de llegada se conserva",
                obtenerSincronizado(recibidosB, 0).getTipo() == TipoMensaje.RESERVA);
        verificar("A ignora el eco de su propia difusión", tamañoSincronizado(recibidosA) == 0);

        // Mensajes publicados "a mano" en la cola de B, saltándose el gestor.
        ConnectionFactory fabrica = new ConnectionFactory();
        fabrica.setHost(host);
        fabrica.setPort(puerto);
        fabrica.setUsername(usuario);
        fabrica.setPassword(clave);
        try (Connection conexion = fabrica.newConnection(); Channel canal = conexion.createChannel()) {

            int descartadosAntes = b.getCantidadDescartados();

            // 1. Texto basura: B lo descarta y sigue funcionando.
            publicarCrudo(canal, "PRUEBA_B", "esto no es un mensaje");

            // 2. El mismo mensaje dos veces (simula reentrega de RabbitMQ).
            MensajeInventario doble = new MensajeInventario(TipoMensaje.LIBERACION, "PRUEBA_A", "PRUEBA_B", "P1", 1, "");
            publicarCrudo(canal, "PRUEBA_B", doble.toTexto());
            publicarCrudo(canal, "PRUEBA_B", doble.toTexto());

            esperarTamaño(recibidosB, 3);
            Thread.sleep(300);
            verificar("el duplicado por red se procesa una sola vez", tamañoSincronizado(recibidosB) == 3);
            verificar("basura y duplicado cuentan como descartados",
                    b.getCantidadDescartados() == descartadosAntes + 2);
        }

        a.cerrar();
        b.cerrar();
        verificar("cerrar deja el gestor desconectado", !a.estaConectado() && !b.estaConectado());

        // Sin conexión, el envío vuelve a quedar pendiente (no se lanza error).
        a.enviarMensaje(new MensajeInventario(TipoMensaje.CONSULTA, "PRUEBA_A", "PRUEBA_B", null, 0, ""));
        verificar("tras cerrar, enviar deja el mensaje pendiente", a.getCantidadPendientes() == 1);
    }

    ////////////////////////////////////////////////////////////

    // Utilidades de prueba.

    private static void publicarCrudo(Channel canal, String clave, String texto) throws Exception {
        canal.basicPublish(GestorMensajeria.NOMBRE_EXCHANGE, clave,
                MessageProperties.PERSISTENT_TEXT_PLAIN, texto.getBytes(StandardCharsets.UTF_8));
    }

    // La lista no es segura entre hilos; el callback de RabbitMQ corre en
    // otro hilo, por eso se protege con synchronized.
    private static void agregarSincronizado(ListaEnlazada<MensajeInventario> l, MensajeInventario m) {
        synchronized (l) {
            l.agregar(m);
        }
    }

    private static int tamañoSincronizado(ListaEnlazada<MensajeInventario> l) {
        synchronized (l) {
            return l.tamaño();
        }
    }

    private static MensajeInventario obtenerSincronizado(ListaEnlazada<MensajeInventario> l, int i) {
        synchronized (l) {
            return l.obtener(i);
        }
    }

    private static void esperarTamaño(ListaEnlazada<MensajeInventario> l, int esperado)
            throws InterruptedException {
        long limite = System.currentTimeMillis() + 3000;
        while (tamañoSincronizado(l) < esperado && System.currentTimeMillis() < limite) {
            Thread.sleep(20);
        }
    }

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
