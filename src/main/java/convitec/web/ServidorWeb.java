package convitec.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Servidor HTTP liviano para cada sede. Solo necesita el JDK 21.
 * Publica la API de ControladorWeb y el frontend HTML/CSS/JavaScript.
 *
 * Uso: new ServidorWeb(8080, "/", servicioWeb).iniciar();
 * El puerto 0 permite obtener un puerto libre al realizar pruebas.
 * No incluye autenticación: debe desplegarse en una red confiable.
 */
public final class ServidorWeb {
    private final int puerto;
    private final String context;
    private final ServicioWeb servicioWeb;
    private final ControladorWeb controlador;
    private HttpServer servidor;
    private ExecutorService hilos;
    private String origenCors;
    // Acción opcional que se ejecuta después de cada POST exitoso (por
    // ejemplo, guardar los datos de la sede en disco de inmediato).
    private volatile Runnable alModificarDatos;

    // Respuesta cuando la operación se aplicó en memoria pero no pudo escribirse en disco.
    public static final String MENSAJE_SIN_GUARDAR =
            "La operación se aplicó en memoria pero NO pudo guardarse en disco. "
            + "No la repita: revise la carpeta de datos y la consola de la sede.";

    public ServidorWeb(int puerto, String context, ServicioWeb servicioWeb) {
        if (puerto < 0 || puerto > 65535) {
            throw new IllegalArgumentException("Puerto HTTP fuera de rango");
        }
        if (servicioWeb == null) {
            throw new IllegalArgumentException("ServicioWeb es obligatorio");
        }
        this.puerto = puerto;
        this.context = validarContexto(context);
        this.servicioWeb = servicioWeb;
        this.controlador = new ControladorWeb(servicioWeb);
        configurarCORS();
    }

    public synchronized void iniciar() throws IOException {
        if (servidor != null) {
            throw new IllegalStateException("El servidor ya está iniciado");
        }
        HttpServer nuevo = HttpServer.create(new InetSocketAddress("0.0.0.0", puerto), 32);
        ExecutorService ejecutor = Executors.newFixedThreadPool(8);
        try {
            servidor = nuevo;
            hilos = ejecutor;
            registrarRutas();
            nuevo.setExecutor(ejecutor);
            nuevo.start();
        } catch (RuntimeException e) {
            nuevo.stop(0);
            ejecutor.shutdownNow();
            servidor = null;
            hilos = null;
            throw e;
        }
    }

    public synchronized void detener() {
        if (servidor != null) {
            servidor.stop(1);
            servidor = null;
        }
        if (hilos != null) {
            hilos.shutdownNow();
            hilos = null;
        }
    }

    /** Registra el despachador de rutas bajo el contexto configurado. */
    public synchronized void registrarRutas() {
        if (servidor == null) {
            throw new IllegalStateException("Inicie el servidor antes de registrar rutas");
        }
        servidor.createContext(context, this::atender);
    }

    /**
     * Origen externo optativo, definido mediante CONVITEC_CORS_ORIGEN.
     * Sin configuración, solo funciona la web servida en el mismo origen.
     */
    public synchronized void configurarCORS() {
        String valor = System.getenv("CONVITEC_CORS_ORIGEN");
        if (valor == null || valor.isBlank()) {
            origenCors = null;
            return;
        }
        String limpio = valor.trim();
        URI uri;
        try {
            uri = URI.create(limpio);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("CONVITEC_CORS_ORIGEN inválido", e);
        }
        if (uri.getHost() == null
                || (!"http".equals(uri.getScheme()) && !"https".equals(uri.getScheme()))
                || uri.getUserInfo() != null || uri.getRawPath() != null
                    && !uri.getRawPath().isEmpty()
                || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new IllegalArgumentException("CONVITEC_CORS_ORIGEN debe ser un origen HTTP(S) exacto");
        }
        origenCors = limpio;
    }

    /** Registra la acción a ejecutar tras cada operación que modifica datos. */
    public void setAlModificarDatos(Runnable accion) {
        this.alModificarDatos = accion;
    }

    public synchronized int getPuerto() {
        return servidor == null ? puerto : servidor.getAddress().getPort();
    }

    public String getContext() {
        return context;
    }

    private void atender(HttpExchange intercambio) throws IOException {
        try (intercambio) {
            intercambio.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
            intercambio.getResponseHeaders().set("X-Frame-Options", "DENY");
            intercambio.getResponseHeaders().set("Referrer-Policy", "no-referrer");
            intercambio.getResponseHeaders().set("Cache-Control", "no-store");
            intercambio.getResponseHeaders().set("Content-Security-Policy",
                    "default-src 'self'; script-src 'self'; style-src 'self'; "
                    + "connect-src 'self'; img-src 'self' data:; object-src 'none'; base-uri 'self'");
            agregarCabecerasCors(intercambio);
            if ("OPTIONS".equals(intercambio.getRequestMethod())) {
                intercambio.sendResponseHeaders(204, -1);
                return;
            }

            String rutaCruda = intercambio.getRequestURI().getRawPath();
            String ruta;
            if ("/".equals(context)) {
                ruta = rutaCruda;
            } else if (rutaCruda.equals(context)) {
                ruta = "/";
            } else if (rutaCruda.startsWith(context + "/")) {
                ruta = rutaCruda.substring(context.length());
            } else {
                responderJson(intercambio, RespuestaWeb.error(404, "Ruta no encontrada"));
                return;
            }

            if (ruta.equals("/") || ruta.equals("/index.html")
                    || ruta.equals("/app.css") || ruta.equals("/app.js")) {
                if (!"GET".equals(intercambio.getRequestMethod())) {
                    intercambio.getResponseHeaders().set("Allow", "GET, OPTIONS");
                    responderJson(intercambio, RespuestaWeb.error(405, "Método no permitido"));
                    return;
                }
                servirEstatico(intercambio, ruta);
            } else if (ruta.startsWith("/api/")) {
                RespuestaWeb respuesta = controlador.atender(intercambio, ruta);
                Runnable accion = alModificarDatos;
                // Se guarda ANTES de responder: cuando el navegador recibe
                // la confirmación, el cambio ya está escrito en disco.
                // Si el guardado falla no se confirma la operación: se
                // responde 500 para que el usuario sepa que no quedó en disco.
                if (accion != null && "POST".equals(intercambio.getRequestMethod())
                        && respuesta.getCodigo() >= 200 && respuesta.getCodigo() < 300) {
                    try {
                        accion.run();
                    } catch (RuntimeException errorGuardado) {
                        System.err.println("[ConviTEC HTTP] No se pudo guardar tras "
                                + ruta + ": " + errorGuardado);
                        respuesta = RespuestaWeb.error(500, MENSAJE_SIN_GUARDAR);
                    }
                }
                responderJson(intercambio, respuesta);
            } else {
                responderJson(intercambio, RespuestaWeb.error(404, "Ruta no encontrada"));
            }
        } catch (IOException e) {
            System.err.println("[ConviTEC HTTP] Error de conexión: " + e);
        } catch (RuntimeException e) {
            System.err.println("[ConviTEC HTTP] Error inesperado: " + e);
            try {
                responderJson(intercambio, RespuestaWeb.error(500, "Error interno del servidor"));
            } catch (IOException | RuntimeException ignorado) {
                // El cliente puede haberse desconectado y el intercambio estar cerrado.
            }
        }
    }

    private void agregarCabecerasCors(HttpExchange req) {
        String origen = req.getRequestHeaders().getFirst("Origin");
        if (origenCors != null && origenCors.equals(origen)) {
            req.getResponseHeaders().set("Access-Control-Allow-Origin", origen);
            req.getResponseHeaders().set("Vary", "Origin");
            req.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            req.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
            req.getResponseHeaders().set("Access-Control-Max-Age", "600");
        }
    }

    private void servirEstatico(HttpExchange req, String ruta) throws IOException {
        String archivo = ruta.equals("/") ? "index.html" : ruta.substring(1);
        String tipo = archivo.endsWith(".html")
                ? "text/html; charset=utf-8"
                : archivo.endsWith(".css") ? "text/css; charset=utf-8"
                : "application/javascript; charset=utf-8";

        byte[] bytes;
        String recurso = "/convitec/web/" + archivo;
        try (InputStream stream = ServidorWeb.class.getResourceAsStream(recurso)) {
            if (stream != null) {
                bytes = stream.readAllBytes();
            } else {
                // Apoya ejecución directa desde el repositorio, sin empaquetado.
                Path archivoLocal = Path.of("src", "main", "resources", "convitec",
                        "web", archivo);
                if (!Files.isRegularFile(archivoLocal)) {
                    responderJson(req, RespuestaWeb.error(404, "Recurso web no encontrado"));
                    return;
                }
                bytes = Files.readAllBytes(archivoLocal);
            }
        }
        req.getResponseHeaders().set("Content-Type", tipo);
        req.sendResponseHeaders(200, bytes.length);
        req.getResponseBody().write(bytes);
    }

    private static void responderJson(HttpExchange req, RespuestaWeb respuesta) throws IOException {
        byte[] bytes = respuesta.aJSON().getBytes(StandardCharsets.UTF_8);
        req.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        req.sendResponseHeaders(respuesta.getCodigo(), bytes.length);
        req.getResponseBody().write(bytes);
    }

    private static String validarContexto(String context) {
        if (context == null || context.isBlank()) {
            return "/";
        }
        String ruta = context.trim();
        if (!ruta.startsWith("/") || !ruta.matches("/[a-zA-Z0-9/_-]*")
                || ruta.contains("//") || ruta.contains("..")) {
            throw new IllegalArgumentException("Contexto HTTP inválido");
        }
        while (ruta.length() > 1 && ruta.endsWith("/")) {
            ruta = ruta.substring(0, ruta.length() - 1);
        }
        return ruta;
    }
}
