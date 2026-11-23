
package convitec;

import convitec.estructuras.ListaEnlazada;

public class PruebaLista {

    public static void main(String[] args) {

        ListaEnlazada<String> lista = new ListaEnlazada<>();

        // Prueba 1: lista vacia
        System.out.println("Lista vacia: " + lista.estaVacia());

        // Prueba 2: agregar elementos
        lista.agregar("P001");
        lista.agregar("P002");
        lista.agregar("P003");

        System.out.println("Cantidad: " + lista.tamaño());

        // Prueba 3: recorrer la lista
        for (int i = 0; i < lista.tamaño(); i++) {
            System.out.println(
                "Elemento " + i + ": " + lista.obtener(i)
            );
        }

        System.out.println("Lista vacia: " + lista.estaVacia());

        // Pruebas de casos especiales
        System.out.println("\n--- CASOS ESPECIALES ---");

        // Prueba 4: obtener de una lista vacia
        try {
            ListaEnlazada<String> vacia = new ListaEnlazada<>();
            vacia.obtener(0);
            System.out.println("ERROR: Se permitio acceder a lista vacia");
        } catch (IndexOutOfBoundsException e) {
            System.out.println("OK: Lista vacia controlada");
        }

        // Prueba 5: indice negativo
        try {
            lista.obtener(-1);
            System.out.println("ERROR: Se acepto indice negativo");
        } catch (IndexOutOfBoundsException e) {
            System.out.println("OK: Indice negativo controlado");
        }

        // Prueba 6: indice fuera de rango
        try {
            lista.obtener(10);
            System.out.println("ERROR: Se acepto indice fuera de rango");
        } catch (IndexOutOfBoundsException e) {
            System.out.println("OK: Indice fuera de rango controlado");
        }

        // Prueba 7: elemento null
        try {
            lista.agregar(null);
            System.out.println("ERROR: Se acepto un elemento null");
        } catch (IllegalArgumentException e) {
            System.out.println("OK: Elemento null rechazado");
        }

        // Verificar que la lista no fue alterada
        System.out.println("Cantidad final: " + lista.tamaño());
    }
}
