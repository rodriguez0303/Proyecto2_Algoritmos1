package convitec.modelo;

import java.math.BigDecimal;

public class DetallePedido {

    private final String codigoProducto;
    private final int cantidad;
    private final BigDecimal precioUnitario;

    public DetallePedido(String codigoProducto,
                        int cantidad,
                        BigDecimal precioUnitario) {
        if (codigoProducto == null || codigoProducto.isBlank()) {
             throw new IllegalArgumentException("El código del producto no puede estar vacío");    
        }
        if (cantidad <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        }
        if (precioUnitario == null || precioUnitario.signum() < 0) {
            throw new IllegalArgumentException("El precio unitario no puede ser negativo o null");
        }

        this.codigoProducto = codigoProducto.trim();
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }
    public String getCodigoProducto() {
        return codigoProducto;
    }

    public int getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    public BigDecimal getSubtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }
}  

