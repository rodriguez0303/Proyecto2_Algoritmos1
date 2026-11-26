
package convitec.inventario;

//************************************************************
//************************************************************

// Clase que realiza pruebas de integración entre Inventario
// y ExistenciaProducto, mostrando el detalle de cada operación.
public class PruebaInventario2 {

    public static void main(String[] args) {

        System.out.println("PRUEBA 2: INVENTARIO CON 50 PRODUCTOS");
        System.out.println("======================================");

        // Se crea el inventario que se utilizará en la prueba.
        Inventario inventario = new Inventario();

        // Se almacenan las referencias de los 50 productos.
        ExistenciaProducto[] productos = new ExistenciaProducto[50];

        // Se contabilizan los errores encontrados.
        int errores = 0;

        //************************************************************
        // PASO 1: REGISTRAR 50 PRODUCTOS
        //************************************************************

        System.out.println("\nPASO 1: REGISTRAR 50 PRODUCTOS");
        System.out.println("======================================");

        for (int i = 0; i < productos.length; i++) {

            // Se asigna un código y una cantidad inicial.
            String codigo = "P" + (i + 1);
            int cantidad = (i + 1) * 10;

            // Se llama a la clase ExistenciaProducto, constructor
            // ExistenciaProducto(), para crear las existencias.
            productos[i] = new ExistenciaProducto(codigo, cantidad);

            // Se llama a la clase Inventario, método registrarProducto(),
            // para agregar el producto.
            boolean registrado =
                    inventario.registrarProducto(productos[i]);

            // Se consulta la cantidad registrada en el inventario.
            int total = inventario.consultarCantidadTotal(codigo);
            int reservadas = inventario.consultarCantidadReservada(codigo);
            int disponibles = inventario.consultarDisponibles(codigo);

            boolean correcto = registrado
                    && total == cantidad
                    && reservadas == 0
                    && disponibles == cantidad;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Cantidad inicial: " + cantidad);
            System.out.println("Registrado: " + registrado);
            System.out.println("Total en inventario: " + total);
            System.out.println("Reservadas: " + reservadas);
            System.out.println("Disponibles: " + disponibles);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        if (inventario.getCantidadProductos() != 50) {
            errores++;
        }

        System.out.println("TOTAL REGISTRADOS: "
                + inventario.getCantidadProductos());

        //************************************************************
        // PASO 2: CONSULTAR LOS 50 PRODUCTOS
        //************************************************************

        System.out.println("\nPASO 2: VERIFICAR EXISTENCIAS");
        System.out.println("======================================");

        for (int i = 0; i < productos.length; i++) {

            String codigo = "P" + (i + 1);
            int esperado = (i + 1) * 10;

            // Se consulta la disponibilidad desde Inventario.
            int disponiblesInventario =
                    inventario.consultarDisponibles(codigo);

            // Se consulta la disponibilidad desde ExistenciaProducto.
            int disponiblesProducto =
                    productos[i].getCantidadDisponible();

            boolean correcto =
                    disponiblesInventario == esperado
                            && disponiblesProducto == esperado;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Cantidad esperada: " + esperado);
            System.out.println("Disponible en Inventario: "
                    + disponiblesInventario);
            System.out.println("Disponible en ExistenciaProducto: "
                    + disponiblesProducto);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 3: REGISTROS DUPLICADOS E INVÁLIDOS
        //************************************************************

        System.out.println("\nPASO 3: REGISTROS DUPLICADOS");
        System.out.println("======================================");

        String[] codigosDuplicados = {"P1", "P25", "P50"};

        for (int i = 0; i < codigosDuplicados.length; i++) {

            String codigo = codigosDuplicados[i];

            int totalAntes =
                    inventario.consultarCantidadTotal(codigo);

            // Se crea un producto con un código que ya existe.
            ExistenciaProducto duplicado =
                    new ExistenciaProducto(codigo, 999);

            // Se intenta registrar el producto duplicado.
            boolean registrado =
                    inventario.registrarProducto(duplicado);

            int totalDespues =
                    inventario.consultarCantidadTotal(codigo);

            boolean correcto = !registrado
                    && totalAntes == totalDespues;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO DUPLICADO: " + codigo);
            System.out.println("Cantidad original: " + totalAntes);
            System.out.println("Cantidad del duplicado: 999");
            System.out.println("Registro aceptado: " + registrado);
            System.out.println("Cantidad después: " + totalDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        // Se intenta registrar una referencia null.
        int cantidadAntes = inventario.getCantidadProductos();

        boolean registradoNull = inventario.registrarProducto(null);

        int cantidadDespues = inventario.getCantidadProductos();

        boolean nullCorrecto = !registradoNull
                && cantidadAntes == cantidadDespues;

        if (!nullCorrecto) {
            errores++;
        }

        System.out.println("PRODUCTO: null");
        System.out.println("Productos antes: " + cantidadAntes);
        System.out.println("Registro aceptado: " + registradoNull);
        System.out.println("Productos después: " + cantidadDespues);
        System.out.println("Resultado: "
                + (nullCorrecto ? "CORRECTO" : "ERROR"));
        System.out.println("--------------------------------------");

        //************************************************************
        // PASO 4: RESERVAR UNIDADES
        //************************************************************

        System.out.println("\nPASO 4: RESERVAR UNIDADES");
        System.out.println("======================================");

        for (int i = 0; i < productos.length; i++) {

            String codigo = "P" + (i + 1);

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            // Se llama a la clase Inventario, método reservarProducto(),
            // para reservar 5 unidades.
            boolean reservado = inventario.reservarProducto(codigo, 5);

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            boolean correcto = reservado
                    && totalDespues == totalAntes
                    && reservadasDespues == reservadasAntes + 5
                    && disponiblesDespues == disponiblesAntes - 5
                    && productos[i].getCantidadReservada()
                    == reservadasDespues;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Reserva solicitada: 5");
            System.out.println("Reserva realizada: " + reservado);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 5: AGREGAR UNIDADES
        //************************************************************

        System.out.println("\nPASO 5: AGREGAR UNIDADES");
        System.out.println("======================================");

        for (int i = 0; i < productos.length; i++) {

            String codigo = "P" + (i + 1);

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            // Se llama a la clase Inventario, método agregarUnidades(),
            // para incorporar 20 unidades.
            inventario.agregarUnidades(codigo, 20);

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            boolean correcto = totalDespues == totalAntes + 20
                    && reservadasDespues == reservadasAntes
                    && disponiblesDespues == disponiblesAntes + 20
                    && productos[i].getCantidadTotal() == totalDespues;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Unidades agregadas: 20");
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 6: DESCONTAR RESERVAS
        //************************************************************

        System.out.println("\nPASO 6: DESCONTAR RESERVAS");
        System.out.println("======================================");

        for (int i = 0; i < productos.length; i++) {

            String codigo = "P" + (i + 1);

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            // Se llama a la clase Inventario, método descontarReserva(),
            // para descontar 3 unidades previamente reservadas.
            inventario.descontarReserva(codigo, 3);

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            boolean correcto = totalDespues == totalAntes - 3
                    && reservadasDespues == reservadasAntes - 3
                    && disponiblesDespues == disponiblesAntes
                    && productos[i].getCantidadTotal() == totalDespues
                    && productos[i].getCantidadReservada()
                    == reservadasDespues;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Unidades descontadas: 3");
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 7: PRODUCTOS INEXISTENTES
        //************************************************************

        System.out.println("\nPASO 7: PRODUCTOS INEXISTENTES");
        System.out.println("======================================");

        String[] codigosInvalidos = {"P999", "", "   "};

        for (int i = 0; i < codigosInvalidos.length; i++) {

            String codigo = codigosInvalidos[i];

            int disponibles = inventario.consultarDisponibles(codigo);
            boolean reservado = inventario.reservarProducto(codigo, 5);

            boolean correcto = disponibles == 0 && !reservado;

            if (!correcto) {
                errores++;
            }

            System.out.println("Código consultado: [" + codigo + "]");
            System.out.println("Disponibles: " + disponibles);
            System.out.println("Reserva solicitada: 5");
            System.out.println("Reserva aceptada: " + reservado);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        int disponiblesNull = inventario.consultarDisponibles(null);
        boolean reservadoNull = inventario.reservarProducto(null, 5);

        boolean consultaNullCorrecta =
                disponiblesNull == 0 && !reservadoNull;

        if (!consultaNullCorrecta) {
            errores++;
        }

        System.out.println("Código consultado: null");
        System.out.println("Disponibles: " + disponiblesNull);
        System.out.println("Reserva aceptada: " + reservadoNull);
        System.out.println("Resultado: "
                + (consultaNullCorrecta ? "CORRECTO" : "ERROR"));
        System.out.println("--------------------------------------");

        //************************************************************
        // PASO 8: VERIFICAR CONSISTENCIA FINAL
        //************************************************************

        System.out.println("\nPASO 8: CONSISTENCIA FINAL");
        System.out.println("======================================");

        for (int i = 0; i < productos.length; i++) {

            String codigo = "P" + (i + 1);

            int total = inventario.consultarCantidadTotal(codigo);
            int reservadas =
                    inventario.consultarCantidadReservada(codigo);
            int disponibles = inventario.consultarDisponibles(codigo);

            int totalEsperado = ((i + 1) * 10) + 20 - 3;
            int reservadasEsperadas = 2;
            int disponiblesEsperadas = totalEsperado - 2;

            boolean correcto = total == totalEsperado
                    && reservadas == reservadasEsperadas
                    && disponibles == disponiblesEsperadas
                    && disponibles == total - reservadas
                    && total >= 0
                    && reservadas >= 0
                    && disponibles >= 0
                    && reservadas <= total
                    && productos[i].getCantidadTotal() == total
                    && productos[i].getCantidadReservada() == reservadas
                    && productos[i].getCantidadDisponible() == disponibles;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Total esperado: " + totalEsperado);
            System.out.println("Total obtenido: " + total);
            System.out.println("Reservadas esperadas: "
                    + reservadasEsperadas);
            System.out.println("Reservadas obtenidas: " + reservadas);
            System.out.println("Disponibles esperadas: "
                    + disponiblesEsperadas);
            System.out.println("Disponibles obtenidas: " + disponibles);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        int cantidadFinal = inventario.getCantidadProductos();

        if (cantidadFinal != 50) {
            errores++;
        }

        //************************************************************
        // RESULTADO FINAL
        //************************************************************

        System.out.println();
        System.out.println("RESUMEN FINAL DE LA PRUEBA 2");
        System.out.println("======================================");
        System.out.println("Productos registrados: " + cantidadFinal);
        System.out.println("Productos consultados: 50");
        System.out.println("Intentos de registro inválidos: 4");
        System.out.println("Reservas realizadas: 50");
        System.out.println("Reposiciones realizadas: 50");
        System.out.println("Descuentos realizados: 50");
        System.out.println("Consultas de códigos inválidos: 4");
        System.out.println("Errores encontrados: " + errores);

        if (errores == 0) {
            System.out.println("RESULTADO: PRUEBA 2 APROBADA");
        } else {
            System.out.println("RESULTADO: PRUEBA 2 FALLIDA");
        }
    }
}
