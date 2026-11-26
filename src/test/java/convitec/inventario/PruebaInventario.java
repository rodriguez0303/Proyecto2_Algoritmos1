
package convitec.inventario;

//************************************************************
//************************************************************

// Clase que realiza las pruebas de integración entre
// Inventario y ExistenciaProducto.
public class PruebaInventario {

    public static void main(String[] args) {

        //************************************************************
        // PRUEBA 1: REGISTRAR UN PRODUCTO
        //************************************************************

        System.out.println("PRUEBA 1: REGISTRAR UN PRODUCTO");
        System.out.println("================================");

        // Se llama a la clase Inventario, constructor Inventario(),
        // para crear un inventario vacío.
        Inventario inventario = new Inventario();

        // Se llama a la clase ExistenciaProducto, constructor
        // ExistenciaProducto(), para crear un producto con 20 unidades.
        ExistenciaProducto producto =
                new ExistenciaProducto("P001", 20);

        // Se llama a la clase Inventario, método registrarProducto(),
        // para registrar el producto en el inventario.
        boolean registrado = inventario.registrarProducto(producto);

        // Se llama a la clase Inventario, método getCantidadProductos(),
        // para consultar cuántos productos están registrados.
        int cantidadProductos = inventario.getCantidadProductos();

        // Se llama a la clase Inventario, método consultarDisponibles(),
        // para consultar las unidades disponibles del producto.
        int disponiblesInventario =
                inventario.consultarDisponibles("P001");

        // Se llama a la clase ExistenciaProducto, método
        // getCantidadDisponible(), para consultar las unidades
        // disponibles directamente desde el producto.
        int disponiblesProducto = producto.getCantidadDisponible();

        // Se muestran los resultados obtenidos.
        System.out.println("Producto registrado: " + registrado);
        System.out.println("Cantidad de productos: " + cantidadProductos);
        System.out.println("Disponibles en Inventario: "
                + disponiblesInventario);
        System.out.println("Disponibles en ExistenciaProducto: "
                + disponiblesProducto);

        // Se comprueba que el producto se registró correctamente
        // y que ambas clases muestran las mismas existencias.
        if (registrado
                && cantidadProductos == 1
                && disponiblesInventario == 20
                && disponiblesProducto == 20) {

            System.out.println("RESULTADO: PRUEBA APROBADA");

        } else {

            System.out.println("RESULTADO: PRUEBA FALLIDA");
        }
    }
}
