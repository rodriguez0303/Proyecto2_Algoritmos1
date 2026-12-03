package convitec.mensajeria;

import java.util.UUID;

// Clase que representa un mensaje que viaja entre dos sedes de ConviTEC
// a través de RabbitMQ.
// Es un objeto inmutable: una vez creado no cambia. Así, si dos hilos
// leen el mismo mensaje (el que lo envía y el que lo procesa), nunca
// verán datos a medio modificar.
// El mensaje se convierte a texto con toTexto() para enviarlo y se
// reconstruye con desdeTexto() al recibirlo. La serialización es
// manual para no depender de una librería JSON.
public class MensajeInventario {

    ////////////////////////////////////////////////////////////

    // Tipos de mensaje que pueden intercambiar las sedes.
    // Es una enumeración interna para mantener las 9 clases principales
    // acordadas en el UML de la Etapa 2.
    public enum TipoMensaje {

        // Una sede pregunta cuántas unidades disponibles tiene otra.
        // Si codigoProducto viene vacío, pide el inventario completo.
        CONSULTA,

        // Respuesta a una CONSULTA de un solo producto.
        RESPUESTA_CONSULTA,

        // Una sede pide a otra que le aparte unidades de un producto.
        RESERVA,

        // La sede dueña del inventario aceptó la RESERVA.
        CONFIRMACION,

        // La sede dueña del inventario rechazó la RESERVA.
        RECHAZO,

        // Se devuelven a disponibles unidades que estaban reservadas.
        LIBERACION,

        // Una sede comunica cuántas unidades disponibles tiene de un producto
        // para que las demás actualicen su copia del inventario global.
        SINCRONIZACION,

        // (Etapa 4) La sede que pidió una RESERVA confirma el pedido y le
        // ordena a la sede dueña rebajar definitivamente esas unidades
        // reservadas (traslado de mercancía antes del despacho).
        DESCUENTO,

        // Metadatos de productos para que el catálogo global incluya sedes remotas.
        CATALOGO
    }

    ////////////////////////////////////////////////////////////

    // Código de destino especial que significa "todas las sedes".
    // Se usa para difundir SINCRONIZACION y la CONSULTA inicial.
    public static final String DESTINO_TODAS = "TODAS";

    // Carácter que separa los campos en la forma de texto del mensaje.
    private static final char SEPARADOR = '|';

    // Carácter de escape: permite que un campo contenga '|' o '\'.
    private static final char ESCAPE = '\\';

    // Cantidad de campos que tiene la forma de texto del mensaje.
    private static final int CANTIDAD_CAMPOS = 7;

    ////////////////////////////////////////////////////////////

    // Identificador único del mensaje. Sirve para descartar duplicados
    // y para relacionar una respuesta con la solicitud que la originó.
    private final String id;

    // Tipo de operación que representa el mensaje.
    private final TipoMensaje tipo;

    // Código de la sede que envía el mensaje.
    private final String sedeOrigen;

    // Código de la sede que debe recibirlo, o DESTINO_TODAS.
    private final String sedeDestino;

    // Código del producto involucrado. Puede ser null en una CONSULTA
    // de inventario completo, en CONFIRMACION y en RECHAZO.
    private final String codigoProducto;

    // Cantidad de unidades involucradas (nunca negativa).
    private final int cantidad;

    // Información adicional. En CONFIRMACION y RECHAZO guarda el id
    // de la RESERVA que se está respondiendo. Nunca es null.
    private final String detalle;

    ////////////////////////////////////////////////////////////

    // Constructor público: crea un mensaje nuevo y le asigna un id único.
    public MensajeInventario(TipoMensaje tipo, String sedeOrigen, String sedeDestino,
                             String codigoProducto, int cantidad, String detalle) {

        // Se llama a la clase UUID, método randomUUID(), para generar un
        // identificador que no se repite aunque las sedes corran en
        // computadoras distintas o se reinicien.
        this(UUID.randomUUID().toString(), tipo, sedeOrigen, sedeDestino,
                codigoProducto, cantidad, detalle);
    }

    ////////////////////////////////////////////////////////////

    // Constructor privado: lo usa desdeTexto() para reconstruir un mensaje
    // recibido conservando el id original (si se generara uno nuevo,
    // no se podrían detectar duplicados).
    private MensajeInventario(String id, TipoMensaje tipo, String sedeOrigen,
                              String sedeDestino, String codigoProducto,
                              int cantidad, String detalle) {

        // Se verifica que el id exista.
        if (estaVacio(id)) {
            throw new IllegalArgumentException("El id del mensaje no es válido.");
        }

        // Se verifica que el tipo exista.
        if (tipo == null) {
            throw new IllegalArgumentException("El tipo del mensaje es obligatorio.");
        }

        // Se verifica que se sepa quién envía el mensaje.
        if (estaVacio(sedeOrigen)) {
            throw new IllegalArgumentException("La sede de origen no es válida.");
        }

        // Se verifica que se sepa a quién va dirigido el mensaje.
        if (estaVacio(sedeDestino)) {
            throw new IllegalArgumentException("La sede de destino no es válida.");
        }

        // Una sede no se envía mensajes a sí misma: sería un error de lógica.
        if (sedeOrigen.equals(sedeDestino)) {
            throw new IllegalArgumentException(
                    "La sede de origen y la de destino no pueden ser la misma.");
        }

        // Ninguna cantidad de unidades puede ser negativa.
        if (cantidad < 0) {
            throw new IllegalArgumentException("La cantidad no puede ser negativa.");
        }

        // Se normalizan los valores opcionales: un código vacío se guarda
        // como null y un detalle null se guarda como texto vacío.
        String codigo = estaVacio(codigoProducto) ? null : codigoProducto;
        String detalleNormalizado = (detalle == null) ? "" : detalle;

        // Se llama a la clase MensajeInventario, método validarSegunTipo(),
        // para revisar las reglas propias de cada tipo de mensaje.
        validarSegunTipo(tipo, codigo, cantidad, detalleNormalizado);

        // Se guardan los datos del mensaje.
        this.id = id;
        this.tipo = tipo;
        this.sedeOrigen = sedeOrigen;
        this.sedeDestino = sedeDestino;
        this.codigoProducto = codigo;
        this.cantidad = cantidad;
        this.detalle = detalleNormalizado;
    }

    ////////////////////////////////////////////////////////////

    // Método que valida los campos obligatorios de cada tipo de mensaje.
    private static void validarSegunTipo(TipoMensaje tipo, String codigo,
                                         int cantidad, String detalle) {

        switch (tipo) {

            // Una reserva, liberación o descuento de 0 unidades no tiene sentido.
            case RESERVA:
            case LIBERACION:
            case DESCUENTO:
                if (codigo == null) {
                    throw new IllegalArgumentException(
                            tipo + " requiere el código del producto.");
                }
                if (cantidad <= 0) {
                    throw new IllegalArgumentException(
                            tipo + " requiere una cantidad mayor que cero.");
                }
                break;

            // Estas dos informan una cantidad, que sí puede ser 0
            // (por ejemplo, un producto agotado).
            case SINCRONIZACION:
            case RESPUESTA_CONSULTA:
                if (codigo == null) {
                    throw new IllegalArgumentException(
                            tipo + " requiere el código del producto.");
                }
                break;

            // Una respuesta a una reserva debe indicar qué reserva responde.
            case CONFIRMACION:
            case RECHAZO:
                if (detalle.isBlank()) {
                    throw new IllegalArgumentException(
                            tipo + " requiere el id de la reserva en el detalle.");
                }
                break;

            case CATALOGO:
                if (codigo == null || detalle.isBlank() || cantidad != 0) {
                    throw new IllegalArgumentException("CATALOGO requiere código y metadatos, sin unidades.");
                }
                break;

            // CONSULTA puede venir con o sin producto.
            case CONSULTA:
            default:
                break;
        }
    }

    ////////////////////////////////////////////////////////////

    // Método que convierte el mensaje en una línea de texto para enviarlo.
    // Formato: id|TIPO|origen|destino|codigoProducto|cantidad|detalle
    // Los campos null se escriben vacíos. Si un campo contiene '|' o '\',
    // se antepone '\' para que no se confunda con el separador.
    // Complejidad: O(n), con n = cantidad total de caracteres.
    public String toTexto() {

        // Se usa StringBuilder para no crear un String nuevo en cada suma.
        StringBuilder texto = new StringBuilder();

        // Se llama a la clase MensajeInventario, método agregarCampo(),
        // para escribir cada campo escapado y seguido del separador.
        agregarCampo(texto, id, true);
        agregarCampo(texto, tipo.name(), true);
        agregarCampo(texto, sedeOrigen, true);
        agregarCampo(texto, sedeDestino, true);
        agregarCampo(texto, codigoProducto, true);
        agregarCampo(texto, String.valueOf(cantidad), true);
        agregarCampo(texto, detalle, false);

        return texto.toString();
    }

    ////////////////////////////////////////////////////////////

    // Método auxiliar que escribe un campo escapando los caracteres especiales.
    private static void agregarCampo(StringBuilder texto, String valor,
                                     boolean conSeparador) {

        // Un campo null se escribe como texto vacío.
        if (valor != null) {

            // Se recorre el valor carácter por carácter.
            for (int i = 0; i < valor.length(); i++) {
                char c = valor.charAt(i);

                // Se escapa el separador y el propio carácter de escape.
                if (c == SEPARADOR || c == ESCAPE) {
                    texto.append(ESCAPE);
                }
                texto.append(c);
            }
        }

        // Se agrega el separador, excepto después del último campo.
        if (conSeparador) {
            texto.append(SEPARADOR);
        }
    }

    ////////////////////////////////////////////////////////////

    // Método que reconstruye un mensaje a partir de su forma de texto.
    // Lanza IllegalArgumentException si el texto está mal formado, para
    // que GestorMensajeria pueda descartar el mensaje sin caerse.
    // Complejidad: O(n), con n = largo del texto.
    public static MensajeInventario desdeTexto(String texto) {

        // Se verifica que exista texto para analizar.
        if (texto == null || texto.isEmpty()) {
            throw new IllegalArgumentException("El texto del mensaje está vacío.");
        }

        // Arreglo nativo con un espacio por campo (tamaño fijo y conocido).
        String[] campos = new String[CANTIDAD_CAMPOS];
        int campoActual = 0;
        StringBuilder valor = new StringBuilder();

        // Se recorre el texto carácter por carácter.
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);

            if (c == ESCAPE) {

                // Un escape al final del texto significa que está cortado.
                if (i + 1 >= texto.length()) {
                    throw new IllegalArgumentException(
                            "El mensaje termina con un escape incompleto.");
                }

                // El carácter siguiente se toma tal cual, sin interpretarlo.
                i++;
                valor.append(texto.charAt(i));

            } else if (c == SEPARADOR) {

                // Hay más separadores de los esperados.
                if (campoActual >= CANTIDAD_CAMPOS - 1) {
                    throw new IllegalArgumentException(
                            "El mensaje tiene más campos de los esperados.");
                }

                // Se cierra el campo actual y se empieza el siguiente.
                campos[campoActual] = valor.toString();
                campoActual++;
                valor.setLength(0);

            } else {
                valor.append(c);
            }
        }

        // Se guarda el último campo, que no termina en separador.
        campos[campoActual] = valor.toString();

        // Se verifica que estén los 7 campos.
        if (campoActual != CANTIDAD_CAMPOS - 1) {
            throw new IllegalArgumentException(
                    "El mensaje no tiene los " + CANTIDAD_CAMPOS + " campos esperados.");
        }

        // Se convierte el nombre del tipo a la constante del enum.
        TipoMensaje tipo;
        try {
            tipo = TipoMensaje.valueOf(campos[1]);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Tipo de mensaje desconocido: " + campos[1]);
        }

        // Se convierte la cantidad de texto a número.
        int cantidad;
        try {
            cantidad = Integer.parseInt(campos[5]);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "La cantidad del mensaje no es un número: " + campos[5]);
        }

        // Se llama al constructor privado, que vuelve a validar todos los
        // campos. Así un mensaje recibido cumple las mismas reglas que
        // uno creado localmente.
        return new MensajeInventario(campos[0], tipo, campos[2], campos[3],
                campos[4], cantidad, campos[6]);
    }

    ////////////////////////////////////////////////////////////

    // Método que indica si el mensaje va dirigido a todas las sedes.
    public boolean esDifusion() {
        return DESTINO_TODAS.equals(sedeDestino);
    }

    ////////////////////////////////////////////////////////////

    // Método auxiliar que revisa si un texto es null o solo tiene espacios.
    private static boolean estaVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    ////////////////////////////////////////////////////////////

    // Getters. No hay setters porque el mensaje es inmutable.

    public String getId() {
        return id;
    }

    public TipoMensaje getTipo() {
        return tipo;
    }

    public String getSedeOrigen() {
        return sedeOrigen;
    }

    public String getSedeDestino() {
        return sedeDestino;
    }

    public String getCodigoProducto() {
        return codigoProducto;
    }

    public int getCantidad() {
        return cantidad;
    }

    public String getDetalle() {
        return detalle;
    }

    ////////////////////////////////////////////////////////////

    // Representación legible para mostrar en consola o en los registros.
    @Override
    public String toString() {
        return tipo + " [" + sedeOrigen + " -> " + sedeDestino + "]"
                + " producto=" + codigoProducto
                + " cantidad=" + cantidad
                + (detalle.isEmpty() ? "" : " detalle=" + detalle)
                + " id=" + id;
    }
}
