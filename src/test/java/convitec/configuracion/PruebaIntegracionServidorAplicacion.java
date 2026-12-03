package convitec.configuracion;

import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

/** Verifica el arranque HTTP con dependencias reales de la sede y RabbitMQ. */
public class PruebaIntegracionServidorAplicacion {
    private static int correctas;

    public static void main(String[] args) throws Exception {
        int puerto;
        try (ServerSocket libre = new ServerSocket(0)) {
            puerto = libre.getLocalPort();
        }
        Path datos = Files.createTempDirectory("convitec-http-inicializador-");
        String codigoSede = "PRUEBA_HTTP_" + System.nanoTime();
        ConfiguracionSede config = new ConfiguracionSede(
                codigoSede, "Alajuela", "localhost", 5672,
                "guest", "guest", puerto, datos.toString(),
                "src/main/resources/rutas.json", "Alajuela");
        AplicacionConviTEC app = new AplicacionConviTEC(config);
        boolean iniciada = false;
        try {
            app.iniciar();
            iniciada = true;
            verificar(app.obtenerServicioWeb() != null, "ServicioWeb de la sede disponible");
            app.iniciarServidorWeb();
            verificar(app.obtenerPuertoServidorWeb() == puerto, "Puerto HTTP de configuración respetado");
            boolean duplicadoRechazado = false;
            try {
                app.iniciarServidorWeb();
            } catch (IllegalStateException e) {
                duplicadoRechazado = true;
            }
            verificar(duplicadoRechazado, "No puede iniciar un segundo servidor");

            HttpClient cliente = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(3)).build();
            URI base = URI.create("http://127.0.0.1:" + puerto + "/");
            HttpResponse<String> salud = cliente.send(
                    HttpRequest.newBuilder(base.resolve("api/estado"))
                        .timeout(Duration.ofSeconds(5)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            verificar(salud.statusCode() == 200
                            && salud.body().contains("\"estado\":\"activo\""),
                    "Servidor real responde la petición HTTP");
            HttpResponse<String> inventario = cliente.send(
                    HttpRequest.newBuilder(base.resolve("api/inventario"))
                        .timeout(Duration.ofSeconds(5)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            verificar(inventario.statusCode() == 200
                            && inventario.body().contains("INVENTARIO LOCAL"),
                    "Inventario real de la sede disponible por API");
            HttpResponse<String> pagina = cliente.send(
                    HttpRequest.newBuilder(base)
                        .timeout(Duration.ofSeconds(5)).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            verificar(pagina.statusCode() == 200
                            && pagina.body().contains("ConviTEC"),
                    "Frontend se sirve con la aplicación real");
        } finally {
            if (iniciada) {
                app.detener();
            }
        }
        boolean detenido = false;
        try {
            app.obtenerPuertoServidorWeb();
        } catch (IllegalStateException e) {
            detenido = true;
        }
        verificar(detenido, "Servidor HTTP se detiene al cerrar la sede");
        verificar(Files.isRegularFile(datos.resolve(codigoSede).resolve("inventario.txt")),
                "Cierre conserva persistencia de inventario");
        System.out.println("PruebaIntegracionServidorAplicacion: " + correctas
                + " verificaciones correctas, 0 fallidas.");
    }

    private static void verificar(boolean ok, String nombre) {
        if (!ok) {
            throw new AssertionError(nombre);
        }
        correctas++;
        System.out.println("OK: " + nombre);
    }
}
