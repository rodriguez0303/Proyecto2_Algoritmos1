
package convitec.inventario;

// Clase encargada de comprobar la confirmación de reservas,
// la salida de productos y las operaciones inválidas.
public class PruebaDescontarReserva {

    // Contadores para verificar los resultados de las pruebas.
    private static int pruebasCorrectas = 0;
    private static int pruebasFallidas = 0;

    //************************************************************
    //************************************************************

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

        // ETAPA 1: RESERVAS INICIALES.

        System.out.println("\n========== ETAPA 1: RESERVAS INICIALES ==========");

        reservar(productos[0], nombres[0], 1, 12, true);
        reservar(productos[0], nombres[0], 2, 8, true);
        reservar(productos[0], nombres[0], 3, 5, false);

        reservar(productos[1], nombres[1], 4, 10, true);
        reservar(productos[2], nombres[2], 5, 7, true);
        reservar(productos[3], nombres[3], 6, 20, true);
        reservar(productos[4], nombres[4], 7, 5, true);

        //************************************************************
        //************************************************************

        // ETAPA 2: CONFIRMACIÓN DE SALIDAS.

        System.out.println("\n========== ETAPA 2: SALIDAS DE PRODUCTOS ==========");

        // Se confirma la salida parcial de las computadoras.
        descontar(productos[0], nombres[0], 8, 8, false);

        // Se confirma la salida de otras 10 computadoras.
        descontar(productos[0], nombres[0], 9, 10, false);

        // Se confirma la salida de 6 teclados.
        descontar(productos[1], nombres[1], 10, 6, false);

        // Se confirma la salida completa de los monitores reservados.
        descontar(productos[2], nombres[2], 11, 7, false);

        //************************************************************
        //************************************************************

        // ETAPA 3: OPERACIONES INVÁLIDAS.

        System.out.println("\n========== ETAPA 3: EXCEPCIONES ==========");

        // Se intenta descontar más computadoras de las reservadas.
        descontar(productos[0], nombres[0], 12, 5, true);

        // Se intenta descontar una cantidad negativa de teclados.
        descontar(productos[1], nombres[1], 13, -3, true);

        // Se intenta descontar cero monitores.
        descontar(productos[2], nombres[2], 14, 0, true);

        // Se intenta descontar una reserva inexistente de monitores.
        descontar(productos[2], nombres[2], 15, 2, true);

        // Se intenta descontar más impresoras de las reservadas.
        descontar(productos[4], nombres[4], 16, 8, true);

        //************************************************************
        //************************************************************

        // ETAPA 4: NUEVAS RESERVAS DESPUÉS DE LAS SALIDAS.

        System.out.println("\n========== ETAPA 4: NUEVAS RESERVAS ==========");

        // Se intenta reservar computadoras sin unidades disponibles.
        reservar(productos[0], nombres[0], 17, 1, false);

        // Se intenta reservar teclados disponibles.
        reservar(productos[1], nombres[1], 18, 5, true);

        // Se intenta reservar monitores disponibles.
        reservar(productos[2], nombres[2], 19, 3, true);

        // Se intenta reservar más mouse de los disponibles.
        reservar(productos[3], nombres[3], 20, 6, false);

        // Se intenta reservar impresoras sin unidades disponibles.
        reservar(productos[4], nombres[4], 21, 1, false);

        //************************************************************
        //************************************************************

        // ETAPA 5: CONFIRMACIONES FINALES.

        System.out.println("\n========== ETAPA 5: CONFIRMACIONES FINALES ==========");

        // Se confirma la salida de las computadoras restantes.
        descontar(productos[0], nombres[0], 22, 2, false);

        // Se confirma la salida de 4 teclados.
        descontar(productos[1], nombres[1], 23, 4, false);

        // Se confirma la salida de 15 mouse.
        descontar(productos[3], nombres[3], 24, 15, false);

        // Se confirma la salida de todas las impresoras.
        descontar(productos[4], nombres[4], 25, 5, false);

        //************************************************************
        //************************************************************

        // Se muestra el inventario final.
        System.out.println("\n========== INVENTARIO FINAL ==========");
        mostrarInventario(productos, nombres);

        //************************************************************
        //************************************************************

        // Se comparan las cantidades finales con las esperadas.
        System.out.println("\n========== VALIDACIÓN FINAL ==========");

        validar(productos[0], "Computadora", 0, 0, 0);
        validar(productos[1], "Teclado", 5, 5, 0);
        validar(productos[2], "Monitor", 3, 3, 0);
        validar(productos[3], "Mouse", 10, 5, 5);
        validar(productos[4], "Impresora", 0, 0, 0);

        // Se muestra el resumen de todas las comprobaciones.
        System.out.println("\n========== RESUMEN GENERAL ==========");
        System.out.println("Pruebas correctas: " + pruebasCorrectas);
        System.out.println("Pruebas fallidas: " + pruebasFallidas);

        if (pruebasFallidas == 0) {
            System.out.println("RESULTADO GENERAL: TODAS LAS PRUEBAS CORRECTAS");
        } else {
            System.out.println("RESULTADO GENERAL: EXISTEN PRUEBAS FALLIDAS");
        }
    }

    //************************************************************
    //************************************************************

    // Método que realiza una reserva y verifica el resultado esperado.
    public static void reservar(
            ExistenciaProducto producto,
            String nombre,
            int numeroPedido,
            int cantidad,
            boolean resultadoEsperado) {

        System.out.println("\n========== PEDIDO " + numeroPedido + " ==========");
        System.out.println("Operación: RESERVAR");
        System.out.println("Producto: " + producto.getCodigoProducto() + " - " + nombre);
        System.out.println("Cantidad solicitada: " + cantidad);

        // Se guardan las cantidades antes de realizar la reserva.
        int totalAntes = producto.getCantidadTotal();
        int reservadasAntes = producto.getCantidadReservada();
        int disponiblesAntes = producto.getCantidadDisponible();

        System.out.println("Total antes: " + totalAntes);
        System.out.println("Reservadas antes: " + reservadasAntes);
        System.out.println("Disponibles antes: " + disponiblesAntes);

        // Se realiza la solicitud de reserva.
        boolean resultado = producto.reservar(cantidad);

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

        // Se muestran las cantidades después de la operación.
        System.out.println("Total después: " + producto.getCantidadTotal());
        System.out.println("Reservadas después: " + producto.getCantidadReservada());
        System.out.println("Disponibles después: " + producto.getCantidadDisponible());

        // Se calculan las cantidades que deberían quedar.
        int reservadasEsperadas = reservadasAntes;
        int disponiblesEsperados = disponiblesAntes;

        if (resultadoEsperado) {
            reservadasEsperadas += cantidad;
            disponiblesEsperados -= cantidad;
        }

        // Se verifica el resultado y que las cantidades sean correctas.
        boolean correcto =
                resultado == resultadoEsperado &&
                        producto.getCantidadTotal() == totalAntes &&
                        producto.getCantidadReservada() == reservadasEsperadas &&
                        producto.getCantidadDisponible() == disponiblesEsperados;

        registrarResultado(correcto);
    }

    //************************************************************
    //************************************************************

    // Método que confirma la salida de productos reservados.
    public static void descontar(
            ExistenciaProducto producto,
            String nombre,
            int numeroPedido,
            int cantidad,
            boolean excepcionEsperada) {

        System.out.println("\n========== PEDIDO " + numeroPedido + " ==========");
        System.out.println("Operación: DESCONTAR RESERVA");
        System.out.println("Producto: " + producto.getCodigoProducto() + " - " + nombre);
        System.out.println("Cantidad que se intenta descontar: " + cantidad);

        // Se guardan las cantidades antes de descontar.
        int totalAntes = producto.getCantidadTotal();
        int reservadasAntes = producto.getCantidadReservada();
        int disponiblesAntes = producto.getCantidadDisponible();

        System.out.println("Total antes: " + totalAntes);
        System.out.println("Reservadas antes: " + reservadasAntes);
        System.out.println("Disponibles antes: " + disponiblesAntes);

        // Se registra si el método lanzó una excepción.
        boolean excepcionDetectada = false;

        try {

            // Se intenta descontar la cantidad solicitada.
            producto.descontarReserva(cantidad);

            System.out.println("Resultado: SALIDA CONFIRMADA");

        } catch (IllegalArgumentException e) {

            // Se captura la excepción sin detener las demás pruebas.
            excepcionDetectada = true;

            System.out.println("Resultado: OPERACIÓN RECHAZADA");
            System.out.println("Excepción detectada: IllegalArgumentException");
            System.out.println("Motivo: " + e.getMessage());
        }

        // Se muestran las cantidades después de la operación.
        System.out.println("Total después: " + producto.getCantidadTotal());
        System.out.println("Reservadas después: " + producto.getCantidadReservada());
        System.out.println("Disponibles después: " + producto.getCantidadDisponible());

        // Se calculan las cantidades esperadas.
        int totalEsperado = totalAntes;
        int reservadasEsperadas = reservadasAntes;

        // Si no se esperaba una excepción, la salida debe descontarse.
        if (!excepcionEsperada) {
            totalEsperado -= cantidad;
            reservadasEsperadas -= cantidad;
        }

        // Se comprueba que el resultado y las cantidades sean correctos.
        boolean correcto =
                excepcionDetectada == excepcionEsperada &&
                        producto.getCantidadTotal() == totalEsperado &&
                        producto.getCantidadReservada() == reservadasEsperadas &&
                        producto.getCantidadDisponible() == disponiblesAntes;

        registrarResultado(correcto);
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

    // Método que compara las cantidades finales con las esperadas.
    public static void validar(
            ExistenciaProducto producto,
            String nombre,
            int totalEsperado,
            int reservadasEsperadas,
            int disponiblesEsperados) {

        boolean correcto =
                producto.getCantidadTotal() == totalEsperado &&
                        producto.getCantidadReservada() == reservadasEsperadas &&
                        producto.getCantidadDisponible() == disponiblesEsperados;

        System.out.println("\nProducto: " + producto.getCodigoProducto() + " - " + nombre);

        System.out.println("Total esperado: " + totalEsperado);
        System.out.println("Total obtenido: " + producto.getCantidadTotal());

        System.out.println("Reservadas esperadas: " + reservadasEsperadas);
        System.out.println("Reservadas obtenidas: " + producto.getCantidadReservada());

        System.out.println("Disponibles esperados: " + disponiblesEsperados);
        System.out.println("Disponibles obtenidos: " + producto.getCantidadDisponible());

        registrarResultado(correcto);
    }

    //************************************************************
    //************************************************************

    // Método que registra si una comprobación fue correcta o fallida.
    public static void registrarResultado(boolean correcto) {

        if (correcto) {

            pruebasCorrectas++;
            System.out.println("VALIDACIÓN: PRUEBA CORRECTA");

        } else {

            pruebasFallidas++;
            System.out.println("VALIDACIÓN: PRUEBA FALLIDA");
        }
    }
}

