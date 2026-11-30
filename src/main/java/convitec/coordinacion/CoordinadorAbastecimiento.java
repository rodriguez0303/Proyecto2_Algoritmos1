package convitec.coordinacion;

import convitec.estructuras.ListaEnlazada;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;
import convitec.inventario.InventarioGlobal;
import convitec.mensajeria.GestorMensajeria;
import convitec.modelo.Reserva.EstadoReserva;

// Ejecuta el plan de una AsignacionInventario sobre los inventarios: aparta, trae,
// rebaja o devuelve unidades. CoordinadorReservas decide qué hacer con el pedido y
// esta clase sabe cómo hacerlo en cada sede.
// Nunca modifica el inventario de otra sede: para las remotas usa InventarioGlobal,
// que envía RESERVA, LIBERACION o DESCUENTO y la sede dueña decide (requisito 14).
// Flujo de un pedido con productos de varias sedes:
// 1. reservarExistencias(): aparta las unidades en cada sede.
// 2. confirmarAbastecimiento(): traslado antes del despacho. Las unidades remotas
//    entran al inventario local y las locales se sueltan, para que GestorPedidos las
//    reserve con su flujo normal (confirmar, entregar, vender).
// 3. descontarExistencias(): cada sede remota rebaja lo que aportó.
// Si algo falla, liberarAbastecimiento() devuelve todo.
// Concurrencia: el Inventario local se bloquea con synchronized(inventario), igual
// que en GestorPedidos, y nunca se llama a InventarioGlobal con ese candado tomado,
// porque el hilo de RabbitMQ los toma en el orden contrario. Los métodos públicos no
// son synchronized; solo la lista enCurso tiene un candado propio que no se mantiene
// al llamar a otras clases, así esta clase no agrega un orden de bloqueo nuevo.

public class CoordinadorAbastecimiento {

    private final InventarioGlobal inventarioGlobal;

    // Se usa para saber si hay conexión y para reintentar envíos pendientes.
    private final GestorMensajeria gestorMensajeria;

    // Asignaciones con unidades apartadas que todavía no se confirman ni liberan.
    // No es final porque, sin eliminar() en ListaEnlazada, se reconstruye para quitar.
    private ListaEnlazada<AsignacionInventario> enCurso;

    private final Object candadoLista = new Object();


    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    public CoordinadorAbastecimiento(InventarioGlobal inventarioGlobal,
                                     GestorMensajeria gestorMensajeria) {
        if (inventarioGlobal == null || gestorMensajeria == null) {
            throw new IllegalArgumentException("Se requieren el inventario global y la mensajería.");
        }
        if (!inventarioGlobal.getSedeLocal().getCodigo().equals(gestorMensajeria.getCodigoSede())) {
            throw new IllegalArgumentException("La mensajería pertenece a otra sede: "
                    + gestorMensajeria.getCodigoSede());
        }
        this.inventarioGlobal = inventarioGlobal;
        this.gestorMensajeria = gestorMensajeria;
        this.enCurso = new ListaEnlazada<>();
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Aparta en cada sede las unidades del plan. Es todo o nada: si una sede rechaza,
    // se devuelven las que ya se habían apartado. Devuelve null si salió bien o el
    // motivo del fallo. Puede tardar, porque cada reserva remota espera la respuesta
    // de la otra sede (con límite de tiempo).
    public String reservarExistencias(AsignacionInventario asig) {

        if (asig == null) {
            throw new IllegalArgumentException("La asignación no puede ser null.");
        }
        if (asig.getEstado() != EstadoReserva.PENDIENTE) {
            return "La asignación ya está " + asig.getEstado() + ".";
        }
        if (buscarEnCurso(asig.getIdPedido()) != null) {
            return "El pedido " + asig.getIdPedido() + " ya tiene unidades apartadas.";
        }

        ListaEnlazada<Asignacion> plan = asig.obtenerAsignaciones();
        if (plan.estaVacia()) {
            return "La asignación no tiene productos.";
        }

        String local = codigoLocal();

        // Sin RabbitMQ se falla de inmediato en vez de esperar el tiempo máximo por
        // cada sede remota.
        if (tieneRemotas(plan, local) && !hayConexion()) {
            return "No hay conexión con las demás sedes (RabbitMQ).";
        }

        Inventario inventario = inventarioLocal();
        ListaEnlazada<Asignacion> hechas = new ListaEnlazada<>();

        for (int i = 0; i < plan.tamaño(); i++) {

            Asignacion a = plan.obtener(i);
            boolean reservado;

            if (a.getSede().equals(local)) {
                synchronized (inventario) {
                    reservado = inventario.reservarProducto(a.getCodigoProducto(), a.getCantidad());
                }
                if (reservado) {
                    inventarioGlobal.sincronizarProducto(a.getCodigoProducto());
                }
            } else {
                // Envía RESERVA y espera CONFIRMACION o RECHAZO de la sede dueña.
                reservado = inventarioGlobal.reservarEnSede(
                        a.getSede(), a.getCodigoProducto(), a.getCantidad());
            }

            if (!reservado) {
                // Compensación: se devuelve lo que ya se había apartado.
                devolver(hechas);
                return "La sede " + a.getSede() + " no pudo reservar " + a.getCantidad()
                        + " unidades de " + a.getCodigoProducto()
                        + " (sin existencias suficientes o sin respuesta).";
            }
            hechas.agregar(a);
        }

        synchronized (candadoLista) {
            enCurso.agregar(asig);
        }
        return null;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Traslado antes del despacho, solo en el inventario local: las unidades locales
    // pasan de reservadas a disponibles y las remotas ingresan (si el producto no
    // existía aquí se registra con 0). No envía mensajes.
    // Quien llama debe tener synchronized(inventario) y llamar a
    // GestorPedidos.confirmarPedido() dentro del mismo bloque, para que nadie tome esas
    // unidades en medio.
    public void confirmarAbastecimiento(String idPedido) {

        AsignacionInventario asig = exigirEnCurso(idPedido);
        ListaEnlazada<Asignacion> plan = asig.obtenerAsignaciones();
        String local = codigoLocal();
        Inventario inventario = inventarioLocal();

        synchronized (inventario) {
            for (int i = 0; i < plan.tamaño(); i++) {
                Asignacion a = plan.obtener(i);
                if (a.getSede().equals(local)) {
                    inventario.liberarReserva(a.getCodigoProducto(), a.getCantidad());
                } else {
                    if (!inventario.contieneProducto(a.getCodigoProducto())) {
                        inventario.registrarProducto(new ExistenciaProducto(a.getCodigoProducto(), 0));
                    }
                    inventario.agregarUnidades(a.getCodigoProducto(), a.getCantidad());
                }
            }
        }
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Deshace confirmarAbastecimiento() si GestorPedidos no pudo confirmar. Corre dentro
    // del mismo synchronized(inventario), así que las unidades siguen ahí: las locales
    // se vuelven a apartar y las remotas se apartan y se descuentan para sacarlas.
    void revertirConfirmacion(String idPedido) {

        AsignacionInventario asig = exigirEnCurso(idPedido);
        ListaEnlazada<Asignacion> plan = asig.obtenerAsignaciones();
        String local = codigoLocal();
        Inventario inventario = inventarioLocal();

        synchronized (inventario) {
            for (int i = 0; i < plan.tamaño(); i++) {
                Asignacion a = plan.obtener(i);
                inventario.reservarProducto(a.getCodigoProducto(), a.getCantidad());
                if (!a.getSede().equals(local)) {
                    inventario.descontarReserva(a.getCodigoProducto(), a.getCantidad());
                }
            }
        }
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Cada sede remota rebaja definitivamente lo que aportó (DESCUENTO) y se sincroniza
    // el inventario local, que cambió en confirmarAbastecimiento(). Lo local no se rebaja
    // aquí: lo hace GestorPedidos al completar la entrega y registrar la venta.
    // Debe llamarse sin el inventario bloqueado (se verifica con holdsLock).
    public void descontarExistencias(AsignacionInventario asig) {

        if (asig == null) {
            throw new IllegalArgumentException("La asignación no puede ser null.");
        }
        if (Thread.holdsLock(inventarioLocal())) {
            throw new IllegalStateException(
                    "descontarExistencias no debe llamarse con el inventario bloqueado.");
        }

        ListaEnlazada<Asignacion> plan = asig.obtenerAsignaciones();
        String local = codigoLocal();

        for (int i = 0; i < plan.tamaño(); i++) {
            Asignacion a = plan.obtener(i);
            if (!a.getSede().equals(local)) {
                inventarioGlobal.descontarEnSede(a.getSede(), a.getCodigoProducto(), a.getCantidad());
            }
        }

        sincronizarProductos(plan);
        quitarEnCurso(asig.getIdPedido());
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Devuelve todo lo apartado para un pedido que no se confirmó: lo local directo y
    // lo remoto con LIBERACION. Si el pedido no tiene nada apartado no hace nada.
    public void liberarAbastecimiento(String idPedido) {

        AsignacionInventario asig = buscarEnCurso(idPedido);
        if (asig == null) {
            return;
        }
        devolver(asig.obtenerAsignaciones());
        quitarEnCurso(idPedido);
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Reenvía los mensajes que quedaron pendientes si RabbitMQ estuvo caído y vuelve a
    // pedir el inventario de todas las sedes. Se usa al iniciar la sede.
    public void actualizarInventarioRemoto() {
        if (hayConexion()) {
            gestorMensajeria.reintentarPendientes();
        }
        inventarioGlobal.sincronizar();
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Consultas.

    public boolean estaEnCurso(String idPedido) {
        return buscarEnCurso(idPedido) != null;
    }

    public int getCantidadEnCurso() {
        synchronized (candadoLista) {
            return enCurso.tamaño();
        }
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // No es privado para que las pruebas simulen la conexión sin un RabbitMQ real.
    boolean hayConexion() {
        return gestorMensajeria.estaConectado();
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Auxiliares.

    // Si una devolución falla se registra y se sigue con las demás, para no dejar
    // unidades apartadas sin dueño.
    private void devolver(ListaEnlazada<Asignacion> lista) {
        String local = codigoLocal();
        Inventario inventario = inventarioLocal();
        for (int i = 0; i < lista.tamaño(); i++) {
            Asignacion a = lista.obtener(i);
            try {
                if (a.getSede().equals(local)) {
                    synchronized (inventario) {
                        inventario.liberarReserva(a.getCodigoProducto(), a.getCantidad());
                    }
                } else {
                    inventarioGlobal.liberarEnSede(a.getSede(), a.getCodigoProducto(), a.getCantidad());
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.err.println("[" + local + "] No se pudo devolver " + a + ": " + e.getMessage());
            }
        }
        sincronizarProductos(lista);
    }

    // Comunica la disponibilidad local de cada producto del plan, una vez por producto.
    private void sincronizarProductos(ListaEnlazada<Asignacion> lista) {
        for (int i = 0; i < lista.tamaño(); i++) {
            String codigo = lista.obtener(i).getCodigoProducto();
            boolean repetido = false;
            for (int j = 0; j < i && !repetido; j++) {
                repetido = lista.obtener(j).getCodigoProducto().equals(codigo);
            }
            if (!repetido && inventarioLocal().contieneProducto(codigo)) {
                inventarioGlobal.sincronizarProducto(codigo);
            }
        }
    }

    private boolean tieneRemotas(ListaEnlazada<Asignacion> plan, String local) {
        for (int i = 0; i < plan.tamaño(); i++) {
            if (!plan.obtener(i).getSede().equals(local)) {
                return true;
            }
        }
        return false;
    }

    private AsignacionInventario buscarEnCurso(String idPedido) {
        if (idPedido == null) {
            return null;
        }
        String id = idPedido.trim();
        synchronized (candadoLista) {
            for (int i = 0; i < enCurso.tamaño(); i++) {
                if (enCurso.obtener(i).getIdPedido().equals(id)) {
                    return enCurso.obtener(i);
                }
            }
        }
        return null;
    }

    private AsignacionInventario exigirEnCurso(String idPedido) {
        AsignacionInventario asig = buscarEnCurso(idPedido);
        if (asig == null) {
            throw new IllegalArgumentException("El pedido " + idPedido + " no tiene unidades apartadas.");
        }
        return asig;
    }

    // ListaEnlazada no tiene eliminar(): se reconstruye sin ese pedido. O(n²).
    private void quitarEnCurso(String idPedido) {
        synchronized (candadoLista) {
            ListaEnlazada<AsignacionInventario> nueva = new ListaEnlazada<>();
            for (int i = 0; i < enCurso.tamaño(); i++) {
                if (!enCurso.obtener(i).getIdPedido().equals(idPedido.trim())) {
                    nueva.agregar(enCurso.obtener(i));
                }
            }
            enCurso = nueva;
        }
    }

    private String codigoLocal() {
        return inventarioGlobal.getSedeLocal().getCodigo();
    }

    private Inventario inventarioLocal() {
        return inventarioGlobal.getSedeLocal().getInventario();
    }
}
