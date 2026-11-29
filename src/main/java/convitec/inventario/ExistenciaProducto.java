
package convitec.inventario;

// Clase encargada de controlar las existencias y reservas de un producto
// dentro del inventario de una sede de ConviTEC.
public class ExistenciaProducto {

    // Protege incluso las referencias conservadas al registrar un producto.
    static final Object BLOQUEO_SALDOS = new Object();

    // Código que identifica el producto.
    private final String codigoProducto;

    // Cantidad total de unidades del producto.
    private int cantidadTotal;

    // Cantidad de unidades reservadas para pedidos.
    private int cantidadReservada;

    //********************************************************************
    //********************************************************************

    // Constructor para registrar las existencias iniciales de un producto.
    public ExistenciaProducto(String codigoProducto, int cantidadTotal) {

        // Verifica que el código no sea nulo ni esté vacío.
        if (codigoProducto == null || codigoProducto.isBlank()) {

            // Se detiene la creación del objeto y lanza un error si el código es inválido.
            throw new IllegalArgumentException("El código del producto es inválido.");
        }

        // Verifica que la cantidad inicial no sea negativa.
        if (cantidadTotal < 0) {

            // Se detiene la creación del objeto y lanza un error si la cantidad es inválida.
            throw new IllegalArgumentException("La cantidad total no puede ser negativa.");
        }

        // Se guarda el código del producto recibido.
        this.codigoProducto = codigoProducto;

        // Se guarda la cantidad inicial de unidades.
        this.cantidadTotal = cantidadTotal;

        // Se inicializa la cantidad reservada en cero.
        this.cantidadReservada = 0;
    }

    //********************************************************************
    //********************************************************************
    // Método que devuelve el código que identifica al producto.
    public String getCodigoProducto() {
        return codigoProducto;
    }

    //********************************************************************
    //********************************************************************
    // Método que devuelve la cantidad total de unidades del producto.
    public int getCantidadTotal() {
        synchronized (BLOQUEO_SALDOS) {
            return cantidadTotal;
        }
    }
    //********************************************************************
    //********************************************************************
    // Método que devuelve la cantidad de unidades reservadas.
    public int getCantidadReservada() {
        synchronized (BLOQUEO_SALDOS) {
            return cantidadReservada;
        }
    }
    //********************************************************************
    //********************************************************************
    // Método que calcula y devuelve las unidades disponibles para nuevas reservas.
    public int getCantidadDisponible() {
        synchronized (BLOQUEO_SALDOS) {
            return cantidadTotal - cantidadReservada;
        }
    }

    //********************************************************************
    //********************************************************************
    // Método que permite  agregar nuevas unidades a la cantidad total del producto.
    public void agregarUnidades(int cantidad) {
        synchronized (BLOQUEO_SALDOS) {

            // Se verifica que la cantidad de unidades sea mayor que cero.
            if (cantidad <= 0) {

                // Se detiene la operación y lanza un error si la cantidad es inválida.
                throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
            }

            // Se verifica que la suma no supere el valor máximo permitido para int.
            if (cantidad > Integer.MAX_VALUE - cantidadTotal) {

                // Se detiene la operación para evitar que la cantidad total se desborde.
                throw new IllegalArgumentException("La cantidad supera el límite permitido.");
            }

            // Se suman las nuevas unidades a la cantidad total del producto.
            this.cantidadTotal += cantidad;
        }
    }

    //********************************************************************
    //********************************************************************

    // Método que permite reservar unidades de un producto cuando existe suficiente cantidad disponible.
    public boolean reservar(int cantidad) {
        synchronized (BLOQUEO_SALDOS) {

            // Se verifica que la cantidad solicitada sea mayor que cero.
            if (cantidad <= 0) {
                return false;
            }

            // Se verifica que existan suficientes unidades disponibles para realizar la reserva.
            if (cantidad > cantidadTotal - cantidadReservada) {
                return false;
            }

            // Se suman las unidades solicitadas a la cantidad reservada.
            this.cantidadReservada += cantidad;

            // Se confirma que la reserva se realizó correctamente.
            return true;
        }
    }

    //**********************************************************************
    //**********************************************************************

    // Método que permite liberar unidades reservadas de un producto.
    public void liberarReserva(int cantidad) {
        synchronized (BLOQUEO_SALDOS) {

            // Se verifica que la cantidad que se desea liberar sea mayor que cero.
            if (cantidad <= 0) {

                // Se detiene la operación y lanza un error si la cantidad es inválida.
                throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
            }

            // Se verifica que la cantidad a liberar no supere las unidades reservadas.
            if (cantidad > cantidadReservada) {

                // Se detiene la operación para evitar que las unidades reservadas sean negativas.
                throw new IllegalArgumentException("La cantidad supera las unidades reservadas.");
            }

            // Se restan las unidades liberadas de la cantidad reservada.
            this.cantidadReservada -= cantidad;
        }
    }


    //**********************************************************************
    //**********************************************************************

    // Método que permite descontar las unidades reservadas cuando se confirma su salida.
    public void descontarReserva(int cantidad) {
        synchronized (BLOQUEO_SALDOS) {

            // Se verifica que la cantidad que se desea descontar sea mayor que cero.
            if (cantidad <= 0) {

                // Se detiene la operación y lanza un error si la cantidad es inválida.
                throw new IllegalArgumentException("La cantidad debe ser mayor que cero.");
            }

            // Se verifica que la cantidad no supere las unidades reservadas.
            if (!alcanzaSaldoReservado(cantidad)) {

                // Se detiene la operación si no existen suficientes unidades reservadas.
                throw new IllegalArgumentException("La cantidad supera las unidades reservadas.");
            }

            aplicarDescuentoValidado(cantidad);
        }
    }

    // Inventario conserva BLOQUEO_SALDOS entre la validación y la aplicación.
    final boolean alcanzaSaldoReservado(long cantidad) {
        return cantidad <= cantidadReservada && cantidad <= cantidadTotal;
    }

    final void aplicarDescuentoValidado(int cantidad) {
        cantidadTotal -= cantidad;
        cantidadReservada -= cantidad;
    }

}
