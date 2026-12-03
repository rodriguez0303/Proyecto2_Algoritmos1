package convitec.mensajeria;

import convitec.mensajeria.MensajeInventario.TipoMensaje;

// Pruebas de MensajeInventario: creación, validaciones por tipo y
// serialización manual (toTexto / desdeTexto).
// No usa JUnit: cada prueba imprime OK o FALLO y al final el resumen.
public class MensajeInventarioTest {

    private static int pasadas = 0;
    private static int fallidas = 0;

    ////////////////////////////////////////////////////////////

    public static void main(String[] args) {

        System.out.println("=== Pruebas de MensajeInventario ===");

        probarCreacionYGetters();
        probarIdsUnicos();
        probarIdaYVueltaTexto();
        probarCaracteresEspeciales();
        probarCamposOpcionales();
        probarValidacionesConstructor();
        probarTextosMalFormados();

        System.out.println("\nResultado: " + pasadas + " pasadas, " + fallidas + " fallidas.");
        if (fallidas > 0) {
            System.exit(1);
        }
    }

    ////////////////////////////////////////////////////////////

    private static void probarCreacionYGetters() {
        MensajeInventario m = new MensajeInventario(TipoMensaje.RESERVA,
                "LIBERIA", "LIMON", "P001", 5, "pedido 12");

        verificar("getTipo", m.getTipo() == TipoMensaje.RESERVA);
        verificar("getSedeOrigen", m.getSedeOrigen().equals("LIBERIA"));
        verificar("getSedeDestino", m.getSedeDestino().equals("LIMON"));
        verificar("getCodigoProducto", m.getCodigoProducto().equals("P001"));
        verificar("getCantidad", m.getCantidad() == 5);
        verificar("getDetalle", m.getDetalle().equals("pedido 12"));
        verificar("id generado", m.getId() != null && !m.getId().isBlank());
        verificar("no es difusión", !m.esDifusion());
        verificar("toString incluye tipo y sedes",
                m.toString().contains("RESERVA") && m.toString().contains("LIBERIA -> LIMON"));
    }

    ////////////////////////////////////////////////////////////

    private static void probarIdsUnicos() {
        MensajeInventario a = new MensajeInventario(TipoMensaje.CONSULTA, "A", "B", null, 0, "");
        MensajeInventario b = new MensajeInventario(TipoMensaje.CONSULTA, "A", "B", null, 0, "");
        verificar("dos mensajes iguales tienen ids distintos", !a.getId().equals(b.getId()));
    }

    ////////////////////////////////////////////////////////////

    private static void probarIdaYVueltaTexto() {
        MensajeInventario original = new MensajeInventario(TipoMensaje.SINCRONIZACION,
                "SANJOSE", MensajeInventario.DESTINO_TODAS, "P010", 42, "");

        MensajeInventario copia = MensajeInventario.desdeTexto(original.toTexto());

        verificar("ida y vuelta conserva el id", copia.getId().equals(original.getId()));
        verificar("ida y vuelta conserva el tipo", copia.getTipo() == original.getTipo());
        verificar("ida y vuelta conserva el origen", copia.getSedeOrigen().equals("SANJOSE"));
        verificar("ida y vuelta conserva el destino", copia.esDifusion());
        verificar("ida y vuelta conserva el producto", copia.getCodigoProducto().equals("P010"));
        verificar("ida y vuelta conserva la cantidad", copia.getCantidad() == 42);

        // Todos los tipos deben poder serializarse.
        boolean todos = true;
        for (TipoMensaje t : TipoMensaje.values()) {
            MensajeInventario m = new MensajeInventario(t, "A", "B", "P1",
                    t == TipoMensaje.CATALOGO ? 0 : 1, "ref");
            if (MensajeInventario.desdeTexto(m.toTexto()).getTipo() != t) {
                todos = false;
            }
        }
        verificar("todos los tipos se serializan", todos);
    }

    ////////////////////////////////////////////////////////////

    private static void probarCaracteresEspeciales() {
        // El detalle contiene el separador y el carácter de escape.
        String raro = "a|b\\c||fin\\";
        MensajeInventario m = new MensajeInventario(TipoMensaje.CONFIRMACION,
                "A", "B", "P|1", 3, raro);

        MensajeInventario copia = MensajeInventario.desdeTexto(m.toTexto());
        verificar("detalle con | y \\ se conserva", copia.getDetalle().equals(raro));
        verificar("producto con | se conserva", copia.getCodigoProducto().equals("P|1"));
    }

    ////////////////////////////////////////////////////////////

    private static void probarCamposOpcionales() {
        MensajeInventario m = new MensajeInventario(TipoMensaje.CONSULTA, "A", "B", "", 0, null);
        verificar("producto vacío se guarda como null", m.getCodigoProducto() == null);
        verificar("detalle null se guarda vacío", m.getDetalle().equals(""));

        MensajeInventario copia = MensajeInventario.desdeTexto(m.toTexto());
        verificar("producto null sobrevive la serialización", copia.getCodigoProducto() == null);
    }

    ////////////////////////////////////////////////////////////

    private static void probarValidacionesConstructor() {
        lanza("tipo null", () -> new MensajeInventario(null, "A", "B", "P", 1, ""));
        lanza("origen vacío", () -> new MensajeInventario(TipoMensaje.CONSULTA, " ", "B", null, 0, ""));
        lanza("destino null", () -> new MensajeInventario(TipoMensaje.CONSULTA, "A", null, null, 0, ""));
        lanza("origen igual a destino", () -> new MensajeInventario(TipoMensaje.CONSULTA, "A", "A", null, 0, ""));
        lanza("cantidad negativa", () -> new MensajeInventario(TipoMensaje.SINCRONIZACION, "A", "B", "P", -1, ""));
        lanza("RESERVA sin producto", () -> new MensajeInventario(TipoMensaje.RESERVA, "A", "B", null, 1, ""));
        lanza("RESERVA de 0 unidades", () -> new MensajeInventario(TipoMensaje.RESERVA, "A", "B", "P", 0, ""));
        lanza("LIBERACION de 0 unidades", () -> new MensajeInventario(TipoMensaje.LIBERACION, "A", "B", "P", 0, ""));
        lanza("SINCRONIZACION sin producto", () -> new MensajeInventario(TipoMensaje.SINCRONIZACION, "A", "B", null, 0, ""));
        lanza("CONFIRMACION sin id de reserva", () -> new MensajeInventario(TipoMensaje.CONFIRMACION, "A", "B", "P", 1, ""));

        // Una SINCRONIZACION con 0 unidades es válida (producto agotado).
        boolean ok = true;
        try {
            new MensajeInventario(TipoMensaje.SINCRONIZACION, "A", "B", "P", 0, "");
        } catch (IllegalArgumentException e) {
            ok = false;
        }
        verificar("SINCRONIZACION con 0 unidades es válida", ok);
    }

    ////////////////////////////////////////////////////////////

    private static void probarTextosMalFormados() {
        lanza("texto null", () -> MensajeInventario.desdeTexto(null));
        lanza("texto vacío", () -> MensajeInventario.desdeTexto(""));
        lanza("faltan campos", () -> MensajeInventario.desdeTexto("id|RESERVA|A|B"));
        lanza("sobran campos", () -> MensajeInventario.desdeTexto("id|CONSULTA|A|B||0||extra"));
        lanza("tipo desconocido", () -> MensajeInventario.desdeTexto("id|VENTA|A|B|P|1|"));
        lanza("cantidad no numérica", () -> MensajeInventario.desdeTexto("id|RESERVA|A|B|P|cinco|"));
        lanza("escape cortado al final", () -> MensajeInventario.desdeTexto("id|CONSULTA|A|B||0|x\\"));
        lanza("texto válido pero con reglas rotas", () -> MensajeInventario.desdeTexto("id|RESERVA|A|B|P|0|"));
    }

    ////////////////////////////////////////////////////////////

    // Utilidades de prueba.

    private static void verificar(String nombre, boolean condicion) {
        if (condicion) {
            pasadas++;
            System.out.println("OK    " + nombre);
        } else {
            fallidas++;
            System.out.println("FALLO " + nombre);
        }
    }

    private static void lanza(String nombre, Runnable accion) {
        try {
            accion.run();
            verificar(nombre + " lanza excepción", false);
        } catch (IllegalArgumentException e) {
            verificar(nombre + " lanza excepción", true);
        }
    }
}
