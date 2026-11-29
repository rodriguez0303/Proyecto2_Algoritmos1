package convitec.persistencia;

import convitec.inventario.ExistenciaProducto;
import convitec.inventario.Inventario;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

// Clase encargada de guardar y reconstruir el inventario de UNA sede
// en un archivo de texto local (requisito: sin base de datos).
//
// Formato del archivo (ejemplo inventario.txt):
//      CONVITEC|INVENTARIO|1
//      P|LECHE-1L|50|8        <- código | cantidad total | cantidad reservada
//      P|PAN-INT|20|0
//      FIN|2
//
// ¿Por qué se guarda también la cantidad reservada?
// Porque el enunciado pide que al reiniciar no se pierdan las reservas.
// Las reservas de pedidos locales también se guardan aparte (reservas.txt),
// pero las que hizo InventarioGlobal para OTRA sede solo quedan reflejadas
// en este número. Por eso el inventario es la fuente de verdad de las
// cantidades, y reservas.txt es la fuente de verdad de "de quién" son.
public class PersistenciaInventario {

    ////////////////////

    // Tipo que se escribe en el encabezado del archivo.
    static final String TIPO = "INVENTARIO";

    // Marca de cada línea de producto.
    private static final String MARCA_PRODUCTO = "P";

    // Ruta del archivo de inventario de la sede (atributo del UML).
    private final Path archivoInventario;

    ////////////////////

    // Constructor: recibe la ruta completa del archivo (la arma GestorArchivos).
    public PersistenciaInventario(Path archivoInventario) {
        if (archivoInventario == null) {
            throw new IllegalArgumentException("La ruta del archivo de inventario no puede ser null");
        }
        this.archivoInventario = archivoInventario;
    }

    // Constructor alternativo con String, cómodo para pruebas.
    public PersistenciaInventario(String archivoInventario) {
        this(Path.of(validarTexto(archivoInventario)));
    }

    ////////////////////

    // Guarda el inventario completo de forma segura (temporal + reemplazo).
    // Si ocurre un error de escritura, el archivo anterior queda intacto y se
    // lanza UncheckedIOException para que quien llamó se entere.
    // Complejidad: O(n) líneas, pero cada consulta de Inventario es O(n) por
    // su búsqueda lineal -> O(n²) en total con el Inventario actual (arreglo).
    public void guardar(Inventario inventario) {
        try {
            FormatoArchivo.escribirSeguro(archivoInventario, serializar(inventario));
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "No se pudo guardar el inventario en " + archivoInventario, e);
        }
    }

    ////////////////////

    // Convierte el inventario a texto (sin escribirlo).
    // Es de paquete porque GestorArchivos la usa en el guardado "todo o nada".
    String serializar(Inventario inventario) {

        if (inventario == null) {
            throw new IllegalArgumentException("El inventario no puede ser null");
        }

        // Se usa el método público obtenerCodigos() para recorrer los productos
        // sin depender del arreglo interno de Inventario.
        String[] codigos = inventario.obtenerCodigos();
        String[] lineas = new String[codigos.length];

        for (int i = 0; i < codigos.length; i++) {
            String codigo = codigos[i];
            lineas[i] = FormatoArchivo.unir(
                    MARCA_PRODUCTO,
                    codigo,
                    String.valueOf(inventario.consultarCantidadTotal(codigo)),
                    String.valueOf(inventario.consultarCantidadReservada(codigo))
            );
        }

        return FormatoArchivo.armarContenido(TIPO, lineas, lineas.length);
    }

    ////////////////////

    // Reconstruye un Inventario NUEVO a partir del archivo.
    // - Si el archivo no existe, devuelve un inventario vacío (primer arranque).
    // - Si el archivo está dañado, lanza ArchivoCorruptoException.
    // Las reservas se reconstruyen con reservarProducto(), así el objeto queda
    // con las mismas reglas internas que si la reserva se hubiera hecho en vivo.
    public Inventario cargar() {

        Inventario inventario = new Inventario();

        if (!existeArchivo()) {
            return inventario;
        }

        String[] lineas;
        try {
            lineas = FormatoArchivo.leerValidado(archivoInventario, TIPO);
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "No se pudo leer el inventario de " + archivoInventario, e);
        }

        for (int i = 0; i < lineas.length; i++) {
            agregarLinea(inventario, lineas[i]);
        }

        return inventario;
    }

    ////////////////////

    // Interpreta una línea "P|codigo|total|reservada" y la agrega al inventario.
    private void agregarLinea(Inventario inventario, String linea) {

        String[] campos = FormatoArchivo.dividir(linea);
        FormatoArchivo.exigirCampos(campos, 4, linea);

        if (!MARCA_PRODUCTO.equals(campos[0])) {
            throw new ArchivoCorruptoException("Línea desconocida en inventario: " + linea);
        }

        String codigo = campos[1];
        int total = FormatoArchivo.leerEntero(campos[2], "cantidad total");
        int reservada = FormatoArchivo.leerEntero(campos[3], "cantidad reservada");

        // Reglas de consistencia: nunca se reservan más unidades de las que hay.
        if (total < 0 || reservada < 0 || reservada > total) {
            throw new ArchivoCorruptoException("Cantidades inconsistentes en: " + linea);
        }

        // ExistenciaProducto valida el código (no vacío) y la cantidad total.
        ExistenciaProducto existencia;
        try {
            existencia = new ExistenciaProducto(codigo, total);
        } catch (IllegalArgumentException e) {
            throw new ArchivoCorruptoException("Producto inválido en: " + linea, e);
        }

        // registrarProducto devuelve false si el código está repetido.
        if (!inventario.registrarProducto(existencia)) {
            throw new ArchivoCorruptoException("Producto repetido en inventario: " + codigo);
        }

        // Se vuelven a reservar las unidades que estaban reservadas.
        if (reservada > 0 && !inventario.reservarProducto(codigo, reservada)) {
            throw new ArchivoCorruptoException("No se pudo restaurar la reserva de " + codigo);
        }
    }

    ////////////////////

    // Indica si el archivo de inventario ya existe (¿la sede tiene datos?).
    public boolean existeArchivo() {
        return Files.isRegularFile(archivoInventario);
    }

    ////////////////////

    // Borra el archivo de inventario (y un .tmp sobrante, si hubiera).
    // Devuelve true si existía y se borró. Útil para pruebas o para
    // reiniciar una sede desde cero.
    public boolean eliminarArchivo() {
        try {
            Files.deleteIfExists(FormatoArchivo.rutaTemporal(archivoInventario));
            return Files.deleteIfExists(archivoInventario);
        } catch (IOException e) {
            return false;
        }
    }

    ////////////////////

    public Path getArchivoInventario() {
        return archivoInventario;
    }

    private static String validarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("La ruta del archivo no puede estar vacía");
        }
        return texto.trim();
    }
}
