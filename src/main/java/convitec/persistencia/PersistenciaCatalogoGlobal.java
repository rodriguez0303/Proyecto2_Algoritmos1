package convitec.persistencia;

import convitec.estructuras.ArbolAVL;
import convitec.estructuras.ListaEnlazada;
import convitec.modelo.Producto;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Cache local de los metadatos del catalogo global.
 * No guarda cantidades remotas: las existencias solo son fiables despues
 * de la sincronizacion con la sede propietaria.
 */
public final class PersistenciaCatalogoGlobal {
    private static final String TIPO = "CATALOGO_GLOBAL_CACHE";

    private PersistenciaCatalogoGlobal() {
    }

    public static ArbolAVL<Producto> cargar(Path archivo) {
        ArbolAVL<Producto> catalogo = new ArbolAVL<>();
        if (!Files.exists(archivo)) {
            return catalogo;
        }
        try {
            for (String linea : FormatoArchivo.leerValidado(archivo, TIPO)) {
                String[] campos = FormatoArchivo.dividir(linea);
                FormatoArchivo.exigirCampos(campos, 6, linea);
                if (!"P".equals(campos[0])) {
                    throw new ArchivoCorruptoException("Registro invalido en cache de catalogo: " + linea);
                }
                Producto producto = new Producto(campos[1], campos[2], campos[3],
                        campos[4], new BigDecimal(campos[5]));
                if (!catalogo.insertar(producto)) {
                    throw new ArchivoCorruptoException(
                            "Producto duplicado en cache de catalogo: " + producto.getCodigo());
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo cargar cache de catalogo", e);
        }
        return catalogo;
    }

    public static void guardar(Path archivo, ArbolAVL<Producto> catalogo) {
        ListaEnlazada<Producto> productos = catalogo.enOrden();
        String[] lineas = new String[productos.tamaño()];
        for (int i = 0; i < lineas.length; i++) {
            Producto p = productos.obtener(i);
            lineas[i] = FormatoArchivo.unir("P", p.getCodigo(), p.getNombre(),
                    p.getDescripcion(), p.getCategoria(), p.getPrecio().toPlainString());
        }
        try {
            FormatoArchivo.escribirSeguro(archivo,
                    FormatoArchivo.armarContenido(TIPO, lineas, lineas.length));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar cache de catalogo", e);
        }
    }
}
