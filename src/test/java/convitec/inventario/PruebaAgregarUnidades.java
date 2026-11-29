
package convitec.inventario;

// Clase encargada de probar el ingreso de nuevas unidades
// y comprobar que las reservas existentes se mantengan.
public class PruebaAgregarUnidades {

    // Contadores para registrar las validaciones realizadas.
    private static int pruebasCorrectas = 0;
    private static int pruebasFallidas = 0;

    //************************************************************
    //************************************************************

    // Método principal donde se ejecutan las pruebas.
    public static void main(String[] args) {

        // Se crean cinco productos con sus existencias iniciales.
        ExistenciaProducto[] productos = {
                new ExistenciaProducto("P001", 20),
                new ExistenciaProducto("P002", 15),
                new ExistenciaProducto("P003", 10),
                new ExistenciaProducto("P004", 25),
                new ExistenciaProducto("P005", 5)
        };

        // Los nombres se utilizan para identificar los productos
        // en los mensajes de la consola.
        String[] nombres = {
                "Computadora",
                "Teclado",
                "Monitor",
                "Mouse",
                "Impresora"
        };

        System.out.println("========== INVENTARIO INICIAL ==========");
        mostrarInventario(productos, nombres);

        //************************************************************
        //************************************************************

        // ETAPA 1: RESERVAS INICIALES.

        System.out.println("\n========== ETAPA 1: RESERVAS INICIALES ==========");

        // Dos pedidos reservan todas las computadoras.
        reservar(productos[0], nombres[0], 1, 12, true);
        reservar(productos[0], nombres[0], 2, 8, true);

        // Otro pedido intenta reservar computadoras agotadas.
        reservar(productos[0], nombres[0], 3, 5, false);

        // Se reservan todas las unidades de otros productos.
        reservar(productos[1], nombres[1], 4, 15, true);
        reservar(productos[2], nombres[2], 5, 10, true);
        reservar(productos[3], nombres[3], 6, 20, true);
        reservar(productos[4], nombres[4], 7, 5, true);

        //************************************************************
        //************************************************************

        // ETAPA 2: PEDIDOS RECHAZADOS POR FALTA DE EXISTENCIAS.

        System.out.println("\n========== ETAPA 2: PRODUCTOS AGOTADOS ==========");

        // Se intenta reservar un producto que ya está agotado.
        reservar(productos[1], nombres[1], 8, 3, false);

        // Se intenta reservar otro producto sin unidades disponibles.
        reservar(productos[2], nombres[2], 9, 2, false);

        // Se intenta reservar más mouse de los disponibles.
        reservar(productos[3], nombres[3], 10, 8, false);

        // Se intenta reservar una impresora agotada.
        reservar(productos[4], nombres[4], 11, 1, false);

        //************************************************************
        //************************************************************

        // ETAPA 3: INGRESO DE NUEVA MERCANCÍA.

        System.out.println("\n========== ETAPA 3: INGRESO DE MERCANCÍA ==========");

        // Se reciben 15 computadoras adicionales.
        agregar(productos[0], nombres[0], 12, 15, false);

        // Se reciben 10 teclados adicionales.
        agregar(productos[1], nombres[1], 13, 10, false);

        // Se reciben 8 monitores adicionales.
        agregar(productos[2], nombres[2], 14, 8, false);

        // Se reciben 5 mouse adicionales.
        agregar(productos[3], nombres[3], 15, 5, false);

        // Se reciben 4 impresoras adicionales.
        agregar(productos[4], nombres[4], 16, 4, false);

        //************************************************************
        //************************************************************

        // ETAPA 4: NUEVAS RESERVAS DESPUÉS DEL INGRESO.

        System.out.println("\n========== ETAPA 4: NUEVAS RESERVAS ==========");

        // Ahora se pueden reservar las computadoras recién ingresadas.
        reservar(productos[0], nombres[0], 17, 5, true);

        // Se reservan teclados del nuevo inventario.
        reservar(productos[1], nombres[1], 18, 3, true);

        // Se reservan monitores que anteriormente estaban agotados.
        reservar(productos[2], nombres[2], 19, 2, true);

        // Se reservan mouse adicionales.
        reservar(productos[3], nombres[3], 20, 8, true);

        // Se reservan impresoras recién ingresadas.
        reservar(productos[4], nombres[4], 21, 4, true);

        //************************************************************
        //************************************************************

        // ETAPA 5: OPERACIONES INVÁLIDAS.

        System.out.println("\n========== ETAPA 5: EXCEPCIONES ==========");

        // No se permite agregar una cantidad negativa.
        agregar(productos[0], nombres[0], 22, -5, true);

        // No se permite agregar cero unidades.
        agregar(productos[1], nombres[1], 23, 0, true);

        // Se intenta superar el valor máximo permitido para un entero.
        agregar(productos[2], nombres[2], 24, Integer.MAX_VALUE, true);

        // Se intenta superar el límite de enteros con otro producto.
        agregar(productos[3], nombres[3], 25, Integer.MAX_VALUE, true);

        //************************************************************
        //************************************************************

        // Se muestra el inventario después de todas las operaciones.
        System.out.println("\n========== INVENTARIO FINAL ==========");
        mostrarInventario(productos, nombres);

        //************************************************************
        //************************************************************

        // Se verifican las cantidades esperadas de cada producto.
        System.out.println("\n========== VALIDACIÓN FINAL ==========");

        validar(productos[0], "Computadora", 35, 25, 10);
        validar(productos[1], "Teclado", 25, 18, 7);
        validar(productos[2], "Monitor", 18, 12, 6);
        validar(productos[3], "Mouse", 30, 28, 2);
        validar(productos[4], "Impresora", 9, 9, 0);

        //************************************************************
        //************************************************************

        // Se muestra el resultado general de las pruebas.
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

    // Método que realiza una reserva y verifica su resultado.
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

        // Se guardan las cantidades antes de reservar.
        int totalAntes = producto.getCantidadTotal();
        int reservadasAntes = producto.getCantidadReservada();
        int disponiblesAntes = producto.getCantidadDisponible();

        System.out.println("Total antes: " + totalAntes);
        System.out.println("Reservadas antes: " + reservadasAntes);
        System.out.println("Disponibles antes: " + disponiblesAntes);

        // Se intenta realizar la reserva.
        boolean resultado = producto.reservar(cantidad);

        if (resultado) {
            System.out.println("Resultado: RESERVA ACEPTADA");
        } else {
            System.out.println("Resultado: RESERVA RECHAZADA");

            if (cantidad <= 0) {
                System.out.println("Motivo: La cantidad debe ser mayor que cero.");
            } else {
                System.out.println("Motivo: No hay suficientes unidades disponibles.");
            }
        }

        // Se muestran las cantidades después de reservar.
        System.out.println("Total después: " + producto.getCantidadTotal());
        System.out.println("Reservadas después: " + producto.getCantidadReservada());
        System.out.println("Disponibles después: " + producto.getCantidadDisponible());

        // Se calculan los valores que deberían obtenerse.
        int reservadasEsperadas = reservadasAntes;
        int disponiblesEsperados = disponiblesAntes;

        if (resultadoEsperado) {
            reservadasEsperadas += cantidad;
            disponiblesEsperados -= cantidad;
        }

        // Se comprueba el resultado de la operación.
        boolean correcto =
                resultado == resultadoEsperado &&
                        producto.getCantidadTotal() == totalAntes &&
                        producto.getCantidadReservada() == reservadasEsperadas &&
                        producto.getCantidadDisponible() == disponiblesEsperados;

        registrarResultado(correcto);
    }

    //************************************************************
    //************************************************************

    // Método que agrega mercancía y comprueba las cantidades.
    public static void agregar(
            ExistenciaProducto producto,
            String nombre,
            int numeroPedido,
            int cantidad,
            boolean excepcionEsperada) {

        System.out.println("\n========== PEDIDO " + numeroPedido + " ==========");
        System.out.println("Operación: AGREGAR UNIDADES");
        System.out.println("Producto: " + producto.getCodigoProducto() + " - " + nombre);
        System.out.println("Cantidad que se intenta agregar: " + cantidad);

        // Se guardan las cantidades antes de agregar mercancía.
        int totalAntes = producto.getCantidadTotal();
        int reservadasAntes = producto.getCantidadReservada();
        int disponiblesAntes = producto.getCantidadDisponible();

        System.out.println("Total antes: " + totalAntes);
        System.out.println("Reservadas antes: " + reservadasAntes);
        System.out.println("Disponibles antes: " + disponiblesAntes);

        // Variable que indica si se detectó una excepción.
        boolean excepcionDetectada = false;

        try {

            // Se intenta agregar la cantidad solicitada.
            producto.agregarUnidades(cantidad);

            System.out.println("Resultado: MERCANCÍA INGRESADA CORRECTAMENTE");

        } catch (IllegalArgumentException e) {

            // Se captura la excepción para continuar con las pruebas.
            excepcionDetectada = true;

            System.out.println("Resultado: OPERACIÓN RECHAZADA");
            System.out.println("Excepción detectada: IllegalArgumentException");
            System.out.println("Motivo: " + e.getMessage());
        }

        // Se muestran las cantidades después de la operación.
        System.out.println("Total después: " + producto.getCantidadTotal());
        System.out.println("Reservadas después: " + producto.getCantidadReservada());
        System.out.println("Disponibles después: " + producto.getCantidadDisponible());

        // Se calculan las cantidades que deberían quedar.
        int totalEsperado = totalAntes;
        int disponiblesEsperados = disponiblesAntes;

        // Si la operación es válida, deben aumentar las existencias.
        if (!excepcionEsperada) {
            totalEsperado += cantidad;
            disponiblesEsperados += cantidad;
        }

        // Se verifica si la excepción coincide con lo esperado.
        boolean correcto =
                excepcionDetectada == excepcionEsperada &&
                        producto.getCantidadTotal() == totalEsperado &&
                        producto.getCantidadReservada() == reservadasAntes &&
                        producto.getCantidadDisponible() == disponiblesEsperados;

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

    // Método que registra los resultados de cada comprobación.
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
