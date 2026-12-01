package convitec.web;

/**
 * Respuesta HTTP serializable a JSON, sin bibliotecas externas.
 * El servicio de la etapa anterior devuelve texto, que se escapa como
 * propiedad datos.resultado para impedir inyecciones de JSON.
 */
public final class RespuestaWeb {
    private final int codigo;
    private final String mensaje;
    private final StringBuilder datos;

    public RespuestaWeb(int codigo, String mensaje) {
        if (codigo < 100 || codigo > 599 || mensaje == null) {
            throw new IllegalArgumentException("Código HTTP o mensaje inválido");
        }
        this.codigo = codigo;
        this.mensaje = mensaje;
        this.datos = new StringBuilder();
    }

    public static RespuestaWeb exito(String datos) {
        return new RespuestaWeb(200, "OK").agregarDato("resultado", datos);
    }

    public static RespuestaWeb exito(int codigo, String mensaje, String datos) {
        return new RespuestaWeb(codigo, mensaje).agregarDato("resultado", datos);
    }

    public static RespuestaWeb error(String mensaje) {
        return error(400, mensaje);
    }

    public static RespuestaWeb error(int codigo, String mensaje) {
        if (codigo < 400 || codigo > 599) {
            throw new IllegalArgumentException("Los errores requieren un código HTTP 4xx o 5xx");
        }
        return new RespuestaWeb(codigo, mensaje);
    }

    public RespuestaWeb agregarDato(String clave, String valor) {
        if (clave == null || clave.isBlank() || valor == null) {
            throw new IllegalArgumentException("Clave y dato son obligatorios");
        }
        if (!datos.isEmpty()) {
            datos.append(',');
        }
        datos.append('"').append(escapar(clave)).append("\":\"")
             .append(escapar(valor)).append('"');
        return this;
    }

    public int getCodigo() {
        return codigo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public String aJSON() {
        return "{\"codigo\":" + codigo
                + ",\"mensaje\":\"" + escapar(mensaje)
                + "\",\"datos\":{" + datos + "}}";
    }

    public static String escapar(String texto) {
        if (texto == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(texto.length() + 16);
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\b' -> b.append("\\b");
                case '\f' -> b.append("\\f");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 0x20 || c == '\u2028' || c == '\u2029') {
                        b.append(String.format("\\u%04x", (int) c));
                    } else {
                        b.append(c);
                    }
                }
            }
        }
        return b.toString();
    }
}
