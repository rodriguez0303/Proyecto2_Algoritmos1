package convitec.inventario;

import convitec.estructuras.ListaEnlazada;
import convitec.estructuras.ArbolAVL;
import convitec.modelo.Producto;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import convitec.mensajeria.GestorMensajeria;
import convitec.mensajeria.MensajeInventario;
import convitec.mensajeria.MensajeInventario.TipoMensaje;
import convitec.persistencia.PersistenciaCatalogoGlobal;
import java.nio.file.Path;
import convitec.modelo.Sede;

// Clase que mantiene la vista del inventario de TODAS las sedes desde el
// punto de vista de UNA sede (la sede local).
//
// Idea principal (para la defensa):
//   - La lista "sedes" guarda la sede local real y una RÉPLICA de cada
//       sede remota. La réplica es un objeto Sede creado en esta
//       computadora, con su propio Inventario, que solo guarda cuántas
//       unidades disponibles tiene la otra sede de cada producto.
//   - Nunca se toca el inventario real de otra sede: la réplica se
//       actualiza únicamente con mensajes SINCRONIZACION que envía la sede
//       dueña. Esto cumple "toda comunicación deberá realizarse mediante
//       mensajes" y "mantener actualizada su copia del inventario global".
//   - Consultar disponibilidad (catálogo global) usa la réplica: es
//       inmediato y funciona aunque la otra sede esté apagada.
//   - Reservar en otra sede SÍ pregunta a la sede dueña (RESERVA) y espera
//       su CONFIRMACION o RECHAZO, porque cada sede es la única que
//       autoriza cambios en su inventario.
//
// Esta clase no depende de GestorPedidos ni de las clases de rutas: el
// acuerdo del equipo es que no haya dependencias directas entre clases
// nuevas de distintos pares.
public class InventarioGlobal {

    ////////////////////////////////////////////////////////////

    // Tiempo máximo, en milisegundos, que se espera la respuesta de una
    // reserva remota antes de darla por rechazada.
    public static final long ESPERA_POR_DEFECTO_MS = 5000;

    ////////////////////////////////////////////////////////////

    // Sedes conocidas: la local (real) y las réplicas de las remotas.
    // Son 4 sedes, así que buscar recorriendo la lista cuesta O(1) en la
    // práctica. ListaEnlazada es la estructura propia del equipo.
    private final ListaEnlazada<Sede> sedes;

    // Los metadatos no son existencias. El catálogo jerárquico global conserva
    // nombre, descripción, categoría y precio de los productos anunciados.
    private final ArbolAVL<Producto> catalogoCompartido = new ArbolAVL<>();
    private ArbolAVL<Producto> catalogoLocal;
    private Path archivoCacheCatalogo;

    // La sede que corre en esta computadora. Es la única cuyo inventario
    // es real y la única que esta clase modifica por decisión propia.
    private final Sede sedeLocal;

    // Gestor que envía y recibe los mensajes de RabbitMQ.
    private final GestorMensajeria gestor;

    // Tiempo de espera para las reservas remotas.
    private final long esperaMs;

    ////////////////////////////////////////////////////////////

    // Datos para esperar la respuesta de UNA reserva remota a la vez.
    //   - candadoReservaRemota: hace que las reservas remotas se atiendan
    //       de una en una (así basta con una sola variable de espera).
    //   - monitorRespuesta: el hilo que pidió la reserva duerme aquí con
    //       wait() y el hilo de RabbitMQ lo despierta con notifyAll().
    private final Object candadoReservaRemota = new Object();
    private final Object monitorRespuesta = new Object();
    private String idReservaEnEspera;
    private TipoMensaje respuestaReserva;

    ////////////////////////////////////////////////////////////

    // Constructor con el tiempo de espera por defecto.
    public InventarioGlobal(Sede sedeLocal, GestorMensajeria gestor) {
        this(sedeLocal, gestor, ESPERA_POR_DEFECTO_MS);
    }

    ////////////////////////////////////////////////////////////

    // Constructor completo. El tiempo de espera es configurable para que
    // las pruebas no tengan que esperar 5 segundos.
    public InventarioGlobal(Sede sedeLocal, GestorMensajeria gestor, long esperaMs) {

        if (sedeLocal == null) {
            throw new IllegalArgumentException("La sede local es obligatoria.");
        }
        if (gestor == null) {
            throw new IllegalArgumentException("El gestor de mensajería es obligatorio.");
        }

        // El gestor debe pertenecer a la misma sede; si no, los mensajes
        // saldrían con un origen equivocado.
        if (!sedeLocal.getCodigo().equals(gestor.getCodigoSede())) {
            throw new IllegalArgumentException(
                    "El gestor pertenece a otra sede: " + gestor.getCodigoSede());
        }
        if (esperaMs <= 0) {
            throw new IllegalArgumentException("El tiempo de espera debe ser positivo.");
        }

        this.sedeLocal = sedeLocal;
        this.gestor = gestor;
        this.esperaMs = esperaMs;
        this.sedes = new ListaEnlazada<>();

        // La sede local siempre es la primera de la lista.
        this.sedes.agregar(sedeLocal);

        // Se llama a la clase GestorMensajeria, método setReceptor(), para
        // que cada mensaje válido recibido llegue a atenderMensaje().
        gestor.setReceptor(this::atenderMensaje);
    }

    ////////////////////////////////////////////////////////////


    /** Configura el catálogo AVL propietario de esta sede, una sola vez al iniciar. */
    public synchronized void configurarCatalogo(ArbolAVL<Producto> local) {
        if (local == null) {
            throw new IllegalArgumentException("Se requiere el catálogo local");
        }
        if (catalogoLocal != null && catalogoLocal != local) {
            throw new IllegalStateException("No se puede reemplazar el catálogo de la sede");
        }
        catalogoLocal = local;
        refrescarCatalogoLocal();
    }

    /**
     * Recupera metadatos vistos en ejecuciones anteriores, sin inventar
     * existencias de sedes remotas desconectadas.
     */
    public synchronized void configurarCacheCatalogo(Path archivo) {
        if (archivo == null || archivoCacheCatalogo != null) {
            throw new IllegalArgumentException("Ruta de cache invalida o ya configurada");
        }
        archivoCacheCatalogo = archivo;
        try {
            ArbolAVL<Producto> recuperado = PersistenciaCatalogoGlobal.cargar(archivo);
            ListaEnlazada<Producto> productos = recuperado.enOrden();
            refrescarCatalogoLocal();
            for (int i = 0; i < productos.tamaño(); i++) {
                catalogoCompartido.insertar(productos.obtener(i));
            }
        } catch (RuntimeException e) {
            // El cache es auxiliar. No debe impedir iniciar el inventario real.
            System.err.println("[ConviTEC] No se pudo recuperar cache del catalogo: "
                    + e.getMessage());
        }
    }

    private void refrescarCatalogoLocal() {
        if (catalogoLocal == null) {
            return;
        }
        ListaEnlazada<Producto> productos = catalogoLocal.enOrden();
        for (int i = 0; i < productos.tamaño(); i++) {
            catalogoCompartido.insertar(productos.obtener(i));
        }
    }

    /** Incluye productos conocidos solo a través de mensajes de sedes remotas. */
    public synchronized ListaEnlazada<Producto> obtenerCatalogoGlobal() {
        refrescarCatalogoLocal();
        return catalogoCompartido.enOrden();
    }

    public synchronized Producto consultarProducto(String codigo) {
        refrescarCatalogoLocal();
        return codigo == null ? null : catalogoCompartido.buscar(codigo);
    }

    /** Difunde los metadatos completos de productos, incluidos los agotados. */
    public synchronized void anunciarCatalogo() {
        anunciarCatalogoA(MensajeInventario.DESTINO_TODAS);
    }

    private void anunciarCatalogoA(String destino) {
        if (catalogoLocal == null) {
            return;
        }
        refrescarCatalogoLocal();
        ListaEnlazada<Producto> productos = catalogoLocal.enOrden();
        for (int i = 0; i < productos.tamaño(); i++) {
            Producto p = productos.obtener(i);
            String detalle = codificar(p.getNombre()) + ";" + codificar(p.getDescripcion())
                    + ";" + codificar(p.getCategoria()) + ";" + codificar(p.getPrecio().toPlainString());
            gestor.enviarMensaje(new MensajeInventario(
                    TipoMensaje.CATALOGO, sedeLocal.getCodigo(), destino, p.getCodigo(), 0, detalle));
        }
    }

    private void recibirCatalogo(MensajeInventario m) {
        try {
            String[] campos = m.getDetalle().split(";", -1);
            if (campos.length != 4) {
                throw new IllegalArgumentException("Metadatos incompletos");
            }
            Producto p = new Producto(m.getCodigoProducto(),
                    decodificar(campos[0]), decodificar(campos[1]),
                    decodificar(campos[2]), new BigDecimal(decodificar(campos[3])));
            synchronized (this) {
                // Nunca se sobrescribe un producto local con datos de otra sede.
                refrescarCatalogoLocal();
                if (catalogoCompartido.insertar(p) && archivoCacheCatalogo != null) {
                    try {
                        PersistenciaCatalogoGlobal.guardar(archivoCacheCatalogo, catalogoCompartido);
                    } catch (RuntimeException error) {
                        System.err.println("[ConviTEC] No se pudo guardar cache del catalogo: "
                                + error.getMessage());
                    }
                }
            }
        } catch (IllegalArgumentException e) {
            System.err.println("[ConviTEC] Catálogo remoto inválido: " + e.getMessage());
        }
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    private static String decodificar(String valor) {
        return URLDecoder.decode(valor, StandardCharsets.UTF_8);
    }

    // Método que registra la réplica de una sede remota.
    // Devuelve false si la sede es null o si ya existe una con ese código.
    public synchronized boolean registrarSede(Sede s) {

        if (s == null) {
            return false;
        }

        // Se llama a la clase InventarioGlobal, método buscarSede(),
        // para evitar códigos duplicados.
        if (buscarSede(s.getCodigo()) != null) {
            return false;
        }

        sedes.agregar(s);
        return true;
    }

    ////////////////////////////////////////////////////////////

    // Método que consulta las unidades disponibles de un producto en una sede.
    // Para la sede local se lee el inventario real; para una remota, la
    // réplica (último valor sincronizado).
    // Devuelve 0 si la sede o el producto no existen, igual que
    // Inventario.consultarDisponibles().
    public synchronized int consultarDisponibles(String s, String p) {

        Sede sede = buscarSede(s);
        if (sede == null) {
            return 0;
        }

        // Se llama a la clase Inventario, método consultarDisponibles().
        return sede.getInventario().consultarDisponibles(p);
    }

    ////////////////////////////////////////////////////////////

    // Método que suma las unidades disponibles de un producto en todas las
    // sedes. Sirve para el "catálogo global de productos". O(s), s = sedes.
    public synchronized int consultarDisponiblesGlobal(String p) {

        int total = 0;
        for (int i = 0; i < sedes.tamaño(); i++) {
            total += sedes.obtener(i).getInventario().consultarDisponibles(p);
        }
        return total;
    }

    ////////////////////////////////////////////////////////////

    // Método que reserva c unidades del producto p en la sede s.
    //   - Sede local: se reserva directamente y se avisa a las demás.
    //   - Sede remota: se envía una RESERVA y se espera la respuesta.
    // Devuelve true solo si la reserva quedó hecha.
    public boolean reservarEnSede(String s, String p, int c) {

        // Validaciones de entrada: casos especiales del enunciado.
        if (c <= 0 || p == null || p.isBlank()) {
            return false;
        }

        // La consulta de la sede se hace bloqueada porque la lista puede
        // cambiar si llega una sincronización de una sede nueva.
        boolean esLocal;
        synchronized (this) {
            Sede sede = buscarSede(s);
            if (sede == null) {
                return false;
            }
            esLocal = (sede == sedeLocal);
        }

        if (esLocal) {
            // Se llama a la clase InventarioGlobal, método reservarLocal().
            return reservarLocal(p, c);
        }

        // Se llama a la clase InventarioGlobal, método solicitarReservaRemota().
        // Importante: se llama SIN tener bloqueado "this", porque mientras
        // se espera la respuesta el hilo de RabbitMQ necesita entrar
        // a esta clase para atender otros mensajes.
        return solicitarReservaRemota(s, p, c);
    }

    ////////////////////////////////////////////////////////////

    // Método auxiliar que reserva en el inventario real de la sede local y,
    // si lo logra, comunica la nueva disponibilidad a las demás sedes.
    private synchronized boolean reservarLocal(String p, int c) {

        // Se llama a la clase Inventario, método reservarProducto(), que
        // devuelve false si no existe el producto o no alcanza.
        // (Etapa 4) Se bloquea el inventario local mientras se modifica, porque
        // GestorPedidos y CoordinadorReservas también lo cambian desde
        // otros hilos. Orden de bloqueo: InventarioGlobal -> Inventario.
        boolean reservado;
        Inventario inventario = sedeLocal.getInventario();
        synchronized (inventario) {
            reservado = inventario.reservarProducto(p, c);
        }

        if (reservado) {
            sincronizarProducto(p);
        }
        return reservado;
    }

    ////////////////////////////////////////////////////////////

    // Método auxiliar que pide una reserva a otra sede y espera su respuesta.
    // Si no hay respuesta a tiempo (sede apagada, RabbitMQ caído), se
    // devuelve false. Si la confirmación llega tarde, atenderMensaje()
    // la detecta y envía una LIBERACION para no dejar unidades
    // apartadas sin dueño.
    private boolean solicitarReservaRemota(String s, String p, int c) {

        // Solo una reserva remota a la vez.
        synchronized (candadoReservaRemota) {

            MensajeInventario solicitud = new MensajeInventario(
                    TipoMensaje.RESERVA, sedeLocal.getCodigo(), s, p, c, "");

            // Se anota qué id se está esperando ANTES de enviar, para que
            // una respuesta muy rápida no se pierda.
            synchronized (monitorRespuesta) {
                idReservaEnEspera = solicitud.getId();
                respuestaReserva = null;
            }

            // Se llama a la clase GestorMensajeria, método enviarMensaje().
            gestor.enviarMensaje(solicitud);

            synchronized (monitorRespuesta) {
                long limite = System.currentTimeMillis() + esperaMs;

                // Se duerme hasta que llegue la respuesta o se acabe el
                // tiempo. Se usa un ciclo porque wait() puede despertar
                // sin motivo ("despertar espurio").
                while (respuestaReserva == null) {
                    long restante = limite - System.currentTimeMillis();
                    if (restante <= 0) {
                        break;
                    }
                    try {
                        monitorRespuesta.wait(restante);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }

                TipoMensaje resultado = respuestaReserva;

                // Se deja de esperar este id: si la respuesta llega después,
                // se tratará como tardía.
                idReservaEnEspera = null;
                respuestaReserva = null;

                return resultado == TipoMensaje.CONFIRMACION;
            }
        }
    }

    ////////////////////////////////////////////////////////////

    // Método que libera c unidades reservadas del producto p en la sede s.
    // Lanza IllegalArgumentException ante datos inválidos, igual que
    // Inventario.liberarReserva(), para que el error no pase inadvertido.
    public void liberarEnSede(String s, String p, int c) {

        if (c <= 0) {
            throw new IllegalArgumentException("La cantidad a liberar debe ser mayor que cero.");
        }
        if (p == null || p.isBlank()) {
            throw new IllegalArgumentException("El código del producto no es válido.");
        }

        synchronized (this) {
            Sede sede = buscarSede(s);
            if (sede == null) {
                throw new IllegalArgumentException("La sede " + s + " no está registrada.");
            }

            if (sede == sedeLocal) {
                // Se llama a la clase Inventario, método liberarReserva(),
                // que valida que no se libere más de lo reservado.
                Inventario inventario = sedeLocal.getInventario();
                synchronized (inventario) {
                    inventario.liberarReserva(p, c);
                }
                sincronizarProducto(p);
                return;
            }
        }

        // Sede remota: se le pide que libere. No se espera respuesta;
        // la sede dueña enviará la SINCRONIZACION con el nuevo valor.
        gestor.enviarMensaje(new MensajeInventario(
                TipoMensaje.LIBERACION, sedeLocal.getCodigo(), s, p, c, ""));
    }

    ////////////////////////////////////////////////////////////

    // Método que sincroniza el inventario global. Se debe llamar al iniciar
    // la sede, después de reconstruir el inventario desde los archivos.
    //   1. Envía a todas las sedes la disponibilidad de cada producto local.
    //   2. Envía una CONSULTA sin producto a todas, pidiendo que cada una
    //        mande su inventario completo, para llenar las réplicas.
    public synchronized void sincronizar() {

        anunciarCatalogo();

        // Se llama a la clase Inventario, método obtenerCodigos().
        String[] codigos = sedeLocal.getInventario().obtenerCodigos();

        for (int i = 0; i < codigos.length; i++) {
            sincronizarProducto(codigos[i]);
        }

        gestor.enviarMensaje(new MensajeInventario(
                TipoMensaje.CONSULTA, sedeLocal.getCodigo(),
                MensajeInventario.DESTINO_TODAS, null, 0, ""));
    }

    ////////////////////////////////////////////////////////////

    // Método que comunica a todas las sedes la disponibilidad actual de UN
    // producto local. Se llama automáticamente después de cada reserva o
    // liberación. Quien agregue unidades o descuente una venta
    // directamente en el Inventario debe llamarlo después.
    public synchronized void sincronizarProducto(String p) {

        if (p == null || p.isBlank()) {
            throw new IllegalArgumentException("El código del producto no es válido.");
        }

        int disponibles = sedeLocal.getInventario().consultarDisponibles(p);

        gestor.enviarMensaje(new MensajeInventario(
                TipoMensaje.SINCRONIZACION, sedeLocal.getCodigo(),
                MensajeInventario.DESTINO_TODAS, p, disponibles, ""));
    }

    ////////////////////////////////////////////////////////////

    // Método que atiende cada mensaje válido que entrega GestorMensajeria.
    // GestorMensajeria ya descartó duplicados, ecos y mensajes ajenos.
    // Se ejecuta en el hilo de RabbitMQ.
    private void atenderMensaje(MensajeInventario m) {

        switch (m.getTipo()) {

            case CATALOGO:
                recibirCatalogo(m);
                break;

            case CONSULTA:
                responderConsulta(m);
                break;

            case RESPUESTA_CONSULTA:
            case SINCRONIZACION:
                actualizarReplica(m.getSedeOrigen(), m.getCodigoProducto(), m.getCantidad());
                break;

            case RESERVA:
                atenderReserva(m);
                break;

            case CONFIRMACION:
            case RECHAZO:
                atenderRespuestaReserva(m);
                break;

            case LIBERACION:
                atenderLiberacion(m);
                break;

            case DESCUENTO:
                atenderDescuento(m);
                break;

            default:
                break;
        }
    }

    ////////////////////////////////////////////////////////////

    // Otra sede pregunta por un producto (RESPUESTA_CONSULTA) o por todo
    // el inventario (se le manda una SINCRONIZACION por producto).
    private synchronized void responderConsulta(MensajeInventario m) {

        // La respuesta a un inventario completo también incluye metadatos.
        if (m.getCodigoProducto() == null) {
            anunciarCatalogoA(m.getSedeOrigen());
        }
        Inventario inventario = sedeLocal.getInventario();

        if (m.getCodigoProducto() == null) {
            String[] codigos = inventario.obtenerCodigos();
            for (int i = 0; i < codigos.length; i++) {
                gestor.enviarMensaje(new MensajeInventario(
                        TipoMensaje.SINCRONIZACION, sedeLocal.getCodigo(),
                        m.getSedeOrigen(), codigos[i],
                        inventario.consultarDisponibles(codigos[i]), ""));
            }
            return;
        }

        gestor.enviarMensaje(new MensajeInventario(
                TipoMensaje.RESPUESTA_CONSULTA, sedeLocal.getCodigo(),
                m.getSedeOrigen(), m.getCodigoProducto(),
                inventario.consultarDisponibles(m.getCodigoProducto()), ""));
    }

    ////////////////////////////////////////////////////////////

    // Otra sede pide reservar en el inventario local. Esta sede decide
    // (es la única autorizada) y responde CONFIRMACION o RECHAZO. La
    // respuesta lleva en el detalle el id de la RESERVA, y repite el
    // producto y la cantidad por si hay que compensar.
    private synchronized void atenderReserva(MensajeInventario m) {

        boolean reservado;
        Inventario inventario = sedeLocal.getInventario();
        synchronized (inventario) {
            reservado = inventario.reservarProducto(m.getCodigoProducto(), m.getCantidad());
        }

        TipoMensaje respuesta = reservado ? TipoMensaje.CONFIRMACION : TipoMensaje.RECHAZO;

        gestor.enviarMensaje(new MensajeInventario(
                respuesta, sedeLocal.getCodigo(), m.getSedeOrigen(),
                m.getCodigoProducto(), m.getCantidad(), m.getId()));

        if (reservado) {
            sincronizarProducto(m.getCodigoProducto());
        }
    }

    ////////////////////////////////////////////////////////////

    // Llega la respuesta a una RESERVA enviada por esta sede.
    private void atenderRespuestaReserva(MensajeInventario m) {

        synchronized (monitorRespuesta) {

            // Es la respuesta que se está esperando: se despierta al hilo.
            if (m.getDetalle().equals(idReservaEnEspera)) {
                respuestaReserva = m.getTipo();
                monitorRespuesta.notifyAll();
                return;
            }
        }

        // Caso especial: CONFIRMACION tardía. El hilo ya devolvió false al
        // pedido, pero la otra sede sí apartó las unidades. Se le pide
        // que las libere para que no queden reservadas sin dueño.
        // Un RECHAZO tardío no requiere nada.
        if (m.getTipo() == TipoMensaje.CONFIRMACION && m.getCodigoProducto() != null
                && m.getCantidad() > 0) {
            gestor.enviarMensaje(new MensajeInventario(
                    TipoMensaje.LIBERACION, sedeLocal.getCodigo(), m.getSedeOrigen(),
                    m.getCodigoProducto(), m.getCantidad(), "compensa " + m.getDetalle()));
        }
    }

    ////////////////////////////////////////////////////////////

    // Otra sede pide liberar unidades que reservó aquí.
    private synchronized void atenderLiberacion(MensajeInventario m) {
        try {
            Inventario inventario = sedeLocal.getInventario();
            synchronized (inventario) {
                inventario.liberarReserva(m.getCodigoProducto(), m.getCantidad());
            }
            sincronizarProducto(m.getCodigoProducto());
        } catch (IllegalArgumentException e) {
            // Producto inexistente o más unidades de las reservadas: se
            // registra el problema, pero la sede no se cae.
            System.err.println("[" + sedeLocal.getCodigo() + "] Liberación rechazada: "
                    + m + ". Causa: " + e.getMessage());
        }
    }

    ////////////////////////////////////////////////////////////

    // (Etapa 4) Otra sede confirmó un pedido que usa unidades que reservó
    // aquí: se rebajan definitivamente (salen hacia la otra sede).
    // descontarReserva() baja el total y lo reservado a la vez, así que
    // las unidades disponibles no cambian; aun así se sincroniza para que
    // las réplicas tengan el valor más reciente.
    private synchronized void atenderDescuento(MensajeInventario m) {
        try {
            Inventario inventario = sedeLocal.getInventario();
            synchronized (inventario) {
                inventario.descontarReserva(m.getCodigoProducto(), m.getCantidad());
            }
            sincronizarProducto(m.getCodigoProducto());
        } catch (IllegalArgumentException | IllegalStateException e) {
            // Más unidades de las reservadas o producto inexistente: se
            // registra el problema, pero la sede no se cae.
            System.err.println("[" + sedeLocal.getCodigo() + "] Descuento rechazado: "
                    + m + ". Causa: " + e.getMessage());
        }
    }

    ////////////////////////////////////////////////////////////

    // Método que deja la réplica de una sede remota con "disponibles"
    // unidades del producto p. Solo usa métodos públicos de Inventario.
    // En la réplica las unidades reservadas siempre son 0, así que
    // total = disponibles.
    private synchronized void actualizarReplica(String codigoSede, String p, int disponibles) {

        Sede sede = buscarSede(codigoSede);

        // Caso especial: nunca se sobrescribe el inventario real con un
        // mensaje. Solo la sede local cambia su propio inventario.
        if (sede == sedeLocal) {
            return;
        }

        // Caso especial: una sede que no estaba registrada (por ejemplo, si
        // en la defensa cambian las sedes). Se crea su réplica.
        if (sede == null) {
            sede = new Sede(codigoSede, codigoSede);
            sedes.agregar(sede);
        }

        Inventario replica = sede.getInventario();

        // Producto nuevo en la réplica: se registra con esa cantidad.
        if (!replica.contieneProducto(p)) {
            replica.registrarProducto(new ExistenciaProducto(p, disponibles));
            return;
        }

        int diferencia = disponibles - replica.consultarDisponibles(p);

        if (diferencia > 0) {
            // Aumentó: se agregan las unidades que faltan.
            replica.agregarUnidades(p, diferencia);

        } else if (diferencia < 0) {
            // Disminuyó: Inventario no tiene "quitar unidades", así que se
            // reservan y se descuentan (el efecto neto es bajar el total).
            replica.reservarProducto(p, -diferencia);
            replica.descontarReserva(p, -diferencia);
        }
    }

    ////////////////////////////////////////////////////////////

    // Método auxiliar que busca una sede por su código. O(s), s = sedes.
    // Nota: obtener(i) de ListaEnlazada recorre desde la cabeza, así que el
    // ciclo es O(s²); con s = 4 sedes es despreciable.
    private Sede buscarSede(String codigo) {

        if (codigo == null) {
            return null;
        }

        for (int i = 0; i < sedes.tamaño(); i++) {
            Sede sede = sedes.obtener(i);
            if (sede.getCodigo().equals(codigo)) {
                return sede;
            }
        }
        return null;
    }

    ////////////////////////////////////////////////////////////

    // (Etapa 4) Método que rebaja definitivamente c unidades RESERVADAS del
    // producto p en la sede s. Lo usa CoordinadorAbastecimiento cuando
    // un pedido que tomó unidades de varias sedes queda confirmado.
    //  - Sede local: se descuenta directamente del inventario real.
    //  - Sede remota: se envía un DESCUENTO; la sede dueña es la única que
    //     modifica su inventario (requisito 14 del enunciado).
    public void descontarEnSede(String s, String p, int c) {

        if (c <= 0) {
            throw new IllegalArgumentException("La cantidad a descontar debe ser mayor que cero.");
        }
        if (p == null || p.isBlank()) {
            throw new IllegalArgumentException("El código del producto no es válido.");
        }

        synchronized (this) {
            Sede sede = buscarSede(s);
            if (sede == null) {
                throw new IllegalArgumentException("La sede " + s + " no está registrada.");
            }

            if (sede == sedeLocal) {
                Inventario inventario = sedeLocal.getInventario();
                synchronized (inventario) {
                    inventario.descontarReserva(p, c);
                }
                sincronizarProducto(p);
                return;
            }
        }

        gestor.enviarMensaje(new MensajeInventario(
                TipoMensaje.DESCUENTO, sedeLocal.getCodigo(), s, p, c, ""));
    }

    ////////////////////////////////////////////////////////////

    // (Etapa 4) Método que devuelve los códigos de todas las sedes conocidas.
    // La sede local siempre va en la posición 0. Se devuelve un arreglo
    // nuevo para que nadie modifique la lista interna. O(s²) por
    // obtener(i), con s = 4 sedes.
    public synchronized String[] obtenerCodigosSedes() {
        String[] codigos = new String[sedes.tamaño()];
        for (int i = 0; i < codigos.length; i++) {
            codigos[i] = sedes.obtener(i).getCodigo();
        }
        return codigos;
    }

    ////////////////////////////////////////////////////////////

    // Getters.

    public Sede getSedeLocal() {
        return sedeLocal;
    }

    public synchronized int getCantidadSedes() {
        return sedes.tamaño();
    }
}
