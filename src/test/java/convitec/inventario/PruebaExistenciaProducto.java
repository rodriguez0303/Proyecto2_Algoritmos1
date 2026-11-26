
package convitec.inventario;

// Clase encargada de realizar las pruebas de funcionamiento
// de la clase ExistenciaProducto.
public class PruebaExistenciaProducto {

    // Método principal para ejecutar las pruebas.
    public static void main(String[] args) {

        // Se crea un producto con 20 unidades iniciales.
        ExistenciaProducto producto = new ExistenciaProducto("P001", 20);

        // Se muestran los datos registrados del producto.
        System.out.println("PRUEBA 1: CREACIÓN DEL PRODUCTO");
        System.out.println("Código: " + producto.getCodigoProducto());
        System.out.println("Cantidad total: " + producto.getCantidadTotal());
        System.out.println("Cantidad reservada: " + producto.getCantidadReservada());
        System.out.println("Cantidad disponible: " + producto.getCantidadDisponible());
    }
}
