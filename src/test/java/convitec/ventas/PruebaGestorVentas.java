package convitec.ventas;

// Se importa la clase Sede del paquete modelo,
// para crear una sede con su propio inventario.
import convitec.modelo.Sede;

// Se importa la clase GestorPedidos del paquete pedidos,
// para administrar los pedidos y ventas de la sede.
import convitec.pedidos.GestorPedidos;

// Clase encargada de realizar las pruebas de GestorVentas,
// verificando los resultados esperados y obtenidos.
public class PruebaGestorVentas {

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("       PRUEBAS DE GESTOR DE VENTAS");
        System.out.println("========================================");

        // Clase Sede, constructor Sede(String codigo, String nombre).
        Sede sede = new Sede("ALA", "Alajuela");

        // Clase GestorPedidos, constructor GestorPedidos(Sede sedeLocal).
        GestorPedidos gestorPedidos = new GestorPedidos(sede);

        //**********************************************************************
        // PRUEBA 1: CREACIÓN DEL GESTOR DE VENTAS
        //**********************************************************************

        System.out.println("\nPRUEBA 1: CREACIÓN DEL GESTOR DE VENTAS");

        GestorVentas gestorVentas = new GestorVentas(gestorPedidos);

        System.out.println("Esperado: true");
        System.out.println("Obtenido: " + (gestorVentas != null));

        //**********************************************************************
        // PRUEBA 2: CREACIÓN CON UN GESTOR DE PEDIDOS NULL
        //**********************************************************************

        System.out.println("\nPRUEBA 2: GESTOR DE PEDIDOS NULL");

        System.out.println("Esperado: IllegalArgumentException");

        try {

            new GestorVentas(null);

            System.out.println("Obtenido: No se generó una excepción");
            System.out.println("Resultado: INCORRECTO");

        } catch (IllegalArgumentException e) {

            System.out.println("Obtenido: IllegalArgumentException");
            System.out.println("Mensaje: " + e.getMessage());
            System.out.println("Resultado: CORRECTO");
        }

        //**********************************************************************
        // PRUEBA 3: CONSULTAR EL CÓDIGO DE LA SEDE LOCAL
        //**********************************************************************

        System.out.println("\nPRUEBA 3: CÓDIGO DE LA SEDE LOCAL");

        String codigo = gestorVentas.getCodigoSedeLocal();

        System.out.println("Esperado: ALA");
        System.out.println("Obtenido: " + codigo);

        //**********************************************************************
        // PRUEBA 4: CONSULTAR LA CANTIDAD DE VENTAS
        //**********************************************************************

        System.out.println("\nPRUEBA 4: CANTIDAD DE VENTAS SIN REGISTROS");

        int cantidadVentas = gestorVentas.getCantidadVentas();

        System.out.println("Esperado: 0");
        System.out.println("Obtenido: " + cantidadVentas);

        //**********************************************************************
        // PRUEBA 5: CONSULTAR UN HISTORIAL VACÍO
        //**********************************************************************

        System.out.println("\nPRUEBA 5: CONSULTAR HISTORIAL VACÍO");

        boolean historialVacio = gestorVentas.consultarVentas().estaVacia();

        System.out.println("Esperado: true");
        System.out.println("Obtenido: " + historialVacio);

        System.out.println("\n========================================");
        System.out.println("       FIN DEL PRIMER BLOQUE");
        System.out.println("========================================");
    }
}
