
package convitec.inventario;

// Clase encargada de comprobar las reservas de productos disponibles,
// las reservas rechazadas y las solicitudes de productos inexistentes.
public class PruebaReservasProducto {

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

        // Se registran los nombres de los productos para mostrarlos en las pruebas.
        String[] nombres = {
                "Computadora",
                "Teclado",
                "Monitor",
                "Mouse",
                "Impresora"
        };

        // Se muestran los productos registrados.
        System.out.println("========== PRODUCTOS REGISTRADOS ==========");

        for (int i = 0; i < productos.length; i++) {
            System.out.println(
                    productos[i].getCodigoProducto() + " - " +
                            nombres[i] + ": " +
                            productos[i].getCantidadDisponible() + " unidades"
            );
        }

        //************************************************************
        //************************************************************

        // Se realizan tres solicitudes sobre el mismo producto.
        realizarReserva(productos, nombres, 1, "P001", 8);
        realizarReserva(productos, nombres, 2, "P001", 7);
        realizarReserva(productos, nombres, 3, "P001", 6);

        //************************************************************
        //************************************************************

        // Se realizan reservas de otros productos registrados.
        realizarReserva(productos, nombres, 4, "P002", 5);
        realizarReserva(productos, nombres, 5, "P003", 4);
        realizarReserva(productos, nombres, 6, "P004", 10);
        realizarReserva(productos, nombres, 7, "P005", 3);

        //************************************************************
        //************************************************************

        // Se intenta reservar un producto que no está registrado.
        realizarReserva(productos, nombres, 8, "P006", 2);

        // Se intenta reservar otro producto que no está registrado.
        realizarReserva(productos, nombres, 9, "P007", 5);

        //************************************************************
        //************************************************************

        // Se comprueba que no se permitan cantidades inválidas.
        realizarReserva(productos, nombres, 10, "P002", 0);
        realizarReserva(productos, nombres, 11, "P003", -3);

        //************************************************************
        //************************************************************

        // Se muestra el estado final de todos los productos.
        System.out.println("\n========== ESTADO FINAL DEL INVENTARIO ==========");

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

    // Método que busca un producto y realiza una solicitud de reserva.
    public static void realizarReserva(
            ExistenciaProducto[] productos,
            String[] nombres,
            int numeroPedido,
            String codigo,
            int cantidad) {

        // Se muestra la información del pedido.
        System.out.println("\n========== PEDIDO " + numeroPedido + " ==========");
        System.out.println("Código solicitado: " + codigo);
        System.out.println("Cantidad solicitada: " + cantidad);

        // Se busca el producto solicitado dentro del arreglo.
        for (int i = 0; i < productos.length; i++) {

            // Se verifica si el código coincide con un producto registrado.
            if (productos[i].getCodigoProducto().equals(codigo)) {

                System.out.println("Producto: " + nombres[i]);

                // Se guarda la cantidad disponible antes de reservar.
                int disponiblesAntes = productos[i].getCantidadDisponible();

                System.out.println("Unidades disponibles antes: " +
                        disponiblesAntes);

                // Se intenta realizar la reserva.
                boolean resultado = productos[i].reservar(cantidad);

                // Se muestra el resultado de la solicitud.
                if (resultado) {

                    System.out.println("Resultado: RESERVA ACEPTADA");

                } else {

                    System.out.println("Resultado: RESERVA RECHAZADA");

                    // Se identifica el motivo del rechazo.
                    if (cantidad <= 0) {
                        System.out.println(
                                "Motivo: La cantidad solicitada debe ser mayor que cero."
                        );
                    } else {
                        System.out.println(
                                "Motivo: No hay suficientes unidades disponibles."
                        );
                    }
                }

                // Se muestran las cantidades después de la solicitud.
                System.out.println("Unidades reservadas: " +
                        productos[i].getCantidadReservada());

                System.out.println("Unidades disponibles: " +
                        productos[i].getCantidadDisponible());

                return;
            }
        }

        // Se informa cuando el producto solicitado no existe.
        System.out.println("Producto: NO REGISTRADO");
        System.out.println("Resultado: RESERVA RECHAZADA");
        System.out.println("Motivo: El producto no existe en el inventario.");
    }
}
