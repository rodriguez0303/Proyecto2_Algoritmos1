package convitec.configuracion;

import convitec.inventario.ExistenciaProducto;
import convitec.inventario.InventarioGlobal;
import convitec.mensajeria.GestorMensajeria;
import convitec.modelo.Sede;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

//*****************************************************
// OBJETIVO DE LA PRUEBA
//*****************************************************
// Verificar que las reservas concurrentes entre sedes
// respeten las existencias disponibles de cada producto.
//
// 1. Dos empleados de una misma sede solicitan productos.
// 2. Dos empleados de diferentes sedes solicitan productos.
// 3. Se realizan reservas con existencias suficientes.
// 4. Se realizan reservas con existencias insuficientes.
// 5. Se realizan reservas que agotan las existencias.
// 6. Se realizan reservas sobre productos agotados.
//
// También se verifica que:
// - No existan cantidades disponibles negativas.
// - No se reserven más unidades de las disponibles.
// - Las cantidades reservadas coincidan con las aceptadas.
// - La comunicación se realice mediante RabbitMQ.

// Clase que verifica la concurrencia de las reservas
// realizadas entre diferentes sedes de ConviTEC.
public class PruebaConcurrenciaEntreSedes {

    // Contadores de las pruebas realizadas.
    private static int pruebasExitosas = 0;
    private static int pruebasFallidas = 0;

    public static void main(String[] args) throws Exception {

        System.out.println("========================================");
        System.out.println("PRUEBAS DE CONCURRENCIA ENTRE SEDES");
        System.out.println("========================================");

        // Identificador para evitar utilizar colas de
        // pruebas anteriores o de sedes reales.
        String identificador =
                String.valueOf(System.currentTimeMillis());

        // 1. Se crean las tres sedes de prueba.
        Sede alajuela = new Sede(
                "PRUEBA_ALAJUELA_" + identificador,
                "Alajuela");

        Sede liberia = new Sede(
                "PRUEBA_LIBERIA_" + identificador,
                "Liberia");

        Sede cartago = new Sede(
                "PRUEBA_CARTAGO_" + identificador,
                "Cartago");

        // 2. Se crea un gestor de mensajeria por sede.
        GestorMensajeria gestorAlajuela =
                new GestorMensajeria(alajuela.getCodigo());

        GestorMensajeria gestorLiberia =
                new GestorMensajeria(liberia.getCodigo());

        GestorMensajeria gestorCartago =
                new GestorMensajeria(cartago.getCodigo());

        // 3. Se crea un inventario global independiente
        // para cada sede.
        InventarioGlobal globalAlajuela =
                new InventarioGlobal(alajuela, gestorAlajuela);

        InventarioGlobal globalLiberia =
                new InventarioGlobal(liberia, gestorLiberia);

        InventarioGlobal globalCartago =
                new InventarioGlobal(cartago, gestorCartago);

        try {

            // 4. Se registran los productos en Alajuela.
            // Cada prueba utiliza un producto diferente
            // para no afectar las siguientes pruebas.
            alajuela.getInventario().registrarProducto(
                    new ExistenciaProducto("P001", 20));

            alajuela.getInventario().registrarProducto(
                    new ExistenciaProducto("P002", 10));

            alajuela.getInventario().registrarProducto(
                    new ExistenciaProducto("P003", 10));

            alajuela.getInventario().registrarProducto(
                    new ExistenciaProducto("P004", 0));

            alajuela.getInventario().registrarProducto(
                    new ExistenciaProducto("P005", 15));

            alajuela.getInventario().registrarProducto(
                    new ExistenciaProducto("P006", 30));

            alajuela.getInventario().registrarProducto(
                    new ExistenciaProducto("P007", 20));

            // 5. Se registran replicas independientes
            // de Alajuela en Liberia y Cartago.
            globalLiberia.registrarSede(
                    new Sede(alajuela.getCodigo(), "Alajuela"));

            globalCartago.registrarSede(
                    new Sede(alajuela.getCodigo(), "Alajuela"));

            // 6. Se establece la conexion con RabbitMQ.
            gestorAlajuela.conectar(
                    "localhost", 5672, "guest", "guest");

            gestorLiberia.conectar(
                    "localhost", 5672, "guest", "guest");

            gestorCartago.conectar(
                    "localhost", 5672, "guest", "guest");

            System.out.println();
            System.out.println("CONEXIONES ESTABLECIDAS");
            System.out.println("Alajuela: "
                    + gestorAlajuela.estaConectado());
            System.out.println("Liberia: "
                    + gestorLiberia.estaConectado());
            System.out.println("Cartago: "
                    + gestorCartago.estaConectado());

            // 7. Cada sede comienza a escuchar su cola.
            gestorAlajuela.iniciarEscucha();
            gestorLiberia.iniciarEscucha();
            gestorCartago.iniciarEscucha();

            // 8. Alajuela comunica sus existencias.
            globalAlajuela.sincronizar();

            // 9. Se ejecutan las pruebas correspondientes
            // a dos empleados de una misma sede.

            ejecutarPrueba(
                    1,
                    "Misma sede - Existencias suficientes",
                    alajuela,
                    globalLiberia,
                    globalLiberia,
                    "P001",
                    20, 5, 8, 2, 7);

            ejecutarPrueba(
                    2,
                    "Misma sede - Existencias insuficientes",
                    alajuela,
                    globalLiberia,
                    globalLiberia,
                    "P002",
                    10, 7, 7, 1, 3);

            ejecutarPrueba(
                    3,
                    "Misma sede - Agotamiento exacto",
                    alajuela,
                    globalLiberia,
                    globalLiberia,
                    "P003",
                    10, 4, 6, 2, 0);

            ejecutarPrueba(
                    4,
                    "Misma sede - Producto agotado",
                    alajuela,
                    globalLiberia,
                    globalLiberia,
                    "P004",
                    0, 1, 2, 0, 0);

            // 10. Se ejecutan las pruebas correspondientes
            // a empleados de diferentes sedes.

            ejecutarPrueba(
                    5,
                    "Diferentes sedes - Existencias insuficientes",
                    alajuela,
                    globalLiberia,
                    globalCartago,
                    "P005",
                    15, 10, 10, 1, 5);

            ejecutarPrueba(
                    6,
                    "Diferentes sedes - Existencias suficientes",
                    alajuela,
                    globalLiberia,
                    globalCartago,
                    "P006",
                    30, 12, 15, 2, 3);

            ejecutarPrueba(
                    7,
                    "Diferentes sedes - Agotamiento exacto",
                    alajuela,
                    globalLiberia,
                    globalCartago,
                    "P007",
                    20, 10, 10, 2, 0);

        } finally {

            try {

                // 11. Se permite que RabbitMQ termine de procesar
                // los mensajes pendientes antes de cerrar las conexiones.
                System.out.println();
                System.out.println("Esperando mensajes pendientes...");

                Thread.sleep(2000);

            } finally {

                // 12. Se cierran las conexiones de las tres sedes.
                gestorLiberia.cerrar();
                gestorCartago.cerrar();
                gestorAlajuela.cerrar();

                System.out.println();
                System.out.println("Conexiones cerradas.");
            }
        }

        // 12. Se muestran los resultados finales.
        System.out.println();
        System.out.println("========================================");
        System.out.println("RESULTADO FINAL");
        System.out.println("========================================");

        System.out.println("Total de pruebas: "
                + (pruebasExitosas + pruebasFallidas));

        System.out.println("Pruebas exitosas: "
                + pruebasExitosas);

        System.out.println("Pruebas fallidas: "
                + pruebasFallidas);

        // Se informa un error de ejecucion si alguna
        // de las pruebas no obtuvo el resultado esperado.
        if (pruebasFallidas > 0) {
            throw new AssertionError(
                    "Existen pruebas de concurrencia fallidas.");
        }
    }

    //*****************************************************
    // METODO PARA EJECUTAR UNA PRUEBA DE CONCURRENCIA
    //*****************************************************

    private static void ejecutarPrueba(
            int numeroPrueba,
            String descripcion,
            Sede sedeDestino,
            InventarioGlobal solicitante1,
            InventarioGlobal solicitante2,
            String codigoProducto,
            int cantidadInicial,
            int cantidad1,
            int cantidad2,
            int aceptadasEsperadas,
            int disponiblesEsperados)
            throws InterruptedException {

        System.out.println();
        System.out.println("========================================");
        System.out.println("PRUEBA " + numeroPrueba);
        System.out.println(descripcion);
        System.out.println("========================================");

        // 1. Se consulta el inventario real de Alajuela
        // exclusivamente para verificar la prueba.
        int disponiblesAntes = sedeDestino.getInventario()
                .consultarDisponibles(codigoProducto);

        System.out.println("Producto: " + codigoProducto);
        System.out.println("Sede destino: "
                + sedeDestino.getNombre());
        System.out.println("Existencias iniciales: "
                + disponiblesAntes);

        System.out.println();

        System.out.println("Empleado 1 - "
                + solicitante1.getSedeLocal().getNombre()
                + " solicita: " + cantidad1);

        System.out.println("Empleado 2 - "
                + solicitante2.getSedeLocal().getNombre()
                + " solicita: " + cantidad2);

        // 2. Se crea un arreglo para almacenar el
        // resultado de las dos solicitudes.
        boolean[] resultados = new boolean[2];

        // Se almacenan posibles errores de los hilos.
        Exception[] errores = new Exception[2];

        // 3. Se utilizan tres controles de sincronizacion.
        // preparados: espera que ambos empleados esten listos.
        // inicio: permite que ambos comiencen la solicitud.
        // fin: espera que ambos empleados terminen.
        CountDownLatch preparados = new CountDownLatch(2);
        CountDownLatch inicio = new CountDownLatch(1);
        CountDownLatch fin = new CountDownLatch(2);

        // 4. Se crea el hilo correspondiente al empleado 1.
        Thread empleado1 = new Thread(() -> {

            try {

                // Se informa que el empleado esta listo.
                preparados.countDown();

                // Se espera la autorizacion para comenzar.
                inicio.await();

                // Se solicita la reserva mediante RabbitMQ.
                resultados[0] = solicitante1.reservarEnSede(
                        sedeDestino.getCodigo(),
                        codigoProducto,
                        cantidad1);

            } catch (Exception e) {

                errores[0] = e;

            } finally {

                // Se informa que el empleado termino.
                fin.countDown();
            }

        }, "Empleado-1");

        // 5. Se crea el hilo correspondiente al empleado 2.
        Thread empleado2 = new Thread(() -> {

            try {

                preparados.countDown();

                inicio.await();

                // Se solicita la reserva mediante RabbitMQ.
                resultados[1] = solicitante2.reservarEnSede(
                        sedeDestino.getCodigo(),
                        codigoProducto,
                        cantidad2);

            } catch (Exception e) {

                errores[1] = e;

            } finally {

                fin.countDown();
            }

        }, "Empleado-2");

        // 6. Se inician los dos hilos.
        empleado1.start();
        empleado2.start();

        // 7. Se espera que ambos empleados esten listos.
        boolean ambosPreparados =
                preparados.await(5, TimeUnit.SECONDS);

        // 8. Se permite que ambos realicen la solicitud.
        inicio.countDown();

        // 9. Se espera que las dos solicitudes finalicen.
        boolean finalizaron =
                fin.await(15, TimeUnit.SECONDS);

        // Se evita continuar si los hilos no finalizaron.
        if (!ambosPreparados || !finalizaron) {

            empleado1.interrupt();
            empleado2.interrupt();

            pruebasFallidas++;

            throw new IllegalStateException(
                    "Se excedio el tiempo de espera.");
        }

        // 10. Se cuentan las reservas aceptadas.
        int reservasAceptadas = 0;
        int unidadesAceptadas = 0;

        if (resultados[0]) {

            reservasAceptadas++;
            unidadesAceptadas += cantidad1;
        }

        if (resultados[1]) {

            reservasAceptadas++;
            unidadesAceptadas += cantidad2;
        }

        // 11. Se consulta la disponibilidad final.
        int disponiblesDespues = sedeDestino.getInventario()
                .consultarDisponibles(codigoProducto);

        // Se calcula la cantidad de unidades apartadas
        // a partir de la disminucion de disponibilidad.
        int unidadesApartadas =
                disponiblesAntes - disponiblesDespues;

        // 12. Se muestran los resultados obtenidos.
        System.out.println();
        System.out.println("RESULTADOS DE LAS SOLICITUDES");

        System.out.println("Empleado 1: "
                + (resultados[0] ? "ACEPTADA" : "RECHAZADA"));

        System.out.println("Empleado 2: "
                + (resultados[1] ? "ACEPTADA" : "RECHAZADA"));

        System.out.println("Reservas aceptadas: "
                + reservasAceptadas);

        System.out.println("Unidades apartadas: "
                + unidadesApartadas);

        System.out.println("Unidades disponibles: "
                + disponiblesDespues);

        // 13. Se muestran los resultados esperados.
        System.out.println();
        System.out.println("RESULTADO ESPERADO");

        System.out.println("Reservas aceptadas: "
                + aceptadasEsperadas);

        System.out.println("Unidades apartadas: "
                + (cantidadInicial - disponiblesEsperados));

        System.out.println("Unidades disponibles: "
                + disponiblesEsperados);

        // 14. Se verifica la consistencia del inventario.
        boolean inventarioConsistente =
                disponiblesAntes == cantidadInicial
                        && disponiblesDespues >= 0
                        && unidadesApartadas >= 0
                        && unidadesApartadas <= cantidadInicial
                        && unidadesApartadas == unidadesAceptadas
                        && unidadesApartadas + disponiblesDespues
                        == cantidadInicial;

        System.out.println();
        System.out.println("Inventario consistente: "
                + inventarioConsistente);

        // Se muestran posibles excepciones.
        for (int i = 0; i < errores.length; i++) {

            if (errores[i] != null) {

                System.out.println("Error empleado "
                        + (i + 1) + ": "
                        + errores[i].getMessage());
            }
        }

        // 15. Se determina el resultado de la prueba.
        if (reservasAceptadas == aceptadasEsperadas
                && disponiblesDespues == disponiblesEsperados
                && inventarioConsistente
                && errores[0] == null
                && errores[1] == null) {

            pruebasExitosas++;

            System.out.println("Resultado: PRUEBA EXITOSA.");

        } else {

            pruebasFallidas++;

            System.out.println("Resultado: PRUEBA FALLIDA.");
        }
    }
}