package convitec.coordinacion;

// Clase de apoyo (Etapa 4): indica que una sede aporta cierta cantidad de un
// producto a un pedido.
// Ejemplo: un pedido registrado en Liberia pide 10 unidades de P01.
// Liberia tiene 4 y San José 6. Se crean dos asignaciones:
// (P01, LIBERIA, 4) y (P01, SANJOSE, 6).
// Es inmutable: una vez creada no cambia. Así puede compartirse entre
// hilos (el de la web y el de RabbitMQ) sin bloqueos.

public class Asignacion {

    // Código del producto que se aporta.
    private final String codigoProducto;

    // Código de la sede que aporta las unidades.
    private final String sede;

    // Cantidad de unidades que aporta esa sede (siempre > 0).
    private final int cantidad;


    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Constructor: valida los datos para que nunca exista una asignación
    // incompleta o con cantidad 0 o negativa (casos especiales).
    public Asignacion(String codigoProducto, String sede, int cantidad) {

        if (codigoProducto == null || codigoProducto.isBlank()) {
            throw new IllegalArgumentException("El código del producto no es válido.");
        }
        if (sede == null || sede.isBlank()) {
            throw new IllegalArgumentException("La sede no es válida.");
        }
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
        }

        // Se recortan los espacios para que " P01" y "P01" sean el mismo código.
        this.codigoProducto = codigoProducto.trim();
        this.sede = sede.trim();
        this.cantidad = cantidad;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Getters.

    public String getCodigoProducto() {
        return codigoProducto;
    }

    public String getSede() {
        return sede;
    }

    public int getCantidad() {
        return cantidad;
    }

    /////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    // Texto legible, útil para mensajes de la web y para depurar.
    @Override
    public String toString() {
        return codigoProducto + " x" + cantidad + " desde " + sede;
    }
}
