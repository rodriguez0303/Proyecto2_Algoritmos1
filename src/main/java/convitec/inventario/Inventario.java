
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
    public synchronized boolean registrarProducto(ExistenciaProducto producto) {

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
        int indice = buscarIndiceProducto(codigo);
        return indice < 0 ? null : existencias[indice];
    }

    private int buscarIndiceProducto(String codigo) {

        // Se verifica que el código no sea null ni esté vacío.
        if (codigo == null || codigo.isBlank()) {
            return -1;
        }

        // Se recorren los productos registrados en el inventario.
        for (int i = 0; i < cantidadProductos; i++) {

            // Se llama a la clase ExistenciaProducto, método
                // getCodigoProducto(), para obtener el código almacenado.
                    // Se llama al método equals() de String para compararlo
                        // con el código recibido.
            if (existencias[i].getCodigoProducto().equals(codigo)) {

                return i;
            }
        }

        return -1;
    }

    //************************************************************
    //************************************************************

    // Método que consulta las unidades disponibles de un producto.
    public synchronized int consultarDisponibles(String codigo) {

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
    public synchronized boolean reservarProducto(String codigo, int cantidad) {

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
    public synchronized void liberarReserva(String codigo, int cantidad) {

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
    public synchronized void agregarUnidades(String codigo, int cantidad) {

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
    public synchronized void descontarReserva(String codigo, int cantidad) {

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

    /**
     * Descuenta un lote completo de unidades reservadas o devuelve false.
     * Las cantidades de un código repetido se acumulan antes de validar.
     */
    public synchronized boolean descontarReservas(String[] codigos, int[] cantidades) {
        return descontarReservas(codigos, cantidades, null);
    }

    /**
     * Permite indicar el saldo reservado mínimo anterior al descuento de
     * cada producto, para proteger también las reservas de otros pedidos.
     */
    public synchronized boolean descontarReservas(
            String[] codigos, int[] cantidades, long[] saldosMinimos) {
        if (codigos == null || cantidades == null || codigos.length == 0
                || codigos.length != cantidades.length
                || (saldosMinimos != null && saldosMinimos.length != codigos.length)) {
            return false;
        }

        long[] descuentos = new long[cantidadProductos];
        long[] minimos = new long[cantidadProductos];
        int[] afectados = new int[Math.min(codigos.length, cantidadProductos)];
        int cantidadAfectados = 0;
        for (int i = 0; i < codigos.length; i++) {
            int indice = buscarIndiceProducto(codigos[i]);
            int cantidad = cantidades[i];
            long minimo = saldosMinimos == null ? 0 : saldosMinimos[i];
            if (indice < 0 || cantidad <= 0 || minimo < 0) {
                return false;
            }
            if (descuentos[indice] == 0) {
                afectados[cantidadAfectados++] = indice;
            }
            descuentos[indice] += cantidad;
            minimos[indice] = Math.max(minimos[indice], minimo);
        }

        synchronized (ExistenciaProducto.BLOQUEO_SALDOS) {
            for (int i = 0; i < cantidadAfectados; i++) {
                int indice = afectados[i];
                if (!existencias[indice].alcanzaSaldoReservado(
                        Math.max(descuentos[indice], minimos[indice]))) {
                    return false;
                }
            }
            for (int i = 0; i < cantidadAfectados; i++) {
                int indice = afectados[i];
                // La validación anterior acota el descuento a un saldo int.
                existencias[indice].aplicarDescuentoValidado((int) descuentos[indice]);
            }
            return true;
        }
    }

    //************************************************************
    //************************************************************

    // Método que consulta la cantidad total de unidades de un producto.
    public synchronized int consultarCantidadTotal(String codigo) {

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
    public synchronized int consultarCantidadReservada(String codigo) {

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
    public synchronized int getCantidadProductos() {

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
    public synchronized boolean contieneProducto(String codigo) {

        // Se busca el producto utilizando el método
        // privado que ya tiene la clase Inventario.
        ExistenciaProducto producto = buscarProducto(codigo);

        // Devuelve true si el producto existe
        // y false si no está registrado.
        return producto != null;
    }

    /**
     * Devuelve una copia de los códigos registrados, en orden de registro.
     */
    public synchronized String[] obtenerCodigos() {
        String[] codigos = new String[cantidadProductos];
        for (int i = 0; i < codigos.length; i++) {
            codigos[i] = existencias[i].getCodigoProducto();
        }
        return codigos;
    }

}
