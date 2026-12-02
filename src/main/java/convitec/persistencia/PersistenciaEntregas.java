package convitec.persistencia;

import convitec.estructuras.ListaEnlazada;
import convitec.modelo.EstadoPedido;
import convitec.modelo.Pedido;
import convitec.pedidos.GestorPedidos;
import convitec.rutas.Entrega;
import convitec.ventas.EstadisticasVentas;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.Base64;

/**
 * Guarda el historial de recorridos para recuperar los rendimientos tras
 * reiniciar una sede. Utiliza los archivos locales y el formato seguro propio.
 */
public final class PersistenciaEntregas {
    public static final String ARCHIVO = "entregas.txt";
    private static final String TIPO = "ENTREGAS";

    private PersistenciaEntregas() {}

    public static void guardar(Path carpeta, EstadisticasVentas estadisticas) {
        if (carpeta == null || estadisticas == null) {
            throw new IllegalArgumentException("Se necesitan carpeta y estadísticas");
        }
        ListaEnlazada<Entrega> entregas = estadisticas.consultarEntregas();
        if (entregas.estaVacia() && !Files.exists(carpeta.resolve(ARCHIVO))) {
            return; // No crea un sexto archivo vacío en sedes aún sin entregas.
        }
        String[] lineas = new String[entregas.tamaño()];
        for (int i = 0; i < entregas.tamaño(); i++) {
            Entrega e = entregas.obtener(i);
            lineas[i] = FormatoArchivo.unir(e.getId(), e.getHoraSalida().toString(),
                    String.valueOf(e.getTiempoTraslado()), codificarRuta(e.obtenerRuta()),
                    codificarPedidos(e.getPedidos()));
        }
        try {
            FormatoArchivo.escribirSeguro(carpeta.resolve(ARCHIVO),
                    FormatoArchivo.armarContenido(TIPO, lineas, lineas.length));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo guardar el historial de entregas", e);
        }
    }

    public static void cargar(Path carpeta, EstadisticasVentas estadisticas,
                              GestorPedidos gestor) {
        if (carpeta == null || estadisticas == null || gestor == null) {
            throw new IllegalArgumentException("Faltan datos para restaurar las entregas");
        }
        Path archivo = carpeta.resolve(ARCHIVO);
        if (!Files.isRegularFile(archivo)) {
            return;
        }
        try {
            String[] lineas = FormatoArchivo.leerValidado(archivo, TIPO);
            ListaEnlazada<Entrega> pendientesDeRestaurar = new ListaEnlazada<>();
            for (String linea : lineas) {
                String[] campos = FormatoArchivo.dividir(linea);
                if (campos.length != 5) {
                    throw new ArchivoCorruptoException("Registro de entrega con campos incorrectos");
                }
                Entrega entrega = new Entrega(campos[0],
                        decodificarRuta(campos[3]), LocalTime.parse(campos[1]),
                        Integer.parseInt(campos[2]));
                if (campos[4].isBlank()) {
                    throw new ArchivoCorruptoException("Entrega sin pedidos asociados");
                }
                for (String id : campos[4].split(",", -1)) {
                    Pedido pedido = gestor.buscarPedido(decodificar(id));
                    if (pedido == null || pedido.getEstado() != EstadoPedido.ENTREGADO) {
                        throw new ArchivoCorruptoException("Entrega refiere a un pedido no entregado");
                    }
                    entrega.agregarPedido(pedido);
                }
                pendientesDeRestaurar.agregar(entrega);
            }
            for (int i = 0; i < pendientesDeRestaurar.tamaño(); i++) {
                if (!estadisticas.registrarEntrega(pendientesDeRestaurar.obtener(i))) {
                    throw new ArchivoCorruptoException("Entrega duplicada o inconsistente");
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudieron recuperar las entregas", e);
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("Historial de entregas inválido", e);
        }
    }

    private static String codificarRuta(ListaEnlazada<String> ruta) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < ruta.tamaño(); i++) {
            if (i > 0) s.append(',');
            s.append(codificar(ruta.obtener(i)));
        }
        return s.toString();
    }

    private static ListaEnlazada<String> decodificarRuta(String texto) {
        ListaEnlazada<String> ruta = new ListaEnlazada<>();
        if (!texto.isBlank()) {
            for (String dato : texto.split(",", -1)) {
                ruta.agregar(decodificar(dato));
            }
        }
        return ruta;
    }

    private static String codificarPedidos(ListaEnlazada<Pedido> pedidos) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < pedidos.tamaño(); i++) {
            if (i > 0) s.append(',');
            s.append(codificar(pedidos.obtener(i).getId()));
        }
        return s.toString();
    }

    private static String codificar(String valor) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(valor.getBytes(StandardCharsets.UTF_8));
    }

    private static String decodificar(String valor) {
        return new String(Base64.getUrlDecoder().decode(valor), StandardCharsets.UTF_8);
    }
}
