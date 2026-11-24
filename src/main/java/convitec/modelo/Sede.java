
package convitec.modelo;

import convitec.inventario.Inventario;

// Clase que representa una sede de ConviTEC.
    // Cada sede tiene un código, un nombre y un inventario propio.
public class Sede {

    // Atributos de la clase Sede.
    private String codigo;
    private String nombre;
    private Inventario inventario;

    // Constructor que permite crear una sede con su código y nombre.
      // También crea un inventario independiente para esa sede.
    public Sede(String codigo, String nombre) {

        // Se verifica que el código de la sede no sea nulo ni esté vacío.
        if (codigo == null || codigo.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El código de la sede no es válido.");
        }

        // Se verifica que el nombre de la sede no sea nulo ni esté vacío.
        if (nombre == null || nombre.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "El nombre de la sede no es válido.");
        }

        // Se guarda el código y el nombre de la sede.
        this.codigo = codigo;
        this.nombre = nombre;

        // Se crea un inventario exclusivo para esta sede.
        this.inventario = new Inventario();
    }

    // Se devuelve el código que identifica la sede.
    public String getCodigo() {
        return codigo;
    }

    // Se devuelve el nombre de la sede.
    public String getNombre() {
        return nombre;
    }

    // Se devuelve el inventario correspondiente a esta sede.
    public Inventario getInventario() {
        return inventario;
    }
}
