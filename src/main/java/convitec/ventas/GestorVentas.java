package convitec.ventas;

// Se importa la clase ListaEnlazada del paquete estructuras,
    // para almacenar temporalmente el historial de ventas
import convitec.estructuras.ListaEnlazada;

// Se importa la clase Venta del paquete modelo,
    // para consultar la información de las ventas realizadas,
        // como su identificador, fecha, productos, cantidades y monto.
import convitec.modelo.Venta;

// Se importa la clase GestorPedidos del paquete pedidos,
    // para acceder a las ventas registradas en la sede local
import convitec.pedidos.GestorPedidos;

// Se importa la clase Producto del paquete modelo,
    // para obtener el código del producto
import convitec.modelo.Producto;

// Se importa la clase DetallePedido del paquete modelo,
    // para consultar los productos, cantidades y subtotales registrados en cada venta.
import convitec.modelo.DetallePedido;

// Se importa la clase BigDecimal del paquete java.math,
    // para realizar operaciones matemáticas con valores monetarios  sin perder precisión decimal.
import java.math.BigDecimal;

// Clase encargada de gestionar las consultas de las ventas
    // registradas en la sede local, permitiendo acceder a su historial
public class GestorVentas {

    // Almacena la referencia al gestor de pedidos de la sede local,
        // donde se encuentran registradas las ventas realizadas.
    private final GestorPedidos gestorPedidos;

    //*************************************************************************
    //*************************************************************************

    // Constructor de la clase GestorVentas.
    public GestorVentas(GestorPedidos gestorPedidos) {

        // Se verifica que exista un gestor de pedidos para consultar las ventas,
        if (gestorPedidos == null) {
            throw new IllegalArgumentException("El gestor de pedidos no puede ser null");
        }

        // Asigna el gestor de pedidos recibido al atributo de la clase.
        this.gestorPedidos = gestorPedidos;
    }

    //*************************************************************************
    // CONSULTAR EL CÓDIGO DE LA SEDE LOCAL
    //*************************************************************************

    // Método que permite consultar el código de la sede local,
        // a la cual pertenecen las ventas registradas.
    public String getCodigoSedeLocal() {

        // Clase GestorPedidos, método getCodigoSedeLocal().
            // Retorna el código de identificación de la sede local.
        return gestorPedidos.getCodigoSedeLocal();
    }

    //**********************************************************************
    // CONSULTAR LA CANTIDAD DE VENTAS
    //**********************************************************************

    // Método que permite consultar la cantidad de ventas
        // registradas en la sede local.
    public int getCantidadVentas() {

        // Clase GestorPedidos, método getCantidadVentas().
            // Retorna la cantidad de ventas almacenadas en la lista.
        return gestorPedidos.getCantidadVentas();
    }

    //**********************************************************************
    // BUSCAR UNA VENTA POR SU IDENTIFICADOR
    //**********************************************************************

    // Método que permite buscar una venta registrada,
        // utilizando su código de identificación.
    public Venta buscarVenta(String idVenta) {

        // Clase GestorPedidos, método buscarVenta(String idVenta).
            // Busca la venta utilizando el identificador recibido.
            // Si el identificador no es válido o la venta no existe
            // el método retorna null.
        return gestorPedidos.buscarVenta(idVenta);
    }

    //**********************************************************************
    // CONSULTAR UNA VENTA POR SU POSICIÓN
    //**********************************************************************

    // Método que permite consultar una venta registrada,
        // utilizando la posición que ocupa dentro de la lista.
    public Venta obtenerVenta(int indice) {

        // Clase GestorPedidos, método obtenerVenta(int indice).
            // Retorna el objeto Venta correspondiente a la posición.
                // Si el índice no es válido, ListaEnlazada genera una excepción.
        return gestorPedidos.obtenerVenta(indice);
    }
    //**********************************************************************
    // OBTENER EL HISTORIAL DE VENTAS
    //**********************************************************************

    // Método que permite obtener el historial de ventas
        // registradas en la sede local.
    public ListaEnlazada<Venta> consultarVentas() {

        // Clase ListaEnlazada, constructor ListaEnlazada().
            // Crea una lista temporal para almacenar las referencias
                // de las ventas registradas en la sede local.
        ListaEnlazada<Venta> historial = new ListaEnlazada<>();

        // Sincroniza la consulta con el gestor de pedidos,
            // evitando que se registren nuevas ventas mientras
                // se obtiene el historial.
        synchronized (gestorPedidos) {

            // Clase GestorPedidos, método getCantidadVentas().
                // Obtiene la cantidad de ventas registradas.
            int cantidadVentas = gestorPedidos.getCantidadVentas();

            // Recorre las ventas registradas desde la primera
                // hasta la última posición de la lista.
            for (int i = 0; i < cantidadVentas; i++) {

                // Clase GestorPedidos, método obtenerVenta(int indice).
                    // Obtiene la venta correspondiente a la posición actual.
                Venta venta = gestorPedidos.obtenerVenta(i);

                // Clase ListaEnlazada, método agregar(Venta venta).
                    // Agrega la referencia de la venta al historial,
                        // sin crear un nuevo objeto Venta.
                historial.agregar(venta);
            }
        }

        // Retorna el historial de ventas de la sede local.
            // Si no existen ventas, retorna una lista vacía.
        return historial;
    }

    //**********************************************************************
    // OBTENER VENTAS POR PRODUCTO
    //**********************************************************************

    // Método que permite calcular el monto total de las ventas
        // realizadas de un determinado producto en la sede local,
            // utilizando su código de identificación.
    public BigDecimal obtenerVentasPorProducto(String codigo) {

        // Verifica que el código del producto sea válido.
            // Si es null, está vacío o contiene solamente espacios,se genera una excepción.
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException(
                    "El código del producto no es válido");
        }

        // Elimina los espacios al inicio y al final del código.
        codigo = codigo.trim();

        // Se inicializa en cero el monto total de las ventas del producto.
        BigDecimal total = BigDecimal.ZERO;

        // Clase GestorVentas, método consultarVentas().
            // Obtiene el historial de ventas de la sede local.
        ListaEnlazada<Venta> historial = consultarVentas();

        // Se recorre todas las ventas registradas en el historial.
        for (int i = 0; i < historial.tamaño(); i++) {

            // Clase ListaEnlazada, método obtener(int indice).
                // Obtiene la venta correspondiente a la posición actual.
            Venta venta = historial.obtener(i);

            // Clase Venta, método getCantidadDetalles().
                // Obtiene la cantidad de detalles registrados en la venta
                    // para recorrer todos los productos que contiene.
            for (int j = 0; j < venta.getCantidadDetalles(); j++) {

                // Clase Venta, método getDetalle(int indice).
                    // Obtiene el detalle del producto en la posición actual.
                DetallePedido detalle = venta.getDetalle(j);

                // Clase DetallePedido, método getCodigoProducto().
                    // Compara el código del producto registrado en la venta
                        // con el código del producto que se desea consultar.
                if (detalle.getCodigoProducto().equals(codigo)) {

                    // Clase DetallePedido, método getSubtotal().
                        // Obtiene el monto generado por el producto,
                            // considerando su cantidad y precio unitario.
                                // Suma el subtotal del producto al monto acumulado.
                    total = total.add(detalle.getSubtotal());
                }
            }
        }

        // Retorna el monto total generado por las ventas del producto.
            // Si no se encontraron ventas del producto, retorna cero.
        return total;
    }

    //**********************************************************************
    // CALCULAR EL RENDIMIENTO DEL PRODUCTO
    //**********************************************************************

    // Método que permite consultar los ingresos generados
        // por las ventas de un determinado producto en la sede local.
    public BigDecimal calcularRendimiento(Producto producto) {

        // Se verifica que el producto recibido no sea null.
        if (producto == null) {
            throw new IllegalArgumentException("Verifique que haya ingresado un producto válido");
        }

        // Clase Producto, método getCodigo().
            // Obtiene el código de identificación del producto.
        String codigo = producto.getCodigo();

        // Clase GestorVentas, método obtenerVentasPorProducto(String codigo).
            // Obtiene y retorna el monto total de las ventas del producto en la sede local.
        return obtenerVentasPorProducto(codigo);
    }


}