package convitec.web;

import com.sun.net.httpserver.HttpExchange;
import convitec.modelo.DetallePedido;
import convitec.modelo.Pedido;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * Traduce solicitudes HTTP a operaciones del ServicioWeb ya integrado.
 * HttpExchange es el equivalente nativo JDK de HttpRequest/HttpResponse
 * representados conceptualmente en el UML. Las respuestas se representan
 * mediante RespuestaWeb, sin acoplarlas al transporte.
 */
public final class ControladorWeb {
    private static final int MAX_CUERPO = 16 * 1024;
    private final ServicioWeb servicioWeb;

    public ControladorWeb(ServicioWeb servicioWeb) {
        if (servicioWeb == null) {
            throw new IllegalArgumentException("ServicioWeb es obligatorio");
        }
        this.servicioWeb = servicioWeb;
    }

    public RespuestaWeb atender(HttpExchange req, String ruta) {
        if (req == null || ruta == null) {
            throw new IllegalArgumentException("Solicitud o ruta nula");
        }
        try {
            String metodo = req.getRequestMethod();
            return switch (ruta) {
                case "/api/estado" -> soloGet(req, () ->
                        new RespuestaWeb(200, "OK")
                            .agregarDato("servicio", "ConviTEC")
                            .agregarDato("estado", "activo"));
                case "/api/inventario" -> soloGet(req, () ->
                        RespuestaWeb.exito(servicioWeb.consultarInventario()));
                case "/api/catalogo" -> soloGet(req, () ->
                        RespuestaWeb.exito(servicioWeb.consultarCatalogoGlobal()));
                case "/api/productos" -> "POST".equals(metodo)
                        ? crearProducto(req) : metodoNoPermitido(req, "POST");
                case "/api/inventario/unidades" -> "POST".equals(metodo)
                        ? agregarUnidades(req) : metodoNoPermitido(req, "POST");
                case "/api/pedidos" -> {
                    if ("POST".equals(metodo)) {
                        yield registrarPedido(req);
                    }
                    yield soloGet(req, () ->
                            RespuestaWeb.exito(servicioWeb.consultarHistorialPedidos()));
                }
                case "/api/pedidos/cancelar" -> "POST".equals(metodo)
                        ? cancelarPedido(req) : metodoNoPermitido(req, "POST");
                case "/api/pedidos/pendientes" -> soloGet(req, () ->
                        RespuestaWeb.exito(servicioWeb.consultarPedidosNoEntregados()));
                case "/api/entregas" -> {
                    if ("POST".equals(metodo)) {
                        yield ejecutarEntrega(req);
                    }
                    yield soloGet(req, () ->
                            RespuestaWeb.exito(servicioWeb.consultarEntregasPendientes()));
                }
                case "/api/rutas" -> soloGet(req, () -> obtenerRutas(req));
                case "/api/rutas/siguiente" -> soloGet(req, () ->
                        RespuestaWeb.exito(servicioWeb.consultarSiguienteDestino()));
                case "/api/ventas" -> soloGet(req, () ->
                        RespuestaWeb.exito(servicioWeb.consultarHistorialVentas()));
                case "/api/estadisticas" -> soloGet(req, () -> consultarEstadisticas(req));
                default -> RespuestaWeb.error(404, "Ruta no encontrada");
            };
        } catch (CuerpoDemasiadoGrande e) {
            return RespuestaWeb.error(413, "El formulario supera los 16 KiB permitidos");
        } catch (IllegalArgumentException e) {
            return RespuestaWeb.error(400, e.getMessage());
        } catch (IOException e) {
            return RespuestaWeb.error(400, "No se pudo leer la solicitud");
        } catch (RuntimeException e) {
            System.err.println("[ConviTEC HTTP] Falló " + ruta + ": " + e);
            return RespuestaWeb.error(500, "Error interno del servidor");
        }
    }

    public RespuestaWeb registrarPedido(HttpExchange req) throws IOException {
        String[][] campos = leerFormulario(req);
        String id = obligatorio(campos, "id", 80);
        String destino = obligatorio(campos, "destino", 120);
        Pedido pedido = new Pedido(id, destino);
        String detalles = opcional(campos, "detalles", 4096);
        if (detalles != null && !detalles.isBlank()) {
            String[] filas = detalles.trim().split("\\R");
            if (filas.length > 24) {
                throw new IllegalArgumentException("Máximo 24 productos por pedido");
            }
            for (String fila : filas) {
                String[] partes = fila.trim().split(",", -1);
                if (partes.length != 3) {
                    throw new IllegalArgumentException("Use código,cantidad,precio en cada línea");
                }
                agregarDetalle(pedido, partes[0].trim(), partes[1].trim(), partes[2].trim());
            }
        } else {
            agregarDetalle(pedido, obligatorio(campos, "codigoProducto", 80),
                    obligatorio(campos, "cantidad", 12),
                    obligatorio(campos, "precioUnitario", 32));
        }
        String respuesta = servicioWeb.registrarPedidoDistribuido(pedido);
        if (respuesta.startsWith("PEDIDO CONFIRMADO")) {
            return RespuestaWeb.exito(201, "Pedido confirmado", respuesta)
                    .agregarDato("idPedido", pedido.getId());
        }
        if (respuesta.startsWith("PEDIDO PENDIENTE")) {
            return RespuestaWeb.exito(202, "Pedido pendiente", respuesta)
                    .agregarDato("idPedido", pedido.getId());
        }
        return RespuestaWeb.error(409, "Pedido no registrado")
                .agregarDato("resultado", respuesta);
    }


    /** POST /api/pedidos/cancelar con el campo id: cancela y libera reservas. */
    public RespuestaWeb cancelarPedido(HttpExchange req) throws IOException {
        String id = obligatorio(leerFormulario(req), "id", 80);
        String respuesta = servicioWeb.cancelarPedido(id);
        if (respuesta.startsWith("PEDIDO CANCELADO")) {
            return RespuestaWeb.exito(200, "Pedido cancelado", respuesta)
                    .agregarDato("idPedido", id);
        }
        if (respuesta.startsWith("PEDIDO NO ENCONTRADO")) {
            return RespuestaWeb.error(404, "Pedido no encontrado")
                    .agregarDato("resultado", respuesta);
        }
        return RespuestaWeb.error(409, "Pedido no cancelado")
                .agregarDato("resultado", respuesta);
    }

    private static void agregarDetalle(Pedido pedido, String codigo, String cantidad,
                                      String precioTexto) {
        if (codigo.isBlank() || codigo.length() > 80
                || !cantidad.matches("[1-9][0-9]{0,7}")
                || !precioTexto.matches("[0-9]{1,12}(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Código, cantidad o precio inválido");
        }
        pedido.agregarDetalle(new DetallePedido(codigo, Integer.parseInt(cantidad),
                new BigDecimal(precioTexto)));
    }

    public RespuestaWeb crearProducto(HttpExchange req) throws IOException {
        String[][] campos = leerFormulario(req);
        String respuesta = servicioWeb.crearProducto(
                obligatorio(campos, "codigo", 80), obligatorio(campos, "nombre", 120),
                opcional(campos, "descripcion", 500) == null ? ""
                        : opcional(campos, "descripcion", 500),
                obligatorio(campos, "categoria", 120),
                new BigDecimal(obligatorio(campos, "precio", 32)));
        if (ServicioWeb.esAvisoSinGuardar(respuesta)) {
            return RespuestaWeb.error(500, respuesta);
        }
        return respuesta.startsWith("ERROR")
                ? RespuestaWeb.error(409, respuesta)
                : RespuestaWeb.exito(201, "Producto registrado", respuesta);
    }

    public RespuestaWeb agregarUnidades(HttpExchange req) throws IOException {
        String[][] campos = leerFormulario(req);
        String cantidad = obligatorio(campos, "cantidad", 12);
        if (!cantidad.matches("[1-9][0-9]{0,7}")) {
            return RespuestaWeb.error(400, "Cantidad inválida");
        }
        String respuesta = servicioWeb.agregarUnidades(
                obligatorio(campos, "codigo", 80), Integer.parseInt(cantidad));
        if (ServicioWeb.esAvisoSinGuardar(respuesta)) {
            return RespuestaWeb.error(500, respuesta);
        }
        return respuesta.startsWith("ERROR")
                ? RespuestaWeb.error(409, respuesta)
                : RespuestaWeb.exito(respuesta);
    }

    private static RespuestaWeb metodoNoPermitido(HttpExchange req, String permitido) {
        req.getResponseHeaders().set("Allow", permitido + ", OPTIONS");
        return RespuestaWeb.error(405, "Método no permitido");
    }

    private static String opcional(String[][] campos, String nombre, int maximo) {
        for (String[] campo : campos) {
            if (campo[0].equals(nombre)) {
                if (campo[1].length() > maximo) {
                    throw new IllegalArgumentException("Campo demasiado largo: " + nombre);
                }
                return campo[1];
            }
        }
        return null;
    }

    public RespuestaWeb obtenerRutas(HttpExchange req) {
        return RespuestaWeb.exito(servicioWeb.obtenerRutas());
    }

    public RespuestaWeb consultarEstadisticas(HttpExchange req) {
        return RespuestaWeb.exito(servicioWeb.consultarEstadisticas());
    }

    public RespuestaWeb ejecutarEntrega(HttpExchange req) throws IOException {
        String idEntrega = obligatorio(leerFormulario(req), "idEntrega", 120);
        String resultado = servicioWeb.ejecutarEntrega(idEntrega);
        if (resultado.startsWith("ERROR")) {
            return RespuestaWeb.error(409, "No se pudo ejecutar la entrega")
                    .agregarDato("resultado", resultado);
        }
        return RespuestaWeb.exito(resultado);
    }

    private interface Consulta {
        RespuestaWeb ejecutar();
    }

    private static RespuestaWeb soloGet(HttpExchange req, Consulta consulta) {
        if (!"GET".equals(req.getRequestMethod())) {
            req.getResponseHeaders().set("Allow", "GET, OPTIONS");
            return RespuestaWeb.error(405, "Método no permitido");
        }
        return consulta.ejecutar();
    }

    private static String[][] leerFormulario(HttpExchange req) throws IOException {
        String tipo = req.getRequestHeaders().getFirst("Content-Type");
        if (tipo == null || !tipo.toLowerCase(java.util.Locale.ROOT)
                .startsWith("application/x-www-form-urlencoded")) {
            throw new IllegalArgumentException(
                    "Se requiere Content-Type: application/x-www-form-urlencoded");
        }
        byte[] bytes = req.getRequestBody().readNBytes(MAX_CUERPO + 1);
        if (bytes.length > MAX_CUERPO) {
            throw new CuerpoDemasiadoGrande();
        }
        String cuerpo;
        try {
            cuerpo = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw new IllegalArgumentException("El cuerpo no es UTF-8 válido", e);
        }
        if (cuerpo.isEmpty()) {
            throw new IllegalArgumentException("El formulario está vacío");
        }
        String[] pares = cuerpo.split("&", -1);
        if (pares.length > 30) {
            throw new IllegalArgumentException("Demasiados campos en el formulario");
        }
        String[][] resultado = new String[pares.length][2];
        for (int i = 0; i < pares.length; i++) {
            int igual = pares[i].indexOf('=');
            if (igual < 1) {
                throw new IllegalArgumentException("Campo de formulario inválido");
            }
            try {
                resultado[i][0] = URLDecoder.decode(pares[i].substring(0, igual),
                        StandardCharsets.UTF_8);
                resultado[i][1] = URLDecoder.decode(pares[i].substring(igual + 1),
                        StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Codificación de formulario inválida", e);
            }
            for (int j = 0; j < i; j++) {
                if (resultado[i][0].equals(resultado[j][0])) {
                    throw new IllegalArgumentException("Campo duplicado: " + resultado[i][0]);
                }
            }
        }
        return resultado;
    }

    private static String obligatorio(String[][] campos, String nombre, int maximo) {
        for (String[] campo : campos) {
            if (campo[0].equals(nombre)) {
                String valor = campo[1].trim();
                if (valor.isEmpty() || valor.length() > maximo) {
                    throw new IllegalArgumentException("Valor inválido para " + nombre);
                }
                return valor;
            }
        }
        throw new IllegalArgumentException("Falta el campo obligatorio: " + nombre);
    }

    /** Permite responder 413 sin exponer datos de la petición. */
    public static final class CuerpoDemasiadoGrande extends RuntimeException {
        private static final long serialVersionUID = 1L;
    }
}
