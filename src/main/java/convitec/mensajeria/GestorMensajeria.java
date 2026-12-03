package convitec.mensajeria;

import com.rabbitmq.client.BuiltinExchangeType;
import com.rabbitmq.client.CancelCallback;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.DeliverCallback;
import com.rabbitmq.client.GetResponse;
import com.rabbitmq.client.MessageProperties;
import convitec.estructuras.ListaEnlazada;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;

// Clase que se encarga de toda la comunicación de una sede con las demás
// por medio de RabbitMQ. Ninguna otra clase toca la librería de RabbitMQ.
//
// Topología (se crea sola al conectar):
//   - Un exchange directo llamado "convitec.inventario".
//   - Una cola por sede: "convitec.LIBERIA", "convitec.ALAJUELA", etc.
//   - Cada cola se enlaza con dos claves: el código de su sede (mensajes
//       dirigidos a ella) y "TODAS" (mensajes de difusión).
// Así una sede solo recibe lo que le corresponde y nunca lee la cola de otra.
//
// Esta clase no conoce InventarioGlobal. Los mensajes válidos se entregan a
// un "receptor" (Consumer<MensajeInventario>) que se registra desde fuera.
// Así se respeta la flecha del UML (InventarioGlobal usa a
// GestorMensajeria, no al revés) y no hay dependencia circular.
public class GestorMensajeria {

    ////////////////////////////////////////////////////////////

    // Nombre del exchange compartido por las cuatro sedes.
    public static final String NOMBRE_EXCHANGE = "convitec.inventario";

    // Prefijo de las colas. La cola de una sede es prefijo + código.
    public static final String PREFIJO_COLA = "convitec.";

    // Cantidad de ids recientes que se recuerdan para descartar duplicados.
    private static final int CAPACIDAD_IDS_RECIENTES = 500;

    ////////////////////////////////////////////////////////////

    // Código de la sede dueña de este gestor (por ejemplo "LIBERIA").
    private final String codigoSede;

    // Conexión TCP con el servidor de RabbitMQ. Es null mientras no se conecte.
    private Connection conexion;

    // Canal sobre la conexión, por el que se publican y reciben mensajes.
    private Channel canal;

    // Quién procesa los mensajes válidos recibidos (InventarioGlobal).
    private Consumer<MensajeInventario> receptor;

    // Mensajes que no se pudieron enviar porque no había conexión.
    // Se reenvían al reconectar, así no se pierden mientras RabbitMQ
    // está caído. ListaEnlazada es la estructura propia del equipo.
    private ListaEnlazada<MensajeInventario> pendientes;

    // Arreglo circular con los ids de los últimos mensajes procesados.
    // Funciona como una "ventana": al llenarse, el id nuevo sobrescribe
    // el más antiguo. Buscar cuesta O(k) con k = 500, que es constante,
    // y la memoria no crece aunque la sede reciba millones de mensajes.
    private final String[] idsRecientes;
    private int posicionIds;
    private int cantidadIds;

    // Cantidad de mensajes descartados (duplicados, ajenos o mal formados).
    private int cantidadDescartados;

    ////////////////////////////////////////////////////////////

    // Constructor: prepara el gestor de una sede sin conectarse todavía.
    // Separar la creación de la conexión permite crear la sede aunque
    // RabbitMQ no esté disponible y conectarse después.
    public GestorMensajeria(String codigoSede) {

        // Se verifica que el código de la sede sea válido.
        if (codigoSede == null || codigoSede.isBlank()) {
            throw new IllegalArgumentException("El código de la sede no es válido.");
        }

        // "TODAS" está reservado para la difusión.
        if (MensajeInventario.DESTINO_TODAS.equals(codigoSede)) {
            throw new IllegalArgumentException(
                    "El código " + codigoSede + " está reservado.");
        }

        this.codigoSede = codigoSede;
        this.pendientes = new ListaEnlazada<>();
        this.idsRecientes = new String[CAPACIDAD_IDS_RECIENTES];
        this.posicionIds = 0;
        this.cantidadIds = 0;
        this.cantidadDescartados = 0;
    }

    ////////////////////////////////////////////////////////////

    // Método que abre la conexión con RabbitMQ y crea la topología.
    // Si había mensajes pendientes, los envía en ese momento.
    public synchronized void conectar(String host, int puerto, String usuario,
                                      String clave) throws IOException, TimeoutException {

        // Se evita abrir una segunda conexión si ya hay una activa.
        if (estaConectado()) {
            return;
        }

        // Se llama a la clase ConnectionFactory (librería de RabbitMQ)
        // para configurar los datos del servidor.
        ConnectionFactory fabrica = new ConnectionFactory();
        fabrica.setHost(host);
        fabrica.setPort(puerto);
        fabrica.setUsername(usuario);
        fabrica.setPassword(clave);

        // Si la red se cae, la librería intenta reconectar sola y vuelve
        // a declarar el exchange, la cola y los enlaces.
        fabrica.setAutomaticRecoveryEnabled(true);

        // Se abre la conexión y el canal.
        conexion = fabrica.newConnection("convitec-" + codigoSede);
        canal = conexion.createChannel();

        // Exchange directo y durable: sobrevive a un reinicio del servidor.
        canal.exchangeDeclare(NOMBRE_EXCHANGE, BuiltinExchangeType.DIRECT, true);

        // Cola durable, no exclusiva y que no se borra sola. Si la sede se
        // apaga, los mensajes que le envíen esperan en la cola hasta que
        // vuelva a iniciar.
        String cola = nombreCola(codigoSede);
        canal.queueDeclare(cola, true, false, false, null);

        // Se enlaza la cola con su código y con la clave de difusión.
        canal.queueBind(cola, NOMBRE_EXCHANGE, codigoSede);
        canal.queueBind(cola, NOMBRE_EXCHANGE, MensajeInventario.DESTINO_TODAS);

        // Se procesa de a un mensaje por vez: el siguiente no llega hasta
        // confirmar el anterior.
        canal.basicQos(1);

        // Se llama a la clase GestorMensajeria, método reintentarPendientes(),
        // para enviar lo que se acumuló mientras no había conexión.
        reintentarPendientes();
    }

    ////////////////////////////////////////////////////////////

    // Método que devuelve el nombre de la cola de una sede.
    public static String nombreCola(String codigoSede) {
        return PREFIJO_COLA + codigoSede;
    }

    ////////////////////////////////////////////////////////////

    // Método que indica si hay una conexión abierta con RabbitMQ.
    public synchronized boolean estaConectado() {
        return conexion != null && conexion.isOpen() && canal != null && canal.isOpen();
    }

    ////////////////////////////////////////////////////////////

    // Método que registra quién procesará los mensajes recibidos.
    // InventarioGlobal lo llama en su constructor.
    public synchronized void setReceptor(Consumer<MensajeInventario> receptor) {
        this.receptor = receptor;
    }

    ////////////////////////////////////////////////////////////

    // Método que envía un mensaje a otra sede (o a todas).
    // Si no hay conexión o el envío falla, el mensaje se guarda en
    // pendientes y se reenvía al reconectar. Nunca lanza un error de red
    // hacia arriba: la sede sigue funcionando aunque RabbitMQ esté caído.
    public synchronized void enviarMensaje(MensajeInventario m) {

        // Se verifica que exista un mensaje.
        if (m == null) {
            throw new IllegalArgumentException("El mensaje no puede ser null.");
        }

        // Una sede solo puede enviar mensajes en su propio nombre.
        if (!codigoSede.equals(m.getSedeOrigen())) {
            throw new IllegalArgumentException(
                    "La sede " + codigoSede + " no puede enviar mensajes en nombre de "
                            + m.getSedeOrigen() + ".");
        }

        // Se llama a la clase GestorMensajeria, método publicar(), para
        // intentar el envío. Si falla, el mensaje queda pendiente.
        if (!publicar(m)) {
            pendientes.agregar(m);
        }
    }

    ////////////////////////////////////////////////////////////

    // Método auxiliar que publica un mensaje en el exchange.
    // Devuelve true si RabbitMQ lo aceptó y false si no hay conexión o falló.
    private boolean publicar(MensajeInventario m) {

        if (!estaConectado()) {
            return false;
        }

        try {
            // La clave de enrutamiento es el destino: un código de sede o
            // "TODAS". El exchange directo decide a qué cola(s) va.
            // PERSISTENT_TEXT_PLAIN: RabbitMQ guarda el mensaje en disco.
            canal.basicPublish(NOMBRE_EXCHANGE, m.getSedeDestino(),
                    MessageProperties.PERSISTENT_TEXT_PLAIN,
                    m.toTexto().getBytes(StandardCharsets.UTF_8));
            return true;

        } catch (IOException | RuntimeException e) {
            // RuntimeException cubre AlreadyClosedException, que lanza la
            // librería cuando la conexión se cayó a medio envío.
            System.err.println("[" + codigoSede + "] No se pudo enviar " + m
                    + ". Queda pendiente. Causa: " + e.getMessage());
            return false;
        }
    }

    ////////////////////////////////////////////////////////////

    // Método que intenta enviar los mensajes pendientes, en el mismo orden
    // en que se generaron. Los que vuelvan a fallar siguen pendientes.
    // Complejidad: O(n) usando un recorrido con obtener(i) sobre una lista
    // nueva; como ListaEnlazada no tiene eliminar(), se reconstruye.
    public synchronized void reintentarPendientes() {

        // Si no hay nada pendiente o no hay conexión, no se hace nada.
        if (pendientes.estaVacia() || !estaConectado()) {
            return;
        }

        ListaEnlazada<MensajeInventario> siguenPendientes = new ListaEnlazada<>();
        int total = pendientes.tamaño();

        for (int i = 0; i < total; i++) {
            MensajeInventario m = pendientes.obtener(i);

            // Si un mensaje falla, este y todos los siguientes se conservan
            // para no alterar el orden de envío.
            if (!siguenPendientes.estaVacia() || !publicar(m)) {
                siguenPendientes.agregar(m);
            }
        }

        pendientes = siguenPendientes;
    }

    ////////////////////////////////////////////////////////////

    // Método que inicia la escucha de la cola de la sede.
    // RabbitMQ llama al callback en un hilo propio cada vez que llega un
    // mensaje. Es mejor que hacer "polling" con recibirMensaje(), porque
    // no gasta CPU preguntando y el mensaje se procesa apenas llega.
    public synchronized void iniciarEscucha() throws IOException {

        if (!estaConectado()) {
            throw new IllegalStateException("Primero se debe llamar a conectar().");
        }

        // Callback que se ejecuta por cada mensaje recibido.
        DeliverCallback alRecibir = (etiquetaConsumidor, entrega) -> {
            long etiqueta = entrega.getEnvelope().getDeliveryTag();
            String texto = new String(entrega.getBody(), StandardCharsets.UTF_8);

            try {
                // Se llama a la clase MensajeInventario, método desdeTexto(),
                // para reconstruir el mensaje, y luego a procesarMensaje().
                procesarMensaje(MensajeInventario.desdeTexto(texto));

                // Se confirma a RabbitMQ que el mensaje ya se procesó y
                // puede borrarlo de la cola.
                confirmar(etiqueta, true);

            } catch (RuntimeException e) {
                // Mensaje mal formado o error al procesarlo: se rechaza sin
                // reencolar, para que un mensaje dañado no se repita
                // eternamente y bloquee la cola.
                System.err.println("[" + codigoSede + "] Mensaje descartado: \""
                        + texto + "\". Causa: " + e.getMessage());
                sumarDescartado();
                confirmar(etiqueta, false);
            }
        };

        // Callback que se ejecuta si RabbitMQ cancela la suscripción.
        CancelCallback alCancelar = etiquetaConsumidor ->
                System.err.println("[" + codigoSede + "] La escucha fue cancelada.");

        // autoAck = false: el mensaje solo se borra cuando se confirma.
        // Si la sede se cae a medio procesar, RabbitMQ lo vuelve a entregar.
        canal.basicConsume(nombreCola(codigoSede), false, alRecibir, alCancelar);
    }

    ////////////////////////////////////////////////////////////

    // Método auxiliar que confirma (ack) o rechaza (nack) un mensaje.
    // Es synchronized porque el canal de RabbitMQ no debe usarse desde
    // dos hilos a la vez.

    private synchronized void confirmar(long etiqueta, boolean procesado) {
        Channel canalActual = canal;

        // Si la conexión ya se cerró, no intentamos confirmar.
        if (canalActual == null || !canalActual.isOpen()) {
            return;
        }

        try {
            if (procesado) {
                canalActual.basicAck(etiqueta, false);
            } else {
                canalActual.basicNack(etiqueta, false, false);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[" + codigoSede
                    + "] No se pudo confirmar el mensaje: "
                    + e.getMessage());
        }
    }

    ////////////////////////////////////////////////////////////

    // Método del UML: toma UN mensaje de la cola, si hay, y lo devuelve.
    // Devuelve null si la cola está vacía o el mensaje estaba mal formado.
    // Es la versión manual (polling) de iniciarEscucha(); sirve para
    // pruebas o para revisar la cola a mano. No llama al receptor.
    public synchronized MensajeInventario recibirMensaje() throws IOException {

        if (!estaConectado()) {
            throw new IllegalStateException("Primero se debe llamar a conectar().");
        }

        // basicGet con autoAck = true: el mensaje se retira de la cola.
        GetResponse respuesta = canal.basicGet(nombreCola(codigoSede), true);
        if (respuesta == null) {
            return null;
        }

        String texto = new String(respuesta.getBody(), StandardCharsets.UTF_8);
        try {
            return MensajeInventario.desdeTexto(texto);
        } catch (IllegalArgumentException e) {
            cantidadDescartados++;
            return null;
        }
    }

    ////////////////////////////////////////////////////////////

    // Método que decide si un mensaje recibido se procesa o se descarta,
    // y si se procesa lo entrega al receptor.
    // Casos especiales que se descartan:
    //   1. Mensaje null.
    //   2. Mensaje enviado por esta misma sede (eco de una difusión: como
    //        la cola propia también está enlazada a "TODAS", la sede recibe
    //        sus propias difusiones).
    //   3. Mensaje dirigido a otra sede.
    //   4. Mensaje duplicado (mismo id ya procesado). RabbitMQ garantiza
    //        "al menos una vez", así que un mensaje puede llegar dos veces
    //        si se cae la conexión antes del ack.
    public void procesarMensaje(MensajeInventario m) {

        Consumer<MensajeInventario> destinatario;

        // La revisión y el registro del id se hacen juntos y bloqueados para
        // que dos hilos no acepten el mismo id al mismo tiempo.
        synchronized (this) {

            if (m == null
                    || codigoSede.equals(m.getSedeOrigen())
                    || (!m.esDifusion() && !codigoSede.equals(m.getSedeDestino()))
                    || fueProcesado(m.getId())) {
                cantidadDescartados++;
                return;
            }

            // Se llama a la clase GestorMensajeria, método registrarId(),
            // para recordar este id en la ventana circular.
            registrarId(m.getId());
            destinatario = receptor;
        }

        // El receptor se llama FUERA del bloqueo: si InventarioGlobal
        // responde con enviarMensaje() no hay riesgo de interbloqueo.
        if (destinatario == null) {
            System.err.println("[" + codigoSede + "] Sin receptor registrado para " + m);
            return;
        }
        destinatario.accept(m);
    }

    ////////////////////////////////////////////////////////////

    // Método auxiliar que busca un id en la ventana de ids recientes. O(k).
    private boolean fueProcesado(String id) {
        for (int i = 0; i < cantidadIds; i++) {
            if (idsRecientes[i].equals(id)) {
                return true;
            }
        }
        return false;
    }

    ////////////////////////////////////////////////////////////

    // Método auxiliar que guarda un id en la ventana circular. O(1).
    private void registrarId(String id) {

        // Se escribe en la posición actual (sobrescribe el más antiguo
        // cuando el arreglo ya está lleno).
        idsRecientes[posicionIds] = id;

        // La posición avanza y vuelve a 0 al llegar al final.
        posicionIds = (posicionIds + 1) % idsRecientes.length;

        if (cantidadIds < idsRecientes.length) {
            cantidadIds++;
        }
    }

    ////////////////////////////////////////////////////////////

    private synchronized void sumarDescartado() {
        cantidadDescartados++;
    }

    ////////////////////////////////////////////////////////////

    // Método que cierra el canal y la conexión al apagar la sede.
    public synchronized void cerrar() {
        try {
            if (canal != null && canal.isOpen()) {
                canal.close();
            }
            if (conexion != null && conexion.isOpen()) {
                conexion.close();
            }
        } catch (IOException | TimeoutException | RuntimeException e) {
            System.err.println("[" + codigoSede + "] Error al cerrar: " + e.getMessage());
        } finally {
            canal = null;
            conexion = null;
        }
    }

    ////////////////////////////////////////////////////////////

    // Getters para consultas y pruebas.

    public String getCodigoSede() {
        return codigoSede;
    }

    public synchronized int getCantidadPendientes() {
        return pendientes.tamaño();
    }

    // Devuelve el mensaje pendiente en la posición indicada.
    public synchronized MensajeInventario obtenerPendiente(int indice) {
        return pendientes.obtener(indice);
    }

    public synchronized int getCantidadDescartados() {
        return cantidadDescartados;
    }
}
