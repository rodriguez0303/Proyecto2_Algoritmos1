package convitec.estructuras;

// Se importan las clases necesarias para crear productos de prueba.
import convitec.modelo.Producto;
import java.math.BigDecimal;

// Pruebas del ArbolAVL usando productos reales de ConviTEC.
// No usa JUnit ni bibliotecas externas: cada prueba compara el
// resultado obtenido con el esperado e imprime OK o FALLÓ.
// Está en el paquete estructuras para poder revisar la altura
// y el orden del árbol, que es lo que demuestra el balance.
public class ArbolAVLTest {

    // Contadores de pruebas aprobadas y falladas.
    private static int aprobadas = 0;
    private static int falladas = 0;

    ///////////////////////////////////////////////////////////////////////////////////

    // Punto de entrada: ejecuta todas las pruebas y muestra el resumen.
    public static void main(String[] args) {

        System.out.println("===== Pruebas ArbolAVL =====");

        probarArbolVacio();
        probarInsertarYBuscar();
        probarDuplicados();
        probarEntradasInvalidas();
        probarRotacionLL();
        probarRotacionRR();
        probarRotacionLR();
        probarRotacionRL();
        probarEliminarHoja();
        probarEliminarConDosHijos();
        probarEliminarRaiz();
        probarEliminarInexistente();
        probarBalanceConMuchosDatos();
        probarRecorridoEnOrden();

        System.out.println("============================");
        System.out.println("Aprobadas: " + aprobadas + " | Falladas: " + falladas);
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  PRUEBAS
    ///////////////////////////////////////////////////////////////////////////////////

    // Un árbol nuevo no tiene elementos ni altura.
    private static void probarArbolVacio() {
        ArbolAVL<Producto> arbol = new ArbolAVL<>();

        verificar("Árbol vacío: estaVacio()", arbol.estaVacio());
        verificar("Árbol vacío: cantidad 0", arbol.getCantidad() == 0);
        verificar("Árbol vacío: altura 0", arbol.getAltura() == 0);
        verificar("Árbol vacío: buscar devuelve null", arbol.buscar("P001") == null);
        verificar("Árbol vacío: eliminar devuelve false", !arbol.eliminar("P001"));
    }

    // Se insertan productos y se pueden encontrar por su código.
    private static void probarInsertarYBuscar() {
        ArbolAVL<Producto> arbol = new ArbolAVL<>();

        verificar("Insertar P002", arbol.insertar(producto("P002")));
        verificar("Insertar P001", arbol.insertar(producto("P001")));

        Producto encontrado = arbol.buscar("P002");
        verificar("Buscar P002 lo encuentra",
                encontrado != null && encontrado.getCodigo().equals("P002"));
        verificar("Buscar con espacios ' P001 ' lo encuentra",
                arbol.buscar(" P001 ") != null);
        verificar("Cantidad es 2", arbol.getCantidad() == 2);
    }

    // No se permiten dos productos con el mismo código.
    private static void probarDuplicados() {
        ArbolAVL<Producto> arbol = new ArbolAVL<>();
        arbol.insertar(producto("P001"));

        verificar("Duplicado devuelve false", !arbol.insertar(producto("P001")));
        verificar("Duplicado no aumenta la cantidad", arbol.getCantidad() == 1);
    }

    // Entradas nulas o vacías se rechazan sin lanzar errores.
    private static void probarEntradasInvalidas() {
        ArbolAVL<Producto> arbol = new ArbolAVL<>();

        verificar("Insertar null devuelve false", !arbol.insertar(null));
        verificar("Buscar null devuelve null", arbol.buscar(null) == null);
        verificar("Buscar vacío devuelve null", arbol.buscar("   ") == null);
        verificar("Eliminar null devuelve false", !arbol.eliminar(null));
    }

    // LL: se insertan códigos descendentes (C, B, A).
    // Sin balanceo quedaría una línea hacia la izquierda de altura 3.
    private static void probarRotacionLL() {
        ArbolAVL<Producto> arbol = arbolCon("C", "B", "A");
        verificar("Rotación LL: altura 2", arbol.getAltura() == 2);
        verificar("Rotación LL: orden A,B,C", ordenEs(arbol, "A", "B", "C"));
    }

    // RR: códigos ascendentes (A, B, C), el caso típico P001, P002, P003.
    private static void probarRotacionRR() {
        ArbolAVL<Producto> arbol = arbolCon("A", "B", "C");
        verificar("Rotación RR: altura 2", arbol.getAltura() == 2);
        verificar("Rotación RR: orden A,B,C", ordenEs(arbol, "A", "B", "C"));
    }

    // LR: el hijo izquierdo queda cargado a la derecha (C, A, B).
    private static void probarRotacionLR() {
        ArbolAVL<Producto> arbol = arbolCon("C", "A", "B");
        verificar("Rotación LR: altura 2", arbol.getAltura() == 2);
        verificar("Rotación LR: orden A,B,C", ordenEs(arbol, "A", "B", "C"));
    }

    // RL: el hijo derecho queda cargado a la izquierda (A, C, B).
    private static void probarRotacionRL() {
        ArbolAVL<Producto> arbol = arbolCon("A", "C", "B");
        verificar("Rotación RL: altura 2", arbol.getAltura() == 2);
        verificar("Rotación RL: orden A,B,C", ordenEs(arbol, "A", "B", "C"));
    }

    // Eliminar una hoja.
    private static void probarEliminarHoja() {
        ArbolAVL<Producto> arbol = arbolCon("B", "A", "C");

        verificar("Eliminar hoja A", arbol.eliminar("A"));
        verificar("A ya no existe", arbol.buscar("A") == null);
        verificar("Orden B,C tras eliminar hoja", ordenEs(arbol, "B", "C"));
    }

    // Eliminar un nodo con dos hijos (usa el sucesor en orden).
    private static void probarEliminarConDosHijos() {
        ArbolAVL<Producto> arbol = arbolCon("D", "B", "F", "A", "C", "E", "G");

        verificar("Eliminar B (dos hijos)", arbol.eliminar("B"));
        verificar("Orden correcto tras eliminar B",
                ordenEs(arbol, "A", "C", "D", "E", "F", "G"));
    }

    // Eliminar la raíz y luego vaciar el árbol completo.
    private static void probarEliminarRaiz() {
        ArbolAVL<Producto> arbol = arbolCon("B", "A", "C");

        verificar("Eliminar raíz B", arbol.eliminar("B"));
        verificar("Orden A,C tras eliminar raíz", ordenEs(arbol, "A", "C"));

        arbol.eliminar("A");
        arbol.eliminar("C");
        verificar("Árbol queda vacío", arbol.estaVacio() && arbol.getCantidad() == 0);
    }

    // Eliminar un código que no existe no cambia nada.
    private static void probarEliminarInexistente() {
        ArbolAVL<Producto> arbol = arbolCon("A", "B");

        verificar("Eliminar inexistente devuelve false", !arbol.eliminar("Z"));
        verificar("Cantidad se mantiene en 2", arbol.getCantidad() == 2);
    }

    // Con 1000 códigos ordenados, un BST simple tendría altura 1000.
    // El AVL debe quedarse cerca de log2(1000), que es aproximadamente 10.
    private static void probarBalanceConMuchosDatos() {
        ArbolAVL<Producto> arbol = new ArbolAVL<>();

        for (int i = 0; i < 1000; i++) {
            arbol.insertar(producto(codigo(i)));
        }
        verificar("1000 insertados", arbol.getCantidad() == 1000);
        verificar("Altura <= 14 con 1000 datos (está balanceado)",
                arbol.getAltura() <= 14);

        // Se eliminan los pares y el árbol debe seguir balanceado.
        for (int i = 0; i < 1000; i += 2) {
            arbol.eliminar(codigo(i));
        }
        verificar("Quedan 500", arbol.getCantidad() == 500);
        verificar("Sigue balanceado tras eliminar", arbol.getAltura() <= 13);
        verificar("Un impar sigue existiendo", arbol.buscar(codigo(3)) != null);
        verificar("Un par ya no existe", arbol.buscar(codigo(4)) == null);
    }

    // El recorrido en orden devuelve los códigos ordenados.
    private static void probarRecorridoEnOrden() {
        ArbolAVL<Producto> arbol = arbolCon("M", "C", "X", "A", "Q");
        verificar("enOrden devuelve A,C,M,Q,X", ordenEs(arbol, "A", "C", "M", "Q", "X"));
        verificar("enOrden de árbol vacío es lista vacía",
                new ArbolAVL<Producto>().enOrden().estaVacia());
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  UTILIDADES DE PRUEBA
    ///////////////////////////////////////////////////////////////////////////////////

    // Crea un producto de prueba con el código indicado.
    private static Producto producto(String codigo) {
        return new Producto(codigo, "Producto " + codigo, "Prueba",
                "General", new BigDecimal("1000"));
    }

    // Genera códigos con ceros a la izquierda: 7 -> "P0007".
    // Los ceros hacen que el orden lexicográfico coincida con el numérico.
    private static String codigo(int numero) {
        String texto = String.valueOf(numero);
        while (texto.length() < 4) {
            texto = "0" + texto;
        }
        return "P" + texto;
    }

    // Crea un árbol insertando los códigos en el orden recibido.
    private static ArbolAVL<Producto> arbolCon(String... codigos) {
        ArbolAVL<Producto> arbol = new ArbolAVL<>();
        for (int i = 0; i < codigos.length; i++) {
            arbol.insertar(producto(codigos[i]));
        }
        return arbol;
    }

    // Verifica que el recorrido en orden tenga exactamente esos códigos.
    private static boolean ordenEs(ArbolAVL<Producto> arbol, String... esperados) {
        ListaEnlazada<Producto> lista = arbol.enOrden();

        if (lista.tamaño() != esperados.length) {
            return false;
        }
        for (int i = 0; i < esperados.length; i++) {
            if (!lista.obtener(i).getCodigo().equals(esperados[i])) {
                return false;
            }
        }
        return true;
    }

    // Registra e imprime el resultado de una prueba.
    private static void verificar(String descripcion, boolean condicion) {
        if (condicion) {
            aprobadas++;
            System.out.println("[OK]     " + descripcion);
        } else {
            falladas++;
            System.out.println("[FALLÓ]  " + descripcion);
        }
    }
}
