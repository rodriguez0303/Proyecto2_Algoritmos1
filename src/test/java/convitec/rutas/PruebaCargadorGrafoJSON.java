package convitec.rutas;

import convitec.modelo.Pedido;
import convitec.modelo.Sede;

import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class PruebaCargadorGrafoJSON {

    private static final String CONEXION = "{\"origen\":\"S001\",\"destino\":\"S002\",\"tiempo\":35}";
    private static int correctas;
    private static int errores;

    public static void main(String[] args) throws Exception {
        probarArchivos();
        probarEsquema();
        probarEjemplo();
        System.out.println("Resultado: " + correctas + " correctas, " + errores + " incorrectas.");
        if (errores > 0) {
            throw new AssertionError("Fallaron pruebas de CargadorGrafoJSON.");
        }
    }

    private static void probarArchivos() throws Exception {
        CargadorGrafoJSON cargador = new CargadorGrafoJSON();
        Path directorio = Files.createTempDirectory("convitec-rutas-");
        Path archivo = directorio.resolve("rutas.json");
        Path inexistente = directorio.resolve("faltante.json");
        try {
            verificar("Sin carga previa", cargador.getRutaArchivo() == null);
            verificar("Archivo inexistente", !cargador.validarArchivo(inexistente.toString()));
            verificarRechazo("Error de lectura de archivo inexistente", UncheckedIOException.class,
                    () -> cargador.cargarGrafo(inexistente.toString()));
            verificar("Directorio ilegible como archivo", !cargador.validarArchivo(directorio.toString()));
            verificarRechazo("Error de lectura de directorio", UncheckedIOException.class,
                    () -> cargador.cargarGrafo(directorio.toString()));
            verificar("Ruta de archivo nula o inválida", !cargador.validarArchivo(null)
                    && !cargador.validarArchivo(" ") && !cargador.validarArchivo("ruta\0"));

            Files.writeString(archivo, "");
            verificar("Archivo vacío", !cargador.validarArchivo(archivo.toString()));
            Files.write(archivo, new byte[]{(byte) 0xc3, 0x28});
            verificar("UTF-8 inválido", !cargador.validarArchivo(archivo.toString()));
            verificarRechazo("Error al leer UTF-8 inválido", UncheckedIOException.class,
                    () -> cargador.cargarGrafo(archivo.toString()));

            Files.writeString(archivo, documento(CONEXION), StandardCharsets.UTF_8);
            verificar("Validación de archivo sin cambiar última ruta", cargador.validarArchivo(archivo.toString())
                    && cargador.getRutaArchivo() == null);
            GrafoDistribucion grafo = cargador.cargarGrafo(archivo.toString());
            Sede sede = new Sede("S001", "Primera sede");
            Pedido pedido = new Pedido("PED-1", "S002");
            int origen = grafo.buscarIndiceVertice(sede.getCodigo());
            int destino = grafo.buscarIndiceVertice(pedido.getDestino());
            verificar("Identificadores de Sede y Pedido y conexión bidireccional",
                    origen >= 0 && destino >= 0 && grafo.obtenerTiempo(origen, destino) == 35
                            && grafo.obtenerTiempo(destino, origen) == 35);
            verificar("Última ruta cargada", archivo.toString().equals(cargador.getRutaArchivo()));

            Files.writeString(archivo, documento(CONEXION + "," + CONEXION));
            verificar("Validación incluye conexiones repetidas", !cargador.validarArchivo(archivo.toString()));
            verificarRechazo("Falla una carga con una conexión válida seguida de una inválida",
                    IllegalArgumentException.class, () -> cargador.cargarGrafo(archivo.toString()));
            verificar("La carga fallida conserva el grafo previo y la última ruta",
                    grafo.obtenerCantidadVertices() == 2 && grafo.obtenerTiempo(origen, destino) == 35
                            && archivo.toString().equals(cargador.getRutaArchivo()));
            GrafoDistribucion nuevo = cargador.construirGrafo("{\"rutas\":[]}");
            verificar("Cada construcción devuelve un grafo independiente",
                    nuevo.obtenerCantidadVertices() == 0 && grafo.obtenerCantidadVertices() == 2);
        } finally {
            Files.deleteIfExists(archivo);
            Files.deleteIfExists(directorio);
        }
    }

    private static void probarEsquema() {
        CargadorGrafoJSON cargador = new CargadorGrafoJSON();
        String escapado = " \t{\r\n\"r\\u0075tas\":[{\"tiempo\":5, "
                + "\"destino\":\"Caf\\u00e9 \\uD83D\\uDE80\","
                + "\"origen\":\"A\\\"B\\\\C\\/D\\b\\f\\n\\r\\t\"}]}\n";
        GrafoDistribucion grafo = cargador.construirGrafo(escapado);
        verificar("Espacios JSON, campos reordenados y escapes válidos",
                grafo.buscarIndiceVertice("Café 🚀") >= 0
                        && grafo.buscarIndiceVertice("A\"B\\C/D\b\f\n\r\t") >= 0);
        GrafoDistribucion literal = cargador.construirGrafo(
                documento("{\"origen\":\" A \",\"destino\":\"a\",\"tiempo\":2147483646}"));
        verificar("Códigos literales y mayor tiempo utilizable por Dijkstra",
                literal.buscarIndiceVertice(" A ") == 0 && literal.buscarIndiceVertice("A") == -1
                        && new Dijkstra(literal).obtenerTiempoMinimo(0, 1) == 2147483646);

        verificarInvalido(cargador, "Contenido nulo", null);
        verificarInvalido(cargador, "Objeto principal faltante", "[]");
        verificarInvalido(cargador, "Campo rutas faltante", "{}");
        verificarInvalido(cargador, "Campo rutas con tipo incorrecto", "{\"rutas\":{}}");
        verificarInvalido(cargador, "Campo rutas repetido", "{\"rutas\":[],\"rutas\":[]}");
        verificarInvalido(cargador, "Contenido después del objeto", documento(CONEXION) + " {}");
        verificarInvalido(cargador, "Coma final en arreglo", documento(CONEXION + ","));
        verificarInvalido(cargador, "Objeto sin cerrar", "{\"rutas\":[" + CONEXION + "]");
        verificarInvalido(cargador, "Conexión con tipo incorrecto", documento("null"));
        verificarInvalido(cargador, "Campo obligatorio faltante", documento("{\"origen\":\"A\",\"tiempo\":4}"));
        verificarInvalido(cargador, "Campo desconocido", documento(CONEXION.replace("\"tiempo\"", "\"minutos\"")));
        verificarInvalido(cargador, "Campo repetido", documento(CONEXION.replace("\"tiempo\":", "\"origen\":\"A\",\"tiempo\":")));
        verificarInvalido(cargador, "Identificador numérico", documento(CONEXION.replace("\"S001\"", "101")));
        verificarInvalido(cargador, "Identificador en blanco", documento(CONEXION.replace("S001", " ")));
        verificarInvalido(cargador, "Conexión consigo mismo", documento(CONEXION.replace("S002", "S001")));
        verificarInvalido(cargador, "Escape desconocido", documento(CONEXION.replace("S001", "A\\q")));
        verificarInvalido(cargador, "Escape Unicode inválido", documento(CONEXION.replace("S001", "A\\u12G4")));
        verificarInvalido(cargador, "Control sin escapar", documento(CONEXION.replace("S001", "A\n")));
        for (String tiempo : new String[]{"0", "-1", "035", "35.0", "1e2", "\"35\"", "null", "2147483647", "2147483648"}) {
            verificarInvalido(cargador, "Tiempo inválido " + tiempo, documento(CONEXION.replace("35", tiempo)));
        }
        verificarInvalido(cargador, "Repetición directa", documento(CONEXION + "," + CONEXION));
        verificarInvalido(cargador, "Repetición invertida",
                documento(CONEXION + ",{\"origen\":\"S002\",\"destino\":\"S001\",\"tiempo\":50}"));
    }

    private static void probarEjemplo() {
        CargadorGrafoJSON cargador = new CargadorGrafoJSON();
        GrafoDistribucion grafo = cargador.cargarGrafo("src/main/resources/rutas.json");
        int vertices = grafo.obtenerCantidadVertices();
        int conexiones = 0;
        for (int origen = 0; origen < vertices; origen++) {
            for (int destino = origen + 1; destino < vertices; destino++) {
                if (grafo.obtenerTiempo(origen, destino) > 0) {
                    conexiones++;
                }
            }
        }
        verificar("Ejemplo con 13 vértices únicos y 15 conexiones", vertices == 13 && conexiones == 15);
        Dijkstra dijkstra = new Dijkstra(grafo);
        int liberia = grafo.buscarIndiceVertice("Liberia");
        int canas = grafo.buscarIndiceVertice("Cañas");
        int puntarenas = grafo.buscarIndiceVertice("Puntarenas");
        int sanJose = grafo.buscarIndiceVertice("San José");
        verificar("Ruta dentro de Guanacaste", dijkstra.obtenerTiempoMinimo(liberia, canas) == 65);
        verificar("Guanacaste y San José en componentes distintos",
                !dijkstra.calcularCamino(liberia, sanJose).esAlcanzable()
                        && !dijkstra.calcularCamino(sanJose, canas).esAlcanzable());
        ResultadoDijkstra camino = dijkstra.calcularCamino(puntarenas, sanJose);
        verificar("Dijkstra encuentra la ruta Puntarenas–Alajuela–San José",
                camino.esAlcanzable() && camino.getDistancia() == 115
                        && camino.getCamino().tamaño() == 3 && camino.getCamino().obtener(1).equals("Alajuela"));
    }

    private static String documento(String conexiones) {
        return "{\"rutas\":[" + conexiones + "]}";
    }

    private static void verificarInvalido(CargadorGrafoJSON cargador, String descripcion, String json) {
        verificarRechazo(descripcion, IllegalArgumentException.class, () -> cargador.construirGrafo(json));
    }

    private static void verificarRechazo(String descripcion, Class<? extends RuntimeException> tipo, Runnable accion) {
        try {
            accion.run();
        } catch (RuntimeException e) {
            verificar(descripcion, tipo.isInstance(e));
            return;
        }
        verificar(descripcion, false);
    }

    private static void verificar(String descripcion, boolean resultado) {
        if (resultado) {
            correctas++;
            System.out.println("CORRECTO: " + descripcion);
        } else {
            errores++;
            System.out.println("INCORRECTO: " + descripcion);
        }
    }
}
