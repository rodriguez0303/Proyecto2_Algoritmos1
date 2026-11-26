
package convitec;

import convitec.modelo.Reserva;
import convitec.modelo.Reserva.EstadoReserva;

public class PruebaReserva {

    private static int aprobadas = 0;

    private static void verificar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError("FALLO: " + mensaje);
        }

        aprobadas++;
        System.out.println("OK: " + mensaje);
    }

    public static void main(String[] args) {

        System.out.println("=== PRUEBAS DE RESERVA ===");

        // Prueba 1: crear una reserva valida.
        Reserva reserva = new Reserva(
            "RES001", "PED001", "P001",
            "SJ", "LIB", 3
        );

        verificar(reserva.getId().equals("RES001"),
            "Identificador correcto");

        verificar(reserva.getIdPedido().equals("PED001"),
            "Pedido asociado correctamente");

        verificar(reserva.getCodigoProducto().equals("P001"),
            "Codigo de producto correcto");

        verificar(reserva.getSedeOrigen().equals("SJ")
                && reserva.getSedeDestino().equals("LIB"),
            "Sedes correctas");

        verificar(reserva.getCantidad() == 3,
            "Cantidad correcta");

        verificar(reserva.getEstado() == EstadoReserva.PENDIENTE,
            "Estado inicial PENDIENTE");

        // Prueba 2: confirmar una reserva.
        reserva.confirmar();

        verificar(reserva.getEstado() == EstadoReserva.CONFIRMADA,
            "Reserva confirmada");

        // Prueba 3: impedir confirmar dos veces.
        try {
            reserva.confirmar();
            throw new AssertionError("Se permitio confirmar dos veces");
        } catch (IllegalStateException e) {
            verificar(true, "Confirmacion duplicada rechazada");
        }

        // Prueba 4: cancelar una reserva pendiente.
        Reserva segunda = new Reserva(
            "RES002", "PED002", "P002",
            "LIB", "SJ", 5
        );

        segunda.cancelar();

        verificar(segunda.getEstado() == EstadoReserva.CANCELADA,
            "Reserva cancelada");

        // Prueba 5: impedir confirmar una reserva cancelada.
        try {
            segunda.confirmar();
            throw new AssertionError("Se confirmo una reserva cancelada");
        } catch (IllegalStateException e) {
            verificar(true, "Reserva cancelada protegida");
        }

        // Prueba 6: permitir cancelar una reserva confirmada.
        reserva.cancelar();

        verificar(reserva.getEstado() == EstadoReserva.CANCELADA,
            "Reserva confirmada puede cancelarse");

        // Prueba 7: cantidad invalida.
        try {
            new Reserva("RES003", "PED003", "P003",
                "SJ", "LIB", -2);

            throw new AssertionError("Se acepto cantidad negativa");
        } catch (IllegalArgumentException e) {
            verificar(true, "Cantidad negativa rechazada");
        }

        // Prueba 8: identificador vacio.
        try {
            new Reserva("", "PED004", "P004",
                "SJ", "LIB", 2);

            throw new AssertionError("Se acepto ID vacio");
        } catch (IllegalArgumentException e) {
            verificar(true, "ID vacio rechazado");
        }

        // Prueba 9: codigo de producto null.
        try {
            new Reserva("RES005", "PED005", null,
                "SJ", "LIB", 2);

            throw new AssertionError("Se acepto producto null");
        } catch (IllegalArgumentException e) {
            verificar(true, "Producto null rechazado");
        }

        Reserva entregada = new Reserva("RES006", "PED006", "P006", "SJ", "SJ", 2);
        verificarTransicionRechazada(entregada::consumir,
            "Solo una reserva confirmada se puede consumir");
        entregada.confirmar();
        entregada.consumir();
        verificar(entregada.getEstado() == EstadoReserva.CONSUMIDA, "Reserva consumida");
        verificarTransicionRechazada(entregada::consumir, "Consumo duplicado rechazado");
        verificarTransicionRechazada(entregada::cancelar, "Una reserva consumida no se cancela");
        verificarTransicionRechazada(reserva::consumir, "Una reserva cancelada no se consume");

        System.out.println("==========================");
        System.out.println("Pruebas aprobadas: " + aprobadas);
        System.out.println("=== TODAS LAS PRUEBAS PASARON ===");
    }

    private static void verificarTransicionRechazada(Runnable operacion, String mensaje) {
        try {
            operacion.run();
            throw new AssertionError("FALLO: " + mensaje);
        } catch (IllegalStateException e) {
            verificar(true, mensaje);
        }
    }
}
