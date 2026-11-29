package convitec.estructuras;

// Se importan las clases para crear productos de prueba.
import convitec.modelo.Producto;
import java.math.BigDecimal;

// Pruebas de la clase NodoAVL.
// Debe estar en el paquete convitec.estructuras porque los métodos
// de NodoAVL son de paquete (no públicos), igual que en NodoLista.
public class NodoAVLTest {

    // Contadores de pruebas aprobadas y falladas.
    private static int aprobadas = 0;
    private static int falladas = 0;

    ///////////////////////////////////////////////////////////////////////////////////

    // Punto de entrada: ejecuta todas las pruebas.
    public static void main(String[] args) {

        System.out.println("===== Pruebas NodoAVL =====");

        probarNodoNuevo();
        probarConectarHijos();
        probarCambiarAltura();
        probarCambiarDato();
        probarDatoNulo();

        System.out.println("============================");
        System.out.println("Aprobadas: " + aprobadas + " | Falladas: " + falladas);
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  PRUEBAS
    ///////////////////////////////////////////////////////////////////////////////////

    // Un nodo nuevo es una hoja: guarda el dato, no tiene hijos y mide 1.
    private static void probarNodoNuevo() {
        NodoAVL<Producto> nodo = new NodoAVL<>(producto("P001"));

        verificar("Guarda el dato", nodo.getDato().getCodigo().equals("P001"));
        verificar("Sin hijo izquierdo", nodo.getIzquierdo() == null);
        verificar("Sin hijo derecho", nodo.getDerecho() == null);
        verificar("Altura inicial 1", nodo.getAltura() == 1);
    }

    // Se pueden conectar y desconectar hijos (lo usan las rotaciones).
    private static void probarConectarHijos() {
        NodoAVL<Producto> padre = new NodoAVL<>(producto("P002"));
        NodoAVL<Producto> izq = new NodoAVL<>(producto("P001"));
        NodoAVL<Producto> der = new NodoAVL<>(producto("P003"));

        padre.setIzquierdo(izq);
        padre.setDerecho(der);
        verificar("Conecta hijo izquierdo", padre.getIzquierdo() == izq);
        verificar("Conecta hijo derecho", padre.getDerecho() == der);

        padre.setIzquierdo(null);
        verificar("Permite quitar un hijo (null)", padre.getIzquierdo() == null);
    }

    // La altura se puede actualizar.
    private static void probarCambiarAltura() {
        NodoAVL<Producto> nodo = new NodoAVL<>(producto("P001"));
        nodo.setAltura(3);
        verificar("Actualiza la altura", nodo.getAltura() == 3);
    }

    // El dato se puede reemplazar (lo usa la eliminación con dos hijos).
    private static void probarCambiarDato() {
        NodoAVL<Producto> nodo = new NodoAVL<>(producto("P001"));
        nodo.setDato(producto("P009"));
        verificar("Reemplaza el dato", nodo.getDato().getCodigo().equals("P009"));
    }

    // No se permite un nodo sin dato ni reemplazar el dato por null.
    private static void probarDatoNulo() {
        boolean constructorRechaza;
        try {
            new NodoAVL<Producto>(null);
            constructorRechaza = false;
        } catch (IllegalArgumentException e) {
            constructorRechaza = true;
        }
        verificar("Constructor rechaza null", constructorRechaza);

        boolean setRechaza;
        NodoAVL<Producto> nodo = new NodoAVL<>(producto("P001"));
        try {
            nodo.setDato(null);
            setRechaza = false;
        } catch (IllegalArgumentException e) {
            setRechaza = true;
        }
        verificar("setDato rechaza null", setRechaza);
        verificar("El dato original se conserva",
                nodo.getDato().getCodigo().equals("P001"));
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  UTILIDADES
    ///////////////////////////////////////////////////////////////////////////////////

    // Crea un producto de prueba con el código indicado.
    private static Producto producto(String codigo) {
        return new Producto(codigo, "Producto " + codigo, "Prueba",
                "General", new BigDecimal("1000"));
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
