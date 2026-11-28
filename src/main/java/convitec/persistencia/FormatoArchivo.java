package convitec.persistencia;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

// Clase auxiliar (no aparece en el UML) que reúne lo que comparten
    // PersistenciaInventario y PersistenciaPedidosVentas:
        // 1) el formato de texto de los archivos (campos separados por '|'),
        // 2) la escritura segura (archivo temporal + reemplazo atómico),
        // 3) la lectura validada (encabezado + línea final FIN).
// Se dejó como clase de paquete (sin public) porque solo la usan las
    // clases de persistencia; así se evita repetir el mismo código en ambas.
//
// Formato general de TODOS los archivos de ConviTEC:
//      CONVITEC|<TIPO>|1          <- encabezado: tipo de archivo y versión
//      ...líneas de datos...
//      FIN|<cantidad de líneas>   <- cierre: prueba de que el archivo está completo
//
// Si el programa se cae a mitad de una escritura, el archivo real nunca queda
    // a medias: lo que queda incompleto es el .tmp, que se ignora al cargar.
// Si de todas formas el archivo está dañado (sin FIN o con conteo distinto),
    // la carga lanza una excepción en vez de reconstruir datos parciales.
final class FormatoArchivo {

    ////////////////////

    // Carácter que separa los campos de una línea.
    static final char SEPARADOR = '|';

    // Carácter de escape (mismo criterio que MensajeInventario).
    static final char ESCAPE = '\\';

    // Versión del formato. Si en el futuro cambia, se puede detectar.
    static final String VERSION = "1";

    // Prefijo del encabezado y de la línea final.
    static final String PREFIJO = "CONVITEC";
    static final String FIN = "FIN";

    // Extensión del archivo temporal usado durante la escritura segura.
    static final String EXTENSION_TEMPORAL = ".tmp";

    // Clase utilitaria: no se crean objetos de ella.
    private FormatoArchivo() {
    }

    ////////////////////

    // Escapa un campo para que pueda contener '|', '\' o saltos de línea
        // sin romper el formato. Ejemplo: "A|B" se guarda como "A\|B".
    // Complejidad: O(m), m = largo del texto.
    static String escapar(String valor) {

        // Un campo null se guarda vacío (las clases del modelo no usan null
            // en los campos que se guardan, pero se protege igual).
        if (valor == null) {
            return "";
        }

        StringBuilder sb = new StringBuilder(valor.length() + 8);

        for (int i = 0; i < valor.length(); i++) {
            char c = valor.charAt(i);

            if (c == SEPARADOR || c == ESCAPE) {
                sb.append(ESCAPE).append(c);
            } else if (c == '\n') {
                sb.append(ESCAPE).append('n');
            } else if (c == '\r') {
                sb.append(ESCAPE).append('r');
            } else {
                sb.append(c);
            }
        }

        return sb.toString();
    }

    ////////////////////

    // Une varios campos ya escapados en una sola línea separada por '|'.
    static String unir(String... campos) {

        StringBuilder sb = new StringBuilder();

        for (int i = 0; i < campos.length; i++) {
            if (i > 0) {
                sb.append(SEPARADOR);
            }
            sb.append(escapar(campos[i]));
        }

        return sb.toString();
    }

    ////////////////////

    // Divide una línea en sus campos respetando los escapes.
    // Se hace en dos pasadas para no usar ArrayList (estructuras manuales):
        // 1ª pasada: cuenta los separadores reales -> tamaño del arreglo.
        // 2ª pasada: llena el arreglo des-escapando cada campo.
    // Complejidad: O(m), m = largo de la línea.
    static String[] dividir(String linea) {

        // Primera pasada: contar campos.
        int cantidad = 1;
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (c == ESCAPE) {
                i++; // se salta el carácter escapado
            } else if (c == SEPARADOR) {
                cantidad++;
            }
        }

        String[] campos = new String[cantidad];
        StringBuilder actual = new StringBuilder();
        int indice = 0;

        // Segunda pasada: construir cada campo.
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);

            if (c == ESCAPE) {
                if (i + 1 >= linea.length()) {
                    throw new ArchivoCorruptoException(
                        "Escape incompleto al final de la línea: " + linea);
                }
                char siguiente = linea.charAt(++i);
                if (siguiente == 'n') {
                    actual.append('\n');
                } else if (siguiente == 'r') {
                    actual.append('\r');
                } else {
                    actual.append(siguiente);
                }
            } else if (c == SEPARADOR) {
                campos[indice++] = actual.toString();
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }

        campos[indice] = actual.toString();
        return campos;
    }

    ////////////////////

    // Arma el contenido completo de un archivo: encabezado + líneas + FIN.
    // 'lineas' es un arreglo nativo y 'cantidad' cuántas posiciones se usan.
    static String armarContenido(String tipo, String[] lineas, int cantidad) {

        StringBuilder sb = new StringBuilder();
        sb.append(PREFIJO).append(SEPARADOR).append(tipo)
          .append(SEPARADOR).append(VERSION).append('\n');

        for (int i = 0; i < cantidad; i++) {
            sb.append(lineas[i]).append('\n');
        }

        sb.append(FIN).append(SEPARADOR).append(cantidad).append('\n');
        return sb.toString();
    }

    ////////////////////

    // FASE 1 de la escritura segura: escribe todo en "<archivo>.tmp" y
        // obliga al sistema operativo a bajarlo al disco (force = fsync).
    // Devuelve la ruta del temporal. El archivo real todavía no se toca.
    static Path escribirTemporal(Path destino, String contenido) throws IOException {

        Path carpeta = destino.toAbsolutePath().getParent();
        if (carpeta != null) {
            Files.createDirectories(carpeta);
        }

        Path temporal = rutaTemporal(destino);
        byte[] bytes = contenido.getBytes(StandardCharsets.UTF_8);

        // Se usa FileChannel para poder llamar force(true): garantiza que los
            // bytes estén en disco antes de reemplazar el archivo real.
        try (FileChannel canal = FileChannel.open(temporal,
                StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING,
                StandardOpenOption.WRITE);
             OutputStream salida = Channels.newOutputStream(canal)) {

            salida.write(bytes);
            salida.flush();
            canal.force(true);
        } catch (IOException e) {
            // Si falla, se borra el temporal y el archivo real queda intacto.
            Files.deleteIfExists(temporal);
            throw e;
        }

        return temporal;
    }

    ////////////////////

    // FASE 2: reemplaza el archivo real por el temporal en un solo paso.
    // ATOMIC_MOVE hace que otro proceso (o un reinicio) vea el archivo viejo
        // completo o el nuevo completo, nunca una mezcla.
    // Si el sistema de archivos no soporta el movimiento atómico se usa un
        // reemplazo normal (en NTFS de Windows sí suele estar soportado).
    static void reemplazar(Path temporal, Path destino) throws IOException {
        try {
            Files.move(temporal, destino,
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporal, destino, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    ////////////////////

    // Escritura segura completa de un solo archivo (fase 1 + fase 2).
    static void escribirSeguro(Path destino, String contenido) throws IOException {
        Path temporal = escribirTemporal(destino, contenido);
        reemplazar(temporal, destino);
    }

    ////////////////////

    // Devuelve la ruta "<archivo>.tmp" asociada a un archivo.
    static Path rutaTemporal(Path destino) {
        return destino.resolveSibling(destino.getFileName().toString() + EXTENSION_TEMPORAL);
    }

    ////////////////////

    // Lee un archivo validando su encabezado y su línea FIN.
    // Devuelve SOLO las líneas de datos en un arreglo nativo de tamaño exacto.
    // Lanza ArchivoCorruptoException si:
        // - el encabezado no es del tipo esperado o de otra versión,
        // - falta la línea FIN (archivo cortado),
        // - el conteo de FIN no coincide con las líneas leídas,
        // - hay líneas después de FIN.
    // Complejidad: O(L) amortizado, L = líneas (el arreglo crece al doble).
    static String[] leerValidado(Path archivo, String tipoEsperado) throws IOException {

        try (BufferedReader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {

            // 1) Encabezado.
            String encabezado = lector.readLine();
            String esperado = PREFIJO + SEPARADOR + tipoEsperado + SEPARADOR + VERSION;
            if (encabezado == null || !encabezado.equals(esperado)) {
                throw new ArchivoCorruptoException(
                    "Encabezado inválido en " + archivo.getFileName()
                    + ": se esperaba \"" + esperado + "\"");
            }

            // 2) Líneas de datos hasta encontrar FIN.
            String[] lineas = new String[16];
            int cantidad = 0;
            boolean finEncontrado = false;
            String linea;

            while ((linea = lector.readLine()) != null) {

                if (linea.startsWith(FIN + SEPARADOR)) {
                    int declarado = leerEntero(linea.substring(FIN.length() + 1), "FIN");
                    if (declarado != cantidad) {
                        throw new ArchivoCorruptoException(
                            archivo.getFileName() + " declara " + declarado
                            + " líneas pero tiene " + cantidad);
                    }
                    finEncontrado = true;
                    break;
                }

                if (linea.isEmpty()) {
                    continue; // tolera líneas en blanco
                }

                // Crecimiento manual del arreglo (duplicar capacidad).
                if (cantidad == lineas.length) {
                    String[] mayor = new String[lineas.length * 2];
                    for (int i = 0; i < cantidad; i++) {
                        mayor[i] = lineas[i];
                    }
                    lineas = mayor;
                }
                lineas[cantidad++] = linea;
            }

            if (!finEncontrado) {
                throw new ArchivoCorruptoException(
                    archivo.getFileName() + " está incompleto (falta la línea FIN)");
            }

            // 3) No debe haber datos después de FIN.
            while ((linea = lector.readLine()) != null) {
                if (!linea.isEmpty()) {
                    throw new ArchivoCorruptoException(
                        archivo.getFileName() + " tiene datos después de FIN");
                }
            }

            // Se devuelve un arreglo exacto (sin posiciones vacías).
            String[] exacto = new String[cantidad];
            for (int i = 0; i < cantidad; i++) {
                exacto[i] = lineas[i];
            }
            return exacto;
        }
    }

    ////////////////////

    // Convierte texto a int y, si falla, informa qué campo estaba mal.
    static int leerEntero(String texto, String campo) {
        try {
            return Integer.parseInt(texto.trim());
        } catch (NumberFormatException e) {
            throw new ArchivoCorruptoException("Valor entero inválido en " + campo + ": " + texto);
        }
    }

    ////////////////////

    // Verifica que una línea tenga exactamente la cantidad de campos esperada.
    static void exigirCampos(String[] campos, int esperados, String linea) {
        if (campos.length != esperados) {
            throw new ArchivoCorruptoException(
                "Se esperaban " + esperados + " campos y hay " + campos.length + ": " + linea);
        }
    }
}
