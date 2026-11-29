package convitec.modelo;

// Se importa BigDecimal para crear los precios de prueba.
import java.math.BigDecimal;

// Se importa la interfaz para comprobar que Producto la implementa.
import convitec.contratos.Identificable;

// Pruebas de la clase Producto.
// No usa JUnit: cada prueba imprime [OK] o [FALLÓ] y al final
// se muestra un resumen. Se ejecuta con su propio main.
public class ProductoTest {

    // Contadores de pruebas aprobadas y falladas.
    private static int aprobadas = 0;
    private static int falladas = 0;

    ///////////////////////////////////////////////////////////////////////////////////

    // Punto de entrada: ejecuta todas las pruebas.
    public static void main(String[] args) {

        System.out.println("===== Pruebas Producto =====");

        probarCreacionValida();
        probarLimpiezaDeEspacios();
        probarDescripcionNula();
        probarPrecioCero();
        probarImplementaIdentificable();
        probarCodigoInvalido();
        probarNombreInvalido();
        probarCategoriaInvalida();
        probarPrecioInvalido();

        System.out.println("============================");
        System.out.println("Aprobadas: " + aprobadas + " | Falladas: " + falladas);
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  CASOS NORMALES
    ///////////////////////////////////////////////////////////////////////////////////

    // Un producto con datos correctos guarda todos sus valores.
    private static void probarCreacionValida() {
        Producto p = new Producto("P001", "Coca Cola", "Lata 355 ml",
                "Bebidas", new BigDecimal("800"));

        verificar("Guarda el código", p.getCodigo().equals("P001"));
        verificar("Guarda el nombre", p.getNombre().equals("Coca Cola"));
        verificar("Guarda la descripción", p.getDescripcion().equals("Lata 355 ml"));
        verificar("Guarda la categoría", p.getCategoria().equals("Bebidas"));

        // Con BigDecimal se compara con compareTo, no con equals,
        // porque equals considera distintos 800 y 800.00.
        verificar("Guarda el precio",
                p.getPrecio().compareTo(new BigDecimal("800")) == 0);
    }

    // Se quitan los espacios al inicio y al final.
    // Importante para que el árbol no trate " P001" y "P001" como distintos.
    private static void probarLimpiezaDeEspacios() {
        Producto p = new Producto("  P002 ", " Pan ", " Bolsa ",
                " Panadería ", new BigDecimal("1200"));

        verificar("Código sin espacios", p.getCodigo().equals("P002"));
        verificar("Nombre sin espacios", p.getNombre().equals("Pan"));
        verificar("Categoría sin espacios", p.getCategoria().equals("Panadería"));
    }

    // La descripción es opcional: null se guarda como texto vacío.
    private static void probarDescripcionNula() {
        Producto p = new Producto("P003", "Agua", null,
                "Bebidas", new BigDecimal("500"));

        verificar("Descripción null queda vacía", p.getDescripcion().equals(""));
    }

    // Un precio de cero es válido (por ejemplo, un producto promocional).
    private static void probarPrecioCero() {
        Producto p = new Producto("P004", "Muestra", "Gratis",
                "Promociones", BigDecimal.ZERO);

        verificar("Acepta precio cero", p.getPrecio().signum() == 0);
    }

    // Producto debe poder usarse donde se espera un Identificable,
    // que es lo que necesita el ArbolAVL.
    private static void probarImplementaIdentificable() {
        Identificable id = new Producto("P005", "Café", "Molido",
                "Abarrotes", new BigDecimal("3500"));

        verificar("Implementa Identificable", id.getCodigo().equals("P005"));
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  CASOS EXCEPCIONALES
    ///////////////////////////////////////////////////////////////////////////////////

    // Código null, vacío o solo espacios debe rechazarse.
    private static void probarCodigoInvalido() {
        verificar("Rechaza código null",
                lanzaError(null, "A", "C", new BigDecimal("1")));
        verificar("Rechaza código vacío",
                lanzaError("", "A", "C", new BigDecimal("1")));
        verificar("Rechaza código con solo espacios",
                lanzaError("   ", "A", "C", new BigDecimal("1")));
    }

    // Nombre null o vacío debe rechazarse.
    private static void probarNombreInvalido() {
        verificar("Rechaza nombre null",
                lanzaError("P1", null, "C", new BigDecimal("1")));
        verificar("Rechaza nombre vacío",
                lanzaError("P1", " ", "C", new BigDecimal("1")));
    }

    // Categoría null o vacía debe rechazarse.
    private static void probarCategoriaInvalida() {
        verificar("Rechaza categoría null",
                lanzaError("P1", "A", null, new BigDecimal("1")));
        verificar("Rechaza categoría vacía",
                lanzaError("P1", "A", "", new BigDecimal("1")));
    }

    // Precio null o negativo debe rechazarse.
    private static void probarPrecioInvalido() {
        verificar("Rechaza precio null",
                lanzaError("P1", "A", "C", null));
        verificar("Rechaza precio negativo",
                lanzaError("P1", "A", "C", new BigDecimal("-1")));
    }

    ///////////////////////////////////////////////////////////////////////////////////
    //  UTILIDADES
    ///////////////////////////////////////////////////////////////////////////////////

    // Intenta crear un producto y devuelve true si el constructor
    // lanzó IllegalArgumentException, que es lo esperado con datos inválidos.
    private static boolean lanzaError(String codigo, String nombre,
                                      String categoria, BigDecimal precio) {
        try {
            new Producto(codigo, nombre, "desc", categoria, precio);
            return false;
        } catch (IllegalArgumentException e) {
            return true;
        }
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
