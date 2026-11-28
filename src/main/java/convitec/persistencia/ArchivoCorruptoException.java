package convitec.persistencia;

// Excepción que indica que un archivo de persistencia existe pero su contenido
    // no es válido: está cortado (sin FIN), tiene un encabezado de otro tipo,
        // campos de menos o valores que no se pueden convertir.
// Es una RuntimeException para no obligar a todo el sistema a declarar "throws",
    // pero GestorArchivos la deja pasar para que la sede NO arranque con datos
        // parciales (es preferible avisar que reconstruir un estado inventado).
public class ArchivoCorruptoException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ArchivoCorruptoException(String mensaje) {
        super(mensaje);
    }

    public ArchivoCorruptoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
