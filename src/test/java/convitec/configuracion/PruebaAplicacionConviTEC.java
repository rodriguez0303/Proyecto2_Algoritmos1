
package convitec.configuracion;

import convitec.estructuras.ArbolAVL;
import convitec.inventario.ExistenciaProducto;
import convitec.modelo.Producto;
import convitec.modelo.Sede;
import convitec.modelo.Pedido;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;
import convitec.pedidos.GestorPedidos;
import convitec.persistencia.GestorArchivos;
import convitec.web.ServicioWeb;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;


// Clase encargada de verificar el inicio, cierre y reinicio
// de ConviTEC, comprobando la conservación de la información
// y el funcionamiento de los servicios de la sede.
public class PruebaAplicacionConviTEC {

    //**********************************************************************
    // CONTADORES DE LAS PRUEBAS
    //**********************************************************************

    private static int pruebasEjecutadas = 0;
    private static int pruebasExitosas = 0;
    private static int pruebasFallidas = 0;

    private static int escenariosEjecutados = 0;
    private static int escenariosExitosos = 0;
    private static int escenariosFallidos = 0;


    //**********************************************************************
    // INFORMACIÓN DE LOS PRODUCTOS
    //**********************************************************************

    private static final String[] CODIGOS = {
            "P001", "P002", "P003", "P004", "P005"
    };

    private static final String[] NOMBRES = {
            "Computadora",
            "Teclado",
            "Monitor",
            "Mouse",
            "Impresora"
    };

    private static final String[] DESCRIPCIONES = {
            "Computadora portátil",
            "Teclado mecánico",
            "Monitor de 24 pulgadas",
            "Mouse inalámbrico",
            "Impresora multifuncional"
    };

    private static final String[] PRECIOS = {
            "350000", "15000", "85000", "8000", "95000"
    };

    private static final int[] CANTIDADES = {
            20, 15, 10, 25, 5
    };


    //**********************************************************************
    // MÉTODO PRINCIPAL
    //**********************************************************************

    public static void main(String[] args) {

        System.out.println();
        System.out.println("==============================================");
        System.out.println("      PRUEBAS DE APLICACION CONVITEC");
        System.out.println("==============================================");

        // Ejecuta el primer escenario de pruebas.
        escenario1();

        // Presenta los resultados generales.
        mostrarResumen();
    }


    //**********************************************************************
    // ESCENARIO 1 - INICIO, CIERRE Y REINICIO DE CONVITEC
    //**********************************************************************

    private static void escenario1() {

        escenariosEjecutados++;

        int fallosIniciales = pruebasFallidas;

        AplicacionConviTEC aplicacion = null;

        boolean aplicacionIniciada = false;

        mostrarTitulo(
                "ESCENARIO 1 - PERSISTENCIA Y REINICIO DE CONVITEC"
        );

        try {

            //**************************************************************
            // 1. PREPARACIÓN DEL ENTORNO DE PRUEBAS
            //**************************************************************

            mostrarTitulo("1. PREPARACIÓN DEL ENTORNO DE PRUEBAS");

            // Clase Files, método createTempDirectory().
            // Se crea una carpeta independiente para evitar modificar
            // los archivos utilizados por las sedes reales.
            Path carpeta = Files.createTempDirectory(
                    "PruebaAplicacionConviTEC_"
            );

            // Se establece un código diferente para cada ejecución.
            String codigoSede =
                    "PRUEBA_APLICACION_" + System.nanoTime();

            // Clase ConfiguracionSede, constructor ConfiguracionSede().
            ConfiguracionSede config = new ConfiguracionSede(
                    codigoSede,
                    "Alajuela",
                    "localhost",
                    5672,
                    "guest",
                    "guest",
                    8080,
                    carpeta.toString(),
                    "src/main/resources/rutas.json",
                    "Alajuela"
            );

            System.out.println("Código de sede: " + codigoSede);
            System.out.println("Carpeta de prueba: " + carpeta);


            //**************************************************************
            // 2. PREPARACIÓN DE LA INFORMACIÓN HISTÓRICA
            //**************************************************************

            mostrarTitulo("2. PREPARACIÓN DE LA INFORMACIÓN HISTÓRICA");

            Path carpetaSede = prepararDatos(config);

            verificarArchivos(carpetaSede);


            //**************************************************************
            // 3. CREACIÓN DE LA APLICACIÓN
            //**************************************************************

            mostrarTitulo("3. CREACIÓN DE LA APLICACIÓN");

            // Clase AplicacionConviTEC, constructor AplicacionConviTEC().
            aplicacion = new AplicacionConviTEC(config);

            verificar(
                    "Creación de la aplicación",
                    true,
                    aplicacion != null
            );

            // Se comprueba que no sea posible acceder al servicio web
            // antes de iniciar la aplicación.
            verificarServicioNoDisponible(aplicacion);

            // Se comprueba que no sea posible detener una aplicación
            // que todavía no se encuentra en funcionamiento.
            verificarCierreNoPermitido(aplicacion);


            //**************************************************************
            // 4. PRIMER INICIO DE CONVITEC
            //**************************************************************

            mostrarTitulo("4. PRIMER INICIO DE CONVITEC");

            // Clase AplicacionConviTEC, método iniciar().
            aplicacion.iniciar();

            aplicacionIniciada = true;

            // Clase AplicacionConviTEC, método obtenerServicioWeb().
            ServicioWeb servicio = aplicacion.obtenerServicioWeb();

            verificar(
                    "Servicio web disponible",
                    true,
                    servicio != null
            );

            verificarInicioDuplicado(aplicacion);

            // Se verifica la recuperación de la información histórica.
            verificarInventario(
                    servicio,
                    new int[]{18, 13, 10, 25, 5},
                    new int[]{0, 0, 0, 0, 0}
            );

            verificarHistorial(
                    servicio,
                    1,
                    1
            );

            verificarPedido(
                    servicio,
                    "HIST-001",
                    "ENTREGADO",
                    "730000"
            );

            verificarVentaHistorica(servicio);


            //**************************************************************
            // 5. REGISTRO DE NUEVOS PEDIDOS
            //**************************************************************

            mostrarTitulo("5. REGISTRO DE NUEVOS PEDIDOS");

            // Primer pedido: 8 computadoras y 3 teclados.
            Pedido pedido1 = crearPedido(
                    "PED-001",
                    "Heredia",
                    new int[]{0, 1},
                    new int[]{8, 3}
            );

            registrarPedido(
                    servicio,
                    pedido1,
                    EstadoPedido.CONFIRMADO
            );

            // Segundo pedido: 7 computadoras y 2 monitores.
            Pedido pedido2 = crearPedido(
                    "PED-002",
                    "Cartago",
                    new int[]{0, 2},
                    new int[]{7, 2}
            );

            registrarPedido(
                    servicio,
                    pedido2,
                    EstadoPedido.CONFIRMADO
            );

            // Tercer pedido: solicita más computadoras
            // de las que se encuentran disponibles.
            Pedido pedido3 = crearPedido(
                    "PED-003",
                    "Heredia",
                    new int[]{0},
                    new int[]{6}
            );

            registrarPedido(
                    servicio,
                    pedido3,
                    EstadoPedido.PENDIENTE
            );

            // Cuarto pedido: 5 mouse y 2 impresoras.
            Pedido pedido4 = crearPedido(
                    "PED-004",
                    "Cartago",
                    new int[]{3, 4},
                    new int[]{5, 2}
            );

            registrarPedido(
                    servicio,
                    pedido4,
                    EstadoPedido.CONFIRMADO
            );


            //**************************************************************
            // 6. VALIDACIÓN DE LAS NUEVAS TRANSACCIONES
            //**************************************************************

            mostrarTitulo("6. VALIDACIÓN DE LAS NUEVAS TRANSACCIONES");

            verificarInventario(
                    servicio,
                    new int[]{18, 13, 10, 25, 5},
                    new int[]{15, 3, 2, 5, 2}
            );

            verificarHistorial(servicio, 5, 1);

            verificarPedidosPrimerCiclo(servicio);

            verificarVentaHistorica(servicio);

            // Se conserva la información obtenida antes del cierre
            // para compararla después de reiniciar la aplicación.
            String inventarioAnterior =
                    servicio.consultarInventario();

            String pedidosAnteriores =
                    servicio.consultarHistorialPedidos();

            String ventasAnteriores =
                    servicio.consultarHistorialVentas();


            //**************************************************************
            // 7. PRIMER CIERRE DE CONVITEC
            //**************************************************************

            mostrarTitulo("7. PRIMER CIERRE DE CONVITEC");

            // Clase AplicacionConviTEC, método detener().
            aplicacion.detener();

            aplicacionIniciada = false;

            verificarArchivos(carpetaSede);

            verificarServicioNoDisponible(aplicacion);

            verificarCierreNoPermitido(aplicacion);


            //**************************************************************
            // 8. PRIMER REINICIO DE CONVITEC
            //**************************************************************

            mostrarTitulo("8. PRIMER REINICIO DE CONVITEC");

            // Se utiliza la misma instancia de AplicacionConviTEC.
            aplicacion.iniciar();

            aplicacionIniciada = true;

            ServicioWeb servicioReiniciado =
                    aplicacion.obtenerServicioWeb();

            verificar(
                    "Nuevo servicio web después del reinicio",
                    true,
                    servicioReiniciado != servicio
            );

            verificarInventario(
                    servicioReiniciado,
                    new int[]{18, 13, 10, 25, 5},
                    new int[]{15, 3, 2, 5, 2}
            );

            verificarHistorial(servicioReiniciado, 5, 1);

            verificarPedidosPrimerCiclo(servicioReiniciado);

            verificarVentaHistorica(servicioReiniciado);

            verificar(
                    "Conservación del inventario",
                    true,
                    inventarioAnterior.equals(
                            servicioReiniciado.consultarInventario()
                    )
            );

            verificar(
                    "Conservación del historial de pedidos",
                    true,
                    pedidosAnteriores.equals(
                            servicioReiniciado.consultarHistorialPedidos()
                    )
            );

            verificar(
                    "Conservación del historial de ventas",
                    true,
                    ventasAnteriores.equals(
                            servicioReiniciado.consultarHistorialVentas()
                    )
            );


            //**************************************************************
            // 9. REGISTRO DE PEDIDOS DESPUÉS DEL REINICIO
            //**************************************************************

            mostrarTitulo("9. REGISTRO DE PEDIDOS DESPUÉS DEL REINICIO");

            // Se reservan las últimas tres computadoras disponibles.
            Pedido pedido5 = crearPedido(
                    "PED-005",
                    "Heredia",
                    new int[]{0},
                    new int[]{3}
            );

            registrarPedido(
                    servicioReiniciado,
                    pedido5,
                    EstadoPedido.CONFIRMADO
            );

            // Se intenta reservar una computadora adicional
            // cuando ya no existen unidades disponibles.
            Pedido pedido6 = crearPedido(
                    "PED-006",
                    "Cartago",
                    new int[]{0},
                    new int[]{1}
            );

            registrarPedido(
                    servicioReiniciado,
                    pedido6,
                    EstadoPedido.PENDIENTE
            );

            // Se registra un pedido con tres productos diferentes.
            Pedido pedido7 = crearPedido(
                    "PED-007",
                    "Heredia",
                    new int[]{1, 2, 3},
                    new int[]{4, 3, 6}
            );

            registrarPedido(
                    servicioReiniciado,
                    pedido7,
                    EstadoPedido.CONFIRMADO
            );

            // Se intenta registrar un pedido con un identificador
            // que ya existía antes del reinicio.
            Pedido pedidoDuplicado = crearPedido(
                    "PED-001",
                    "Heredia",
                    new int[]{4},
                    new int[]{1}
            );

            String respuestaDuplicado =
                    servicioReiniciado.registrarPedido(
                            pedidoDuplicado
                    );

            System.out.println(respuestaDuplicado);

            verificar(
                    "Rechazo del pedido duplicado",
                    true,
                    respuestaDuplicado.startsWith("ERROR:")
            );


            //**************************************************************
            // 10. VALIDACIÓN DEL INVENTARIO ACTUALIZADO
            //**************************************************************

            mostrarTitulo("10. VALIDACIÓN DEL INVENTARIO ACTUALIZADO");

            verificarInventario(
                    servicioReiniciado,
                    new int[]{18, 13, 10, 25, 5},
                    new int[]{18, 7, 5, 11, 2}
            );

            verificarHistorial(servicioReiniciado, 8, 1);

            verificarPedidosPrimerCiclo(servicioReiniciado);

            verificarPedidosSegundoCiclo(servicioReiniciado);

            verificarVentaHistorica(servicioReiniciado);

            String inventarioActualizado =
                    servicioReiniciado.consultarInventario();

            String pedidosActualizados =
                    servicioReiniciado.consultarHistorialPedidos();

            String ventasActualizadas =
                    servicioReiniciado.consultarHistorialVentas();


            //**************************************************************
            // 11. SEGUNDO CIERRE DE CONVITEC
            //**************************************************************

            mostrarTitulo("11. SEGUNDO CIERRE DE CONVITEC");

            aplicacion.detener();

            aplicacionIniciada = false;

            verificarArchivos(carpetaSede);

            verificarServicioNoDisponible(aplicacion);


            //**************************************************************
            // 12. SEGUNDO REINICIO DE CONVITEC
            //**************************************************************

            mostrarTitulo("12. SEGUNDO REINICIO DE CONVITEC");

            aplicacion.iniciar();

            aplicacionIniciada = true;

            ServicioWeb servicioFinal =
                    aplicacion.obtenerServicioWeb();

            verificar(
                    "Creación de un nuevo servicio web",
                    true,
                    servicioFinal != servicioReiniciado
            );

            verificarInventario(
                    servicioFinal,
                    new int[]{18, 13, 10, 25, 5},
                    new int[]{18, 7, 5, 11, 2}
            );

            verificarHistorial(servicioFinal, 8, 1);

            verificarPedidosPrimerCiclo(servicioFinal);

            verificarPedidosSegundoCiclo(servicioFinal);

            verificarVentaHistorica(servicioFinal);

            verificar(
                    "Inventario actualizado recuperado",
                    true,
                    inventarioActualizado.equals(
                            servicioFinal.consultarInventario()
                    )
            );

            verificar(
                    "Historial completo de pedidos recuperado",
                    true,
                    pedidosActualizados.equals(
                            servicioFinal.consultarHistorialPedidos()
                    )
            );

            verificar(
                    "Historial de ventas recuperado",
                    true,
                    ventasActualizadas.equals(
                            servicioFinal.consultarHistorialVentas()
                    )
            );


            //**************************************************************
            // 13. CIERRE FINAL DE CONVITEC
            //**************************************************************

            mostrarTitulo("13. CIERRE FINAL DE CONVITEC");

            aplicacion.detener();

            aplicacionIniciada = false;

            verificarArchivos(carpetaSede);

            verificarServicioNoDisponible(aplicacion);

            verificarCierreNoPermitido(aplicacion);

            System.out.println();
            System.out.println(
                    "Archivos conservados para revisión: "
                            + carpetaSede
            );

        } catch (Exception e) {

            verificar(
                    "Ejecución del escenario sin excepciones inesperadas",
                    true,
                    false
            );

            System.out.println("Motivo del error: " + e.getMessage());

            e.printStackTrace();

        } finally {

            // Se intenta cerrar la aplicación si ocurrió un error
            // mientras la sede se encontraba en funcionamiento.
            if (aplicacion != null && aplicacionIniciada) {

                try {

                    aplicacion.detener();

                } catch (RuntimeException e) {

                    verificar(
                            "Cierre de la aplicación después de un error",
                            true,
                            false
                    );

                    System.out.println(
                            "Motivo del error: " + e.getMessage()
                    );
                }
            }
        }

        // Se determina el resultado general del escenario.
        if (pruebasFallidas == fallosIniciales) {

            escenariosExitosos++;

            mostrarTitulo("RESULTADO DEL ESCENARIO 1: EXITOSO");

        } else {

            escenariosFallidos++;

            mostrarTitulo("RESULTADO DEL ESCENARIO 1: FALLIDO");
        }
    }


    //**********************************************************************
    // MÉTODO PREPARAR DATOS
    //**********************************************************************

    // Permite preparar los productos y una venta histórica
    // utilizando las clases existentes del proyecto.
    private static Path prepararDatos(
            ConfiguracionSede config) {

        // Clase Sede, constructor Sede().
        Sede sede = new Sede(
                config.getCodigoSede(),
                config.getNombreSede()
        );

        // Clase ArbolAVL, constructor ArbolAVL().
        ArbolAVL<Producto> catalogo = new ArbolAVL<>();

        // Se registran los cinco productos de la sede.
        for (int i = 0; i < CODIGOS.length; i++) {

            // Clase Producto, constructor Producto().
            Producto producto = new Producto(
                    CODIGOS[i],
                    NOMBRES[i],
                    DESCRIPCIONES[i],
                    "Tecnologia",
                    new BigDecimal(PRECIOS[i])
            );

            // Clase ArbolAVL, método insertar().
            verificar(
                    "Registro en catálogo: " + CODIGOS[i],
                    true,
                    catalogo.insertar(producto)
            );

            // Clase ExistenciaProducto, constructor ExistenciaProducto().
            ExistenciaProducto existencia =
                    new ExistenciaProducto(
                            CODIGOS[i],
                            CANTIDADES[i]
                    );

            // Clase Inventario, método registrarProducto().
            verificar(
                    "Registro en inventario: " + CODIGOS[i],
                    true,
                    sede.getInventario().registrarProducto(existencia)
            );
        }

        // Clase GestorPedidos, constructor GestorPedidos().
        GestorPedidos gestorPedidos = new GestorPedidos(sede);

        // Se prepara una venta histórica de dos computadoras
        // y dos teclados, utilizando los métodos de negocio existentes.
        Pedido pedidoHistorico = crearPedido(
                "HIST-001",
                "Heredia",
                new int[]{0, 1},
                new int[]{2, 2}
        );

        // Clase GestorPedidos, método registrarPedido().
        verificar(
                "Registro del pedido histórico",
                true,
                gestorPedidos.registrarPedido(pedidoHistorico)
        );

        // Clase GestorPedidos, método confirmarPedido().
        verificar(
                "Confirmación del pedido histórico",
                true,
                gestorPedidos.confirmarPedido("HIST-001")
        );

        // Clase GestorPedidos, método iniciarEntrega().
        verificar(
                "Inicio de la entrega histórica",
                true,
                gestorPedidos.iniciarEntrega("HIST-001")
        );

        // Clase GestorPedidos, método completarEntrega().
        verificar(
                "Finalización de la entrega histórica",
                true,
                gestorPedidos.completarEntrega(
                        "HIST-001",
                        "VENTA-HIST-001"
                )
        );

        verificar(
                "Estado del pedido histórico",
                EstadoPedido.ENTREGADO,
                pedidoHistorico.getEstado()
        );

        verificar(
                "Cantidad de ventas históricas",
                1,
                gestorPedidos.getCantidadVentas()
        );

        // Clase GestorArchivos, constructor GestorArchivos().
        GestorArchivos gestorArchivos = new GestorArchivos(
                config.getRutaDatos(),
                sede,
                gestorPedidos
        );

        // Clase GestorArchivos, método guardarCatalogo().
        gestorArchivos.guardarCatalogo(catalogo);

        // Clase GestorArchivos, método guardarTodo().
        gestorArchivos.guardarTodo();

        return gestorArchivos.getCarpetaSede();
    }


    //**********************************************************************
    // MÉTODO CREAR PEDIDO
    //**********************************************************************

    // Permite crear pedidos con uno o varios productos
    // utilizando los precios establecidos en el catálogo.
    private static Pedido crearPedido(
            String id,
            String destino,
            int[] productos,
            int[] cantidades) {

        // Clase Pedido, constructor Pedido().
        Pedido pedido = new Pedido(id, destino);

        for (int i = 0; i < productos.length; i++) {

            int posicion = productos[i];

            // Clase DetallePedido, constructor DetallePedido().
            DetallePedido detalle = new DetallePedido(
                    CODIGOS[posicion],
                    cantidades[i],
                    new BigDecimal(PRECIOS[posicion])
            );

            // Clase Pedido, método agregarDetalle().
            pedido.agregarDetalle(detalle);
        }

        return pedido;
    }


    //**********************************************************************
    // MÉTODO REGISTRAR PEDIDO
    //**********************************************************************

    private static void registrarPedido(
            ServicioWeb servicio,
            Pedido pedido,
            EstadoPedido estadoEsperado) {

        // Clase ServicioWeb, método registrarPedido().
        String respuesta = servicio.registrarPedido(pedido);

        System.out.println();
        System.out.println(respuesta);

        verificar(
                "Estado del pedido " + pedido.getId(),
                estadoEsperado,
                pedido.getEstado()
        );

        String mensajeEsperado;

        if (estadoEsperado == EstadoPedido.CONFIRMADO) {

            mensajeEsperado = "PEDIDO CONFIRMADO: ";

        } else {

            mensajeEsperado = "PEDIDO PENDIENTE: ";
        }

        verificar(
                "Respuesta del registro " + pedido.getId(),
                true,
                respuesta.startsWith(
                        mensajeEsperado + pedido.getId()
                )
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR INVENTARIO
    //**********************************************************************

    private static void verificarInventario(
            ServicioWeb servicio,
            int[] totales,
            int[] reservadas) {

        // Clase ServicioWeb, método consultarInventario().
        String inventario = servicio.consultarInventario();

        System.out.println(inventario);

        for (int i = 0; i < CODIGOS.length; i++) {

            String bloque = obtenerBloque(
                    inventario,
                    "Codigo: " + CODIGOS[i]
            );

            verificar(
                    "Producto recuperado: " + CODIGOS[i],
                    true,
                    !bloque.isEmpty()
            );

            verificarContenido(
                    "Nombre de " + CODIGOS[i],
                    bloque,
                    "Nombre: " + NOMBRES[i]
            );

            verificarContenido(
                    "Precio de " + CODIGOS[i],
                    bloque,
                    "Precio unitario (CRC): " + PRECIOS[i]
            );

            verificarContenido(
                    "Cantidad total de " + CODIGOS[i],
                    bloque,
                    "Cantidad total: " + totales[i]
            );

            verificarContenido(
                    "Cantidad reservada de " + CODIGOS[i],
                    bloque,
                    "Cantidad reservada: " + reservadas[i]
            );

            verificarContenido(
                    "Cantidad disponible de " + CODIGOS[i],
                    bloque,
                    "Cantidad disponible: "
                            + (totales[i] - reservadas[i])
            );
        }
    }


    //**********************************************************************
    // MÉTODO VERIFICAR HISTORIAL
    //**********************************************************************

    private static void verificarHistorial(
            ServicioWeb servicio,
            int pedidosEsperados,
            int ventasEsperadas) {

        String pedidos = servicio.consultarHistorialPedidos();

        String ventas = servicio.consultarHistorialVentas();

        System.out.println(pedidos);
        System.out.println(ventas);

        verificarContenido(
                "Cantidad de pedidos registrados",
                pedidos,
                "Cantidad de pedidos: " + pedidosEsperados
        );

        verificarContenido(
                "Cantidad de ventas registradas",
                ventas,
                "Cantidad de ventas: " + ventasEsperadas
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR PEDIDO
    //**********************************************************************

    private static void verificarPedido(
            ServicioWeb servicio,
            String id,
            String estado,
            String monto) {

        String historial = servicio.consultarHistorialPedidos();

        String bloque = obtenerBloque(
                historial,
                "Pedido: " + id
        );

        verificar(
                "Existencia del pedido " + id,
                true,
                !bloque.isEmpty()
        );

        verificarContenido(
                "Estado recuperado de " + id,
                bloque,
                "Estado: " + estado
        );

        verificarContenido(
                "Monto recuperado de " + id,
                bloque,
                "Monto total (CRC): " + monto
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR PEDIDOS DEL PRIMER CICLO
    //**********************************************************************

    private static void verificarPedidosPrimerCiclo(
            ServicioWeb servicio) {

        verificarPedido(servicio, "HIST-001", "ENTREGADO", "730000");

        verificarPedido(servicio, "PED-001", "CONFIRMADO", "2845000");

        verificarPedido(servicio, "PED-002", "CONFIRMADO", "2620000");

        verificarPedido(servicio, "PED-003", "PENDIENTE", "2100000");

        verificarPedido(servicio, "PED-004", "CONFIRMADO", "230000");
    }


    //**********************************************************************
    // MÉTODO VERIFICAR PEDIDOS DEL SEGUNDO CICLO
    //**********************************************************************

    private static void verificarPedidosSegundoCiclo(
            ServicioWeb servicio) {

        verificarPedido(servicio, "PED-005", "CONFIRMADO", "1050000");

        verificarPedido(servicio, "PED-006", "PENDIENTE", "350000");

        verificarPedido(servicio, "PED-007", "CONFIRMADO", "363000");
    }


    //**********************************************************************
    // MÉTODO VERIFICAR VENTA HISTÓRICA
    //**********************************************************************

    private static void verificarVentaHistorica(
            ServicioWeb servicio) {

        String historial = servicio.consultarHistorialVentas();

        String bloque = obtenerBloque(
                historial,
                "Venta: VENTA-HIST-001"
        );

        verificar(
                "Conservación de la venta histórica",
                true,
                !bloque.isEmpty()
        );

        verificarContenido(
                "Pedido asociado a la venta histórica",
                bloque,
                "Pedido asociado: HIST-001"
        );

        verificarContenido(
                "Monto de la venta histórica",
                bloque,
                "Monto total (CRC): 730000"
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR ARCHIVOS
    //**********************************************************************

    private static void verificarArchivos(
            Path carpetaSede) throws IOException {

        String[] archivos = {
                GestorArchivos.ARCHIVO_CATALOGO,
                GestorArchivos.ARCHIVO_INVENTARIO,
                GestorArchivos.ARCHIVO_PEDIDOS,
                GestorArchivos.ARCHIVO_RESERVAS,
                GestorArchivos.ARCHIVO_VENTAS
        };

        for (int i = 0; i < archivos.length; i++) {

            Path archivo = carpetaSede.resolve(archivos[i]);

            // Clase Files, método isRegularFile().
            boolean existe = Files.isRegularFile(archivo);

            verificar(
                    "Existencia del archivo " + archivos[i],
                    true,
                    existe
            );

            // Clase Files, método size().
            verificar(
                    "Archivo con información: " + archivos[i],
                    true,
                    existe && Files.size(archivo) > 0
            );
        }
    }


    //**********************************************************************
    // MÉTODO VERIFICAR SERVICIO NO DISPONIBLE
    //**********************************************************************

    private static void verificarServicioNoDisponible(
            AplicacionConviTEC aplicacion) {

        boolean excepcionDetectada = false;

        try {

            aplicacion.obtenerServicioWeb();

        } catch (IllegalStateException e) {

            excepcionDetectada = true;

            System.out.println("Excepción controlada: " + e.getMessage());
        }

        verificar(
                "Acceso al servicio web de una aplicación detenida",
                true,
                excepcionDetectada
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR INICIO DUPLICADO
    //**********************************************************************

    private static void verificarInicioDuplicado(
            AplicacionConviTEC aplicacion) {

        boolean excepcionDetectada = false;

        try {

            aplicacion.iniciar();

        } catch (IllegalStateException e) {

            excepcionDetectada = true;

            System.out.println("Excepción controlada: " + e.getMessage());
        }

        verificar(
                "Rechazo del inicio duplicado",
                true,
                excepcionDetectada
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR CIERRE NO PERMITIDO
    //**********************************************************************

    private static void verificarCierreNoPermitido(
            AplicacionConviTEC aplicacion) {

        boolean excepcionDetectada = false;

        try {

            aplicacion.detener();

        } catch (IllegalStateException e) {

            excepcionDetectada = true;

            System.out.println("Excepción controlada: " + e.getMessage());
        }

        verificar(
                "Rechazo del cierre de una aplicación detenida",
                true,
                excepcionDetectada
        );
    }


    //**********************************************************************
    // MÉTODO OBTENER BLOQUE
    //**********************************************************************

    // Permite obtener la información correspondiente a un producto,
    // pedido o venta dentro de las respuestas del servicio web.
    private static String obtenerBloque(
            String respuesta,
            String identificador) {

        int inicio = respuesta.indexOf(
                identificador + "\n"
        );

        if (inicio == -1) {

            return "";
        }

        int fin = respuesta.indexOf(
                "----------------------------------------",
                inicio
        );

        if (fin == -1) {

            fin = respuesta.length();
        }

        return respuesta.substring(inicio, fin);
    }


    //**********************************************************************
    // MÉTODO VERIFICAR CONTENIDO
    //**********************************************************************

    // Comprueba que la respuesta contenga el valor esperado completo,
    // evitando confundir cantidades como 1, 10 o 100.
    private static void verificarContenido(
            String descripcion,
            String respuesta,
            String contenidoEsperado) {

        verificar(
                descripcion,
                true,
                respuesta.contains(contenidoEsperado + "\n")
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR
    //**********************************************************************

    private static void verificar(
            String descripcion,
            Object esperado,
            Object obtenido) {

        pruebasEjecutadas++;

        boolean resultado = esperado.equals(obtenido);

        System.out.println();
        System.out.println(
                "PRUEBA " + pruebasEjecutadas + ": " + descripcion
        );

        System.out.println("Resultado esperado: " + esperado);
        System.out.println("Resultado obtenido: " + obtenido);

        if (resultado) {

            pruebasExitosas++;

            System.out.println("Estado: EXITOSA");

        } else {

            pruebasFallidas++;

            System.out.println("Estado: FALLIDA");
        }
    }


    //**********************************************************************
    // MÉTODO MOSTRAR TÍTULO
    //**********************************************************************

    private static void mostrarTitulo(String titulo) {

        System.out.println();
        System.out.println("==============================================");
        System.out.println(titulo);
        System.out.println("==============================================");
    }


    //**********************************************************************
    // MÉTODO MOSTRAR RESUMEN
    //**********************************************************************

    private static void mostrarResumen() {

        mostrarTitulo("RESUMEN GENERAL DE RESULTADOS");

        System.out.println();
        System.out.println("ESCENARIOS");
        System.out.println("Escenarios esperados: 1");
        System.out.println("Escenarios ejecutados: " + escenariosEjecutados);
        System.out.println("Escenarios exitosos: " + escenariosExitosos);
        System.out.println("Escenarios fallidos: " + escenariosFallidos);

        System.out.println();
        System.out.println("VALIDACIONES");
        System.out.println("Pruebas ejecutadas: " + pruebasEjecutadas);
        System.out.println("Pruebas exitosas: " + pruebasExitosas);
        System.out.println("Pruebas fallidas: " + pruebasFallidas);

        System.out.println();

        if (pruebasFallidas == 0 && escenariosExitosos == 1) {

            System.out.println("RESULTADO GENERAL: PRUEBAS EXITOSAS");

        } else {

            System.out.println("RESULTADO GENERAL: EXISTEN PRUEBAS FALLIDAS");
        }

        System.out.println("==============================================");
    }
}

