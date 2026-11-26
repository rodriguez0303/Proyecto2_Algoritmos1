
package convitec.inventario;

// Clase encargada de comprobar la liberación de reservas,
// las nuevas solicitudes y las operaciones inválidas.
public class PruebaLiberarReserva {

    // Método principal para ejecutar las pruebas.
    public static void main(String[] args) {

        // Se registran cinco productos con sus cantidades iniciales.
        ExistenciaProducto[] productos = {
                new ExistenciaProducto("P001", 20),
                new ExistenciaProducto("P002", 15),
                new ExistenciaProducto("P003", 10),
                new ExistenciaProducto("P004", 25),
                new ExistenciaProducto("P005", 5)
        };

        // Se registran los nombres de los productos.
        String[] nombres = {
                "Computadora",
                "Teclado",
                "Monitor",
                "Mouse",
                "Impresora"
        };

        // Se muestra el inventario inicial.
        System.out.println("========== INVENTARIO INICIAL ==========");

        mostrarInventario(productos, nombres);

        //************************************************************
        //************************************************************

        // PRUEBAS DE RESERVAS INICIALES.

        reservar(productos[0], nombres[0], 1, 12);
        reservar(productos[0], nombres[0], 2, 8);
        reservar(productos[0], nombres[0], 3, 5);

        reservar(productos[1], nombres[1], 4, 10);
        reservar(productos[2], nombres[2], 5, 7);
        reservar(productos[3], nombres[3], 6, 20);
        reservar(productos[4], nombres[4], 7, 5);

        //************************************************************
        //************************************************************

        // PRUEBAS DE LIBERACIÓN Y NUEVAS RESERVAS.

        // Se liberan 8 computadoras.
        liberar(productos[0], nombres[0], 8, 8);

        // Se intenta reservar nuevamente 5 computadoras.
        reservar(productos[0], nombres[0], 9, 5);

        // Se liberan 4 teclados.
        liberar(productos[1], nombres[1], 10, 4);

        // Se intenta reservar 8 teclados.
        reservar(productos[1], nombres[1], 11, 8);

        //************************************************************
        //************************************************************

        // PRUEBA DE EXCEPCIÓN.

        // Se intenta liberar una cantidad superior a la reservada.
        liberar(productos[2], nombres[2], 12, 12);

        //************************************************************
        //************************************************************

        // Se libera la reserva completa de las impresoras.
        liberar(productos[4], nombres[4], 13, 5);

        // Se realiza una nueva reserva de impresoras.
        reservar(productos[4], nombres[4], 14, 3);

        //************************************************************
        //************************************************************

        // Se muestra el estado final de todos los productos.
        System.out.println("\n========== INVENTARIO FINAL ==========");

        mostrarInventario(productos, nombres);

        //************************************************************
        //************************************************************

        // Se comprueban las cantidades finales esperadas.
        System.out.println("\n========== VALIDACIÓN FINAL ==========");

        validar(productos[0], "Computadora", 20, 17, 3);
        validar(productos[1], "Teclado", 15, 14, 1);
        validar(productos[2], "Monitor", 10, 7, 3);
        validar(productos[3], "Mouse", 25, 20, 5);
        validar(productos[4], "Impresora", 5, 3, 2);
    }

    //************************************************************
    //************************************************************

    // Método que realiza una reserva y muestra sus resultados.
    public static void reservar(
            ExistenciaProducto producto,
            String nombre,
            int numeroPedido,
            int cantidad) {

        System.out.println("\n========== PEDIDO " + numeroPedido + " ==========");
        System.out.println("Operación: RESERVAR");
        System.out.println("Producto: " + producto.getCodigoProducto() + " - " + nombre);
        System.out.println("Cantidad solicitada: " + cantidad);

        // Se obtiene la cantidad disponible antes de reservar.
        int disponiblesAntes = producto.getCantidadDisponible();

        System.out.println("Disponibles antes: " + disponiblesAntes);

        // Se intenta realizar la reserva.
        boolean resultado = producto.reservar(cantidad);

        // Se muestra si la reserva fue aceptada o rechazada.
        if (resultado) {

            System.out.println("Resultado: RESERVA ACEPTADA");

        } else {

            System.out.println("Resultado: RESERVA RECHAZADA");

            if (cantidad <= 0) {
                System.out.println("Motivo: Cantidad inválida.");
            } else {
                System.out.println("Motivo: No hay suficientes unidades disponibles.");
            }
        }

        System.out.println("Unidades reservadas: " + producto.getCantidadReservada());
        System.out.println("Unidades disponibles: " + producto.getCantidadDisponible());
    }

    //************************************************************
    //************************************************************

    // Método que intenta liberar unidades previamente reservadas.
    public static void liberar(
            ExistenciaProducto producto,
            String nombre,
            int numeroPedido,
            int cantidad) {

        System.out.println("\n========== PEDIDO " + numeroPedido + " ==========");
        System.out.println("Operación: LIBERAR RESERVA");
        System.out.println("Producto: " + producto.getCodigoProducto() + " - " + nombre);
        System.out.println("Cantidad que se intenta liberar: " + cantidad);

        // Se muestran las cantidades antes de liberar.
        System.out.println("Reservadas antes: " + producto.getCantidadReservada());
        System.out.println("Disponibles antes: " + producto.getCantidadDisponible());

        try {

            // Se intenta liberar la cantidad solicitada.
            producto.liberarReserva(cantidad);

            System.out.println("Resultado: RESERVA LIBERADA CORRECTAMENTE");

        } catch (IllegalArgumentException e) {

            // Se captura la excepción para continuar con las pruebas.
            System.out.println("Resultado: OPERACIÓN RECHAZADA");
            System.out.println("Excepción detectada: IllegalArgumentException");
            System.out.println("Motivo: " + e.getMessage());
        }

        // Se muestran las cantidades después de la operación.
        System.out.println("Unidades reservadas: " + producto.getCantidadReservada());
        System.out.println("Unidades disponibles: " + producto.getCantidadDisponible());
    }

    //************************************************************
    //************************************************************

    // Método que muestra las existencias de todos los productos.
    public static void mostrarInventario(
            ExistenciaProducto[] productos,
            String[] nombres) {

        for (int i = 0; i < productos.length; i++) {

            System.out.println("\nProducto: " +
                    productos[i].getCodigoProducto() + " - " + nombres[i]);

            System.out.println("Cantidad total: " +
                    productos[i].getCantidadTotal());

            System.out.println("Cantidad reservada: " +
                    productos[i].getCantidadReservada());

            System.out.println("Cantidad disponible: " +
                    productos[i].getCantidadDisponible());
        }
    }

    //************************************************************
    //************************************************************

    // Método que compara las cantidades obtenidas con las esperadas.
    public static void validar(
            ExistenciaProducto producto,
            String nombre,
            int totalEsperado,
            int reservadasEsperadas,
            int disponiblesEsperados) {

        // Se verifica que las tres cantidades sean correctas.
        boolean correcto =
                producto.getCantidadTotal() == totalEsperado &&
                        producto.getCantidadReservada() == reservadasEsperadas &&
                        producto.getCantidadDisponible() == disponiblesEsperados;

        System.out.println("\nProducto: " + producto.getCodigoProducto() + " - " + nombre);

        if (correcto) {

            System.out.println("Resultado: PRUEBA CORRECTA");

        } else {

            System.out.println("Resultado: PRUEBA FALLIDA");

            System.out.println("Total esperado: " + totalEsperado);
            System.out.println("Total obtenido: " + producto.getCantidadTotal());

            System.out.println("Reservadas esperadas: " + reservadasEsperadas);
            System.out.println("Reservadas obtenidas: " + producto.getCantidadReservada());

            System.out.println("Disponibles esperados: " + disponiblesEsperados);
            System.out.println("Disponibles obtenidos: " + producto.getCantidadDisponible());
        }
    }
}
