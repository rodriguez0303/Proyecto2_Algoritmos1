
package convitec.configuracion;

import convitec.inventario.Inventario;
import convitec.inventario.ExistenciaProducto;
import convitec.modelo.Sede;
import convitec.modelo.Pedido;
import convitec.modelo.DetallePedido;
import convitec.pedidos.GestorPedidos;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;

// Comprueba el comportamiento de una sede cuando varios empleados
// realizan reservas, consultas y pedidos simultaneamente.
public class PruebaConcurrenciaLocal {

    private static int exitosas = 0;
    private static int fallidas = 0;

    public static void main(String[] args) throws InterruptedException {

        System.out.println("========================================");
        System.out.println("PRUEBAS DE CONCURRENCIA LOCAL");
        System.out.println("========================================");

        probarReservasSuficientes();
        probarReservasInsuficientes();
        probarAgotamientoExistencias();
        probarCincoEmpleados();
        probarProductosDiferentes();
        probarPedidosRepetidos();
        probarMultiplesPedidos();
        probarUltimaUnidad();
        probarCancelacionPedido();
        probarConsultasSimultaneas();

        System.out.println("\n========================================");
        System.out.println("RESUMEN FINAL");
        System.out.println("========================================");
        System.out.println("Total de pruebas: " + (exitosas + fallidas));
        System.out.println("Pruebas exitosas: " + exitosas);
        System.out.println("Pruebas fallidas: " + fallidas);
    }

    // PRUEBA 1. Reservas con existencias suficientes.
    private static void probarReservasSuficientes()
            throws InterruptedException {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que dos empleados de una misma sede puedan
        // reservar simultaneamente unidades del mismo producto
        // cuando existen suficientes unidades disponibles.
        //
        // Condiciones de la prueba:
        // 1. El producto P001 tiene 20 unidades disponibles.
        // 2. El empleado 1 solicita 7 unidades.
        // 3. El empleado 2 solicita 6 unidades.
        //
        // Tambien se verifica que:
        // Ambas reservas sean aceptadas.
        // La cantidad total se mantenga en 20 unidades.
        // La cantidad reservada sea de 13 unidades.
        // La cantidad disponible sea de 7 unidades.

        titulo("1. RESERVAS CON EXISTENCIAS SUFICIENTES");

        Inventario inventario = crearInventario(20);

        boolean[] resultados = ejecutarReservas(
                inventario,
                new String[]{"P001", "P001"},
                new int[]{7, 6}
        );

        mostrarInventario(inventario, "P001");

        System.out.println("Resultado esperado: 2 reservas aceptadas y 7 disponibles.");

        validar(contarAceptadas(resultados) == 2
                && inventario.consultarDisponibles("P001") == 7
                && inventario.consultarCantidadReservada("P001") == 13);
    }

    // PRUEBA 2. Reservas con existencias insuficientes.
    private static void probarReservasInsuficientes()
            throws InterruptedException {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que dos empleados de una misma sede no puedan
        // reservar simultaneamente una cantidad de unidades
        // superior a las existencias disponibles.
        //
        // Condiciones de la prueba:
        // 1. El producto P001 tiene 10 unidades disponibles.
        // 2. El empleado 1 solicita 7 unidades.
        // 3. El empleado 2 solicita 6 unidades.
        // 4. La cantidad solicitada entre ambos es de 13 unidades.
        //
        // Tambien se verifica que:
        // Solamente una de las reservas sea aceptada.
        // La otra reserva sea rechazada.
        // No se reserven mas unidades de las existentes.
        // La cantidad disponible corresponda a las unidades
        // restantes despues de aceptar una de las reservas.
        //
        // Cualquiera de los empleados puede obtener la reserva,
        // dependiendo del orden de ejecucion de los hilos.

        titulo("2. RESERVAS CON EXISTENCIAS INSUFICIENTES");

        Inventario inventario = crearInventario(10);

        boolean[] resultados = ejecutarReservas(
                inventario,
                new String[]{"P001", "P001"},
                new int[]{7, 6}
        );

        mostrarInventario(inventario, "P001");

        int reservadas = resultados[0] ? 7 : 6;

        System.out.println("Resultado esperado: solamente una reserva aceptada.");

        validar(contarAceptadas(resultados) == 1
                && inventario.consultarCantidadReservada("P001") == reservadas
                && inventario.consultarDisponibles("P001") == 10 - reservadas);
    }

    // PRUEBA 3. Agotamiento de existencias.
    private static void probarAgotamientoExistencias() {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que cuando un empleado reserva todas las
        // existencias disponibles de un producto, otro empleado
        // de la misma sede no pueda reservar ese mismo producto.
        //
        // Condiciones de la prueba:
        // 1. El producto P001 tiene 10 unidades disponibles.
        // 2. El empleado 1 solicita las 10 unidades.
        // 3. El empleado 2 solicita una unidad del mismo producto.
        //
        // Tambien se verifica que:
        // La primera reserva sea aceptada.
        // La segunda reserva sea rechazada.
        // La cantidad reservada sea de 10 unidades.
        // La cantidad disponible sea de 0 unidades.
        // No se generen existencias negativas.
        //
        // Las solicitudes se realizan consecutivamente para
        // garantizar que el empleado 1 reserve primero.

        titulo("3. AGOTAMIENTO DE EXISTENCIAS");

        Inventario inventario = crearInventario(10);

        boolean empleado1 = inventario.reservarProducto("P001", 10);
        boolean empleado2 = inventario.reservarProducto("P001", 1);

        System.out.println("Empleado 1 solicita 10: " + empleado1);
        System.out.println("Empleado 2 solicita 1: " + empleado2);

        mostrarInventario(inventario, "P001");

        System.out.println("Resultado esperado: primera aceptada, segunda rechazada.");

        validar(empleado1 && !empleado2
                && inventario.consultarDisponibles("P001") == 0
                && inventario.consultarCantidadReservada("P001") == 10);
    }

    // PRUEBA 4. Cinco empleados simultaneos.
    private static void probarCincoEmpleados()
            throws InterruptedException {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que cinco empleados de una misma sede puedan
        // realizar solicitudes simultaneas sobre un mismo
        // producto sin generar inconsistencias en el inventario.
        //
        // Condiciones de la prueba:
        // 1. El producto P001 tiene 20 unidades disponibles.
        // 2. Cada empleado solicita 5 unidades.
        // 3. Se realizan 5 solicitudes simultaneas.
        // 4. La cantidad total solicitada es de 25 unidades.
        //
        // Tambien se verifica que:
        // Solamente cuatro reservas sean aceptadas.
        // Una de las reservas sea rechazada.
        // La cantidad reservada sea de 20 unidades.
        // La cantidad disponible sea de 0 unidades.
        // No se supere la cantidad total de existencias.

        titulo("4. CINCO EMPLEADOS SIMULTANEOS");

        Inventario inventario = crearInventario(20);

        boolean[] resultados = ejecutarReservas(
                inventario,
                new String[]{"P001", "P001", "P001", "P001", "P001"},
                new int[]{5, 5, 5, 5, 5}
        );

        mostrarInventario(inventario, "P001");

        System.out.println("Resultado esperado: 4 aceptadas y 1 rechazada.");

        validar(contarAceptadas(resultados) == 4
                && inventario.consultarDisponibles("P001") == 0
                && inventario.consultarCantidadReservada("P001") == 20);
    }

    // PRUEBA 5. Solicitudes de productos diferentes.
    private static void probarProductosDiferentes()
            throws InterruptedException {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que varios empleados de una misma sede puedan
        // realizar reservas simultaneas de productos diferentes
        // sin afectar las existencias de los otros productos.
        //
        // Condiciones de la prueba:
        // 1. Se registran cinco productos diferentes.
        // 2. Cada producto tiene 10 unidades disponibles.
        // 3. El empleado 1 solicita 3 unidades de P001.
        // 4. El empleado 2 solicita 4 unidades de P002.
        // 5. El empleado 3 solicita 5 unidades de P003.
        // 6. El empleado 4 solicita 6 unidades de P004.
        // 7. El empleado 5 solicita 7 unidades de P005.
        //
        // Tambien se verifica que:
        // Las cinco reservas sean aceptadas.
        // Cada producto mantenga sus propias existencias.
        // Las reservas de un producto no afecten a los demas.
        // Las cantidades disponibles y reservadas de cada
        // producto correspondan a las solicitudes realizadas.

        titulo("5. SOLICITUDES DE PRODUCTOS DIFERENTES");

        Inventario inventario = new Inventario();

        String[] codigos = {
                "P001", "P002", "P003", "P004", "P005"
        };

        int[] cantidades = {3, 4, 5, 6, 7};

        // Registra cinco productos con diez unidades cada uno.
        for (String codigo : codigos) {
            inventario.registrarProducto(
                    new ExistenciaProducto(codigo, 10)
            );
        }

        boolean[] resultados = ejecutarReservas(
                inventario, codigos, cantidades
        );

        boolean correcto = contarAceptadas(resultados) == 5;

        // Comprueba las existencias de cada producto.
        for (int i = 0; i < codigos.length; i++) {

            mostrarInventario(inventario, codigos[i]);

            if (inventario.consultarDisponibles(codigos[i])
                    != 10 - cantidades[i]
                    || inventario.consultarCantidadReservada(codigos[i])
                    != cantidades[i]) {

                correcto = false;
            }
        }

        System.out.println("Resultado esperado: 5 reservas aceptadas.");

        validar(correcto);
    }

    // PRUEBA 6. Varios pedidos del mismo articulo.
    private static void probarPedidosRepetidos() {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que un empleado pueda registrar y confirmar
        // varios pedidos consecutivos de un mismo producto,
        // siempre que existan suficientes unidades disponibles.
        //
        // Condiciones de la prueba:
        // 1. Se crea la sede Liberia.
        // 2. El producto P001 tiene 20 unidades disponibles.
        // 3. El pedido PED001 solicita 8 unidades.
        // 4. El pedido PED002 solicita 7 unidades.
        // 5. El pedido PED003 solicita 6 unidades.
        //
        // Tambien se verifica que:
        // Los primeros dos pedidos sean confirmados.
        // El tercer pedido sea rechazado por falta de existencias.
        // La cantidad reservada sea de 15 unidades.
        // La cantidad disponible sea de 5 unidades.
        // La solicitud rechazada no altere las existencias
        // correspondientes a los pedidos anteriores.
        //
        // Esta prueba utiliza GestorPedidos para comprobar
        // el registro y la confirmacion de los pedidos.

        titulo("6. VARIOS PEDIDOS DEL MISMO ARTICULO");

        Sede sede = new Sede("LIBERIA", "Sede Liberia");

        sede.getInventario().registrarProducto(
                new ExistenciaProducto("P001", 20)
        );

        GestorPedidos gestor = new GestorPedidos(sede);

        boolean pedido1 = realizarPedido(gestor, "PED001", 8);
        boolean pedido2 = realizarPedido(gestor, "PED002", 7);
        boolean pedido3 = realizarPedido(gestor, "PED003", 6);

        System.out.println("Pedido 1 solicita 8: " + pedido1);
        System.out.println("Pedido 2 solicita 7: " + pedido2);
        System.out.println("Pedido 3 solicita 6: " + pedido3);

        mostrarInventario(sede.getInventario(), "P001");

        System.out.println("Resultado esperado: 2 confirmados y 1 rechazado.");

        validar(pedido1 && pedido2 && !pedido3
                && sede.getInventario().consultarDisponibles("P001") == 5
                && sede.getInventario().consultarCantidadReservada("P001") == 15);
    }

    // PRUEBA 7. Multiples pedidos simultaneos.
    private static void probarMultiplesPedidos()
            throws InterruptedException {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que varios empleados de una misma sede puedan
        // registrar y confirmar multiples pedidos simultaneamente
        // sobre un mismo producto, sin superar las existencias
        // disponibles en el inventario.
        //
        // Condiciones de la prueba:
        // 1. Se crea la sede Liberia.
        // 2. El producto P001 tiene 30 unidades disponibles.
        // 3. Se simulan cinco empleados mediante hilos.
        // 4. Cada empleado realiza cuatro pedidos.
        // 5. Cada pedido solicita dos unidades.
        // 6. Se realizan 20 pedidos en total.
        // 7. La cantidad total solicitada es de 40 unidades.
        //
        // Tambien se verifica que:
        // Solamente 15 pedidos sean confirmados.
        // Los otros 5 pedidos sean rechazados.
        // La cantidad reservada sea de 30 unidades.
        // La cantidad disponible sea de 0 unidades.
        // No se reserven mas unidades de las existentes.
        // No se generen existencias negativas.
        //
        // El orden de confirmacion de los pedidos puede variar
        // dependiendo del orden de ejecucion de los hilos.

        titulo("7. MULTIPLES PEDIDOS SIMULTANEOS");

        Sede sede = new Sede("LIBERIA", "Sede Liberia");

        sede.getInventario().registrarProducto(
                new ExistenciaProducto("P001", 30)
        );

        GestorPedidos gestor = new GestorPedidos(sede);

        Thread[] empleados = new Thread[5];
        boolean[] resultados = new boolean[20];

        CountDownLatch preparados = new CountDownLatch(5);
        CountDownLatch inicio = new CountDownLatch(1);

        for (int i = 0; i < empleados.length; i++) {

            final int empleado = i;

            empleados[i] = new Thread(() -> {

                preparados.countDown();

                try {

                    inicio.await();

                    // Cada empleado registra cuatro pedidos.
                    for (int j = 0; j < 4; j++) {

                        int posicion = empleado * 4 + j;

                        String id = "PED-" + (empleado + 1)
                                + "-" + (j + 1);

                        resultados[posicion] =
                                realizarPedido(gestor, id, 2);

                        System.out.println(
                                "Empleado " + (empleado + 1)
                                        + " - Pedido " + id
                                        + ": " + resultados[posicion]
                        );
                    }

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                }
            });

            empleados[i].start();
        }

        // Espera a que todos los empleados esten preparados.
        preparados.await();

        // Permite que todos comiencen a realizar pedidos.
        inicio.countDown();

        for (Thread empleado : empleados) {
            empleado.join();
        }

        int aceptadas = contarAceptadas(resultados);

        System.out.println("Pedidos confirmados: " + aceptadas);
        System.out.println("Pedidos rechazados: " + (20 - aceptadas));

        mostrarInventario(sede.getInventario(), "P001");

        System.out.println("Resultado esperado: 15 confirmados y 5 rechazados.");

        validar(aceptadas == 15
                && sede.getInventario().consultarDisponibles("P001") == 0
                && sede.getInventario().consultarCantidadReservada("P001") == 30);
    }

    // PRUEBA 8. Reserva de la ultima unidad.
    private static void probarUltimaUnidad()
            throws InterruptedException {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que cuando dos empleados de una misma sede
        // intentan reservar simultaneamente la ultima unidad
        // disponible de un producto, solamente uno de ellos
        // pueda realizar la reserva.
        //
        // Condiciones de la prueba:
        // 1. El producto P001 tiene una unidad disponible.
        // 2. El empleado 1 solicita una unidad.
        // 3. El empleado 2 solicita una unidad.
        // 4. Ambas solicitudes se ejecutan mediante hilos.
        //
        // Tambien se verifica que:
        // Solamente una reserva sea aceptada.
        // La otra reserva sea rechazada.
        // La misma unidad no sea reservada dos veces.
        // La cantidad reservada sea de una unidad.
        // La cantidad disponible sea de 0 unidades.
        // No se generen existencias negativas.

        titulo("8. RESERVA DE LA ULTIMA UNIDAD");

        Inventario inventario = crearInventario(1);

        boolean[] resultados = ejecutarReservas(
                inventario,
                new String[]{"P001", "P001"},
                new int[]{1, 1}
        );

        mostrarInventario(inventario, "P001");

        System.out.println("Resultado esperado: solamente una reserva aceptada.");

        validar(contarAceptadas(resultados) == 1
                && inventario.consultarDisponibles("P001") == 0
                && inventario.consultarCantidadReservada("P001") == 1);
    }

    // PRUEBA 9. Cancelacion y nuevo pedido.
    private static void probarCancelacionPedido() {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que cuando se cancela un pedido confirmado,
        // las unidades reservadas sean liberadas y puedan ser
        // utilizadas posteriormente por otro empleado.
        //
        // Condiciones de la prueba:
        // 1. Se crea la sede Liberia.
        // 2. El producto P001 tiene 10 unidades disponibles.
        // 3. El primer pedido solicita las 10 unidades.
        // 4. El segundo pedido solicita 5 unidades.
        // 5. Se cancela el primer pedido.
        // 6. Se registra un nuevo pedido de 5 unidades.
        //
        // Tambien se verifica que:
        // El primer pedido sea confirmado.
        // El segundo pedido sea rechazado por falta de existencias.
        // La cancelacion del primer pedido sea exitosa.
        // Las 10 unidades reservadas vuelvan a estar disponibles.
        // El nuevo pedido pueda ser confirmado.
        // La cantidad reservada final sea de 5 unidades.
        // La cantidad disponible final sea de 5 unidades.

        titulo("9. CANCELACION Y NUEVO PEDIDO");

        Sede sede = new Sede("LIBERIA", "Sede Liberia");

        sede.getInventario().registrarProducto(
                new ExistenciaProducto("P001", 10)
        );

        GestorPedidos gestor = new GestorPedidos(sede);

        boolean pedido1 = realizarPedido(gestor, "PED001", 10);

        boolean pedido2 = realizarPedido(gestor, "PED002", 5);

        boolean cancelado = gestor.cancelarPedido("PED001");

        int disponiblesTrasCancelar =
                sede.getInventario().consultarDisponibles("P001");

        boolean pedido3 = realizarPedido(gestor, "PED003", 5);

        System.out.println("Primer pedido: " + pedido1);
        System.out.println("Segundo pedido: " + pedido2);
        System.out.println("Cancelacion: " + cancelado);
        System.out.println("Disponibles tras cancelar: "
                + disponiblesTrasCancelar);
        System.out.println("Nuevo pedido: " + pedido3);

        mostrarInventario(sede.getInventario(), "P001");

        System.out.println("Resultado esperado: liberacion y nueva reserva exitosa.");

        validar(pedido1 && !pedido2 && cancelado && pedido3
                && disponiblesTrasCancelar == 10
                && sede.getInventario().consultarDisponibles("P001") == 5
                && sede.getInventario().consultarCantidadReservada("P001") == 5);
    }

    // PRUEBA 10. Consultas y reservas simultaneas.
    private static void probarConsultasSimultaneas()
            throws InterruptedException {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que varios empleados de una misma sede puedan
        // consultar las existencias de un producto mientras otros
        // empleados realizan reservas sobre ese mismo producto.
        //
        // Condiciones de la prueba:
        // 1. El producto P001 tiene 100 unidades disponibles.
        // 2. Se simulan cuatro empleados mediante hilos.
        // 3. Los empleados 1 y 2 realizan 25 reservas cada uno.
        // 4. Cada reserva solicita una unidad.
        // 5. Los empleados 3 y 4 realizan 100 consultas cada uno.
        // 6. Se realizan 50 reservas y 200 consultas en total.
        //
        // Tambien se verifica que:
        // Las 50 reservas sean aceptadas.
        // Las consultas devuelvan cantidades entre 50 y 100.
        // No se detecten cantidades negativas en las consultas.
        // La cantidad reservada final sea de 50 unidades.
        // La cantidad disponible final sea de 50 unidades.
        //
        // Esta prueba comprueba el comportamiento del inventario
        // ante consultas y reservas concurrentes, sin utilizar
        // conexiones reales desde navegadores web.

        titulo("10. CONSULTAS Y RESERVAS SIMULTANEAS");

        Inventario inventario = crearInventario(100);

        boolean[] resultados = new boolean[4];

        CountDownLatch preparados = new CountDownLatch(4);
        CountDownLatch inicio = new CountDownLatch(1);

        Thread[] empleados = new Thread[4];

        for (int i = 0; i < empleados.length; i++) {

            final int empleado = i;

            empleados[i] = new Thread(() -> {

                preparados.countDown();

                try {

                    inicio.await();

                    boolean correcto = true;

                    // Los primeros dos empleados realizan reservas.
                    if (empleado < 2) {

                        for (int j = 0; j < 25; j++) {

                            if (!inventario.reservarProducto("P001", 1)) {
                                correcto = false;
                            }
                        }

                    } else {

                        // Los otros dos empleados consultan el inventario.
                        for (int j = 0; j < 100; j++) {

                            int disponibles =
                                    inventario.consultarDisponibles("P001");

                            if (disponibles < 50 || disponibles > 100) {
                                correcto = false;
                            }
                        }
                    }

                    resultados[empleado] = correcto;

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                }
            });

            empleados[i].start();
        }

        preparados.await();
        inicio.countDown();

        for (Thread empleado : empleados) {
            empleado.join();
        }

        mostrarInventario(inventario, "P001");

        System.out.println("Consultas realizadas: 200");
        System.out.println("Reservas solicitadas: 50");
        System.out.println("Resultado esperado: 50 unidades disponibles.");

        validar(contarAceptadas(resultados) == 4
                && inventario.consultarDisponibles("P001") == 50
                && inventario.consultarCantidadReservada("P001") == 50);
    }

    //*****************************************************
    // METODOS AUXILIARES
    //*****************************************************

    // Crea un inventario independiente para cada prueba.
    private static Inventario crearInventario(int cantidad) {

        Inventario inventario = new Inventario();

        inventario.registrarProducto(
                new ExistenciaProducto("P001", cantidad)
        );

        return inventario;
    }

    // Registra y confirma un pedido mediante GestorPedidos.
    private static boolean realizarPedido(
            GestorPedidos gestor, String id, int cantidad) {

        Pedido pedido = new Pedido(id, "ALAJUELA");

        pedido.agregarDetalle(
                new DetallePedido(
                        "P001",
                        cantidad,
                        new BigDecimal("1000")
                )
        );

        if (!gestor.registrarPedido(pedido)) {
            return false;
        }

        return gestor.confirmarPedido(id);
    }

    // Ejecuta varias reservas utilizando hilos independientes.
    private static boolean[] ejecutarReservas(
            Inventario inventario,
            String[] codigos,
            int[] cantidades) throws InterruptedException {

        Thread[] empleados = new Thread[cantidades.length];
        boolean[] resultados = new boolean[cantidades.length];

        CountDownLatch preparados =
                new CountDownLatch(cantidades.length);

        CountDownLatch inicio = new CountDownLatch(1);

        for (int i = 0; i < empleados.length; i++) {

            final int posicion = i;

            empleados[i] = new Thread(() -> {

                preparados.countDown();

                try {

                    inicio.await();

                    resultados[posicion] =
                            inventario.reservarProducto(
                                    codigos[posicion],
                                    cantidades[posicion]
                            );

                    System.out.println(
                            "Empleado " + (posicion + 1)
                                    + " solicita " + cantidades[posicion]
                                    + " unidades de " + codigos[posicion]
                                    + ": " + resultados[posicion]
                    );

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();
                }
            });

            empleados[i].start();
        }

        preparados.await();
        inicio.countDown();

        // Espera a que todos los empleados terminen.
        for (Thread empleado : empleados) {
            empleado.join();
        }

        return resultados;
    }

    // Cuenta los resultados verdaderos.
    private static int contarAceptadas(boolean[] resultados) {

        int cantidad = 0;

        for (boolean resultado : resultados) {

            if (resultado) {
                cantidad++;
            }
        }

        return cantidad;
    }

    // Muestra el estado final de un producto.
    private static void mostrarInventario(
            Inventario inventario, String codigo) {

        System.out.println("Producto: " + codigo);

        System.out.println("Cantidad total: "
                + inventario.consultarCantidadTotal(codigo));

        System.out.println("Cantidad reservada: "
                + inventario.consultarCantidadReservada(codigo));

        System.out.println("Cantidad disponible: "
                + inventario.consultarDisponibles(codigo));
    }

    // Imprime el titulo de cada prueba.
    private static void titulo(String nombre) {

        System.out.println("\n========================================");
        System.out.println("PRUEBA " + nombre);
        System.out.println("========================================");
    }

    // Registra si el resultado obtenido coincide con el esperado.
    private static void validar(boolean resultado) {

        if (resultado) {

            exitosas++;
            System.out.println("Resultado: PRUEBA EXITOSA.");

        } else {

            fallidas++;
            System.out.println("Resultado: PRUEBA FALLIDA.");
        }
    }
}
