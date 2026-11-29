
package convitec.inventario;

import convitec.modelo.Sede;

//************************************************************
// PRUEBA: VALIDAR EL MÉTODO contieneProducto()
//************************************************************

// Objetivo:
// Comprobar que el nuevo método permite identificar
// productos registrados sin modificar las funciones
// existentes de Sede, Inventario y ExistenciaProducto.
//
// Datos de prueba:
// Se crean dos sedes con inventarios independientes.
// Se registran productos con diferentes cantidades.
// Se realizan reservas, cancelaciones, ventas
// y reposiciones de mercancía.
//
// Resultado esperado:
// El método debe devolver true para productos registrados
// y false para productos inexistentes o códigos inválidos.
//
// Las operaciones anteriores deben seguir funcionando.
// Las cantidades totales, reservadas y disponibles
// deben coincidir con los resultados esperados.
//
// No se modifican las clases durante la prueba.

public class PruebaContieneProducto {

    // Guarda la cantidad de validaciones realizadas.
    private static int validaciones = 0;

    // Guarda la cantidad de errores encontrados.
    private static int errores = 0;

    //************************************************************
    // MÉTODO PRINCIPAL
    //************************************************************

    public static void main(String[] args) {

        System.out.println("======================================");
        System.out.println(" PRUEBA: CONTIENE PRODUCTO");
        System.out.println("======================================");

        //************************************************************
        // PASO 1: CREAR DOS SEDES
        //************************************************************

        titulo("PASO 1: CREAR SEDES INDEPENDIENTES");

        Sede sanJose = new Sede("S001", "San José");
        Sede cartago = new Sede("S002", "Cartago");

        Inventario inventarioSJ = sanJose.getInventario();
        Inventario inventarioCA = cartago.getInventario();

        comprobar(
                "Las sedes tienen inventarios diferentes",
                inventarioSJ != inventarioCA
        );

        //************************************************************
        // PASO 2: REGISTRAR PRODUCTOS
        //************************************************************

        titulo("PASO 2: REGISTRAR PRODUCTOS");

        ExistenciaProducto laptopSJ =
                new ExistenciaProducto("P001", 100);

        ExistenciaProducto monitorSJ =
                new ExistenciaProducto("P002", 50);

        ExistenciaProducto laptopCA =
                new ExistenciaProducto("P001", 30);

        comprobar(
                "Registrar P001 en San José",
                inventarioSJ.registrarProducto(laptopSJ)
        );

        comprobar(
                "Registrar P002 en San José",
                inventarioSJ.registrarProducto(monitorSJ)
        );

        comprobar(
                "Registrar P001 en Cartago",
                inventarioCA.registrarProducto(laptopCA)
        );

        //************************************************************
        // PASO 3: CONSULTAR PRODUCTOS REGISTRADOS
        //************************************************************

        titulo("PASO 3: CONSULTAR PRODUCTOS EXISTENTES");

        comprobar(
                "San José contiene P001",
                inventarioSJ.contieneProducto("P001")
        );

        comprobar(
                "San José contiene P002",
                inventarioSJ.contieneProducto("P002")
        );

        comprobar(
                "Cartago contiene P001",
                inventarioCA.contieneProducto("P001")
        );

        //************************************************************
        // PASO 4: CONSULTAR PRODUCTOS INEXISTENTES
        //************************************************************

        titulo("PASO 4: CONSULTAR PRODUCTOS INEXISTENTES");

        comprobar(
                "San José no contiene P999",
                !inventarioSJ.contieneProducto("P999")
        );

        comprobar(
                "Cartago no contiene P002",
                !inventarioCA.contieneProducto("P002")
        );

        comprobar(
                "Un código null debe devolver false",
                !inventarioSJ.contieneProducto(null)
        );

        comprobar(
                "Un código vacío debe devolver false",
                !inventarioSJ.contieneProducto("")
        );

        comprobar(
                "Un código con espacios debe devolver false",
                !inventarioSJ.contieneProducto("   ")
        );

        //************************************************************
        // PASO 5: RESERVAR PRODUCTOS
        //************************************************************

        titulo("PASO 5: RESERVAR UNIDADES");

        boolean reservaSJ =
                inventarioSJ.reservarProducto("P001", 40);

        boolean reservaCA =
                inventarioCA.reservarProducto("P001", 10);

        comprobar(
                "Reservar 40 unidades en San José",
                reservaSJ
        );

        comprobar(
                "Reservar 10 unidades en Cartago",
                reservaCA
        );

        comprobar(
                "P001 sigue registrado después de reservar",
                inventarioSJ.contieneProducto("P001")
        );

        verificarCantidades(
                "San José - P001 después de reservar",
                inventarioSJ, "P001", 100, 40, 60
        );

        verificarCantidades(
                "Cartago - P001 después de reservar",
                inventarioCA, "P001", 30, 10, 20
        );

        //************************************************************
        // PASO 6: LIBERAR RESERVAS
        //************************************************************

        titulo("PASO 6: LIBERAR RESERVAS");

        inventarioSJ.liberarReserva("P001", 15);

        verificarCantidades(
                "San José - P001 después de liberar",
                inventarioSJ, "P001", 100, 25, 75
        );

        comprobar(
                "P001 continúa registrado después de liberar",
                inventarioSJ.contieneProducto("P001")
        );

        //************************************************************
        // PASO 7: CONFIRMAR UNA VENTA
        //************************************************************

        titulo("PASO 7: CONFIRMAR VENTA");

        inventarioSJ.descontarReserva("P001", 20);

        verificarCantidades(
                "San José - P001 después de vender",
                inventarioSJ, "P001", 80, 5, 75
        );

        comprobar(
                "P001 continúa registrado después de vender",
                inventarioSJ.contieneProducto("P001")
        );

        //************************************************************
        // PASO 8: AGREGAR MERCANCÍA
        //************************************************************

        titulo("PASO 8: AGREGAR NUEVAS UNIDADES");

        inventarioSJ.agregarUnidades("P001", 50);

        verificarCantidades(
                "San José - P001 después de reponer",
                inventarioSJ, "P001", 130, 5, 125
        );

        comprobar(
                "P001 continúa registrado después de reponer",
                inventarioSJ.contieneProducto("P001")
        );

        //************************************************************
        // PASO 9: VALIDAR INDEPENDENCIA ENTRE SEDES
        //************************************************************

        titulo("PASO 9: VALIDAR INVENTARIOS INDEPENDIENTES");

        verificarCantidades(
                "Cartago no fue afectado por San José",
                inventarioCA, "P001", 30, 10, 20
        );

        verificarCantidades(
                "Monitor P002 no fue afectado",
                inventarioSJ, "P002", 50, 0, 50
        );

        comprobar(
                "Cartago continúa sin registrar P002",
                !inventarioCA.contieneProducto("P002")
        );

        //************************************************************
        // PASO 10: PRODUCTO CON CERO UNIDADES
        //************************************************************

        titulo("PASO 10: PRODUCTO SIN EXISTENCIAS");

        ExistenciaProducto teclado =
                new ExistenciaProducto("P003", 0);

        comprobar(
                "Registrar P003 con cero unidades",
                inventarioSJ.registrarProducto(teclado)
        );

        comprobar(
                "P003 existe aunque no tenga unidades",
                inventarioSJ.contieneProducto("P003")
        );

        verificarCantidades(
                "P003 sin unidades",
                inventarioSJ, "P003", 0, 0, 0
        );

        comprobar(
                "No se pueden reservar unidades inexistentes",
                !inventarioSJ.reservarProducto("P003", 1)
        );

        //************************************************************
        // PASO 11: VALIDACIÓN FINAL
        //************************************************************

        titulo("PASO 11: VALIDACIÓN FINAL");

        verificarCantidades(
                "San José - P001",
                inventarioSJ, "P001", 130, 5, 125
        );

        verificarCantidades(
                "San José - P002",
                inventarioSJ, "P002", 50, 0, 50
        );

        verificarCantidades(
                "San José - P003",
                inventarioSJ, "P003", 0, 0, 0
        );

        verificarCantidades(
                "Cartago - P001",
                inventarioCA, "P001", 30, 10, 20
        );

        comprobar(
                "San José tiene tres productos registrados",
                inventarioSJ.getCantidadProductos() == 3
        );

        comprobar(
                "Cartago tiene un producto registrado",
                inventarioCA.getCantidadProductos() == 1
        );

        // Se comprueba que los objetos originales
        // coincidan con las consultas del inventario.
        comprobar(
                "ExistenciaProducto P001 coincide con Inventario",
                laptopSJ.getCantidadTotal() == 130
                        && laptopSJ.getCantidadReservada() == 5
                        && laptopSJ.getCantidadDisponible() == 125
        );

        comprobar(
                "ExistenciaProducto P002 conserva sus cantidades",
                monitorSJ.getCantidadTotal() == 50
                        && monitorSJ.getCantidadReservada() == 0
                        && monitorSJ.getCantidadDisponible() == 50
        );

        comprobar(
                "ExistenciaProducto P001 de Cartago es independiente",
                laptopCA.getCantidadTotal() == 30
                        && laptopCA.getCantidadReservada() == 10
                        && laptopCA.getCantidadDisponible() == 20
        );

        //************************************************************
        // RESULTADO FINAL
        //************************************************************

        titulo("RESULTADO FINAL");

        System.out.println("Validaciones realizadas: "
                + validaciones);

        System.out.println("Errores encontrados: " + errores);

        if (errores == 0) {

            System.out.println();
            System.out.println("RESULTADO: PRUEBA APROBADA");
            System.out.println("El método contieneProducto funciona.");
            System.out.println("Las reservas siguen funcionando.");
            System.out.println("Las cancelaciones siguen funcionando.");
            System.out.println("Las ventas siguen funcionando.");
            System.out.println("Las reposiciones siguen funcionando.");
            System.out.println("Las sedes conservan sus inventarios.");
            System.out.println("Las cantidades finales son correctas.");

        } else {

            System.out.println();
            System.out.println("RESULTADO: PRUEBA FALLIDA");
            System.out.println("Revisar las validaciones con ERROR.");
        }
    }

    //************************************************************
    // MÉTODO: MOSTRAR ENCABEZADOS
    //************************************************************

    // Muestra el nombre de cada etapa.
    private static void titulo(String texto) {

        System.out.println();
        System.out.println("======================================");
        System.out.println(texto);
        System.out.println("======================================");
    }

    //************************************************************
    // MÉTODO: COMPROBAR RESULTADOS
    //************************************************************

    // Compara el resultado obtenido con el esperado.
    private static void comprobar(
            String descripcion, boolean correcto) {

        validaciones++;

        System.out.println("PRUEBA: " + descripcion);
        System.out.println("Resultado esperado: CORRECTO");
        System.out.println("Resultado obtenido: "
                + (correcto ? "CORRECTO" : "ERROR"));

        if (!correcto) {
            errores++;
        }

        System.out.println("--------------------------------------");
    }

    //************************************************************
    // MÉTODO: VERIFICAR CANTIDADES
    //************************************************************

    // Comprueba que las cantidades totales, reservadas
    // y disponibles coincidan con los valores esperados.
    private static void verificarCantidades(
            String descripcion,
            Inventario inventario,
            String codigo,
            int totalEsperado,
            int reservadoEsperado,
            int disponibleEsperado) {

        int totalObtenido =
                inventario.consultarCantidadTotal(codigo);

        int reservadoObtenido =
                inventario.consultarCantidadReservada(codigo);

        int disponibleObtenido =
                inventario.consultarDisponibles(codigo);

        boolean correcto =
                totalObtenido == totalEsperado
                        && reservadoObtenido == reservadoEsperado
                        && disponibleObtenido == disponibleEsperado;

        validaciones++;

        System.out.println("PRUEBA: " + descripcion);
        System.out.println("Producto: " + codigo);
        System.out.println("Total esperado: " + totalEsperado);
        System.out.println("Total obtenido: " + totalObtenido);
        System.out.println("Reservadas esperadas: "
                + reservadoEsperado);
        System.out.println("Reservadas obtenidas: "
                + reservadoObtenido);
        System.out.println("Disponibles esperadas: "
                + disponibleEsperado);
        System.out.println("Disponibles obtenidas: "
                + disponibleObtenido);

        System.out.println("Resultado: "
                + (correcto ? "CORRECTO" : "ERROR"));

        if (!correcto) {
            errores++;
        }

        System.out.println("--------------------------------------");
    }
}
