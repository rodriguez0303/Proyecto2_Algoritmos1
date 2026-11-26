package convitec;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;

public class PruebaInventarioAtomico {

    public static void main(String[] args) throws Exception {
        probarValidacionDelLote();
        probarDescuentosConcurrentes();
        probarLiberacionConcurrente();
        probarReservaSinInversionDeBloqueos();
        probarObtenerCodigos();
        System.out.println("=== PRUEBAS DE INVENTARIO ATÓMICO EXITOSAS ===");
    }

    private static void probarValidacionDelLote() {
        Inventario inventario = inventarioConReservas();
        verificar(!inventario.descontarReservas(new String[]{"A", "FALTA"}, new int[]{1, 1}),
            "Se rechaza un producto inexistente");
        verificar(!inventario.descontarReservas(new String[]{"A", null}, new int[]{1, 1}),
            "Se rechaza un código nulo");
        verificar(!inventario.descontarReservas(new String[]{"A", "B"}, new int[]{1, -1}),
            "Se rechaza una cantidad negativa");
        verificar(!inventario.descontarReservas(new String[]{"A", "B"}, new int[]{1, 0}),
            "Se rechaza una cantidad de cero");
        verificar(!inventario.descontarReservas(new String[]{"A", "B"}, new int[]{1}),
            "Se rechazan arreglos de distinto tamaño");
        verificar(!inventario.descontarReservas(new String[]{"A", "B"}, new int[]{1, 3}),
            "Se rechaza un saldo insuficiente en el segundo producto");
        verificar(!inventario.descontarReservas(new String[]{"A", "B"}, new int[]{1, 1}, new long[]{2, 3}),
            "Se protege el saldo mínimo de las reservas de otros pedidos");
        verificar(!inventario.descontarReservas(new String[]{"A", "A"}, new int[]{2, 1}),
            "Las cantidades duplicadas se validan en conjunto");
        verificar(!inventario.descontarReservas(new String[]{"A", "A"},
                new int[]{Integer.MAX_VALUE, Integer.MAX_VALUE}),
            "La acumulación de cantidades no se desborda");
        verificar(saldo(inventario, "A", 10, 2) && saldo(inventario, "B", 10, 2),
            "Los lotes inválidos conservan todos los saldos");
        verificar(inventario.descontarReservas(new String[]{"B", "A", "B"}, new int[]{1, 2, 1})
                && saldo(inventario, "A", 8, 0) && saldo(inventario, "B", 8, 0),
            "El lote válido acumula duplicados y consume ambos productos");
    }

    private static void probarDescuentosConcurrentes() throws Exception {
        Inventario inventario = inventarioConReservas();
        CountDownLatch inicio = new CountDownLatch(1);
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            var primero = ejecutor.submit(() -> {
                esperar(inicio);
                return inventario.descontarReservas(new String[]{"A", "B"}, new int[]{2, 2});
            });
            var segundo = ejecutor.submit(() -> {
                esperar(inicio);
                return inventario.descontarReservas(new String[]{"B", "A"}, new int[]{2, 2});
            });
            inicio.countDown();
            verificar(primero.get(5, TimeUnit.SECONDS) != segundo.get(5, TimeUnit.SECONDS)
                    && saldo(inventario, "A", 8, 0) && saldo(inventario, "B", 8, 0),
                "Solo un lote concurrente puede consumir los mismos saldos");
        }
    }

    private static void probarLiberacionConcurrente() throws Exception {
        Inventario inventario = new Inventario();
        ExistenciaProducto segundo = new ExistenciaProducto("B", 10);
        inventario.registrarProducto(new ExistenciaProducto("A", 10));
        inventario.registrarProducto(segundo);
        inventario.reservarProducto("A", 2);
        inventario.reservarProducto("B", 2);
        CountDownLatch inicio = new CountDownLatch(1);
        try (var ejecutor = Executors.newFixedThreadPool(2)) {
            var descuento = ejecutor.submit(() -> {
                esperar(inicio);
                return inventario.descontarReservas(new String[]{"A", "B"}, new int[]{2, 2});
            });
            var liberacion = ejecutor.submit(() -> {
                esperar(inicio);
                try {
                    segundo.liberarReserva(2);
                    return true;
                } catch (IllegalArgumentException e) {
                    return false;
                }
            });
            inicio.countDown();
            boolean descontado = descuento.get(5, TimeUnit.SECONDS);
            verificar(descontado != liberacion.get(5, TimeUnit.SECONDS)
                    && (descontado
                        ? saldo(inventario, "A", 8, 0) && saldo(inventario, "B", 8, 0)
                        : saldo(inventario, "A", 10, 2) && saldo(inventario, "B", 10, 0)),
                "Una liberación directa concurrente no puede causar un descuento parcial");
        }
    }

    private static void probarReservaSinInversionDeBloqueos() throws Exception {
        Inventario inventario = new Inventario();
        ExistenciaProducto existencia = new ExistenciaProducto("A", 10) {
            @Override
            public int getCantidadDisponible() {
                return inventario.consultarCantidadTotal("A");
            }
        };
        verificar(inventario.registrarProducto(existencia), "Se registra la existencia de prueba");
        CountDownLatch inventarioBloqueado = new CountDownLatch(1);
        CountDownLatch reservaTerminada = new CountDownLatch(1);
        try (var ejecutor = Executors.newFixedThreadPool(2, Thread.ofPlatform().daemon().factory())) {
            var consulta = ejecutor.submit(() -> {
                synchronized (inventario) {
                    inventarioBloqueado.countDown();
                    verificar(reservaTerminada.await(5, TimeUnit.SECONDS),
                        "Reservar por referencia no intenta adquirir el bloqueo de Inventario");
                    return inventario.consultarCantidadReservada("A");
                }
            });
            esperar(inventarioBloqueado);
            var reserva = ejecutor.submit(() -> {
                try {
                    return existencia.reservar(3);
                } finally {
                    reservaTerminada.countDown();
                }
            });
            verificar(reserva.get(5, TimeUnit.SECONDS) && consulta.get(5, TimeUnit.SECONDS) == 3,
                "La reserva y la consulta concurrentes terminan con el saldo correcto");
            verificar(!existencia.reservar(8),
                "La reserva usa el saldo real aunque el getter sobrescrito indique más unidades");
        }
    }

    private static void probarObtenerCodigos() {
        Inventario inventario = new Inventario();
        verificar(inventario.obtenerCodigos().length == 0, "El inventario vacío no tiene códigos");
        inventario.registrarProducto(new ExistenciaProducto("B", 1));
        inventario.registrarProducto(new ExistenciaProducto("A", 1));
        String[] codigos = inventario.obtenerCodigos();
        verificar(codigos.length == 2 && codigos[0].equals("B") && codigos[1].equals("A"),
            "Los códigos se conservan en orden de registro");
        codigos[0] = "OTRO";
        verificar(inventario.obtenerCodigos()[0].equals("B"),
            "Modificar la copia de códigos no altera el inventario");
    }

    private static Inventario inventarioConReservas() {
        Inventario inventario = new Inventario();
        inventario.registrarProducto(new ExistenciaProducto("A", 10));
        inventario.registrarProducto(new ExistenciaProducto("B", 10));
        inventario.reservarProducto("A", 2);
        inventario.reservarProducto("B", 2);
        return inventario;
    }

    private static boolean saldo(Inventario inventario, String codigo, int total, int reservado) {
        return inventario.consultarCantidadTotal(codigo) == total
            && inventario.consultarCantidadReservada(codigo) == reservado;
    }

    private static void esperar(CountDownLatch senal) throws InterruptedException {
        verificar(senal.await(5, TimeUnit.SECONDS), "Se inició la operación concurrente");
    }

    private static void verificar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("FALLO: " + mensaje);
        }
    }
}
