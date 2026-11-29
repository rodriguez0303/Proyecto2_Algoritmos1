
package convitec;

import java.math.BigDecimal;
import convitec.modelo.DetallePedido;

public class PruebaDetallePedido {

    public static void main(String[] args) {

        // Prueba 1: crear un detalle valido
        DetallePedido detalle = new DetallePedido(
            "P001",
            3,
            new BigDecimal("1200.50")
        );

        System.out.println("Codigo: " + detalle.getCodigoProducto());
        System.out.println("Cantidad: " + detalle.getCantidad());
        System.out.println("Precio: " + detalle.getPrecioUnitario());
        System.out.println("Subtotal: " + detalle.getSubtotal());

        // Prueba 2: cantidad invalida
        try {
            new DetallePedido("P002", -2, new BigDecimal("950"));
            System.out.println("ERROR: Se acepto cantidad negativa");
        } catch (IllegalArgumentException e) {
            System.out.println("OK: Cantidad negativa rechazada");
        }

        // Prueba 3: codigo vacio
        try {
            new DetallePedido("", 2, new BigDecimal("950"));
            System.out.println("ERROR: Se acepto codigo vacio");
        } catch (IllegalArgumentException e) {
            System.out.println("OK: Codigo vacio rechazado");
        }

        // Prueba 4: precio negativo
        try {
            new DetallePedido("P003", 1, new BigDecimal("-500"));
            System.out.println("ERROR: Se acepto precio negativo");
        } catch (IllegalArgumentException e) {
            System.out.println("OK: Precio negativo rechazado");
        }

        // Prueba 5: precio null
        try {
            new DetallePedido("P004", 1, null);
            System.out.println("ERROR: Se acepto precio null");
        } catch (IllegalArgumentException e) {
            System.out.println("OK: Precio null rechazado");
        }
    }
}
