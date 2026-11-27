package convitec.rutas;

import convitec.estructuras.ListaEnlazada;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

public class PruebaPlanificadorEntregas {

    private static final String PRODUCTO = "P001";
    private static int correctas;
    private static int errores;

    public static void main(String[] args) {
        probarRecorrido();
        probarRechazos();
        probarEmpatesYLimites();
        probarEjecucion();
        probarTurnosYColisiones();
        probarFallosDelGestor();

        System.out.println("Resultado: " + correctas + " correctas, " + errores + " incorrectas.");
        if (errores > 0) {
            throw new AssertionError("Fallaron pruebas de PlanificadorEntregas.");
        }
    }

    private static void probarRecorrido() {
        Escenario escenario = new Escenario(grafo(
                conexion("Base", "Intermedio", 2), conexion("Intermedio", "A", 2),
                conexion("Base", "B", 7), conexion("A", "C", 5), conexion("C", "B", 9)));
        Pedido a1 = escenario.agregarConfirmado("A1", "A");

        Entrega sencillo = escenario.planificador.generarRecorrido().obtener(0);
        verificar("Un pedido alcanzable usa el vértice de origen configurado",
                rutaIgual(sencillo.obtenerRuta(), "Base", "Intermedio", "A")
                        && sencillo.getPedidos().tamaño() == 1);
        verificar("Selecciona el primer destino más cercano desde la sede",
                escenario.planificador.seleccionarSiguienteDestino() == a1);

        Pedido b = escenario.agregarConfirmado("B1", "B");
        Pedido a2 = escenario.agregarConfirmado("A2", "A");
        Pedido c = escenario.agregarConfirmado("C1", "C");
        ListaEnlazada<Entrega> recorridos = escenario.planificador.generarRecorrido();
        Entrega entrega = recorridos.obtener(0);
        verificar("Un único recorrido completo con vértice intermedio y sin duplicados de unión",
                recorridos.tamaño() == 1 && rutaIgual(entrega.obtenerRuta(), "Base", "Intermedio", "A", "C", "B"));
        verificar("Desde A se recalcula y C se visita antes que B",
                entrega.getPedidos().tamaño() == 4 && entrega.getPedidos().obtener(0) == a1
                        && entrega.getPedidos().obtener(1) == a2 && entrega.getPedidos().obtener(2) == c
                        && entrega.getPedidos().obtener(3) == b);
        verificar("Acumula los tramos y calcula la hora de llegada",
                entrega.calcularTiempoTotal() == 18 && entrega.getHoraSalida().equals(LocalTime.of(11, 0))
                        && entrega.getHoraLlegada().equals(LocalTime.of(11, 18)));
        verificar("Planificar conserva pedidos, reservas, ventas y existencias",
                a1.getEstado() == EstadoPedido.CONFIRMADO && a2.getEstado() == EstadoPedido.CONFIRMADO
                        && b.getEstado() == EstadoPedido.CONFIRMADO && c.getEstado() == EstadoPedido.CONFIRMADO
                        && escenario.reservado() == 4 && escenario.total() == 20
                        && escenario.gestor.getCantidadVentas() == 0);
    }

    private static void probarRechazos() {
        Escenario escenario = new Escenario(grafo(conexion("Base", "A", 3), conexion("Liberia", "Cañas", 65)));
        verificar("Cola vacía produce cero recorridos y ningún siguiente destino",
                escenario.planificador.generarRecorrido().estaVacia()
                        && escenario.planificador.seleccionarSiguienteDestino() == null);
        Pedido desconocido = escenario.agregarConfirmado("P1", "Sin vértice");
        Pedido desconectado = escenario.agregarConfirmado("P2", "Cañas");
        Pedido pendiente = escenario.registrar("P3", "A");
        escenario.planificador.agregarPedido(pendiente);
        Pedido cancelado = escenario.agregarConfirmado("P4", "A");
        escenario.gestor.cancelarPedido(cancelado.getId());
        Pedido ajenoEnCurso = escenario.registrar("P5", "A");
        exigir(escenario.gestor.confirmarPedido("P5") && escenario.gestor.iniciarEntrega("P5"));
        escenario.planificador.agregarPedido(ajenoEnCurso);

        verificarRechazo("Pedido duplicado", () -> escenario.planificador.agregarPedido(desconocido));
        verificarRechazo("Pedido nulo", () -> escenario.planificador.agregarPedido(null));
        verificarRechazo("Pedido ajeno con el mismo ID",
                () -> escenario.planificador.agregarPedido(new Pedido("P1", "A")));
        verificar("Pedidos no elegibles no producen una ruta", escenario.planificador.generarRecorrido().estaVacia());
        verificar("Explica destino desconocido e inalcanzable",
                hayIncidencia(escenario, "P1: Destino desconocido") && hayIncidencia(escenario, "P2: Destino inalcanzable"));
        verificar("Explica estados no planificables",
                hayIncidencia(escenario, "P3: Estado no planificable: PENDIENTE")
                        && hayIncidencia(escenario, "P4: Estado no planificable: CANCELADO")
                        && hayIncidencia(escenario, "P5: Estado no planificable: EN_ENTREGA"));
        Pedido alcanzable = escenario.agregarConfirmado("P6", "A");
        verificar("La selección informa destinos omitidos aunque encuentre uno alcanzable",
                escenario.planificador.seleccionarSiguienteDestino() == alcanzable
                        && hayIncidencia(escenario, "P2: Destino inalcanzable")
                        && alcanzable.getEstado() == EstadoPedido.CONFIRMADO);
        exigir(escenario.gestor.cancelarPedido(alcanzable.getId()));
        escenario.reloj.hora(11, 0);
        escenario.planificador.ejecutarEntregas();
        verificar("Los pedidos sin ruta o ajenos a la ejecución conservan sus estados",
                desconocido.getEstado() == EstadoPedido.CONFIRMADO && desconectado.getEstado() == EstadoPedido.CONFIRMADO
                        && pendiente.getEstado() == EstadoPedido.PENDIENTE && cancelado.getEstado() == EstadoPedido.CANCELADO
                        && ajenoEnCurso.getEstado() == EstadoPedido.EN_ENTREGA && escenario.gestor.getCantidadVentas() == 0
                        && escenario.reservado() == 3 && escenario.total() == 20);

        Escenario vacio = new Escenario(grafo());
        vacio.agregarConfirmado("P1", "A");
        verificar("Grafo vacío explica que falta el origen", vacio.planificador.generarRecorrido().estaVacia()
                && hayIncidencia(vacio, "Vértice de origen desconocido"));
        PlanificadorEntregas sinMapeo = new PlanificadorEntregas(
                grafo(conexion("Base", "A", 3)), escenario.gestor, "S001", escenario.reloj);
        verificar("El código de sede no se traduce automáticamente",
                sinMapeo.generarRecorrido().estaVacia() && sinMapeo.obtenerIncidencias().tamaño() == 1);
    }

    private static void probarEmpatesYLimites() {
        Escenario empate = new Escenario(grafo(conexion("Base", "A", 3), conexion("Base", "B", 3)));
        empate.agregarConfirmado("P2", "B");
        Pedido primero = empate.agregarConfirmado("P1", "A");
        verificar("El empate se resuelve con el orden de vértices del grafo",
                empate.planificador.seleccionarSiguienteDestino() == primero
                        && empate.planificador.generarRecorrido().obtener(0).getPedidos().obtener(0) == primero);
        Pedido local = empate.agregarConfirmado("P3", "Base");
        verificar("Un destino en la propia sede se selecciona con tiempo cero",
                empate.planificador.seleccionarSiguienteDestino() == local);

        Escenario limite = new Escenario(grafo(conexion("Base", "A", 1_500_000_000),
                conexion("Base", "B", 1_600_000_000), conexion("A", "B", 1_500_000_000)));
        limite.agregarConfirmado("P1", "A");
        limite.agregarConfirmado("P2", "B");
        Entrega entrega = limite.planificador.generarRecorrido().obtener(0);
        verificar("El acumulado fuera del rango se informa y no desborda",
                entrega.calcularTiempoTotal() == 1_500_000_000 && entrega.getPedidos().tamaño() == 1
                        && hayIncidencia(limite, "P2: El tiempo acumulado"));
    }

    private static void probarEjecucion() {
        Escenario escenario = new Escenario(grafo(conexion("Base", "A", 3)));
        Pedido primero = escenario.agregarConfirmado("P1", "A");
        escenario.planificador.ejecutarEntregas();
        verificar("Antes de las 11:00 no se ejecuta", primero.getEstado() == EstadoPedido.CONFIRMADO
                && escenario.gestor.getCantidadVentas() == 0);
        escenario.reloj.hora(11, 0);
        escenario.planificador.ejecutarEntregas();
        verificar("Salida de 11:00 usa la reserva local y registra la venta",
                primero.getEstado() == EstadoPedido.ENTREGADO && escenario.total() == 19
                        && escenario.reservado() == 0 && escenario.gestor.getCantidadVentas() == 1
                        && escenario.gestor.buscarVenta("V-RUTA-S001-1").getIdPedido().equals("P1"));
        verificar("Pedido entregado se excluye de futuras rutas",
                escenario.planificador.generarRecorrido().estaVacia()
                        && escenario.planificador.seleccionarSiguienteDestino() == null);
        Pedido segundo = escenario.agregarConfirmado("P2", "A");
        escenario.planificador.ejecutarEntregas();
        verificar("No se ejecuta dos veces la salida de 11:00", segundo.getEstado() == EstadoPedido.CONFIRMADO
                && escenario.gestor.getCantidadVentas() == 1);
        verificar("La próxima proyección sale a las 15:00",
                escenario.planificador.generarRecorrido().obtener(0).getHoraSalida().equals(LocalTime.of(15, 0)));
        escenario.reloj.hora(14, 59);
        escenario.planificador.ejecutarEntregas();
        verificar("Antes de las 15:00 no se ejecuta", segundo.getEstado() == EstadoPedido.CONFIRMADO);
        escenario.reloj.hora(15, 0);
        escenario.planificador.ejecutarEntregas();
        escenario.planificador.ejecutarEntregas();
        verificar("Salida de 15:00 registra otra venta sin duplicar descuentos",
                segundo.getEstado() == EstadoPedido.ENTREGADO && escenario.gestor.getCantidadVentas() == 2
                        && escenario.gestor.buscarVenta("V-RUTA-S001-2").getIdPedido().equals("P2")
                        && escenario.reservado() == 0 && escenario.total() == 18);
        escenario.agregarConfirmado("P3", "Base");
        Entrega siguiente = escenario.planificador.generarRecorrido().obtener(0);
        verificar("Luego de la salida de tarde, se proyecta el día siguiente a las 11:00",
                siguiente.getHoraSalida().equals(LocalTime.of(11, 0)) && siguiente.getId().contains("2026-11-27"));
        verificar("Recorrido local tiene un vértice y cero minutos",
                rutaIgual(siguiente.obtenerRuta(), "Base") && siguiente.calcularTiempoTotal() == 0);
        escenario.reloj.diaSiguiente();
        escenario.reloj.hora(11, 0);
        escenario.planificador.ejecutarEntregas();
        verificar("La salida de la mañana se habilita de nuevo al cambiar de día",
                escenario.gestor.getCantidadVentas() == 3 && escenario.total() == 17);
    }

    private static void probarTurnosYColisiones() {
        Escenario escenario = new Escenario(grafo(conexion("Base", "A", 3)));
        escenario.reloj.hora(11, 0);
        escenario.planificador.ejecutarEntregas();
        Pedido pedido = escenario.agregarConfirmado("P1", "A");
        escenario.planificador.ejecutarEntregas();
        verificar("Un turno vacío no se vuelve a abrir durante el mismo minuto",
                pedido.getEstado() == EstadoPedido.CONFIRMADO && escenario.gestor.getCantidadVentas() == 0);

        Pedido previo = escenario.registrar("PREVIO", "A");
        exigir(escenario.gestor.confirmarPedido(previo.getId()) && escenario.gestor.iniciarEntrega(previo.getId())
                && escenario.gestor.completarEntrega(previo.getId(), "V-RUTA-S001-2"));
        escenario.reloj.hora(15, 0);
        escenario.planificador.ejecutarEntregas();
        verificar("Una venta existente con el próximo ID se conserva y el planificador usa otro",
                escenario.gestor.buscarVenta("V-RUTA-S001-2").getIdPedido().equals("PREVIO")
                        && escenario.gestor.buscarVenta("V-RUTA-S001-3").getIdPedido().equals("P1")
                        && escenario.gestor.getCantidadVentas() == 2 && escenario.total() == 18);

        Pedido siguiente = escenario.agregarConfirmado("P2", "A");
        escenario.reloj.hora(11, 0);
        escenario.planificador.ejecutarEntregas();
        verificar("Retroceder el reloj no reabre turnos ya transcurridos",
                siguiente.getEstado() == EstadoPedido.CONFIRMADO && escenario.gestor.getCantidadVentas() == 2);
        escenario.reloj.diaSiguiente();
        escenario.reloj.hora(11, 1);
        escenario.planificador.ejecutarEntregas();
        verificar("Un minuto de salida omitido difiere el pedido al turno siguiente",
                siguiente.getEstado() == EstadoPedido.CONFIRMADO
                        && escenario.planificador.generarRecorrido().obtener(0).getHoraSalida().equals(LocalTime.of(15, 0)));
    }

    private static void probarFallosDelGestor() {
        Escenario inicio = new Escenario(grafo(conexion("Base", "A", 3)));
        Pedido noIniciado = inicio.agregarConfirmado("P1", "A");
        inicio.inventario.liberarReserva(PRODUCTO, 1);
        inicio.reloj.hora(11, 0);
        inicio.planificador.ejecutarEntregas();
        verificar("Si falla el inicio, mantiene el pedido confirmado y no crea venta",
                noIniciado.getEstado() == EstadoPedido.CONFIRMADO && inicio.gestor.getCantidadVentas() == 0
                        && inicio.total() == 20 && hayIncidencia(inicio, "P1: El gestor rechazó el inicio"));
        exigir(inicio.inventario.reservarProducto(PRODUCTO, 1));
        inicio.reloj.hora(15, 0);
        inicio.planificador.ejecutarEntregas();
        verificar("Un inicio fallido se puede reintentar en la siguiente salida",
                noIniciado.getEstado() == EstadoPedido.ENTREGADO && inicio.gestor.getCantidadVentas() == 1);

        Escenario cierre = new Escenario(grafo(conexion("Base", "A", 3)));
        Pedido pedido = new Pedido("P1", "A");
        pedido.agregarDetalle(new DetallePedido(PRODUCTO, 1, BigDecimal.ONE) {
            private boolean fallar = true;

            @Override
            public BigDecimal getPrecioUnitario() {
                if (fallar) {
                    fallar = false;
                    throw new IllegalStateException("Fallo al preparar la venta");
                }
                return super.getPrecioUnitario();
            }
        });
        exigir(cierre.gestor.registrarPedido(pedido) && cierre.gestor.confirmarPedido("P1"));
        cierre.planificador.agregarPedido(pedido);
        Pedido otro = cierre.agregarConfirmado("P2", "A");
        cierre.reloj.hora(11, 0);
        cierre.planificador.ejecutarEntregas();
        verificar("Un cierre fallido conserva el pedido en entrega y su reserva",
                pedido.getEstado() == EstadoPedido.EN_ENTREGA && cierre.reservado() == 1
                        && hayIncidencia(cierre, "P1: El gestor rechazó completar"));
        verificar("Un fallo de cierre no impide atender otros pedidos de la ruta",
                otro.getEstado() == EstadoPedido.ENTREGADO && cierre.gestor.getCantidadVentas() == 1
                        && cierre.total() == 19);
        cierre.planificador.ejecutarEntregas();
        verificar("No se reintenta un cierre en el mismo turno", pedido.getEstado() == EstadoPedido.EN_ENTREGA);
        cierre.reloj.hora(15, 0);
        cierre.planificador.ejecutarEntregas();
        verificar("Reintento de cierre completa una sola venta y consume una sola reserva",
                pedido.getEstado() == EstadoPedido.ENTREGADO && cierre.gestor.getCantidadVentas() == 2
                        && cierre.gestor.buscarVenta("V-RUTA-S001-2").getIdPedido().equals("P1")
                        && cierre.total() == 18 && cierre.reservado() == 0);
    }

    private static GrafoDistribucion grafo(String... conexiones) {
        return new CargadorGrafoJSON().construirGrafo("{\"rutas\":[" + String.join(",", conexiones) + "]}");
    }

    private static String conexion(String origen, String destino, int tiempo) {
        return "{\"origen\":\"" + origen + "\",\"destino\":\"" + destino + "\",\"tiempo\":" + tiempo + "}";
    }

    private static boolean rutaIgual(ListaEnlazada<String> ruta, String... esperada) {
        if (ruta.tamaño() != esperada.length) {
            return false;
        }
        for (int i = 0; i < esperada.length; i++) {
            if (!esperada[i].equals(ruta.obtener(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean hayIncidencia(Escenario escenario, String prefijo) {
        ListaEnlazada<String> incidencias = escenario.planificador.obtenerIncidencias();
        for (int i = 0; i < incidencias.tamaño(); i++) {
            if (incidencias.obtener(i).startsWith(prefijo)) {
                return true;
            }
        }
        return false;
    }

    private static void verificarRechazo(String descripcion, Runnable accion) {
        try {
            accion.run();
        } catch (IllegalArgumentException e) {
            verificar(descripcion, true);
            return;
        }
        verificar(descripcion, false);
    }

    private static void verificar(String descripcion, boolean resultado) {
        if (resultado) {
            correctas++;
            System.out.println("CORRECTO: " + descripcion);
        } else {
            errores++;
            System.out.println("INCORRECTO: " + descripcion);
        }
    }

    private static void exigir(boolean resultado) {
        if (!resultado) {
            throw new AssertionError("No se pudo preparar el escenario de prueba.");
        }
    }

    private static final class Escenario {
        private final Sede sede = new Sede("S001", "Sede de prueba");
        private final Inventario inventario = sede.getInventario();
        private final GestorPedidos gestor = new GestorPedidos(sede);
        private final RelojPrueba reloj = new RelojPrueba();
        private final PlanificadorEntregas planificador;

        private Escenario(GrafoDistribucion grafo) {
            exigir(inventario.registrarProducto(new ExistenciaProducto(PRODUCTO, 20)));
            planificador = new PlanificadorEntregas(grafo, gestor, "Base", reloj);
        }

        private Pedido registrar(String id, String destino) {
            Pedido pedido = new Pedido(id, destino);
            pedido.agregarDetalle(new DetallePedido(PRODUCTO, 1, BigDecimal.ONE));
            exigir(gestor.registrarPedido(pedido));
            return pedido;
        }

        private Pedido agregarConfirmado(String id, String destino) {
            Pedido pedido = registrar(id, destino);
            exigir(gestor.confirmarPedido(id));
            planificador.agregarPedido(pedido);
            return pedido;
        }

        private int total() {
            return inventario.consultarCantidadTotal(PRODUCTO);
        }

        private int reservado() {
            return inventario.consultarCantidadReservada(PRODUCTO);
        }
    }

    private static final class RelojPrueba extends Clock {
        private final ZoneId zona = ZoneId.of("America/Costa_Rica");
        private LocalDate fecha = LocalDate.of(2026, 11, 26);
        private LocalTime hora = LocalTime.of(10, 59);

        private void hora(int horas, int minutos) {
            hora = LocalTime.of(horas, minutos);
        }

        private void diaSiguiente() {
            fecha = fecha.plusDays(1);
        }

        @Override
        public ZoneId getZone() {
            return zona;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return Clock.fixed(instant(), zone);
        }

        @Override
        public Instant instant() {
            return fecha.atTime(hora).atZone(zona).toInstant();
        }
    }
}
