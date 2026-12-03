package convitec.configuracion;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/**
 * Cuatro procesos JVM reales, con sus propios archivos, puertos, HTTP y
 * conexiones RabbitMQ. La defensa todavía deberá repetirse en dos PCs.
 */
public class PruebaCuatroProcesos {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2)).build();
    private static int verificaciones;
    private static final String[] NOMBRES = {"Liberia", "Alajuela", "San José", "Limón"};
    private static final String[] VERTICES = {"Liberia", "Alajuela", "San José", "Limón"};

    public static void main(String[] args) throws Exception {
        Process[] procesos = new Process[4];
        int[] puertos = new int[4];
        String[] codigos = new String[4];
        Path tmp = Files.createTempDirectory("convitec-cuatro-procesos-");
        String sufijo = String.valueOf(System.nanoTime());
        try {
            for (int i = 0; i < 4; i++) {
                codigos[i] = "C" + i + "_" + sufijo;
                puertos[i] = puertoLibre(puertos, i);
                Path log = tmp.resolve("sede" + i + ".log");
                ProcessBuilder pb = new ProcessBuilder(
                        Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                        "-cp", System.getProperty("java.class.path"),
                        "convitec.configuracion.AplicacionConviTEC",
                        codigos[i], NOMBRES[i], "localhost", "5672", "guest", "guest",
                        String.valueOf(puertos[i]), tmp.resolve("datos").toString(),
                        "src/main/resources/rutas.json", VERTICES[i]);
                pb.directory(Path.of("").toAbsolutePath().toFile());
                pb.redirectErrorStream(true);
                pb.redirectOutput(log.toFile());
                procesos[i] = pb.start();
            }

            for (int i = 0; i < 4; i++) {
                int n = i;
                esperar(() -> {
                    try {
                        return procesos[n].isAlive()
                                && get(puertos[n], "api/estado").statusCode() == 200;
                    } catch (Exception e) {
                        return false;
                    }
                }, 18000, "No arrancó la sede " + NOMBRES[i]
                        + ": " + Files.readString(tmp.resolve("sede" + i + ".log")));
            }
            verificar(true, "Las cuatro sedes arrancaron como procesos Java independientes");
            for (int i = 0; i < 4; i++) {
                verificar(get(puertos[i], "").statusCode() == 200,
                        "Cada sede publica su propia interfaz HTTP " + NOMBRES[i]);
            }

            // Un producto existe solamente en San José.
            String producto = "PROD_" + sufijo;
            HttpResponse<String> alta = post(puertos[2], "api/productos",
                    "codigo=" + producto
                            + "&nombre=Producto+remoto&categoria=Pruebas&precio=125.00");
            verificar(alta.statusCode() == 201,
                    "Producto de San José creado desde HTTP: " + alta.body());
            HttpResponse<String> unidades = post(puertos[2], "api/inventario/unidades",
                    "codigo=" + producto + "&cantidad=4");
            verificar(unidades.statusCode() == 200, "Se cargaron existencias en San José");

            esperar(() -> {
                try {
                    String global = get(puertos[0], "api/catalogo").body();
                    return global.contains(producto) && global.contains("Sede " + codigos[2])
                            && global.contains("4 unidades disponibles");
                } catch (Exception e) {
                    return false;
                }
            }, 12000, "Liberia no recibió el catálogo y las existencias de San José");
            verificar(true, "Liberia conoce el producto remoto mediante RabbitMQ");

            // Liberia está aislada para entregas, pero puede abastecerse desde San José.
            String id = "P_CUATRO_" + sufijo;
            String datos = producto + ",2,125.00";
            HttpResponse<String> pedido = post(puertos[0], "api/pedidos",
                    "id=" + id + "&destino=Ca%C3%B1as&detalles="
                            + URLEncoder.encode(datos, StandardCharsets.UTF_8));
            verificar(pedido.statusCode() == 201
                            && pedido.body().contains("PEDIDO CONFIRMADO"),
                    "Liberia reserva en San José para entregar en Cañas: " + pedido.body());
            verificar(get(puertos[0], "api/pedidos").body().contains(id),
                    "Liberia guarda el pedido en su propio historial");
            esperar(() -> {
                try {
                    String inventario = get(puertos[2], "api/inventario").body();
                    return inventario.contains(producto)
                            && inventario.contains("Cantidad total: 2");
                } catch (Exception e) {
                    return false;
                }
            }, 12000, "San José no descontó el producto reservado");
            verificar(true, "San José descontó dos unidades mediante RabbitMQ");

            // El componente aislado no admite despachar de Liberia a San José.
            HttpResponse<String> imposible = post(puertos[0], "api/pedidos",
                    "id=RUTA_NO_" + sufijo + "&destino=San+Jos%C3%A9&detalles="
                            + URLEncoder.encode(producto + ",1,125.00",
                                    StandardCharsets.UTF_8));
            verificar(imposible.statusCode() == 409,
                    "La sede de Guanacaste rechaza entregas a otro componente del grafo");
            for (int i = 1; i < 4; i++) {
                verificar(get(puertos[i], "api/pedidos").body().contains(
                                "No existen pedidos") || !get(puertos[i], "api/pedidos").body()
                                .contains(id),
                        "El historial del pedido no invade otra sede");
            }

            System.out.println("PruebaCuatroProcesos: " + verificaciones
                    + " verificaciones correctas, 0 fallidas.");
        } finally {
            for (Process p : procesos) {
                if (p != null && p.isAlive()) {
                    try {
                        p.getOutputStream().write('\n');
                        p.getOutputStream().flush();
                    } catch (IOException ignored) {
                        // El proceso pudo cerrarse por su cuenta.
                    }
                }
            }
            for (Process p : procesos) {
                if (p != null && p.isAlive()) {
                    if (!p.waitFor(5, java.util.concurrent.TimeUnit.SECONDS)) {
                        p.destroyForcibly();
                    }
                }
            }
        }
    }

    private static int puertoLibre(int[] usados, int cantidad) throws IOException {
        for (int intento = 0; intento < 30; intento++) {
            int puerto;
            try (ServerSocket s = new ServerSocket(0)) {
                puerto = s.getLocalPort();
            }
            boolean libre = true;
            for (int i = 0; i < cantidad; i++) {
                if (usados[i] == puerto) {
                    libre = false;
                }
            }
            if (libre) return puerto;
        }
        throw new IOException("No se pudo seleccionar un puerto libre");
    }

    private static HttpResponse<String> get(int puerto, String path) throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create(
                        "http://127.0.0.1:" + puerto + "/" + path))
                        .timeout(Duration.ofSeconds(3)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> post(int puerto, String path, String datos)
            throws Exception {
        return HTTP.send(HttpRequest.newBuilder(URI.create(
                        "http://127.0.0.1:" + puerto + "/" + path))
                        .timeout(Duration.ofSeconds(4))
                        .header("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(datos)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static void esperar(java.util.function.BooleanSupplier ok, long ms,
                               String error) throws Exception {
        long hasta = System.nanoTime() + ms * 1_000_000L;
        while (System.nanoTime() < hasta) {
            if (ok.getAsBoolean()) return;
            Thread.sleep(70);
        }
        throw new AssertionError(error);
    }

    private static void verificar(boolean ok, String nombre) {
        if (!ok) throw new AssertionError(nombre);
        verificaciones++;
        System.out.println("OK: " + nombre);
    }
}
