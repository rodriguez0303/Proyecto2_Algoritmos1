package convitec.rutas;

import convitec.estructuras.ListaEnlazada;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;

import java.time.LocalTime;

public class PruebaEntrega {

    private static final LocalTime SALIDA = LocalTime.of(11, 0);
    private static int correctas;
    private static int errores;

    public static void main(String[] args) {
        probarRecorrido();
        probarValidaciones();
        probarHorarios();
        probarPedidos();

        System.out.println("Resultado: " + correctas + " correctas, " + errores + " incorrectas.");
        if (errores > 0) {
            throw new AssertionError("Fallaron pruebas de Entrega.");
        }
    }

    private static void probarRecorrido() {
        GrafoDistribucion grafo = new GrafoDistribucion();
        grafo.agregarVertice("S001");
        grafo.agregarVertice("S002");
        grafo.agregarVertice("S003");
        grafo.agregarConexion(0, 1, 25);
        grafo.agregarConexion(1, 2, 40);
        ResultadoDijkstra resultado = new Dijkstra(grafo).calcularCamino(0, 2);

        Entrega entrega = new Entrega(" ENT-1 ", resultado.getCamino(), SALIDA, resultado.getDistancia());
        verificar("Identificador y hora de salida", entrega.getId().equals("ENT-1")
                && entrega.getHoraSalida().equals(SALIDA));
        verificar("Duración del recorrido en minutos", entrega.getTiempoTraslado() == 65
                && entrega.calcularTiempoTotal() == 65);
        verificar("Hora de llegada el mismo día", entrega.getHoraLlegada().equals(LocalTime.of(12, 5)));
        verificar("Entrega inicialmente sin pedidos", entrega.getPedidos().tamaño() == 0);

        resultado.getCamino().agregar("S004");
        ListaEnlazada<String> ruta = entrega.obtenerRuta();
        verificar("Copia de la ruta de entrada y orden de las ubicaciones", ruta.tamaño() == 3
                && ruta.obtener(0).equals("S001") && ruta.obtener(1).equals("S002")
                && ruta.obtener(2).equals("S003"));
        ruta.agregar("S005");
        verificar("Copia de la ruta devuelta", entrega.obtenerRuta().tamaño() == 3);
    }

    private static void probarValidaciones() {
        ListaEnlazada<String> camino = ruta("S001", "S002");
        verificarRechazo("Identificador nulo", () -> new Entrega(null, camino, SALIDA, 30));
        verificarRechazo("Identificador vacío", () -> new Entrega("", camino, SALIDA, 30));
        verificarRechazo("Identificador en blanco", () -> new Entrega(" \t ", camino, SALIDA, 30));
        verificarRechazo("Ruta nula", () -> new Entrega("ENT-1", null, SALIDA, 30));
        verificarRechazo("Ruta vacía", () -> new Entrega("ENT-1", ruta(), SALIDA, 30));
        verificarRechazo("Ubicación en blanco",
                () -> new Entrega("ENT-1", ruta("S001", " "), SALIDA, 30));
        verificarRechazo("Salida nula", () -> new Entrega("ENT-1", camino, null, 30));
        verificarRechazo("Tiempo negativo", () -> new Entrega("ENT-1", camino, SALIDA, -1));
    }

    private static void probarHorarios() {
        Entrega local = new Entrega("ENT-2", ruta("S001"), SALIDA, 0);
        verificar("Recorrido local de cero minutos", local.obtenerRuta().tamaño() == 1
                && local.calcularTiempoTotal() == 0 && local.getHoraLlegada().equals(SALIDA));

        LocalTime salidaNocturna = LocalTime.of(23, 45);
        Entrega nocturna = new Entrega("ENT-3", ruta("S001", "S002", "S001"), salidaNocturna, 30);
        verificar("Ruta de ida y vuelta", nocturna.obtenerRuta().tamaño() == 3
                && nocturna.obtenerRuta().obtener(2).equals("S001"));
        verificar("Cruce de medianoche", nocturna.getHoraLlegada().equals(LocalTime.of(0, 15))
                && nocturna.calcularTiempoTotal() == 30);

        Entrega medianoche = new Entrega("ENT-4", ruta("S001", "S002"), salidaNocturna, 15);
        verificar("Llegada exacta a medianoche", medianoche.getHoraLlegada().equals(LocalTime.MIDNIGHT));

        Entrega larga = new Entrega("ENT-5", ruta("S001", "S002"), LocalTime.MIDNIGHT, Integer.MAX_VALUE);
        verificar("Duración máxima sin desbordamiento", larga.calcularTiempoTotal() == Integer.MAX_VALUE
                && larga.getHoraLlegada().equals(LocalTime.of(2, 7)));
    }

    private static void probarPedidos() {
        Entrega entrega = new Entrega("ENT-6", ruta("S001", "S002", "S003"), SALIDA, 30);
        Pedido primero = new Pedido("PED-1", "S002");
        Pedido segundo = new Pedido("PED-2", "S002");
        Pedido tercero = new Pedido("PED-3", "S003");

        entrega.agregarPedido(primero);
        verificar("Primer pedido asociado", entrega.getPedidos().tamaño() == 1
                && entrega.getPedidos().obtener(0) == primero);
        entrega.agregarPedido(segundo);
        entrega.agregarPedido(tercero);
        ListaEnlazada<Pedido> pedidos = entrega.getPedidos();
        verificar("Varios pedidos en orden, incluidos dos en el mismo destino", pedidos.tamaño() == 3
                && pedidos.obtener(0) == primero && pedidos.obtener(1) == segundo && pedidos.obtener(2) == tercero);
        verificar("Los pedidos conservan su estado", primero.getEstado() == EstadoPedido.PENDIENTE
                && segundo.getEstado() == EstadoPedido.PENDIENTE && tercero.getEstado() == EstadoPedido.PENDIENTE);
        verificar("La duración se conserva al agregar pedidos", entrega.calcularTiempoTotal() == 30);

        verificarRechazo("Pedido nulo", () -> entrega.agregarPedido(null));
        verificarRechazo("Mismo pedido dos veces", () -> entrega.agregarPedido(primero));
        verificarRechazo("Otro pedido con el mismo identificador",
                () -> entrega.agregarPedido(new Pedido(" PED-1 ", "S003")));
        verificar("Los rechazos conservan la lista de pedidos", entrega.getPedidos().tamaño() == 3);
        pedidos.agregar(new Pedido("PED-4", "S003"));
        verificar("Copia de la lista de pedidos devuelta", entrega.getPedidos().tamaño() == 3);
    }

    private static ListaEnlazada<String> ruta(String... ubicaciones) {
        ListaEnlazada<String> ruta = new ListaEnlazada<>();
        for (String ubicacion : ubicaciones) {
            ruta.agregar(ubicacion);
        }
        return ruta;
    }

    private static void verificarRechazo(String descripcion, Runnable operacion) {
        try {
            operacion.run();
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
}
