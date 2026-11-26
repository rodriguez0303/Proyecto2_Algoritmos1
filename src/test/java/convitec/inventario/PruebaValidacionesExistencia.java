
package convitec.inventario;

// Prueba de validaciones del constructor y valores límite
// de la clase ExistenciaProducto.
public class PruebaValidacionesExistencia {

    private static int pruebasCorrectas = 0;
    private static int pruebasFallidas = 0;

    //************************************************************
    //************************************************************

    public static void main(String[] args) {

        System.out.println("========== ETAPA 1: CREACIÓN DE PRODUCTOS ==========");

        // Se crean cinco productos válidos para las pruebas.
        ExistenciaProducto[] productos = new ExistenciaProducto[5];

        productos[0] = crearProducto("P001", "Computadora", 20, false);
        productos[1] = crearProducto("P002", "Teclado", 0, false);
        productos[2] = crearProducto("P003", "Monitor", 1, false);
        productos[3] = crearProducto("P004", "Mouse", 100, false);
        productos[4] = crearProducto("P005", "Impresora", Integer.MAX_VALUE, false);

        //************************************************************
        //************************************************************

        System.out.println("\n========== ETAPA 2: CÓDIGOS INVÁLIDOS ==========");

        // No debe permitirse crear un producto sin código.
        crearProducto(null, "Producto sin código", 10, true);

        // No debe permitirse un código vacío.
        crearProducto("", "Producto con código vacío", 10, true);

        // No debe permitirse un código formado por espacios.
        crearProducto("   ", "Producto con espacios", 10, true);

        // Tampoco debe permitirse un código con tabulaciones.
        crearProducto("\t", "Producto con tabulación", 10, true);

        //************************************************************
        //************************************************************

        System.out.println("\n========== ETAPA 3: CANTIDADES INVÁLIDAS ==========");

        // Se intenta crear un producto con -1 unidad.
        crearProducto("P006", "Producto negativo", -1, true);

        // Se intenta crear un producto con una cantidad negativa mayor.
        crearProducto("P007", "Producto negativo", -100, true);

        // Se intenta crear un producto con el mínimo entero de Java.
        crearProducto("P008", "Producto mínimo", Integer.MIN_VALUE, true);

        //************************************************************
        //************************************************************

        System.out.println("\n========== ETAPA 4: VALORES LÍMITE ==========");

        // Producto con cero unidades: no debe aceptar una reserva.
        probarReserva(productos[1], "Teclado", 1, false);

        // Producto con una unidad: debe aceptar exactamente una.
        probarReserva(productos[2], "Monitor", 1, true);

        // Producto agotado: debe rechazar otra reserva.
        probarReserva(productos[2], "Monitor", 1, false);

        // Producto con cantidad máxima: se reserva una unidad.
        probarReserva(productos[4], "Impresora", 1, true);

        // Producto con cantidad máxima: se reserva el resto.
        probarReserva(productos[4], "Impresora",
                Integer.MAX_VALUE - 1, true);

        // Producto totalmente reservado: rechaza otra unidad.
        probarReserva(productos[4], "Impresora", 1, false);

        //************************************************************
        //************************************************************

        System.out.println("\n========== ETAPA 5: REPOSICIONES Y EXCEPCIONES ==========");

        // Se agrega una unidad a un producto que tenía cero.
        probarAgregar(productos[1], "Teclado", 1, false);

        // Se intenta agregar cero unidades.
        probarAgregar(productos[1], "Teclado", 0, true);

        // Se intenta agregar una cantidad negativa.
        probarAgregar(productos[0], "Computadora", -1, true);

        // Se intenta agregar una unidad al máximo entero.
        probarAgregar(productos[4], "Impresora", 1, true);

        // Se intenta agregar una cantidad que excede el máximo.
        probarAgregar(productos[3], "Mouse",
                Integer.MAX_VALUE, true);

        // Se agrega una cantidad válida.
        probarAgregar(productos[0], "Computadora", 5, false);

        //************************************************************
        //************************************************************

        System.out.println("\n========== VALIDACIÓN FINAL ==========");

        // Se comprueban las cantidades finales de los cinco productos.
        validar(productos[0], "Computadora", "P001", 25, 0, 25);
        validar(productos[1], "Teclado", "P002", 1, 0, 1);
        validar(productos[2], "Monitor", "P003", 1, 1, 0);
        validar(productos[3], "Mouse", "P004", 100, 0, 100);

        validar(productos[4], "Impresora", "P005",
                Integer.MAX_VALUE, Integer.MAX_VALUE, 0);

        //************************************************************
        //************************************************************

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

    // Intenta crear un producto y comprueba si el constructor
    // acepta o rechaza correctamente los datos.
    private static ExistenciaProducto crearProducto(
            String codigo,
            String nombre,
            int cantidad,
            boolean excepcionEsperada) {

        System.out.println("\nProducto: " + nombre);
        System.out.println("Código solicitado: " + codigo);
        System.out.println("Cantidad inicial: " + cantidad);

        boolean excepcionDetectada = false;
        ExistenciaProducto producto = null;

        try {

            producto = new ExistenciaProducto(codigo, cantidad);

            System.out.println("Resultado: PRODUCTO CREADO");

            System.out.println("Código obtenido: " +
                    producto.getCodigoProducto());

            System.out.println("Total: " +
                    producto.getCantidadTotal());

            System.out.println("Reservadas: " +
                    producto.getCantidadReservada());

            System.out.println("Disponibles: " +
                    producto.getCantidadDisponible());

        } catch (IllegalArgumentException e) {

            excepcionDetectada = true;

            System.out.println("Resultado: CREACIÓN RECHAZADA");
            System.out.println("Excepción: IllegalArgumentException");
            System.out.println("Motivo: " + e.getMessage());
        }

        // Si se esperaba una creación válida, se revisan todos
        // los valores que debería inicializar el constructor.
        boolean datosCorrectos = false;

        if (!excepcionDetectada && producto != null) {

            datosCorrectos =
                    codigo.equals(producto.getCodigoProducto()) &&
                            producto.getCantidadTotal() == cantidad &&
                            producto.getCantidadReservada() == 0 &&
                            producto.getCantidadDisponible() == cantidad;
        }

        boolean correcto;

        if (excepcionEsperada) {

            // La creación inválida debe lanzar una excepción.
            correcto = excepcionDetectada && producto == null;

        } else {

            // La creación válida debe inicializar correctamente.
            correcto = !excepcionDetectada && datosCorrectos;
        }

        registrarResultado(correcto);

        return producto;
    }

    //************************************************************
    //************************************************************

    // Comprueba las reservas en cantidades límite.
    private static void probarReserva(
            ExistenciaProducto producto,
            String nombre,
            int cantidad,
            boolean resultadoEsperado) {

        System.out.println("\nProducto: " +
                producto.getCodigoProducto() + " - " + nombre);

        System.out.println("Operación: RESERVAR");
        System.out.println("Cantidad solicitada: " + cantidad);

        int totalAntes = producto.getCantidadTotal();
        int reservadasAntes = producto.getCantidadReservada();
        int disponiblesAntes = producto.getCantidadDisponible();

        System.out.println("Total antes: " + totalAntes);
        System.out.println("Reservadas antes: " + reservadasAntes);
        System.out.println("Disponibles antes: " + disponiblesAntes);

        boolean resultado = producto.reservar(cantidad);

        if (resultado) {
            System.out.println("Resultado: RESERVA ACEPTADA");
        } else {
            System.out.println("Resultado: RESERVA RECHAZADA");
        }

        System.out.println("Total después: " +
                producto.getCantidadTotal());

        System.out.println("Reservadas después: " +
                producto.getCantidadReservada());

        System.out.println("Disponibles después: " +
                producto.getCantidadDisponible());

        int reservadasEsperadas = reservadasAntes;
        int disponiblesEsperados = disponiblesAntes;

        if (resultadoEsperado) {
            reservadasEsperadas += cantidad;
            disponiblesEsperados -= cantidad;
        }

        boolean correcto =
                resultado == resultadoEsperado &&
                        producto.getCantidadTotal() == totalAntes &&
                        producto.getCantidadReservada() == reservadasEsperadas &&
                        producto.getCantidadDisponible() == disponiblesEsperados;

        registrarResultado(correcto);
    }

    //************************************************************
    //************************************************************

    // Comprueba el ingreso de unidades y las excepciones.
    private static void probarAgregar(
            ExistenciaProducto producto,
            String nombre,
            int cantidad,
            boolean excepcionEsperada) {

        System.out.println("\nProducto: " +
                producto.getCodigoProducto() + " - " + nombre);

        System.out.println("Operación: AGREGAR UNIDADES");
        System.out.println("Cantidad solicitada: " + cantidad);

        int totalAntes = producto.getCantidadTotal();
        int reservadasAntes = producto.getCantidadReservada();
        int disponiblesAntes = producto.getCantidadDisponible();

        System.out.println("Total antes: " + totalAntes);
        System.out.println("Reservadas antes: " + reservadasAntes);
        System.out.println("Disponibles antes: " + disponiblesAntes);

        boolean excepcionDetectada = false;

        try {

            producto.agregarUnidades(cantidad);

            System.out.println("Resultado: UNIDADES AGREGADAS");

        } catch (IllegalArgumentException e) {

            excepcionDetectada = true;

            System.out.println("Resultado: OPERACIÓN RECHAZADA");
            System.out.println("Excepción: IllegalArgumentException");
            System.out.println("Motivo: " + e.getMessage());
        }

        System.out.println("Total después: " +
                producto.getCantidadTotal());

        System.out.println("Reservadas después: " +
                producto.getCantidadReservada());

        System.out.println("Disponibles después: " +
                producto.getCantidadDisponible());

        int totalEsperado = totalAntes;
        int disponiblesEsperados = disponiblesAntes;

        if (!excepcionEsperada) {
            totalEsperado += cantidad;
            disponiblesEsperados += cantidad;
        }

        boolean correcto =
                excepcionDetectada == excepcionEsperada &&
                        producto.getCantidadTotal() == totalEsperado &&
                        producto.getCantidadReservada() == reservadasAntes &&
                        producto.getCantidadDisponible() == disponiblesEsperados;

        registrarResultado(correcto);
    }

    //************************************************************
    //************************************************************

    // Compara el estado final de un producto con los valores esperados.
    private static void validar(
            ExistenciaProducto producto,
            String nombre,
            String codigoEsperado,
            int totalEsperado,
            int reservadasEsperadas,
            int disponiblesEsperados) {

        System.out.println("\nProducto: " + nombre);

        System.out.println("Código esperado: " + codigoEsperado);
        System.out.println("Código obtenido: " +
                producto.getCodigoProducto());

        System.out.println("Total esperado: " + totalEsperado);
        System.out.println("Total obtenido: " +
                producto.getCantidadTotal());

        System.out.println("Reservadas esperadas: " +
                reservadasEsperadas);

        System.out.println("Reservadas obtenidas: " +
                producto.getCantidadReservada());

        System.out.println("Disponibles esperados: " +
                disponiblesEsperados);

        System.out.println("Disponibles obtenidos: " +
                producto.getCantidadDisponible());

        boolean correcto =
                codigoEsperado.equals(producto.getCodigoProducto()) &&
                        producto.getCantidadTotal() == totalEsperado &&
                        producto.getCantidadReservada() == reservadasEsperadas &&
                        producto.getCantidadDisponible() == disponiblesEsperados;

        registrarResultado(correcto);
    }

    //************************************************************
    //************************************************************

    // Registra el resultado de cada validación.
    private static void registrarResultado(boolean correcto) {

        if (correcto) {

            pruebasCorrectas++;
            System.out.println("VALIDACIÓN: PRUEBA CORRECTA");

        } else {

            pruebasFallidas++;
            System.out.println("VALIDACIÓN: PRUEBA FALLIDA");
        }
    }
}

