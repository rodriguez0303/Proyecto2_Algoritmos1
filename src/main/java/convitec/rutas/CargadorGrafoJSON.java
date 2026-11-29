package convitec.rutas;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Carga una red de conexiones bidireccionales desde el esquema JSON de rutas. */
public class CargadorGrafoJSON {

    private String rutaArchivo;

    /**
     * Lee un archivo UTF-8 y registra su ruta solo tras una carga correcta.
     * @throws IllegalArgumentException si la ruta o el contenido son inválidos
     * @throws UncheckedIOException si el archivo no se puede leer
     */
    public GrafoDistribucion cargarGrafo(String rutaArchivo) {
        GrafoDistribucion grafo = construirGrafo(leerArchivo(rutaArchivo));
        this.rutaArchivo = rutaArchivo;
        return grafo;
    }

    /** Comprueba la lectura, el esquema y las conexiones del archivo. */
    public boolean validarArchivo(String rutaArchivo) {
        try {
            construirGrafo(leerArchivo(rutaArchivo));
            return true;
        } catch (IllegalArgumentException | UncheckedIOException | SecurityException e) {
            return false;
        }
    }

    /**
     * Construye un grafo nuevo a partir del contenido JSON completo.
     * @throws IllegalArgumentException si el contenido o las conexiones son inválidos
     */
    public GrafoDistribucion construirGrafo(String contenido) {
        if (contenido == null) {
            throw new IllegalArgumentException("El contenido JSON es obligatorio.");
        }
        return new AnalizadorRutas(contenido).analizar();
    }

    /** Devuelve la ruta de la última carga correcta, o null antes de la primera. */
    public String getRutaArchivo() {
        return rutaArchivo;
    }

    private static String leerArchivo(String rutaArchivo) {
        if (rutaArchivo == null || rutaArchivo.isBlank()) {
            throw new IllegalArgumentException("La ruta del archivo es obligatoria.");
        }
        Path ruta = Path.of(rutaArchivo);
        try {
            if (!Files.isRegularFile(ruta)) {
                throw new IOException("No se encontró un archivo regular.");
            }
            return Files.readString(ruta, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo de rutas: " + ruta, e);
        }
    }

    private static final class AnalizadorRutas {

        private final String json;
        private int posicion;

        private AnalizadorRutas(String json) {
            this.json = json;
        }

        private GrafoDistribucion analizar() {
            exigir('{');
            if (!leerCadena().equals("rutas")) {
                throw error("Se esperaba el campo 'rutas'");
            }
            exigir(':');
            exigir('[');

            GrafoDistribucion grafo = new GrafoDistribucion();
            if (!consumir(']')) {
                do {
                    leerConexion(grafo);
                } while (consumir(','));
                exigir(']');
            }
            exigir('}');
            omitirEspacios();
            if (posicion != json.length()) {
                throw error("Hay contenido después del objeto principal");
            }
            return grafo;
        }

        private void leerConexion(GrafoDistribucion grafo) {
            exigir('{');
            String origen = null;
            String destino = null;
            Integer tiempo = null;

            if (!consumir('}')) {
                do {
                    String campo = leerCadena();
                    exigir(':');
                    switch (campo) {
                        case "origen" -> {
                            exigirCampoNuevo(campo, origen);
                            origen = leerCodigo(campo);
                        }
                        case "destino" -> {
                            exigirCampoNuevo(campo, destino);
                            destino = leerCodigo(campo);
                        }
                        case "tiempo" -> {
                            exigirCampoNuevo(campo, tiempo);
                            tiempo = leerTiempo();
                        }
                        default -> throw error("Campo desconocido: " + campo);
                    }
                } while (consumir(','));
                exigir('}');
            }

            if (origen == null || destino == null || tiempo == null) {
                throw error("Cada conexión requiere origen, destino y tiempo");
            }
            if (origen.equals(destino)) {
                throw error("Una conexión debe unir vértices distintos");
            }
            int indiceOrigen = obtenerOCrearVertice(grafo, origen);
            int indiceDestino = obtenerOCrearVertice(grafo, destino);
            if (grafo.obtenerTiempo(indiceOrigen, indiceDestino) > 0) {
                throw error("Conexión duplicada entre " + origen + " y " + destino);
            }
            grafo.agregarConexion(indiceOrigen, indiceDestino, tiempo);
        }

        private void exigirCampoNuevo(String campo, Object anterior) {
            if (anterior != null) {
                throw error("Campo repetido: " + campo);
            }
        }

        private static int obtenerOCrearVertice(GrafoDistribucion grafo, String codigo) {
            int indice = grafo.buscarIndiceVertice(codigo);
            if (indice >= 0) {
                return indice;
            }
            grafo.agregarVertice(codigo);
            return grafo.obtenerCantidadVertices() - 1;
        }

        private String leerCodigo(String campo) {
            String codigo = leerCadena();
            if (codigo.isBlank()) {
                throw error("El campo " + campo + " debe contener un código no vacío");
            }
            return codigo;
        }

        private int leerTiempo() {
            omitirEspacios();
            if (posicion == json.length() || json.charAt(posicion) < '1' || json.charAt(posicion) > '9') {
                throw error("El tiempo debe ser un número entero positivo");
            }

            int inicio = posicion++;
            while (posicion < json.length() && esDigito(json.charAt(posicion))) {
                posicion++;
            }
            if (posicion < json.length() && ".eE".indexOf(json.charAt(posicion)) >= 0) {
                throw error("El tiempo debe escribirse como un entero sin fracción ni exponente");
            }

            int tiempo;
            try {
                tiempo = Integer.parseInt(json, inicio, posicion, 10);
            } catch (NumberFormatException e) {
                throw error("El tiempo excede el rango de int");
            }
            if (tiempo == Integer.MAX_VALUE) {
                throw error("El tiempo coincide con la distancia reservada por Dijkstra para inalcanzable");
            }
            return tiempo;
        }

        private static boolean esDigito(char c) {
            return c >= '0' && c <= '9';
        }

        private String leerCadena() {
            exigir('"');
            StringBuilder cadena = new StringBuilder();
            while (posicion < json.length()) {
                char c = json.charAt(posicion++);
                if (c == '"') {
                    return cadena.toString();
                }
                if (c < 0x20) {
                    throw error("Carácter de control sin escapar");
                }
                cadena.append(c == '\\' ? leerEscape() : c);
            }
            throw error("Cadena sin cerrar");
        }

        private char leerEscape() {
            if (posicion == json.length()) {
                throw error("Escape sin terminar");
            }
            return switch (json.charAt(posicion++)) {
                case '"' -> '"';
                case '\\' -> '\\';
                case '/' -> '/';
                case 'b' -> '\b';
                case 'f' -> '\f';
                case 'n' -> '\n';
                case 'r' -> '\r';
                case 't' -> '\t';
                case 'u' -> leerUnicode();
                default -> throw error("Escape JSON inválido");
            };
        }

        private char leerUnicode() {
            int unidad = 0;
            for (int i = 0; i < 4; i++) {
                if (posicion == json.length()) {
                    throw error("Escape Unicode incompleto");
                }
                char c = json.charAt(posicion++);
                int digito = c <= 0x7f ? Character.digit(c, 16) : -1;
                if (digito < 0) {
                    throw error("Escape Unicode inválido");
                }
                unidad = unidad * 16 + digito;
            }
            return (char) unidad;
        }

        private void exigir(char esperado) {
            if (!consumir(esperado)) {
                throw error("Se esperaba '" + esperado + "'");
            }
        }

        private boolean consumir(char esperado) {
            omitirEspacios();
            if (posicion < json.length() && json.charAt(posicion) == esperado) {
                posicion++;
                return true;
            }
            return false;
        }

        private void omitirEspacios() {
            while (posicion < json.length() && " \t\r\n".indexOf(json.charAt(posicion)) >= 0) {
                posicion++;
            }
        }

        private IllegalArgumentException error(String mensaje) {
            return new IllegalArgumentException(mensaje + " (posición JSON " + (posicion + 1) + ").");
        }
    }
}
