
package convitec.modelo;

import convitec.inventario.Inventario;
import convitec.inventario.ExistenciaProducto;

//*****************************************************
// PRUEBA 1: INTEGRACIÓN DE CUATRO SEDES
//*****************************************************

// Objetivo:
// Verificar que Sede, Inventario y ExistenciaProducto
// trabajen correctamente de manera integrada.
//
// Datos de prueba:
// 1. Se crean cuatro sedes independientes.
// 2. Se registran cinco productos en cada sede.
// 3. Se procesan dieciséis reservas de clientes.
// 4. Se intentan ocho reservas sin disponibilidad.
// 5. Se cancelan ocho reservas.
// 6. Se confirman doce ventas.
// 7. Se realizan ocho reposiciones de mercancía.
// 8. Se procesan ocho reservas adicionales.
// 9. Se comprueban operaciones inválidas.
// 10. Se verifica el inventario final de cada sede.
//
// Resultado esperado:
// Cada sede debe conservar su inventario independiente.
// Las reservas deben disminuir la disponibilidad.
// Las cancelaciones deben liberar unidades.
// Las ventas deben descontar unidades reservadas.
// Las reposiciones deben aumentar las existencias.
// Las operaciones inválidas no deben modificar datos.
//
// Los veinte registros finales deben coincidir
// con las cantidades esperadas.
//
// No se modifica Sede, Inventario,
// ExistenciaProducto ni ninguna otra clase.

public class PruebaSede {

    //*****************************************************
    // CONSTANTES Y DATOS DE PRUEBA
    //*****************************************************

    private static int errores = 0;
    private static int verificaciones = 0;

    private static final String[] CODIGOS = {
            "P001", "P002", "P003", "P004", "P005"
    };

    private static final String[] NOMBRES = {
            "San José", "Cartago", "Heredia", "Alajuela"
    };

    private static final String[] CODIGOS_SEDES = {
            "S001", "S002", "S003", "S004"
    };

    // Cantidades iniciales de cada sede.
    private static final int[][] INICIALES = {
            {100, 50, 80, 20, 0},
            {40, 100, 30, 60, 10},
            {70, 20, 120, 15, 5},
            {200, 40, 50, 0, 30}
    };

    // Resultados finales calculados a partir
    // de las operaciones de esta prueba.
    private static final int[][] TOTALES_FINALES = {
            {85, 50, 85, 15, 50},
            {110, 80, 30, 50, 35},
            {50, 20, 100, 50, 25},
            {150, 100, 35, 100, 25}
    };

    private static final int[][] RESERVAS_FINALES = {
            {5, 15, 45, 5, 30},
            {60, 10, 0, 10, 25},
            {5, 0, 10, 35, 18},
            {10, 70, 10, 70, 5}
    };

    //*****************************************************
    // MÉTODO PRINCIPAL
    //*****************************************************

    public static void main(String[] args) {

        System.out.println("======================================");
        System.out.println(" PRUEBA 1: INTEGRACIÓN DE SEDES");
        System.out.println("======================================");

        Sede[] sedes = new Sede[4];

        ExistenciaProducto[][] existencias =
                new ExistenciaProducto[4][5];

        // Estas matrices guardan el estado esperado
        // independientemente de los valores obtenidos.
        int[][] totales = new int[4][5];
        int[][] reservas = new int[4][5];

        //*****************************************************
        // PASO 1: CREAR LAS CUATRO SEDES
        //*****************************************************

        titulo("PASO 1: CREAR LAS CUATRO SEDES");

        for (int i = 0; i < sedes.length; i++) {

            // Se crea cada sede con su inventario.
            sedes[i] = new Sede(
                    CODIGOS_SEDES[i], NOMBRES[i]);

            boolean independiente = true;

            // Se verifica que las sedes anteriores
            // no compartan el mismo inventario.
            for (int j = 0; j < i; j++) {

                if (sedes[i].getInventario()
                        == sedes[j].getInventario()) {
                    independiente = false;
                }
            }

            boolean correcto =
                    sedes[i].getCodigo().equals(CODIGOS_SEDES[i])
                            && sedes[i].getNombre().equals(NOMBRES[i])
                            && sedes[i].getInventario() != null
                            && independiente;

            System.out.println("Sede creada: " + NOMBRES[i]);
            System.out.println("Código: " + CODIGOS_SEDES[i]);
            System.out.println("Inventario propio: " + independiente);

            resultado(correcto);
        }

        //*****************************************************
        // PASO 2: REGISTRAR PRODUCTOS
        //*****************************************************

        titulo("PASO 2: REGISTRAR PRODUCTOS");

        // Cada sede recibe cinco productos.
        // Los códigos se repiten entre sedes,
        // pero las cantidades son independientes.
        for (int i = 0; i < sedes.length; i++) {

            for (int j = 0; j < CODIGOS.length; j++) {

                int cantidad = INICIALES[i][j];

                existencias[i][j] =
                        new ExistenciaProducto(
                                CODIGOS[j], cantidad);

                boolean registrado =
                        sedes[i].getInventario()
                                .registrarProducto(existencias[i][j]);

                totales[i][j] = cantidad;
                reservas[i][j] = 0;

                System.out.println("Sede: " + NOMBRES[i]);
                System.out.println("Producto: " + CODIGOS[j]);
                System.out.println("Cantidad inicial: " + cantidad);
                System.out.println("Registro aceptado: " + registrado);

                resultado(registrado && verificarProducto(
                        sedes, existencias, totales, reservas, i, j));
            }
        }

        // Se verifica que cada sede tenga cinco productos.
        for (int i = 0; i < sedes.length; i++) {

            int cantidad =
                    sedes[i].getInventario().getCantidadProductos();

            System.out.println("Sede: " + NOMBRES[i]);
            System.out.println("Productos esperados: 5");
            System.out.println("Productos obtenidos: " + cantidad);

            resultado(cantidad == 5);
        }

        //*****************************************************
        // PASO 3: PROCESAR RESERVAS DE CLIENTES
        //*****************************************************

        titulo("PASO 3: RESERVAS DE CLIENTES");

        // Cada fila contiene:
        // posición de sede, posición de producto, cantidad.
        int[][] solicitudes = {
                {0, 0, 30}, {1, 0, 20},
                {2, 0, 40}, {3, 0, 100},
                {0, 1, 20}, {1, 1, 50},
                {2, 2, 60}, {3, 2, 25},
                {0, 2, 50}, {1, 3, 30},
                {2, 3, 10}, {3, 4, 15},
                {0, 3, 10}, {1, 4, 5},
                {2, 4, 3},  {3, 1, 20}
        };

        // Se procesan solicitudes de diferentes sedes
        // de forma intercalada, como en una jornada laboral.
        ejecutarOperaciones(
                sedes, existencias, totales, reservas,
                solicitudes, 1, true);

        //*****************************************************
        // PASO 4: RECHAZAR RESERVAS SIN DISPONIBILIDAD
        //*****************************************************

        titulo("PASO 4: RESERVAS SIN DISPONIBILIDAD");

        // Estas cantidades superan las unidades
        // disponibles de los productos correspondientes.
        int[][] rechazadas = {
                {0, 4, 1}, {1, 0, 30},
                {2, 3, 10}, {3, 3, 1},
                {0, 2, 40}, {1, 4, 6},
                {2, 4, 3}, {3, 4, 20}
        };

        ejecutarOperaciones(
                sedes, existencias, totales, reservas,
                rechazadas, 1, false);

        //*****************************************************
        // PASO 5: CANCELAR RESERVAS
        //*****************************************************

        titulo("PASO 5: CANCELAR RESERVAS");

        // Los clientes cancelan parte de sus reservas.
        // El total de existencias no debe disminuir.
        int[][] cancelaciones = {
                {0, 0, 10}, {1, 1, 20},
                {2, 2, 30}, {3, 0, 40},
                {0, 1, 5},  {1, 3, 10},
                {2, 0, 15}, {3, 4, 5}
        };

        ejecutarOperaciones(
                sedes, existencias, totales, reservas,
                cancelaciones, 2, true);

        //*****************************************************
        // PASO 6: CONFIRMAR VENTAS
        //*****************************************************

        titulo("PASO 6: CONFIRMAR VENTAS");

        // Se descuentan unidades que ya estaban
        // reservadas para los clientes.
        int[][] ventas = {
                {0, 0, 15}, {1, 0, 10},
                {2, 0, 20}, {3, 0, 50},
                {0, 2, 25}, {1, 1, 20},
                {2, 2, 20}, {3, 2, 15},
                {0, 3, 5},  {1, 3, 10},
                {2, 3, 5},  {3, 4, 5}
        };

        ejecutarOperaciones(
                sedes, existencias, totales, reservas,
                ventas, 3, true);

        //*****************************************************
        // PASO 7: RECIBIR NUEVA MERCANCÍA
        //*****************************************************

        titulo("PASO 7: RECIBIR NUEVA MERCANCÍA");

        // Se reponen productos en diferentes sedes.
        // Las reservas anteriores deben conservarse.
        int[][] reposiciones = {
                {0, 4, 50}, {1, 0, 80},
                {2, 3, 40}, {3, 3, 100},
                {0, 2, 30}, {1, 4, 25},
                {2, 4, 20}, {3, 1, 60}
        };

        ejecutarOperaciones(
                sedes, existencias, totales, reservas,
                reposiciones, 4, true);

        //*****************************************************
        // PASO 8: PROCESAR NUEVAS RESERVAS
        //*****************************************************

        titulo("PASO 8: NUEVAS RESERVAS");

        // Se comprueba que las unidades recibidas
        // puedan utilizarse para nuevas solicitudes.
        int[][] nuevasReservas = {
                {0, 4, 30}, {1, 0, 50},
                {2, 3, 30}, {3, 3, 70},
                {0, 2, 20}, {1, 4, 20},
                {2, 4, 15}, {3, 1, 50}
        };

        ejecutarOperaciones(
                sedes, existencias, totales, reservas,
                nuevasReservas, 1, true);

        //*****************************************************
        // PASO 9: VALIDAR OPERACIONES INVÁLIDAS
        //*****************************************************

        titulo("PASO 9: OPERACIONES INVÁLIDAS");

        // Se intenta reservar una cantidad negativa.
        ejecutarOperacion(
                sedes, existencias, totales, reservas,
                0, 0, -5, 1, false);

        // Se intenta reservar cero unidades.
        ejecutarOperacion(
                sedes, existencias, totales, reservas,
                1, 1, 0, 1, false);

        // Se intenta agregar una cantidad negativa.
        ejecutarOperacion(
                sedes, existencias, totales, reservas,
                2, 2, -10, 4, false);

        // Se intenta liberar más de lo reservado.
        ejecutarOperacion(
                sedes, existencias, totales, reservas,
                3, 4, 1000, 2, false);

        // Se intenta descontar más de lo reservado.
        ejecutarOperacion(
                sedes, existencias, totales, reservas,
                0, 1, 1000, 3, false);

        // Se intenta registrar un producto duplicado.
        boolean duplicado =
                sedes[0].getInventario().registrarProducto(
                        new ExistenciaProducto("P001", 500));

        System.out.println("PRUEBA: PRODUCTO DUPLICADO");
        System.out.println("Sede: San José");
        System.out.println("Producto: P001");
        System.out.println("Registro aceptado: " + duplicado);
        System.out.println("Resultado esperado: false");

        resultado(!duplicado && verificarTodos(
                sedes, existencias, totales, reservas));

        // Se intenta crear una sede con código vacío.
        boolean excepcion = false;

        try {
            new Sede("", "Sede inválida");
        } catch (IllegalArgumentException e) {
            excepcion = true;
        }

        System.out.println("PRUEBA: SEDE CON CÓDIGO VACÍO");
        System.out.println("Excepción esperada: true");
        System.out.println("Excepción obtenida: " + excepcion);
        resultado(excepcion);

        // Se intenta crear una sede sin nombre.
        excepcion = false;

        try {
            new Sede("S999", null);
        } catch (IllegalArgumentException e) {
            excepcion = true;
        }

        System.out.println("PRUEBA: SEDE SIN NOMBRE");
        System.out.println("Excepción esperada: true");
        System.out.println("Excepción obtenida: " + excepcion);
        resultado(excepcion);

        //*****************************************************
        // PASO 10: VERIFICAR LOS CUATRO INVENTARIOS
        //*****************************************************

        titulo("PASO 10: VERIFICACIÓN FINAL");

        for (int i = 0; i < sedes.length; i++) {

            System.out.println();
            System.out.println("SEDE: " + NOMBRES[i]);
            System.out.println("Código: " + CODIGOS_SEDES[i]);
            System.out.println("--------------------------------------");

            for (int j = 0; j < CODIGOS.length; j++) {

                Inventario inventario =
                        sedes[i].getInventario();

                int total =
                        inventario.consultarCantidadTotal(CODIGOS[j]);

                int reservadas =
                        inventario.consultarCantidadReservada(CODIGOS[j]);

                int disponibles =
                        inventario.consultarDisponibles(CODIGOS[j]);

                int totalEsperado = TOTALES_FINALES[i][j];
                int reservadoEsperado = RESERVAS_FINALES[i][j];
                int disponibleEsperado =
                        totalEsperado - reservadoEsperado;

                boolean correcto =
                        total == totalEsperado
                                && reservadas == reservadoEsperado
                                && disponibles == disponibleEsperado
                                && verificarProducto(
                                sedes, existencias,
                                totales, reservas, i, j);

                System.out.println("Producto: " + CODIGOS[j]);
                System.out.println("Total esperado: " + totalEsperado);
                System.out.println("Total obtenido: " + total);
                System.out.println("Reservadas esperadas: "
                        + reservadoEsperado);
                System.out.println("Reservadas obtenidas: " + reservadas);
                System.out.println("Disponibles esperadas: "
                        + disponibleEsperado);
                System.out.println("Disponibles obtenidas: "
                        + disponibles);

                resultado(correcto);
            }
        }

        //*****************************************************
        // PASO 11: RESULTADO FINAL
        //*****************************************************

        titulo("RESULTADO FINAL DE LA PRUEBA");

        System.out.println("Sedes evaluadas: 4");
        System.out.println("Productos por sede: 5");
        System.out.println("Registros iniciales: 20");
        System.out.println("Reservas iniciales: 16");
        System.out.println("Reservas rechazadas: 8");
        System.out.println("Cancelaciones: 8");
        System.out.println("Ventas confirmadas: 12");
        System.out.println("Reposiciones: 8");
        System.out.println("Nuevas reservas: 8");
        System.out.println("Validaciones realizadas: "
                + verificaciones);
        System.out.println("Errores encontrados: " + errores);

        if (errores == 0) {

            System.out.println();
            System.out.println("PRUEBA APROBADA:");
            System.out.println("Las cuatro sedes tienen inventarios propios.");
            System.out.println("Los veinte productos fueron registrados.");
            System.out.println("Las reservas modificaron las cantidades correctas.");
            System.out.println("Las cancelaciones liberaron las unidades.");
            System.out.println("Las ventas descontaron las existencias.");
            System.out.println("Las reposiciones aumentaron las cantidades.");
            System.out.println("Las operaciones inválidas fueron rechazadas.");
            System.out.println("Los inventarios conservaron su independencia.");
            System.out.println("Las cantidades finales son correctas.");

        } else {

            System.out.println();
            System.out.println("PRUEBA NO APROBADA:");
            System.out.println("Una o más validaciones no se cumplieron.");
            System.out.println("Revisar las operaciones marcadas como ERROR.");
        }
    }

    //*****************************************************
    // MÉTODO: MOSTRAR ENCABEZADO
    //*****************************************************

    // Muestra el nombre de cada etapa de la prueba.
    private static void titulo(String nombre) {

        System.out.println();
        System.out.println("======================================");
        System.out.println(" " + nombre);
        System.out.println("======================================");
    }

    //*****************************************************
    // MÉTODO: REGISTRAR RESULTADO
    //*****************************************************

    // Indica si una operación fue correcta.
    // También contabiliza los errores encontrados.
    private static void resultado(boolean correcto) {

        verificaciones++;

        System.out.println("Resultado: "
                + (correcto ? "CORRECTO" : "ERROR"));
        System.out.println("--------------------------------------");

        if (!correcto) {
            errores++;
        }
    }

    //*****************************************************
    // MÉTODO: EJECUTAR VARIAS OPERACIONES
    //*****************************************************

    // Recorre las solicitudes y ejecuta cada operación.
    // Los datos indican la sede, el producto y la cantidad.
    private static void ejecutarOperaciones(
            Sede[] sedes,
            ExistenciaProducto[][] existencias,
            int[][] totales,
            int[][] reservas,
            int[][] operaciones,
            int tipo,
            boolean debeAceptar) {

        for (int[] operacion : operaciones) {

            ejecutarOperacion(
                    sedes, existencias, totales, reservas,
                    operacion[0], operacion[1],
                    operacion[2], tipo, debeAceptar);
        }
    }

    //*****************************************************
    // MÉTODO: EJECUTAR UNA OPERACIÓN
    //*****************************************************

    // Ejecuta una reserva, liberación, venta o reposición.
    // Compara el estado anterior y posterior con los
    // valores esperados de las cuatro sedes.
    private static void ejecutarOperacion(
            Sede[] sedes,
            ExistenciaProducto[][] existencias,
            int[][] totales,
            int[][] reservas,
            int sede,
            int producto,
            int cantidad,
            int tipo,
            boolean debeAceptar) {

        Inventario inventario = sedes[sede].getInventario();
        String codigo = CODIGOS[producto];

        int totalAntes = inventario.consultarCantidadTotal(codigo);
        int reservadoAntes =
                inventario.consultarCantidadReservada(codigo);
        int disponibleAntes =
                inventario.consultarDisponibles(codigo);

        // Se guardan los resultados esperados antes
        // de ejecutar la operación.
        int totalEsperadoAntes = totales[sede][producto];
        int reservadoEsperadoAntes = reservas[sede][producto];

        boolean estadoAnteriorCorrecto =
                verificarTodos(sedes, existencias, totales, reservas);

        boolean aceptada = false;
        boolean excepcion = false;

        String nombreOperacion = "";

        try {

            if (tipo == 1) {

                nombreOperacion = "RESERVAR PRODUCTO";

                aceptada = inventario.reservarProducto(
                        codigo, cantidad);

            } else if (tipo == 2) {

                nombreOperacion = "LIBERAR RESERVA";

                inventario.liberarReserva(codigo, cantidad);
                aceptada = true;

            } else if (tipo == 3) {

                nombreOperacion = "CONFIRMAR VENTA";

                inventario.descontarReserva(codigo, cantidad);
                aceptada = true;

            } else if (tipo == 4) {

                nombreOperacion = "AGREGAR UNIDADES";

                inventario.agregarUnidades(codigo, cantidad);
                aceptada = true;
            }

        } catch (IllegalArgumentException e) {

            // Se registra la excepción para comprobar
            // si era la respuesta esperada.
            excepcion = true;
        }

        // Se actualizan únicamente los valores esperados
        // de las operaciones que debían ser aceptadas.
        if (debeAceptar) {

            if (tipo == 1) {

                reservas[sede][producto] += cantidad;

            } else if (tipo == 2) {

                reservas[sede][producto] -= cantidad;

            } else if (tipo == 3) {

                totales[sede][producto] -= cantidad;
                reservas[sede][producto] -= cantidad;

            } else if (tipo == 4) {

                totales[sede][producto] += cantidad;
            }
        }

        int totalDespues = inventario.consultarCantidadTotal(codigo);
        int reservadoDespues =
                inventario.consultarCantidadReservada(codigo);
        int disponibleDespues =
                inventario.consultarDisponibles(codigo);

        // Los métodos void deben generar excepción
        // cuando la operación es inválida.
        // reservarProducto debe devolver false.
        boolean respuestaCorrecta;

        if (tipo == 1) {

            respuestaCorrecta =
                    aceptada == debeAceptar && !excepcion;

        } else {

            respuestaCorrecta = debeAceptar
                    ? aceptada && !excepcion
                    : !aceptada && excepcion;
        }

        // Comprueba que todas las existencias,
        // incluso las de otras sedes, sean correctas.
        boolean estadoPosteriorCorrecto =
                verificarTodos(sedes, existencias, totales, reservas);

        boolean correcto =
                estadoAnteriorCorrecto
                        && totalAntes == totalEsperadoAntes
                        && reservadoAntes == reservadoEsperadoAntes
                        && disponibleAntes
                        == totalEsperadoAntes - reservadoEsperadoAntes
                        && respuestaCorrecta
                        && totalDespues == totales[sede][producto]
                        && reservadoDespues == reservas[sede][producto]
                        && disponibleDespues
                        == totales[sede][producto]
                        - reservas[sede][producto]
                        && estadoPosteriorCorrecto;

        System.out.println();
        System.out.println("PRUEBA: " + nombreOperacion);
        System.out.println("Sede: " + NOMBRES[sede]);
        System.out.println("Producto: " + codigo);
        System.out.println("Cantidad solicitada: " + cantidad);
        System.out.println("Debe aceptar: " + debeAceptar);
        System.out.println("Operación aceptada: " + aceptada);
        System.out.println("Excepción recibida: " + excepcion);

        System.out.println("ANTES DE LA OPERACIÓN:");
        System.out.println("Total: " + totalAntes);
        System.out.println("Reservadas: " + reservadoAntes);
        System.out.println("Disponibles: " + disponibleAntes);

        System.out.println("DESPUÉS DE LA OPERACIÓN:");
        System.out.println("Total esperado: "
                + totales[sede][producto]);
        System.out.println("Total obtenido: " + totalDespues);
        System.out.println("Reservadas esperadas: "
                + reservas[sede][producto]);
        System.out.println("Reservadas obtenidas: "
                + reservadoDespues);
        System.out.println("Disponibles esperadas: "
                + (totales[sede][producto]
                - reservas[sede][producto]));
        System.out.println("Disponibles obtenidas: "
                + disponibleDespues);
        System.out.println("Otras existencias correctas: "
                + estadoPosteriorCorrecto);

        resultado(correcto);
    }

    //*****************************************************
    // MÉTODO: VERIFICAR UN PRODUCTO
    //*****************************************************

    // Compara los valores de Inventario con los
    // valores esperados y con ExistenciaProducto.
    private static boolean verificarProducto(
            Sede[] sedes,
            ExistenciaProducto[][] existencias,
            int[][] totales,
            int[][] reservas,
            int sede,
            int producto) {

        Inventario inventario = sedes[sede].getInventario();
        ExistenciaProducto existencia =
                existencias[sede][producto];

        int total = inventario.consultarCantidadTotal(
                CODIGOS[producto]);

        int reservadas = inventario.consultarCantidadReservada(
                CODIGOS[producto]);

        int disponibles = inventario.consultarDisponibles(
                CODIGOS[producto]);

        return total == totales[sede][producto]
                && reservadas == reservas[sede][producto]
                && disponibles == total - reservadas
                && total >= 0
                && reservadas >= 0
                && reservadas <= total
                && existencia.getCantidadTotal() == total
                && existencia.getCantidadReservada() == reservadas
                && existencia.getCantidadDisponible() == disponibles;
    }

    //*****************************************************
    // MÉTODO: VERIFICAR TODAS LAS SEDES
    //*****************************************************

    // Comprueba los veinte registros para detectar
    // cambios incorrectos en cualquier inventario.
    private static boolean verificarTodos(
            Sede[] sedes,
            ExistenciaProducto[][] existencias,
            int[][] totales,
            int[][] reservas) {

        for (int i = 0; i < sedes.length; i++) {

            if (sedes[i].getInventario().getCantidadProductos() != 5) {
                return false;
            }

            for (int j = 0; j < CODIGOS.length; j++) {

                if (!verificarProducto(
                        sedes, existencias, totales, reservas,
                        i, j)) {
                    return false;
                }
            }
        }

        return true;
    }
}

