
package convitec.inventario;

// Clase que administra las existencias de los productos
// registrados en el inventario de una sede.
public class Inventario {

    //************************************************************
    //************************************************************

    // Arreglo que almacena las existencias de los productos.
    private ExistenciaProducto[] existencias;

    // Cantidad de productos registrados en el inventario.
    private int cantidadProductos;

    //************************************************************
    //************************************************************

    // Constructor que inicializa el inventario de una sede.
    public Inventario() {

        // Se crea un arreglo con capacidad inicial para un producto.
        existencias = new ExistenciaProducto[1];

        // Al crear el inventario todavía no hay productos registrados.
        cantidadProductos = 0;
    }

    //************************************************************
    //************************************************************

    // Método que registra las existencias de un producto en el inventario.
    public boolean registrarProducto(ExistenciaProducto producto) {

        // Se verifica que el producto recibido no sea null.
        if (producto == null) {
            return false;
        }

        // Se recorren los productos registrados en el inventario.
        for (int i = 0; i < cantidadProductos; i++) {

            // Se llama a la clase ExistenciaProducto, método
                // getCodigoProducto(), para obtener los códigos
                    // del producto almacenado y del producto recibido.
            // Se llama al método equals() de String para compararlos.
            if (existencias[i].getCodigoProducto().equals(producto.getCodigoProducto())) {
                return false;
            }
        }

        // Se verifica si el arreglo ya se encuentra lleno.
        if (cantidadProductos == existencias.length) {

            // Se llama a la clase Inventario, método ampliarCapacidad(),
            // para aumentar la capacidad del arreglo en un 25 %.
            ampliarCapacidad();
        }

        // Se almacena el producto en la siguiente posición disponible.
        existencias[cantidadProductos] = producto;

        // Se incrementa la cantidad de productos registrados.
        cantidadProductos++;

        // Se confirma que el producto se registró correctamente.
        return true;
    }

    //************************************************************
    //************************************************************

    // Método que busca las existencias de un producto mediante su código.
    private ExistenciaProducto buscarProducto(String codigo) {

        // Se verifica que el código no sea null ni esté vacío.
        if (codigo == null || codigo.isBlank()) {
            return null;
        }

        // Se recorren los productos registrados en el inventario.
        for (int i = 0; i < cantidadProductos; i++) {

            // Se llama a la clase ExistenciaProducto, método
                // getCodigoProducto(), para obtener el código almacenado.
                    // Se llama al método equals() de String para compararlo
                        // con el código recibido.
            if (existencias[i].getCodigoProducto().equals(codigo)) {

                // Se devuelve el objeto ExistenciaProducto encontrado.
                return existencias[i];
            }
        }

        // Se devuelve null si el producto no está registrado.
        return null;
    }

    //************************************************************
    //************************************************************

    // Método que consulta las unidades disponibles de un producto.
    public int consultarDisponibles(String codigo) {

        // Se llama a la clase Inventario, método buscarProducto(),
            // para localizar las existencias mediante el código recibido.
        ExistenciaProducto producto = buscarProducto(codigo);

        // Se verifica si el producto no se encuentra registrado.
        if (producto == null) {
            return 0;
        }

        // Se llama a la clase ExistenciaProducto, método
            // getCantidadDisponible(), para obtener las unidades
                // que no se encuentran reservadas.
        return producto.getCantidadDisponible();
    }

    //************************************************************
    //************************************************************

    // Método que reserva una cantidad de unidades de un producto.
    public boolean reservarProducto(String codigo, int cantidad) {

        // Se verifica que la cantidad solicitada sea mayor que cero.
        if (cantidad <= 0) {
            return false;
        }

        // Se llama a la clase Inventario, método buscarProducto(),
            // para localizar las existencias mediante el código recibido.
        ExistenciaProducto producto = buscarProducto(codigo);

        // Se verifica si el producto no se encuentra registrado.
        if (producto == null) {
            return false;
        }

        // Se llama a la clase ExistenciaProducto, método reservar(),
            // para comprobar la disponibilidad y reservar las unidades.
               // Devuelve true si la reserva se realiza correctamente
                    // y false si no existen suficientes unidades disponibles.
        return producto.reservar(cantidad);
    }

    //************************************************************
    //************************************************************

    // Método que libera las unidades previamente reservadas.
    public void liberarReserva(String codigo, int cantidad) {

        // Se verifica que la cantidad solicitada sea mayor que cero.
        if (cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad a liberar debe ser mayor que cero.");
        }

        // Se llama a la clase Inventario, método buscarProducto(),
            // para localizar las existencias mediante el código recibido.
        ExistenciaProducto producto = buscarProducto(codigo);

        // Se verifica si el producto no se encuentra registrado.
        if (producto == null) {
            throw new IllegalArgumentException(
                    "El producto no se encuentra registrado.");
        }

        // Se llama a la clase ExistenciaProducto, método liberarReserva(),
            // para devolver las unidades reservadas a las disponibles.
                // Este método verifica que no se liberen más unidades
                    // de las que se encuentran reservadas.
        producto.liberarReserva(cantidad);
    }

    //************************************************************
    //************************************************************

    // Método que agrega unidades a un producto registrado.
    public void agregarUnidades(String codigo, int cantidad) {

        // Se verifica que la cantidad recibida sea mayor que cero.
        if (cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad a agregar debe ser mayor que cero.");
        }

        // Se llama a la clase Inventario, método buscarProducto(),
            // para localizar las existencias mediante el código recibido.
        ExistenciaProducto producto = buscarProducto(codigo);

        // Se verifica si el producto no se encuentra registrado.
        if (producto == null) {
            throw new IllegalArgumentException(
                    "El producto no se encuentra registrado.");
        }

        // Se llama a la clase ExistenciaProducto, método
            // agregarUnidades(), para aumentar la cantidad total
                // sin modificar las unidades reservadas.
        producto.agregarUnidades(cantidad);
    }

    //************************************************************
    //************************************************************

    // Método que descuenta las unidades reservadas de un producto.
    public void descontarReserva(String codigo, int cantidad) {

        // Se verifica que la cantidad recibida sea mayor que cero.
        if (cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad a descontar debe ser mayor que cero.");
        }

        // Se llama a la clase Inventario, método buscarProducto(),
            // para localizar las existencias mediante el código recibido.
        ExistenciaProducto producto = buscarProducto(codigo);

        // Se verifica si el producto no se encuentra registrado.
        if (producto == null) {
            throw new IllegalArgumentException(
                    "El producto no se encuentra registrado.");
        }

        // Se llama a la clase ExistenciaProducto, método
            // descontarReserva(), para disminuir la cantidad total
                // y la cantidad reservada del producto.
        // Este método verifica que no se descuenten más unidades
            // de las que se encuentran reservadas.
        producto.descontarReserva(cantidad);
    }

    //************************************************************
    //************************************************************

    // Método que consulta la cantidad total de unidades de un producto.
    public int consultarCantidadTotal(String codigo) {

        // Se llama a la clase Inventario, método buscarProducto(),
            // para localizar las existencias mediante el código recibido.
        ExistenciaProducto producto = buscarProducto(codigo);

        // Se verifica si el producto no se encuentra registrado.
        if (producto == null) {
            return 0;
        }

        // Se llama a la clase ExistenciaProducto, método
            // getCantidadTotal(), para obtener todas las unidades
                // registradas del producto, incluyendo las reservadas.
        return producto.getCantidadTotal();
    }

    //************************************************************
    //************************************************************

    // Método que consulta las unidades reservadas de un producto.
    public int consultarCantidadReservada(String codigo) {

        // Se llama a la clase Inventario, método buscarProducto(),
         // para localizar las existencias mediante el código recibido.
        ExistenciaProducto producto = buscarProducto(codigo);

        // Se verifica si el producto no se encuentra registrado.
        if (producto == null) {
            return 0;
        }

        // Se llama a la clase ExistenciaProducto, método
            // getCantidadReservada(), para obtener las unidades
                // que se encuentran reservadas.
        return producto.getCantidadReservada();
    }

    //************************************************************
    //************************************************************

    // Método que consulta la cantidad de productos registrados.
    public int getCantidadProductos() {

        // Se devuelve la cantidad de productos registrados
            // en el inventario de la sede.
        return cantidadProductos;
    }

    //************************************************************
    //************************************************************

    // Método que amplía la capacidad del arreglo en un 25 % cuando se llena.
    private void ampliarCapacidad() {

        // Se obtiene la capacidad actual del arreglo.
        int capacidadActual = existencias.length;

        // Se calcula el 25 % de crecimiento, redondeando hacia arriba.
        int incremento = capacidadActual / 4;

        // Se agrega una posición si la división tiene residuo.
        if (capacidadActual % 4 != 0) {
            incremento++;
        }

        // Se verifica que el incremento no supere el límite de int.
        if (incremento > Integer.MAX_VALUE - capacidadActual) {
            throw new IllegalStateException(
                    "No es posible ampliar más el inventario.");
        }

        // Se calcula la nueva capacidad del arreglo.
        int nuevaCapacidad = capacidadActual + incremento;

        // Se crea un arreglo con la nueva capacidad.
        ExistenciaProducto[] nuevoArreglo =
                new ExistenciaProducto[nuevaCapacidad];

        // Se copian los productos registrados al nuevo arreglo.
        for (int i = 0; i < cantidadProductos; i++) {
            nuevoArreglo[i] = existencias[i];
        }

        // Se reemplaza el arreglo anterior por el nuevo.
        existencias = nuevoArreglo;
    }
    //************************************************************
    //************************************************************

    // Método que verifica si un producto está registrado
        // en el inventario mediante su código.
    public boolean contieneProducto(String codigo) {

        // Se busca el producto utilizando el método
        // privado que ya tiene la clase Inventario.
        ExistenciaProducto producto = buscarProducto(codigo);

        // Devuelve true si el producto existe
        // y false si no está registrado.
        return producto != null;
    }

    //************************************************************
    //************************************************************

    // Método que devuelve los códigos de todos los productos registrados.
    // Lo usa InventarioGlobal para enviar el inventario completo de la
    // sede a las demás (sincronización al iniciar).
    // Se devuelve un arreglo nuevo para que nadie pueda modificar el
    // arreglo interno de existencias. Complejidad: O(n).
    public String[] obtenerCodigos() {

        // Se crea un arreglo exactamente del tamaño necesario.
        String[] codigos = new String[cantidadProductos];

        // Se copia el código de cada producto registrado.
        for (int i = 0; i < cantidadProductos; i++) {
            codigos[i] = existencias[i].getCodigoProducto();
        }

        return codigos;
    }
}
