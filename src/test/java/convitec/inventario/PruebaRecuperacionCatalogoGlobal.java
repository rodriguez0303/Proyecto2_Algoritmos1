package convitec.inventario;

import convitec.estructuras.ArbolAVL;
import convitec.mensajeria.GestorMensajeria;
import convitec.mensajeria.MensajeInventario;
import convitec.modelo.Producto;
import convitec.modelo.Sede;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Regresion: el catalogo remoto sobrevive al reinicio sin inventar existencias. */
public class PruebaRecuperacionCatalogoGlobal {
    private static int correctas;

    public static void main(String[] args) throws Exception {
        Path directorio = Files.createTempDirectory("convitec-catalogo-global-");
        Path cache = directorio.resolve("catalogo-global-cache.txt");
        try {
            Sede ala = new Sede("ALA", "Alajuela");
            GestorMensajeria mensajes = new GestorMensajeria("ALA");
            InventarioGlobal global = new InventarioGlobal(ala, mensajes);
            global.configurarCatalogo(new ArbolAVL<Producto>());
            global.configurarCacheCatalogo(cache);

            String nombre = "Café Guanacaste";
            String detalle = URLEncoder.encode(nombre, StandardCharsets.UTF_8)
                    + ";" + URLEncoder.encode("Café molido", StandardCharsets.UTF_8)
                    + ";Bebidas;1000";
            mensajes.procesarMensaje(new MensajeInventario(
                    MensajeInventario.TipoMensaje.CATALOGO, "LIB", "TODAS",
                    "DISTLIB01", 0, detalle));
            verificar(global.consultarProducto("DISTLIB01") != null,
                    "Se reciben metadatos de otra sede");
            verificar(Files.exists(cache), "El catalogo remoto se guarda en disco");

            mensajes.procesarMensaje(new MensajeInventario(
                    MensajeInventario.TipoMensaje.SINCRONIZACION, "LIB", "TODAS",
                    "DISTLIB01", 5, ""));
            verificar(global.consultarDisponiblesGlobal("DISTLIB01") == 5,
                    "La disponibilidad se recibe por mensajeria");

            InventarioGlobal reiniciado = new InventarioGlobal(
                    new Sede("ALA", "Alajuela"), new GestorMensajeria("ALA"));
            reiniciado.configurarCatalogo(new ArbolAVL<Producto>());
            reiniciado.configurarCacheCatalogo(cache);
            Producto recuperado = reiniciado.consultarProducto("DISTLIB01");
            verificar(recuperado != null && recuperado.getNombre().equals(nombre)
                            && recuperado.getPrecio().compareTo(new BigDecimal("1000")) == 0,
                    "Los metadatos se recuperan al reiniciar");
            verificar(reiniciado.consultarDisponiblesGlobal("DISTLIB01") == 0,
                    "No se inventa inventario remoto durante una desconexion");
            System.out.println("PruebaRecuperacionCatalogoGlobal: " + correctas
                    + " verificaciones correctas, 0 fallidas.");
        } finally {
            Files.deleteIfExists(cache);
            Files.deleteIfExists(directorio);
        }
    }

    private static void verificar(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new AssertionError(mensaje);
        }
        correctas++;
        System.out.println("OK: " + mensaje);
    }
}
