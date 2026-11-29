package convitec.ventas;

// Permite acceder al gestor de pedidos de cada sede.
import convitec.pedidos.GestorPedidos;

// Permite crear y consultar los pedidos.
import convitec.modelo.Pedido;

// Permite crear sedes independientes.
import convitec.modelo.Sede;

// Permite verificar el estado de los pedidos.
import convitec.modelo.EstadoPedido;

// Clase encargada de probar el metodo obtenerPedido(int indice),
// utilizando la lista enlazada existente en GestorPedidos,
// y verificando que las consultas no modifiquen los pedidos.
public class PruebaObtenerPedido {

    // Almacena la cantidad de pruebas exitosas.
    private static int correctas = 0;

    // Almacena la cantidad de pruebas incorrectas.
    private static int incorrectas = 0;


    //**********************************************************************
    // METODO PRINCIPAL
    //**********************************************************************

    // Ejecuta las pruebas del metodo obtenerPedido(int indice).
    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("PRUEBAS DEL METODO OBTENER PEDIDO");
        System.out.println("========================================");

        // Clase Sede, constructor.
        // Crea dos sedes independientes.
        Sede alajuela = new Sede("ALA", "Alajuela");
        Sede sanJose = new Sede("SJO", "San Jose");

        // Clase GestorPedidos, constructor.
        // Cada sede administra sus propios pedidos.
        GestorPedidos gestorAlajuela = new GestorPedidos(alajuela);
        GestorPedidos gestorSanJose = new GestorPedidos(sanJose);


        //******************************************************************
        // PRUEBA 1: CONSULTAR UNA LISTA VACIA
        //******************************************************************

        System.out.println("\nPRUEBA 1: CONSULTAR UNA LISTA VACIA");

        validarIndiceInvalido(gestorAlajuela, 0);


        //******************************************************************
        // PRUEBA 2: REGISTRAR CINCO PEDIDOS
        //******************************************************************

        System.out.println("\nPRUEBA 2: REGISTRAR CINCO PEDIDOS");

        // Clase Pedido, constructor.
        // Crea cinco pedidos con diferentes destinos.
        Pedido pedido1 = new Pedido("ALA-001", "Heredia");
        Pedido pedido2 = new Pedido("ALA-002", "Cartago");
        Pedido pedido3 = new Pedido("ALA-003", "San Jose");
        Pedido pedido4 = new Pedido("ALA-004", "Orotina");
        Pedido pedido5 = new Pedido("ALA-005", "Puntarenas");

        // Clase GestorPedidos, metodo registrarPedido().
        // Registra los cinco pedidos en la sede de Alajuela.
        boolean registro1 = gestorAlajuela.registrarPedido(pedido1);
        boolean registro2 = gestorAlajuela.registrarPedido(pedido2);
        boolean registro3 = gestorAlajuela.registrarPedido(pedido3);
        boolean registro4 = gestorAlajuela.registrarPedido(pedido4);
        boolean registro5 = gestorAlajuela.registrarPedido(pedido5);

        validar(
                "Registro de cinco pedidos",
                true,
                registro1 && registro2 && registro3
                        && registro4 && registro5
                        && gestorAlajuela.getCantidadPedidos() == 5
        );


        //******************************************************************
        // PRUEBA 3: CONSULTAR EL PRIMER PEDIDO
        //******************************************************************

        System.out.println("\nPRUEBA 3: CONSULTAR EL PRIMER PEDIDO");

        // Clase GestorPedidos, metodo obtenerPedido(int indice).
        // Consulta el pedido almacenado en la posicion cero.
        validar(
                "Primer pedido",
                "ALA-001",
                gestorAlajuela.obtenerPedido(0).getId()
        );


        //******************************************************************
        // PRUEBA 4: CONSULTAR UN PEDIDO INTERMEDIO
        //******************************************************************

        System.out.println("\nPRUEBA 4: CONSULTAR UN PEDIDO INTERMEDIO");

        // Clase GestorPedidos, metodo obtenerPedido(int indice).
        // Consulta el pedido almacenado en la posicion dos.
        validar(
                "Pedido intermedio",
                "ALA-003",
                gestorAlajuela.obtenerPedido(2).getId()
        );


        //******************************************************************
        // PRUEBA 5: CONSULTAR EL ULTIMO PEDIDO
        //******************************************************************

        System.out.println("\nPRUEBA 5: CONSULTAR EL ULTIMO PEDIDO");

        // Clase GestorPedidos, metodo obtenerPedido(int indice).
        // Consulta el pedido almacenado en la posicion cuatro.
        validar(
                "Ultimo pedido",
                "ALA-005",
                gestorAlajuela.obtenerPedido(4).getId()
        );


        //******************************************************************
        // PRUEBA 6: CONSULTAR TODOS LOS PEDIDOS
        //******************************************************************

        System.out.println("\nPRUEBA 6: CONSULTAR TODOS LOS PEDIDOS");

        // Almacena las referencias originales para compararlas,
        // sin crear otra lista enlazada de pedidos.
        Pedido[] pedidosEsperados = {
                pedido1, pedido2, pedido3, pedido4, pedido5
        };

        // Permite verificar el orden de los pedidos.
        boolean ordenCorrecto =
                gestorAlajuela.getCantidadPedidos() == pedidosEsperados.length;

        // Recorre los pedidos registrados mediante su indice.
        for (int i = 0; i < gestorAlajuela.getCantidadPedidos(); i++) {

            // Clase GestorPedidos, metodo obtenerPedido(int indice).
            Pedido pedido = gestorAlajuela.obtenerPedido(i);

            System.out.println("Indice: " + i);
            System.out.println("Pedido: " + pedido.getId());
            System.out.println("Destino: " + pedido.getDestino());
            System.out.println("Estado: " + pedido.getEstado());
            System.out.println("----------------------------------------");

            // Comprueba que se obtenga el mismo objeto registrado,
            // y no una copia o un pedido diferente.
            if (i >= pedidosEsperados.length
                    || pedido != pedidosEsperados[i]) {

                ordenCorrecto = false;
            }
        }

        validar(
                "Orden y referencias de los pedidos",
                true,
                ordenCorrecto
        );


        //******************************************************************
        // PRUEBA 7: CONSULTAR UN INDICE NEGATIVO
        //******************************************************************

        System.out.println("\nPRUEBA 7: CONSULTAR UN INDICE NEGATIVO");

        validarIndiceInvalido(gestorAlajuela, -1);


        //******************************************************************
        // PRUEBA 8: CONSULTAR UN INDICE IGUAL AL TAMANO
        //******************************************************************

        System.out.println("\nPRUEBA 8: INDICE IGUAL AL TAMANO");

        validarIndiceInvalido(gestorAlajuela, 5);


        //******************************************************************
        // PRUEBA 9: CONSULTAR UN INDICE SUPERIOR AL TAMANO
        //******************************************************************

        System.out.println("\nPRUEBA 9: INDICE SUPERIOR AL TAMANO");

        validarIndiceInvalido(gestorAlajuela, 100);


        //******************************************************************
        // PRUEBA 10: INDEPENDENCIA ENTRE SEDES
        //******************************************************************

        System.out.println("\nPRUEBA 10: INDEPENDENCIA ENTRE SEDES");

        // Clase Pedido, constructor.
        // Crea un pedido correspondiente a San Jose.
        Pedido pedidoSanJose = new Pedido("SJO-001", "Cartago");

        // Clase GestorPedidos, metodo registrarPedido().
        // Registra el pedido en la sede de San Jose.
        boolean registroSanJose =
                gestorSanJose.registrarPedido(pedidoSanJose);

        // Clase GestorPedidos, metodo obtenerPedido(int indice).
        // Consulta el indice cero de ambas sedes.
        Pedido resultadoAlajuela = gestorAlajuela.obtenerPedido(0);
        Pedido resultadoSanJose = gestorSanJose.obtenerPedido(0);

        System.out.println("Pedido de Alajuela: "
                + resultadoAlajuela.getId());

        System.out.println("Pedido de San Jose: "
                + resultadoSanJose.getId());

        System.out.println("Cantidad de pedidos de Alajuela: "
                + gestorAlajuela.getCantidadPedidos());

        System.out.println("Cantidad de pedidos de San Jose: "
                + gestorSanJose.getCantidadPedidos());

        // Verifica que cada gestor conserve sus propios pedidos.
        validar(
                "Independencia entre sedes",
                true,
                registroSanJose
                        && resultadoAlajuela == pedido1
                        && resultadoSanJose == pedidoSanJose
                        && gestorAlajuela.getCantidadPedidos() == 5
                        && gestorSanJose.getCantidadPedidos() == 1
        );


        //******************************************************************
        // PRUEBA 11: CONSERVACION DE LA CANTIDAD DE PEDIDOS
        //******************************************************************

        System.out.println("\nPRUEBA 11: CONSERVACION DE PEDIDOS");

        // Comprueba que las consultas realizadas no hayan
        // agregado ni eliminado pedidos de ninguna sede.
        validar(
                "Conservacion de la cantidad de pedidos",
                true,
                gestorAlajuela.getCantidadPedidos() == 5
                        && gestorSanJose.getCantidadPedidos() == 1
        );


        //******************************************************************
        // PRUEBA 12: CONSERVACION DE LOS ESTADOS
        //******************************************************************

        System.out.println("\nPRUEBA 12: CONSERVACION DE LOS ESTADOS");

        // Permite verificar que los estados no hayan cambiado.
        boolean estadosCorrectos = true;

        // Recorre los pedidos registrados en Alajuela.
        for (int i = 0; i < gestorAlajuela.getCantidadPedidos(); i++) {

            // Clase GestorPedidos, metodo obtenerPedido(int indice).
            Pedido pedido = gestorAlajuela.obtenerPedido(i);

            System.out.println("Pedido: " + pedido.getId()
                    + " | Estado: " + pedido.getEstado());

            // Clase Pedido, metodo getEstado().
            // Comprueba que cada pedido conserve su estado inicial.
            if (pedido.getEstado() != EstadoPedido.PENDIENTE) {

                estadosCorrectos = false;
            }
        }

        // Consulta el pedido registrado en San Jose.
        Pedido pedidoConsultadoSanJose =
                gestorSanJose.obtenerPedido(0);

        System.out.println("Pedido: "
                + pedidoConsultadoSanJose.getId()
                + " | Estado: "
                + pedidoConsultadoSanJose.getEstado());

        // Comprueba tambien el estado del pedido de San Jose.
        if (pedidoConsultadoSanJose.getEstado()
                != EstadoPedido.PENDIENTE) {

            estadosCorrectos = false;
        }

        validar(
                "Conservacion de los estados",
                true,
                estadosCorrectos
        );


        // Presenta el resultado general de las pruebas.
        mostrarResumen();
    }


    //**********************************************************************
    // METODO VALIDAR INDICE INVALIDO
    //**********************************************************************

    // Verifica que la consulta de un indice invalido,
    // genere la excepcion correspondiente de ListaEnlazada.
    private static void validarIndiceInvalido(
            GestorPedidos gestor, int indice) {

        // Permite identificar si se genero la excepcion esperada.
        boolean excepcionGenerada = false;

        System.out.println("Indice solicitado: " + indice);

        try {

            // Clase GestorPedidos, metodo obtenerPedido(int indice).
            // Intenta consultar un indice invalido.
            gestor.obtenerPedido(indice);

        } catch (IndexOutOfBoundsException e) {

            // Registra que se genero la excepcion esperada.
            excepcionGenerada = true;

            System.out.println("Excepcion: "
                    + e.getClass().getSimpleName());
        }

        validar(
                "Generacion de excepcion",
                true,
                excepcionGenerada
        );
    }


    //**********************************************************************
    // METODO VALIDAR RESULTADO
    //**********************************************************************

    // Compara el resultado esperado con el resultado obtenido,
    // y contabiliza las pruebas correctas e incorrectas.
    private static void validar(
            String descripcion, Object esperado, Object obtenido) {

        System.out.println("Validacion: " + descripcion);
        System.out.println("Resultado esperado: " + esperado);
        System.out.println("Resultado obtenido: " + obtenido);

        // Compara los resultados de la prueba.
        if (esperado.equals(obtenido)) {

            // Incrementa la cantidad de pruebas correctas.
            correctas++;

            System.out.println("Resultado: EXITOSO");

        } else {

            // Incrementa la cantidad de pruebas incorrectas.
            incorrectas++;

            System.out.println("Resultado: INCORRECTO");
        }

        System.out.println("----------------------------------------");
    }


    //**********************************************************************
    // METODO MOSTRAR RESUMEN
    //**********************************************************************

    // Presenta la cantidad total de pruebas ejecutadas,
    // los resultados correctos e incorrectos,
    // y el porcentaje de exito.
    private static void mostrarResumen() {

        // Calcula la cantidad total de pruebas realizadas.
        int total = correctas + incorrectas;

        // Calcula el porcentaje de pruebas exitosas.
        double porcentaje = total == 0
                ? 0
                : (correctas * 100.0) / total;

        System.out.println("\n========================================");
        System.out.println("RESUMEN GENERAL DE PRUEBAS");
        System.out.println("========================================");

        System.out.println("Pruebas ejecutadas: " + total);
        System.out.println("Pruebas correctas: " + correctas);
        System.out.println("Pruebas incorrectas: " + incorrectas);

        System.out.printf(
                "Porcentaje de exito: %.2f%%%n", porcentaje
        );

        // Comprueba que las doce pruebas sean exitosas.
        if (incorrectas == 0 && total == 12) {

            System.out.println("RESULTADO GENERAL: EXITOSO");

        } else {

            System.out.println("RESULTADO GENERAL: INCORRECTO");

            throw new AssertionError(
                    "No se completaron correctamente todas las pruebas"
            );
        }

        System.out.println("========================================");
    }
}