package convitec.configuracion;

import java.io.OutputStream;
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
 * Prueba cuatro PROCESOS Java independientes con RabbitMQ y API web reales.
 * Corre en un equipo de CI; la defensa exige repetirlo sobre dos computadoras.
 */
public class PruebaCuatroProcesosWeb {
    private static final HttpClient CLIENTE = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3)).build();
    private static int correctas;

    public static void main(String[] args) throws Exception {
        String[] codigos = {"LIB", "ALA", "SJO", "LIM"};
        String[] nombres = {"Liberia", "Alajuela", "San José", "Limón"};
        String[] productos = {"P-LIB", "P-ALA", "P-SJO", "P-LIM"};
        String[] cantidades = {"3", "7", "6", "4"};
        int[] puertos = new int[4];
        Process[] procesos = new Process[4];
        Path carpeta = Files.createTempDirectory("convitec-cuatro-procesos-");
        String identificador = String.valueOf(System.nanoTime());
        String[] codigosUnicos = new String[4];
        String javaExe = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = System.getProperty("java.class.path");
        String rutaGrafo = "src/main/resources/rutas.json";

        try {
            for (int i = 0; i < 4; i++) {
                codigosUnicos[i] = codigos[i] + identificador;
                try (ServerSocket s = new ServerSocket(0)) {
                    puertos[i] = s.getLocalPort();
                }
                ProcessBuilder pb = new ProcessBuilder(javaExe, "-cp", classpath,
                        "convitec.configuracion.AplicacionConviTEC",
                        codigosUnicos[i], nombres[i], "localhost", "5672",
                        "guest", "guest", String.valueOf(puertos[i]),
                        carpeta.toString(), rutaGrafo, nombres[i]);
                pb.redirectErrorStream(true);
                pb.redirectOutput(carpeta.resolve(codigos[i] + ".log").toFile());
                procesos[i] = pb.start();
            }
            for (int i = 0; i < 4; i++) {
                final int indice = i;
                esperar(() -> {
                    try {
                        return obtener(puertos[indice], "api/estado").statusCode() == 200;
                    } catch (Exception e) {
                        return false;
                    }
                }, 15_000);
            }
            verificar(true, "Cuatro procesos independientes iniciaron servidor HTTP y RabbitMQ");

            for (int i = 0; i < 4; i++) {
                HttpResponse<String> creado = enviar(puertos[i], "api/productos",
                        "codigo=" + productos[i]
                        + "&nombre=Producto%20" + codigos[i]
                        + "&descripcion=Prueba&categoria=Comestibles&precio="
                        + (1000 * (i + 1)) + ".00");
                verificar(creado.statusCode() == 201,
                        "Registro de catálogo en " + codigos[i] + ": " + creado.body());

                HttpResponse<String> unidades = enviar(puertos[i], "api/inventario/unidades",
                        "codigo=" + productos[i] + "&cantidad=" + cantidades[i]);
                verificar(unidades.statusCode() == 200,
                        "Inventario de " + codigos[i] + " sincronizado: " + unidades.body());
            }

            // Liberia puede conseguir productos de San José aunque el grafo de
            // distribución de Guanacaste esté aislado de las demás provincias.
            esperar(() -> {
                try {
                    String datos = obtener(puertos[0], "api/catalogo").body();
                    return datos.contains("Codigo: P-SJO")
                            && datos.contains("Codigo: P-LIM")
                            && datos.matches("(?s).*Codigo: P-SJO.*?Disponibles globalmente: 6.*");
                } catch (Exception e) {
                    return false;
                }
            }, 15_000);
            verificar(true, "Catálogo global muestra existencias de las cuatro sedes");

            String detalles = "P-LIB,1,1000.00\nP-SJO,2,3000.00";
            HttpResponse<String> pedido = enviar(puertos[0], "api/pedidos",
                    "id=PED-CUATRO&destino=Ca%C3%B1as&detalles="
                            + URLEncoder.encode(detalles, StandardCharsets.UTF_8));
            verificar(pedido.statusCode() == 201,
                    "Pedido multiproducto y abastecimiento remoto desde Liberia: " + pedido.body());

            esperar(() -> {
                try {
                    String inventario = obtener(puertos[2], "api/inventario").body();
                    return inventario.contains("Codigo: P-SJO")
                            && inventario.contains("Cantidad total: 4");
                } catch (Exception e) {
                    return false;
                }
            }, 8_000);
            verificar(true, "San José descontó únicamente sus unidades suministradas");

            HttpResponse<String> imposible = enviar(puertos[0], "api/pedidos",
                    "id=PED-CANCELADO&destino=San+Jos%C3%A9&detalles="
                            + URLEncoder.encode("P-SJO,1,3000.00", StandardCharsets.UTF_8));
            verificar(imposible.statusCode() == 409,
                    "Liberia rechaza entregar fuera de su componente del grafo");
            String inventarioSjo = obtener(puertos[2], "api/inventario").body();
            verificar(inventarioSjo.contains("Cantidad total: 4"),
                    "El rechazo no rebaja inventario remoto");

            HttpResponse<String> pendientes = obtener(puertos[0], "api/pedidos/pendientes");
            verificar(pendientes.body().contains("PED-CUATRO"),
                    "Pedido válido queda en el historial de pendientes");

        } finally {
            for (Process p : procesos) {
                if (p != null && p.isAlive()) {
                    try {
                        OutputStream entrada = p.getOutputStream();
                        entrada.write('\n');
                        entrada.flush();
                    } catch (Exception ignorado) {
                        // Destrucción de emergencia más abajo.
                    }
                }
            }
            for (Process p : procesos) {
                if (p != null && p.isAlive()) {
                    if (!p.waitFor(12, java.util.concurrent.TimeUnit.SECONDS)) {
                        p.destroyForcibly();
                        p.waitFor();
                    }
                }
            }
        }
        for (String codigo : codigosUnicos) {
            verificar(Files.isRegularFile(carpeta.resolve(codigo).resolve("inventario.txt")),
                    "Persistencia de inventario independiente para " + codigo);
        }
        System.out.println("PruebaCuatroProcesosWeb: " + correctas
                + " verificaciones correctas, 0 fallidas.");
    }

    private interface Condicion {
        boolean verificar();
    }

    private static void esperar(Condicion condicion, long maxMs) throws Exception {
        long limite = System.nanoTime() + maxMs * 1_000_000L;
        while (System.nanoTime() < limite) {
            if (condicion.verificar()) return;
            Thread.sleep(80);
        }
        throw new AssertionError("La condición distribuida no se cumplió a tiempo");
    }

    private static HttpResponse<String> obtener(int puerto, String ruta) throws Exception {
        return CLIENTE.send(HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + puerto + "/" + ruta))
                        .timeout(Duration.ofSeconds(3)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> enviar(int puerto, String ruta, String formulario)
            throws Exception {
        return CLIENTE.send(HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + puerto + "/" + ruta))
                        .timeout(Duration.ofSeconds(6))
                        .header("Content-Type", "application/x-www-form-urlencoded; charset=utf-8")
                        .POST(HttpRequest.BodyPublishers.ofString(formulario)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static void verificar(boolean exito, String descripcion) {
        if (!exito) throw new AssertionError(descripcion);
        correctas++;
        System.out.println("OK: " + descripcion);
    }
}
