package convitec.modelo;

// Se importa BigDecimal para representar el precio.
// El contrato del equipo exige BigDecimal para montos de dinero porque
// double genera errores de redondeo (ej. 0.1 + 0.2 = 0.30000000000000004).
import java.math.BigDecimal;

// Se importa la interfaz compartida del equipo.
// Gracias a ella, el ArbolAVL puede obtener el código de cualquier
// elemento sin conocer su clase concreta.
import convitec.contratos.Identificable;

// Clase que representa un producto comercializado por ConviTEC.
// El enunciado indica que cada producto tiene: código único, nombre,
// descripción, categoría y precio de venta.
// Implementa Identificable para poder almacenarse en el ArbolAVL,
// que ordena los elementos según su código.
public class Producto implements Identificable {


    ///////////////////////////////////////////////////////////////////////////////////

    // Código único del producto. Es la CLAVE del árbol AVL.
    // Se declara final porque, si cambiara después de insertarse en el
    // árbol, el producto quedaría en una posición incorrecta y la
    // búsqueda dejaría de encontrarlo.
    private final String codigo;

    // Nombre comercial del producto.
    private final String nombre;

    // Descripción breve del producto.
    private final String descripcion;

    // Categoría a la que pertenece el producto (ej. Bebidas, Snacks).
    private final String categoria;

    // Precio de venta del producto en colones.
    private final BigDecimal precio;

    ///////////////////////////////////////////////////////////////////////////////////

    // Constructor que crea un producto validando todos sus datos.
    // Si algún dato es inválido se lanza una excepción, así nunca
    // existe un Producto en estado incorrecto dentro del sistema.
    public Producto(String codigo, String nombre, String descripcion,
                    String categoria, BigDecimal precio) {

        // Se verifica que el código no sea null ni esté vacío.
        // isBlank() también rechaza textos formados solo por espacios.
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException(
                    "El código del producto no es válido.");
        }

        // Se verifica que el nombre no sea null ni esté vacío.
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre del producto no es válido.");
        }

        // Se verifica que la categoría no sea null ni esté vacía.
        if (categoria == null || categoria.isBlank()) {
            throw new IllegalArgumentException(
                    "La categoría del producto no es válida.");
        }

        // Se verifica que el precio exista y no sea negativo.
        // signum() devuelve -1 si es negativo, 0 si es cero y 1 si es positivo.
        // Se usa el mismo criterio que DetallePedido para ser consistentes.
        if (precio == null || precio.signum() < 0) {
            throw new IllegalArgumentException(
                    "El precio del producto no puede ser negativo ni nulo.");
        }

        // Se guardan los datos quitando espacios al inicio y al final.
        // Esto evita que " P001" y "P001" se traten como códigos distintos.
        this.codigo = codigo.trim();
        this.nombre = nombre.trim();
        this.categoria = categoria.trim();

        // La descripción es opcional: si llega null se guarda vacía
        // para evitar NullPointerException al mostrarla en la interfaz.
        this.descripcion = (descripcion == null) ? "" : descripcion.trim();

        // BigDecimal es inmutable, por lo que se puede guardar directamente
        // sin riesgo de que alguien lo modifique desde afuera.
        this.precio = precio;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Método exigido por la interfaz Identificable.
    // Devuelve el código único que el ArbolAVL usa para comparar y ordenar.
    @Override
    public String getCodigo() {
        return codigo;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve el nombre del producto.
    public String getNombre() {
        return nombre;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve la descripción del producto.
    public String getDescripcion() {
        return descripcion;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve la categoría del producto.
    public String getCategoria() {
        return categoria;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve el precio de venta del producto.
    public BigDecimal getPrecio() {
        return precio;
    }

    ///////////////////////////////////////////////////////////////////////////////////

    // Devuelve una representación en texto del producto.
    // Es útil para depurar y para mostrar el producto en pruebas.
    @Override
    public String toString() {
        return codigo + " - " + nombre + " (" + categoria + ") ₡" + precio;
    }
}