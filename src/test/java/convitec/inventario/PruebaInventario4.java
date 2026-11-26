
package convitec.inventario;

//************************************************************
//************************************************************

// Clase que realiza la cuarta prueba de integración entre
// Inventario y ExistenciaProducto.
//
// Comprueba inventarios vacíos, existencias agotadas,
// reservas completas, cantidades inválidas, límites de
// enteros y conservación de datos después de errores.
public class PruebaInventario4 {

    //************************************************************
    // MÉTODO PRINCIPAL
    //************************************************************

    public static void main(String[] args) {

        System.out.println("PRUEBA 4: CONDICIONES LÍMITE");
        System.out.println("======================================");

        // Se crea un inventario vacío.
        Inventario inventario = new Inventario();

        // Se contabilizan los errores encontrados.
        int errores = 0;

        //************************************************************
        // PASO 1: CONSULTAR INVENTARIO VACÍO
        //************************************************************

        System.out.println();
        System.out.println("PASO 1: INVENTARIO VACÍO");
        System.out.println("======================================");

        // Se consultan las existencias antes de registrar productos.
        int cantidadProductos = inventario.getCantidadProductos();
        int disponibles = inventario.consultarDisponibles("P1");
        int total = inventario.consultarCantidadTotal("P1");
        int reservadas = inventario.consultarCantidadReservada("P1");

        // Se intenta reservar un producto inexistente.
        boolean reserva = inventario.reservarProducto("P1", 5);

        boolean correcto = cantidadProductos == 0
                && disponibles == 0
                && total == 0
                && reservadas == 0
                && !reserva;

        if (!correcto) {
            errores++;
        }

        System.out.println("Productos registrados: " + cantidadProductos);
        System.out.println("Producto consultado: P1");
        System.out.println("Total: " + total);
        System.out.println("Reservadas: " + reservadas);
        System.out.println("Disponibles: " + disponibles);
        System.out.println("Reserva solicitada: 5");
        System.out.println("Reserva aceptada: " + reserva);
        System.out.println("Resultado: "
                + (correcto ? "CORRECTO" : "ERROR"));

        //************************************************************
        // PASO 2: REGISTRAR PRODUCTOS CON DIFERENTES CANTIDADES
        //************************************************************

        System.out.println();
        System.out.println("PASO 2: REGISTRAR PRODUCTOS");
        System.out.println("======================================");

        String[] codigos = {
                "P1", "P2", "P3", "P4", "P5"
        };

        int[] cantidades = {
                0, 1, 10, 100, Integer.MAX_VALUE - 10
        };

        ExistenciaProducto[] productos =
                new ExistenciaProducto[codigos.length];

        for (int i = 0; i < codigos.length; i++) {

            // Se crea el objeto ExistenciaProducto.
            productos[i] = new ExistenciaProducto(
                    codigos[i], cantidades[i]);

            // Se registra el producto en Inventario.
            boolean registrado =
                    inventario.registrarProducto(productos[i]);

            int totalObtenido =
                    inventario.consultarCantidadTotal(codigos[i]);

            int reservadasObtenidas =
                    inventario.consultarCantidadReservada(codigos[i]);

            int disponiblesObtenidos =
                    inventario.consultarDisponibles(codigos[i]);

            correcto = registrado
                    && totalObtenido == cantidades[i]
                    && reservadasObtenidas == 0
                    && disponiblesObtenidos == cantidades[i];

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigos[i]);
            System.out.println("Cantidad inicial: " + cantidades[i]);
            System.out.println("Registro aceptado: " + registrado);
            System.out.println("Total registrado: " + totalObtenido);
            System.out.println("Reservadas: " + reservadasObtenidas);
            System.out.println("Disponibles: " + disponiblesObtenidos);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 3: RESERVAR TODAS LAS UNIDADES DISPONIBLES
        //************************************************************

        System.out.println();
        System.out.println("PASO 3: RESERVAR TODAS LAS UNIDADES");
        System.out.println("======================================");

        String[] productosReserva = {"P2", "P3", "P4"};
        int[] cantidadesReserva = {1, 10, 100};

        for (int i = 0; i < productosReserva.length; i++) {

            String codigo = productosReserva[i];
            int cantidad = cantidadesReserva[i];

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            // Se reserva exactamente la cantidad disponible.
            boolean aceptada =
                    inventario.reservarProducto(codigo, cantidad);

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            correcto = aceptada
                    && cantidad == disponiblesAntes
                    && totalDespues == totalAntes
                    && reservadasDespues == reservadasAntes + cantidad
                    && disponiblesDespues == 0;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Reserva solicitada: " + cantidad);
            System.out.println("Reserva aceptada: " + aceptada);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 4: RESERVAR PRODUCTOS SIN DISPONIBILIDAD
        //************************************************************

        System.out.println();
        System.out.println("PASO 4: RESERVAS SIN DISPONIBILIDAD");
        System.out.println("======================================");

        String[] productosAgotados = {"P1", "P2", "P3", "P4"};

        for (int i = 0; i < productosAgotados.length; i++) {

            String codigo = productosAgotados[i];

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            // Se intenta reservar una unidad cuando no hay disponibles.
            boolean aceptada = inventario.reservarProducto(codigo, 1);

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            correcto = !aceptada
                    && disponiblesAntes == 0
                    && totalDespues == totalAntes
                    && reservadasDespues == reservadasAntes
                    && disponiblesDespues == disponiblesAntes;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Reserva solicitada: 1");
            System.out.println("Reserva aceptada: " + aceptada);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 5: LIBERAR TODAS LAS UNIDADES RESERVADAS
        //************************************************************

        System.out.println();
        System.out.println("PASO 5: LIBERACIÓN COMPLETA");
        System.out.println("======================================");

        // Se liberan las reservas completas de P2 y P3.
        String[] productosLiberar = {"P2", "P3"};

        for (int i = 0; i < productosLiberar.length; i++) {

            String codigo = productosLiberar[i];

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            boolean completada = true;

            // Se llama al método liberarReserva() para liberar
            // todas las unidades reservadas.
            try {
                inventario.liberarReserva(codigo, reservadasAntes);
            } catch (IllegalArgumentException e) {
                completada = false;
            }

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            correcto = completada
                    && totalDespues == totalAntes
                    && reservadasDespues == 0
                    && disponiblesDespues == totalAntes
                    && disponiblesDespues
                    == disponiblesAntes + reservadasAntes;

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Unidades liberadas: " + reservadasAntes);
            System.out.println("Operación completada: " + completada);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 6: DESCONTAR TODAS LAS UNIDADES RESERVADAS
        //************************************************************

        System.out.println();
        System.out.println("PASO 6: AGOTAR EXISTENCIAS POR DESCUENTO");
        System.out.println("======================================");

        // P4 conserva sus 100 unidades reservadas.
        String codigo = "P4";

        int totalAntes = inventario.consultarCantidadTotal(codigo);
        int reservadasAntes =
                inventario.consultarCantidadReservada(codigo);
        int disponiblesAntes =
                inventario.consultarDisponibles(codigo);

        boolean completada = true;

        // Se confirma la salida de las 100 unidades reservadas.
        try {
            inventario.descontarReserva(codigo, 100);
        } catch (IllegalArgumentException e) {
            completada = false;
        }

        int totalDespues = inventario.consultarCantidadTotal(codigo);
        int reservadasDespues =
                inventario.consultarCantidadReservada(codigo);
        int disponiblesDespues =
                inventario.consultarDisponibles(codigo);

        correcto = completada
                && totalAntes == 100
                && reservadasAntes == 100
                && disponiblesAntes == 0
                && totalDespues == 0
                && reservadasDespues == 0
                && disponiblesDespues == 0;

        if (!correcto) {
            errores++;
        }

        System.out.println("PRODUCTO: " + codigo);
        System.out.println("Total antes: " + totalAntes);
        System.out.println("Reservadas antes: " + reservadasAntes);
        System.out.println("Disponibles antes: " + disponiblesAntes);
        System.out.println("Unidades descontadas: 100");
        System.out.println("Operación completada: " + completada);
        System.out.println("Total después: " + totalDespues);
        System.out.println("Reservadas después: " + reservadasDespues);
        System.out.println("Disponibles después: " + disponiblesDespues);
        System.out.println("Resultado: "
                + (correcto ? "CORRECTO" : "ERROR"));

        //************************************************************
        // PASO 7: CONSTRUCTORES CON CANTIDADES INVÁLIDAS
        //************************************************************

        System.out.println();
        System.out.println("PASO 7: VALIDAR CONSTRUCTORES");
        System.out.println("======================================");

        String[] codigosInvalidos = {
                null, "", "   ", "P6"
        };

        int[] cantidadesInvalidas = {
                10, 10, 10, -1
        };

        for (int i = 0; i < codigosInvalidos.length; i++) {

            boolean excepcion = false;

            // Se intenta crear un producto con datos inválidos.
            try {
                new ExistenciaProducto(
                        codigosInvalidos[i], cantidadesInvalidas[i]);
            } catch (IllegalArgumentException e) {
                excepcion = true;
            }

            if (!excepcion) {
                errores++;
            }

            System.out.println("INTENTO " + (i + 1));
            System.out.println("Código: " + codigosInvalidos[i]);
            System.out.println("Cantidad: " + cantidadesInvalidas[i]);
            System.out.println("Excepción recibida: " + excepcion);
            System.out.println("Resultado: "
                    + (excepcion ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 8: CANTIDADES CERCANAS AL LÍMITE DE INTEGER
        //************************************************************

        System.out.println();
        System.out.println("PASO 8: LÍMITE DE INTEGER");
        System.out.println("======================================");

        // P5 fue registrado con Integer.MAX_VALUE - 10.
        codigo = "P5";

        totalAntes = inventario.consultarCantidadTotal(codigo);
        reservadasAntes =
                inventario.consultarCantidadReservada(codigo);
        disponiblesAntes =
                inventario.consultarDisponibles(codigo);

        // Se agregan exactamente diez unidades.
        inventario.agregarUnidades(codigo, 10);

        totalDespues = inventario.consultarCantidadTotal(codigo);
        reservadasDespues =
                inventario.consultarCantidadReservada(codigo);
        disponiblesDespues =
                inventario.consultarDisponibles(codigo);

        correcto = totalDespues == Integer.MAX_VALUE
                && reservadasDespues == reservadasAntes
                && disponiblesDespues == Integer.MAX_VALUE;

        if (!correcto) {
            errores++;
        }

        System.out.println("PRODUCTO: P5");
        System.out.println("Total antes: " + totalAntes);
        System.out.println("Reservadas antes: " + reservadasAntes);
        System.out.println("Disponibles antes: " + disponiblesAntes);
        System.out.println("Unidades agregadas: 10");
        System.out.println("Total después: " + totalDespues);
        System.out.println("Reservadas después: " + reservadasDespues);
        System.out.println("Disponibles después: " + disponiblesDespues);
        System.out.println("Límite permitido: " + Integer.MAX_VALUE);
        System.out.println("Resultado: "
                + (correcto ? "CORRECTO" : "ERROR"));
        System.out.println("--------------------------------------");

        // Se intenta agregar una unidad adicional.
        totalAntes = inventario.consultarCantidadTotal(codigo);
        reservadasAntes =
                inventario.consultarCantidadReservada(codigo);
        disponiblesAntes =
                inventario.consultarDisponibles(codigo);

        boolean excepcionDesbordamiento = false;

        try {
            inventario.agregarUnidades(codigo, 1);
        } catch (IllegalArgumentException e) {
            excepcionDesbordamiento = true;
        }

        totalDespues = inventario.consultarCantidadTotal(codigo);
        reservadasDespues =
                inventario.consultarCantidadReservada(codigo);
        disponiblesDespues =
                inventario.consultarDisponibles(codigo);

        correcto = excepcionDesbordamiento
                && totalDespues == totalAntes
                && reservadasDespues == reservadasAntes
                && disponiblesDespues == disponiblesAntes;

        if (!correcto) {
            errores++;
        }

        System.out.println("PRODUCTO: P5");
        System.out.println("Total antes: " + totalAntes);
        System.out.println("Reservadas antes: " + reservadasAntes);
        System.out.println("Disponibles antes: " + disponiblesAntes);
        System.out.println("Unidades solicitadas: 1");
        System.out.println("Excepción recibida: "
                + excepcionDesbordamiento);
        System.out.println("Total después: " + totalDespues);
        System.out.println("Reservadas después: " + reservadasDespues);
        System.out.println("Disponibles después: " + disponiblesDespues);
        System.out.println("Resultado: "
                + (correcto ? "CORRECTO" : "ERROR"));

        //************************************************************
        // PASO 9: OPERACIONES INVÁLIDAS SIN ALTERAR DATOS
        //************************************************************

        System.out.println();
        System.out.println("PASO 9: OPERACIONES INVÁLIDAS");
        System.out.println("======================================");

        String[] codigosOperaciones = {
                "P1", "P2", "P3", "P4",
                "P5", "P999", "P2", "P3"
        };

        int[] cantidadesOperaciones = {
                0, -1, 1, 5,
                1, 10, 0, 100
        };

        for (int i = 0; i < codigosOperaciones.length; i++) {

            codigo = codigosOperaciones[i];
            int cantidad = cantidadesOperaciones[i];

            totalAntes = inventario.consultarCantidadTotal(codigo);
            reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            boolean rechazado = false;
            String operacion = "";

            try {

                // Se prueban diferentes operaciones inválidas.
                switch (i) {

                    case 0:
                        operacion = "Reservar cero unidades";
                        rechazado = !inventario.reservarProducto(
                                codigo, cantidad);
                        break;

                    case 1:
                        operacion = "Agregar cantidad negativa";
                        inventario.agregarUnidades(codigo, cantidad);
                        break;

                    case 2:
                        operacion = "Liberar sin reservas";
                        inventario.liberarReserva(codigo, cantidad);
                        break;

                    case 3:
                        operacion = "Descontar sin reservas";
                        inventario.descontarReserva(codigo, cantidad);
                        break;

                    case 4:
                        operacion = "Superar Integer.MAX_VALUE";
                        inventario.agregarUnidades(codigo, cantidad);
                        break;

                    case 5:
                        operacion = "Agregar a producto inexistente";
                        inventario.agregarUnidades(codigo, cantidad);
                        break;

                    case 6:
                        operacion = "Liberar cero unidades";
                        inventario.liberarReserva(codigo, cantidad);
                        break;

                    case 7:
                        operacion = "Descontar más de lo reservado";
                        inventario.descontarReserva(codigo, cantidad);
                        break;
                }

            } catch (IllegalArgumentException e) {

                // Se espera esta excepción cuando el método
                // rechaza una operación inválida.
                rechazado = true;
            }

            totalDespues = inventario.consultarCantidadTotal(codigo);
            reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            correcto = rechazado
                    && totalDespues == totalAntes
                    && reservadasDespues == reservadasAntes
                    && disponiblesDespues == disponiblesAntes;

            if (!correcto) {
                errores++;
            }

            System.out.println("OPERACIÓN " + (i + 1));
            System.out.println("Producto: " + codigo);
            System.out.println("Tipo: " + operacion);
            System.out.println("Cantidad solicitada: " + cantidad);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Operación rechazada: " + rechazado);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 10: VERIFICACIÓN FINAL DE CONSISTENCIA
        //************************************************************

        System.out.println();
        System.out.println("PASO 10: CONSISTENCIA FINAL");
        System.out.println("======================================");

        // Cantidades finales esperadas después de las operaciones.
        int[] totalesEsperados = {
                0, 1, 10, 0, Integer.MAX_VALUE
        };

        int[] reservasEsperadas = {
                0, 0, 0, 0, 0
        };

        for (int i = 0; i < productos.length; i++) {

            codigo = productos[i].getCodigoProducto();

            total = inventario.consultarCantidadTotal(codigo);
            reservadas =
                    inventario.consultarCantidadReservada(codigo);
            disponibles =
                    inventario.consultarDisponibles(codigo);

            int totalEsperado = totalesEsperados[i];
            int reservadasEsperadas = reservasEsperadas[i];
            int disponiblesEsperados =
                    totalEsperado - reservadasEsperadas;

            correcto = total == totalEsperado
                    && reservadas == reservadasEsperadas
                    && disponibles == disponiblesEsperados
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
                    + disponiblesEsperados);
            System.out.println("Disponibles obtenidas: " + disponibles);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        int productosFinales = inventario.getCantidadProductos();

        if (productosFinales != 5) {
            errores++;
        }

        //************************************************************
        // RESULTADO FINAL
        //************************************************************

        System.out.println();
        System.out.println("RESUMEN FINAL DE LA PRUEBA 4");
        System.out.println("======================================");
        System.out.println("Productos registrados: " + productosFinales);
        System.out.println("Productos con reserva completa: 3");
        System.out.println("Reservas rechazadas por agotamiento: 4");
        System.out.println("Liberaciones completas: 2");
        System.out.println("Descuentos completos: 1");
        System.out.println("Constructores inválidos probados: 4");
        System.out.println("Pruebas de límite Integer: 2");
        System.out.println("Operaciones inválidas verificadas: 8");
        System.out.println("Errores encontrados: " + errores);

        if (errores == 0) {
            System.out.println("RESULTADO: PRUEBA 4 APROBADA");
        } else {
            System.out.println("RESULTADO: PRUEBA 4 FALLIDA");
        }
    }
}

