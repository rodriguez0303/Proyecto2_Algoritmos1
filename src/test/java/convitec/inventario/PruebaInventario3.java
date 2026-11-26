
package convitec.inventario;

//************************************************************
//************************************************************

// Clase que realiza la tercera prueba de integración entre
// Inventario y ExistenciaProducto, utilizando reservas múltiples,
// liberaciones, descuentos, reposiciones y operaciones inválidas.
public class PruebaInventario3 {

    //************************************************************
    //************************************************************

    // Método principal que ejecuta todas las operaciones de prueba.
    public static void main(String[] args) {

        System.out.println("PRUEBA 3: TRANSACCIONES INTERCALADAS");
        System.out.println("======================================");

        // Se llama a la clase Inventario, constructor Inventario(),
        // para crear un inventario inicialmente vacío.
        Inventario inventario = new Inventario();

        // Se crea un arreglo para conservar las referencias
        // de los diez productos registrados.
        ExistenciaProducto[] productos = new ExistenciaProducto[10];

        // Se crea un arreglo con las cantidades iniciales.
        int[] cantidades = {20, 35, 50, 10, 80, 5, 100, 45, 60, 25};

        // Se crean arreglos independientes que representan
        // las cantidades que esperamos después de cada operación.
        int[] totalesEsperados = new int[10];
        int[] reservasEsperadas = new int[10];

        // Se contabilizan los errores de la prueba.
        int errores = 0;

        //************************************************************
        // PASO 1: REGISTRAR DIEZ PRODUCTOS
        //************************************************************

        System.out.println();
        System.out.println("PASO 1: REGISTRAR DIEZ PRODUCTOS");
        System.out.println("======================================");

        for (int i = 0; i < productos.length; i++) {

            // Se construye el código del producto.
            String codigo = "P" + (i + 1);

            // Se llama a la clase ExistenciaProducto, constructor
            // ExistenciaProducto(), para crear las existencias.
            productos[i] =
                    new ExistenciaProducto(codigo, cantidades[i]);

            // Se llama a la clase Inventario, método registrarProducto(),
            // para registrar las existencias del producto.
            boolean registrado =
                    inventario.registrarProducto(productos[i]);

            // Se guardan las cantidades que esperamos encontrar.
            totalesEsperados[i] = cantidades[i];
            reservasEsperadas[i] = 0;

            // Se verifica el registro y las cantidades iniciales.
            boolean correcto = registrado
                    && inventario.consultarCantidadTotal(codigo)
                    == cantidades[i]
                    && inventario.consultarCantidadReservada(codigo) == 0
                    && inventario.consultarDisponibles(codigo)
                    == cantidades[i];

            if (!correcto) {
                errores++;
            }

            System.out.println("PRODUCTO: " + codigo);
            System.out.println("Cantidad inicial: " + cantidades[i]);
            System.out.println("Registro aceptado: " + registrado);
            System.out.println("Total: "
                    + inventario.consultarCantidadTotal(codigo));
            System.out.println("Reservadas: "
                    + inventario.consultarCantidadReservada(codigo));
            System.out.println("Disponibles: "
                    + inventario.consultarDisponibles(codigo));
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        if (inventario.getCantidadProductos() != 10) {
            errores++;
        }

        //************************************************************
        // PASO 2: RESERVAS CONSECUTIVAS
        //************************************************************

        System.out.println();
        System.out.println("PASO 2: RESERVAS CONSECUTIVAS");
        System.out.println("======================================");

        // Cada fila representa una reserva:
        // posición del producto y cantidad solicitada.
        int[][] reservas = {
                {0, 8},
                {1, 10},
                {2, 20},
                {0, 5},
                {3, 7},
                {4, 30},
                {5, 3},
                {1, 15},
                {6, 40},
                {7, 20},
                {8, 25},
                {9, 10},
                {2, 15},
                {4, 20},
                {6, 30}
        };

        for (int i = 0; i < reservas.length; i++) {

            int posicion = reservas[i][0];
            int cantidad = reservas[i][1];

            String codigo = productos[posicion].getCodigoProducto();

            // Se consultan las cantidades antes de la operación.
            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            // Se llama a la clase Inventario, método reservarProducto(),
            // para solicitar las unidades correspondientes.
            boolean reservado =
                    inventario.reservarProducto(codigo, cantidad);

            // Todas las reservas de este paso deberían aceptarse.
            if (reservado) {
                reservasEsperadas[posicion] += cantidad;
            }

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            boolean correcto = reservado
                    && totalDespues == totalAntes
                    && reservadasDespues == reservadasAntes + cantidad
                    && disponiblesDespues == disponiblesAntes - cantidad
                    && reservadasDespues == reservasEsperadas[posicion];

            if (!correcto) {
                errores++;
            }

            System.out.println("TRANSACCIÓN " + (i + 1));
            System.out.println("Producto: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Reserva solicitada: " + cantidad);
            System.out.println("Reserva aceptada: " + reservado);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 3: RESERVAS QUE DEBEN RECHAZARSE
        //************************************************************

        System.out.println();
        System.out.println("PASO 3: RESERVAS SIN EXISTENCIAS SUFICIENTES");
        System.out.println("======================================");

        int[][] reservasInvalidas = {
                {0, 10},
                {1, 20},
                {3, 5},
                {5, 4},
                {6, 50},
                {9, 20}
        };

        for (int i = 0; i < reservasInvalidas.length; i++) {

            int posicion = reservasInvalidas[i][0];
            int cantidad = reservasInvalidas[i][1];

            String codigo = productos[posicion].getCodigoProducto();

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            // Se llama a la clase Inventario, método reservarProducto(),
            // para intentar reservar más unidades de las disponibles.
            boolean reservado =
                    inventario.reservarProducto(codigo, cantidad);

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            // La operación debe rechazarse y conservar el estado.
            boolean correcto = !reservado
                    && cantidad > disponiblesAntes
                    && totalDespues == totalAntes
                    && reservadasDespues == reservadasAntes
                    && disponiblesDespues == disponiblesAntes;

            if (!correcto) {
                errores++;
            }

            System.out.println("INTENTO INVÁLIDO " + (i + 1));
            System.out.println("Producto: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Reserva solicitada: " + cantidad);
            System.out.println("Reserva aceptada: " + reservado);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 4: LIBERACIONES PARCIALES
        //************************************************************

        System.out.println();
        System.out.println("PASO 4: LIBERACIONES PARCIALES");
        System.out.println("======================================");

        int[][] liberaciones = {
                {0, 4},
                {1, 8},
                {2, 10},
                {4, 15},
                {6, 20},
                {7, 5},
                {8, 10},
                {9, 5}
        };

        for (int i = 0; i < liberaciones.length; i++) {

            int posicion = liberaciones[i][0];
            int cantidad = liberaciones[i][1];

            String codigo = productos[posicion].getCodigoProducto();

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            boolean sinExcepcion = true;

            // Se llama a la clase Inventario, método liberarReserva(),
            // para devolver unidades reservadas a las disponibles.
            try {
                inventario.liberarReserva(codigo, cantidad);
            } catch (IllegalArgumentException e) {
                sinExcepcion = false;
            }

            // Se actualiza el resultado esperado solamente
            // si la operación terminó correctamente.
            if (sinExcepcion) {
                reservasEsperadas[posicion] -= cantidad;
            }

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            boolean correcto = sinExcepcion
                    && totalDespues == totalAntes
                    && reservadasDespues == reservadasAntes - cantidad
                    && disponiblesDespues == disponiblesAntes + cantidad
                    && reservadasDespues == reservasEsperadas[posicion];

            if (!correcto) {
                errores++;
            }

            System.out.println("LIBERACIÓN " + (i + 1));
            System.out.println("Producto: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Cantidad liberada: " + cantidad);
            System.out.println("Operación completada: " + sinExcepcion);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 5: DESCONTAR UNIDADES RESERVADAS
        //************************************************************

        System.out.println();
        System.out.println("PASO 5: CONFIRMAR SALIDAS DE INVENTARIO");
        System.out.println("======================================");

        int[][] descuentos = {
                {0, 5},
                {1, 10},
                {2, 15},
                {3, 5},
                {4, 20},
                {5, 2},
                {6, 30},
                {7, 10},
                {8, 10},
                {9, 5}
        };

        for (int i = 0; i < descuentos.length; i++) {

            int posicion = descuentos[i][0];
            int cantidad = descuentos[i][1];

            String codigo = productos[posicion].getCodigoProducto();

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            boolean sinExcepcion = true;

            // Se llama a la clase Inventario, método descontarReserva(),
            // para confirmar la salida de unidades reservadas.
            try {
                inventario.descontarReserva(codigo, cantidad);
            } catch (IllegalArgumentException e) {
                sinExcepcion = false;
            }

            // Al confirmar una salida, disminuyen tanto
            // las unidades totales como las reservadas.
            if (sinExcepcion) {
                totalesEsperados[posicion] -= cantidad;
                reservasEsperadas[posicion] -= cantidad;
            }

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            boolean correcto = sinExcepcion
                    && totalDespues == totalAntes - cantidad
                    && reservadasDespues == reservadasAntes - cantidad
                    && disponiblesDespues == disponiblesAntes
                    && totalDespues == totalesEsperados[posicion]
                    && reservadasDespues == reservasEsperadas[posicion];

            if (!correcto) {
                errores++;
            }

            System.out.println("DESCUENTO " + (i + 1));
            System.out.println("Producto: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Unidades descontadas: " + cantidad);
            System.out.println("Operación completada: " + sinExcepcion);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 6: REPOSICIONES Y NUEVAS RESERVAS
        //************************************************************

        System.out.println();
        System.out.println("PASO 6: REPONER Y VOLVER A RESERVAR");
        System.out.println("======================================");

        int[][] reposiciones = {
                {0, 25},
                {3, 15},
                {5, 30},
                {9, 40}
        };

        for (int i = 0; i < reposiciones.length; i++) {

            int posicion = reposiciones[i][0];
            int cantidad = reposiciones[i][1];

            String codigo = productos[posicion].getCodigoProducto();

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            boolean sinExcepcion = true;

            // Se llama a la clase Inventario, método agregarUnidades(),
            // para reponer existencias.
            try {
                inventario.agregarUnidades(codigo, cantidad);
            } catch (IllegalArgumentException e) {
                sinExcepcion = false;
            }

            if (sinExcepcion) {
                totalesEsperados[posicion] += cantidad;
            }

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            boolean correcto = sinExcepcion
                    && totalDespues == totalAntes + cantidad
                    && reservadasDespues == reservadasAntes
                    && disponiblesDespues == disponiblesAntes + cantidad
                    && totalDespues == totalesEsperados[posicion];

            if (!correcto) {
                errores++;
            }

            System.out.println("REPOSICIÓN " + (i + 1));
            System.out.println("Producto: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Unidades agregadas: " + cantidad);
            System.out.println("Operación completada: " + sinExcepcion);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        int[][] nuevasReservas = {
                {0, 20},
                {3, 10},
                {5, 25},
                {9, 30}
        };

        for (int i = 0; i < nuevasReservas.length; i++) {

            int posicion = nuevasReservas[i][0];
            int cantidad = nuevasReservas[i][1];

            String codigo = productos[posicion].getCodigoProducto();

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            // Se llama a la clase Inventario, método reservarProducto(),
            // para realizar una nueva reserva después de la reposición.
            boolean reservado =
                    inventario.reservarProducto(codigo, cantidad);

            if (reservado) {
                reservasEsperadas[posicion] += cantidad;
            }

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            boolean correcto = reservado
                    && totalDespues == totalAntes
                    && reservadasDespues == reservadasAntes + cantidad
                    && disponiblesDespues == disponiblesAntes - cantidad
                    && reservadasDespues == reservasEsperadas[posicion];

            if (!correcto) {
                errores++;
            }

            System.out.println("NUEVA RESERVA " + (i + 1));
            System.out.println("Producto: " + codigo);
            System.out.println("Total antes: " + totalAntes);
            System.out.println("Reservadas antes: " + reservadasAntes);
            System.out.println("Disponibles antes: " + disponiblesAntes);
            System.out.println("Cantidad solicitada: " + cantidad);
            System.out.println("Reserva aceptada: " + reservado);
            System.out.println("Total después: " + totalDespues);
            System.out.println("Reservadas después: " + reservadasDespues);
            System.out.println("Disponibles después: " + disponiblesDespues);
            System.out.println("Resultado: "
                    + (correcto ? "CORRECTO" : "ERROR"));
            System.out.println("--------------------------------------");
        }

        //************************************************************
        // PASO 7: OPERACIONES INVÁLIDAS
        //************************************************************

        System.out.println();
        System.out.println("PASO 7: OPERACIONES INVÁLIDAS");
        System.out.println("======================================");

        // Se prueban cantidades cero y negativas, productos
        // inexistentes y operaciones que exceden las reservas.
        String[] codigosInvalidos = {
                "P1", "P2", "P999", "P3", "P4", "P5", "P6", "P7"
        };

        int[] cantidadesInvalidas = {
                0, -5, 10, 0, -3, 1000, 0, 1000
        };

        for (int i = 0; i < codigosInvalidos.length; i++) {

            String codigo = codigosInvalidos[i];
            int cantidad = cantidadesInvalidas[i];

            int totalAntes = inventario.consultarCantidadTotal(codigo);
            int reservadasAntes =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesAntes =
                    inventario.consultarDisponibles(codigo);

            boolean rechazado = false;
            String operacion = "";

            try {

                // Se alternan operaciones inválidas para verificar
                // los diferentes métodos de Inventario.
                if (i % 4 == 0) {

                    operacion = "Reservar unidades";
                    rechazado = !inventario.reservarProducto(
                            codigo, cantidad);

                } else if (i % 4 == 1) {

                    operacion = "Liberar reserva";
                    inventario.liberarReserva(codigo, cantidad);

                } else if (i % 4 == 2) {

                    operacion = "Agregar unidades";
                    inventario.agregarUnidades(codigo, cantidad);

                } else {

                    operacion = "Descontar reserva";
                    inventario.descontarReserva(codigo, cantidad);
                }

            } catch (IllegalArgumentException e) {

                // Se espera esta excepción para operaciones inválidas.
                rechazado = true;
            }

            int totalDespues = inventario.consultarCantidadTotal(codigo);
            int reservadasDespues =
                    inventario.consultarCantidadReservada(codigo);
            int disponiblesDespues =
                    inventario.consultarDisponibles(codigo);

            boolean correcto = rechazado
                    && totalDespues == totalAntes
                    && reservadasDespues == reservadasAntes
                    && disponiblesDespues == disponiblesAntes;

            if (!correcto) {
                errores++;
            }

            System.out.println("OPERACIÓN INVÁLIDA " + (i + 1));
            System.out.println("Producto: " + codigo);
            System.out.println("Operación: " + operacion);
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
        // PASO 8: CONSISTENCIA FINAL DEL INVENTARIO
        //************************************************************

        System.out.println();
        System.out.println("PASO 8: CONSISTENCIA FINAL");
        System.out.println("======================================");

        for (int i = 0; i < productos.length; i++) {

            String codigo = productos[i].getCodigoProducto();

            int total = inventario.consultarCantidadTotal(codigo);
            int reservadas =
                    inventario.consultarCantidadReservada(codigo);
            int disponibles = inventario.consultarDisponibles(codigo);

            int totalEsperado = totalesEsperados[i];
            int reservadasEsperadas = reservasEsperadas[i];
            int disponiblesEsperados =
                    totalEsperado - reservadasEsperadas;

            boolean correcto = total == totalEsperado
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

        if (inventario.getCantidadProductos() != 10) {
            errores++;
        }

        //************************************************************
        // RESULTADO FINAL
        //************************************************************

        System.out.println();
        System.out.println("RESUMEN FINAL DE LA PRUEBA 3");
        System.out.println("======================================");
        System.out.println("Productos registrados: "
                + inventario.getCantidadProductos());
        System.out.println("Reservas iniciales solicitadas: 15");
        System.out.println("Reservas insuficientes verificadas: 6");
        System.out.println("Liberaciones realizadas: 8");
        System.out.println("Descuentos realizados: 10");
        System.out.println("Reposiciones realizadas: 4");
        System.out.println("Nuevas reservas solicitadas: 4");
        System.out.println("Operaciones inválidas verificadas: 8");
        System.out.println("Errores encontrados: " + errores);

        if (errores == 0) {
            System.out.println("RESULTADO: PRUEBA 3 APROBADA");
        } else {
            System.out.println("RESULTADO: PRUEBA 3 FALLIDA");
        }
    }
}
