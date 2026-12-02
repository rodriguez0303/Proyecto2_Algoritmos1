package convitec.persistencia;

import convitec.inventario.ExistenciaProducto;
import convitec.modelo.Sede;
import convitec.pedidos.GestorPedidos;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;

/**
 * Simula un corte de energía entre reemplazos de inventario, pedidos,
 * reservas y ventas: todos deben recuperarse de una sola generación.
 */
public class PruebaRecuperacionSnapshot {
    private static int ok;

    public static void main(String[] args) throws Exception {
        Path carpeta = Files.createTempDirectory("convitec-snapshot-");
        Sede sede = new Sede("S-SNAPSHOT", "Alajuela");
        sede.getInventario().registrarProducto(new ExistenciaProducto("P1", 9));
        GestorPedidos gestor = new GestorPedidos(sede);
        GestorArchivos archivos = new GestorArchivos(carpeta.toString(), sede, gestor);
        archivos.guardarTodo();

        Path dir = archivos.getCarpetaSede();
        String[] nombres = {"ventas.txt", "reservas.txt", "pedidos.txt", "inventario.txt"};
        String[] originales = new String[nombres.length];
        String[] lineas = new String[nombres.length];
        for (int i = 0; i < nombres.length; i++) {
            originales[i] = Files.readString(dir.resolve(nombres[i]));
            lineas[i] = Base64.getEncoder().encodeToString(
                    originales[i].getBytes(StandardCharsets.UTF_8));
        }
        Path manifiesto = dir.resolve(".convitec-snapshot-pendiente");
        FormatoArchivo.escribirSeguro(manifiesto,
                FormatoArchivo.armarContenido("SNAPSHOT_SEDE", lineas, lineas.length));
        // Representa una interrupción entre reemplazos: un archivo modificado,
        // otro ausente y el inventario inconsistente.
        Files.writeString(dir.resolve("ventas.txt"), "DATOS TRUNCADOS");
        Files.delete(dir.resolve("pedidos.txt"));
        Files.writeString(dir.resolve("inventario.txt"), "DATOS INCONSISTENTES");

        comprobar(archivos.recuperarSnapshotPendiente(),
                "Se detecta y recupera la generación interrumpida");
        for (int i = 0; i < nombres.length; i++) {
            comprobar(originales[i].equals(Files.readString(dir.resolve(nombres[i]))),
                    "Archivo restaurado: " + nombres[i]);
        }
        comprobar(!Files.exists(manifiesto), "Manifiesto eliminado tras reparar");
        comprobar(!archivos.recuperarSnapshotPendiente(),
                "La recuperación es idempotente");

        Sede segunda = new Sede("S-SNAPSHOT", "Alajuela");
        GestorPedidos gestor2 = new GestorPedidos(segunda);
        GestorArchivos nuevo = new GestorArchivos(carpeta.toString(), segunda, gestor2);
        comprobar(nuevo.cargarTodo(), "Recuperación permite arrancar la sede");
        comprobar(segunda.getInventario().consultarCantidadTotal("P1") == 9,
                "Saldo de inventario correcto tras reiniciar");

        Files.writeString(manifiesto, "ENCABEZADO INVALIDO");
        boolean rechazado = false;
        try {
            nuevo.recuperarSnapshotPendiente();
        } catch (RuntimeException esperado) {
            rechazado = true;
        }
        comprobar(rechazado && Files.isRegularFile(manifiesto),
                "No se descarta silenciosamente un manifiesto dañado");

        System.out.println("PruebaRecuperacionSnapshot: " + ok
                + " verificaciones correctas, 0 fallidas.");
    }

    private static void comprobar(boolean v, String descripcion) {
        if (!v) throw new AssertionError(descripcion);
        ok++;
        System.out.println("OK: " + descripcion);
    }
}
