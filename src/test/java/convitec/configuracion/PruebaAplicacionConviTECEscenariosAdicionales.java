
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
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;


// Clase encargada de verificar situaciones excepcionales,
// recuperación después de errores y persistencia de información
// mediante diferentes instancias de AplicacionConviTEC.
public class PruebaAplicacionConviTECEscenariosAdicionales {

    //**********************************************************************
    // CONTADORES DE LAS PRUEBAS
    //**********************************************************************

    private static int pruebasEjecutadas = 0;
    private static int pruebasExitosas = 0;
    private static int pruebasFallidas = 0;

    private static int escenariosEjecutados = 0;
    private static int escenariosExitosos = 0;
    private static int escenariosFallidos = 0;

    private static final String RUTA_GRAFO =
            "src/main/resources/rutas.json";

    private static final String[] ARCHIVOS = {
            GestorArchivos.ARCHIVO_CATALOGO,
            GestorArchivos.ARCHIVO_INVENTARIO,
            GestorArchivos.ARCHIVO_PEDIDOS,
            GestorArchivos.ARCHIVO_RESERVAS,
            GestorArchivos.ARCHIVO_VENTAS
    };

    private static final String[] CODIGOS = {
            "P001", "P002", "P003", "P004", "P005"
    };

    private static final String[] NOMBRES = {
            "Computadora", "Teclado", "Monitor",
            "Mouse", "Impresora"
    };

    private static final int[] CANTIDADES = {
            20, 15, 10, 25, 5
    };

    private static final String[] PRECIOS = {
            "350000", "15000", "85000", "8000", "95000"
    };


    //**********************************************************************
    // MÉTODO PRINCIPAL
    //**********************************************************************

    public static void main(String[] args) {

        mostrarTitulo("PRUEBAS ADICIONALES DE APLICACION CONVITEC");

        escenario2();
        escenario3();
        escenario4();
        escenario5();
        escenario6();
        escenario7();
        escenario8();

        mostrarResumen();
    }


    //**********************************************************************
    // ESCENARIO 2 - CONFIGURACIÓN NULA
    //**********************************************************************

    private static void escenario2() {

        int fallosIniciales = iniciarEscenario(
                "ESCENARIO 2 - CONFIGURACION NULA"
        );

        try {

            // Clase AplicacionConviTEC, constructor AplicacionConviTEC().
            // Se intenta crear una aplicación sin proporcionar
            // los parámetros de configuración de la sede.
            new AplicacionConviTEC(null);

            verificar(
                    "Rechazo de una configuración nula",
                    true,
                    false
            );

        } catch (IllegalArgumentException e) {

            verificar(
                    "Rechazo de una configuración nula",
                    true,
                    true
            );

            verificar(
                    "Mensaje relacionado con la configuración",
                    true,
                    e.getMessage() != null
                            && e.getMessage().contains("configuración")
            );

            System.out.println(
                    "Excepción controlada: " + e.getMessage()
            );

        } catch (Exception e) {

            registrarError(e);
        }

        finalizarEscenario(2, fallosIniciales);
    }


    //**********************************************************************
    // ESCENARIO 3 - PRIMER INICIO SIN INFORMACIÓN HISTÓRICA
    //**********************************************************************

    private static void escenario3() {

        int fallosIniciales = iniciarEscenario(
                "ESCENARIO 3 - PRIMER INICIO DE UNA SEDE"
        );

        AplicacionConviTEC aplicacion = null;

        boolean iniciada = false;

        try {

            // 1. PREPARACIÓN DE UNA SEDE NUEVA

            ConfiguracionSede config =
                    crearConfiguracion("SEDE_NUEVA");

            Path carpetaSede = obtenerCarpetaSede(config);

            // Se comprueba que no existan archivos históricos.
            verificarArchivosInexistentes(carpetaSede);


            // 2. CREACIÓN E INICIO DE LA APLICACIÓN

            aplicacion = new AplicacionConviTEC(config);

            verificarServicioNoDisponible(aplicacion);

            aplicacion.iniciar();

            iniciada = true;

            ServicioWeb servicio =
                    aplicacion.obtenerServicioWeb();

            verificar(
                    "Servicio web de una sede nueva",
                    true,
                    servicio != null
            );


            // 3. VALIDACIÓN DE LA INFORMACIÓN INICIAL

            String inventario =
                    servicio.consultarInventario();

            System.out.println(inventario);

            for (int i = 0; i < CODIGOS.length; i++) {

                verificar(
                        "Producto histórico inexistente: " + CODIGOS[i],
                        false,
                        inventario.contains("Codigo: " + CODIGOS[i])
                );
            }

            String pedidos =
                    servicio.consultarHistorialPedidos();

            String ventas =
                    servicio.consultarHistorialVentas();

            System.out.println(pedidos);
            System.out.println(ventas);

            verificar(
                    "Sede sin pedidos registrados",
                    false,
                    pedidos.contains("Pedido: ")
            );

            verificar(
                    "Sede sin ventas registradas",
                    false,
                    ventas.contains("Venta: ")
            );


            // 4. CIERRE DE LA SEDE NUEVA

            aplicacion.detener();

            iniciada = false;

            verificarArchivos(carpetaSede);

            verificarServicioNoDisponible(aplicacion);

            verificarCierreNoPermitido(aplicacion);


            // 5. REINICIO DE LA SEDE SIN TRANSACCIONES

            aplicacion.iniciar();

            iniciada = true;

            ServicioWeb servicioReiniciado =
                    aplicacion.obtenerServicioWeb();

            verificar(
                    "Creación de un nuevo servicio web",
                    true,
                    servicioReiniciado != servicio
            );

            verificar(
                    "Conservación del inventario vacío",
                    inventario,
                    servicioReiniciado.consultarInventario()
            );

            verificar(
                    "Conservación del historial de pedidos vacío",
                    pedidos,
                    servicioReiniciado.consultarHistorialPedidos()
            );

            verificar(
                    "Conservación del historial de ventas vacío",
                    ventas,
                    servicioReiniciado.consultarHistorialVentas()
            );


            // 6. CIERRE FINAL

            aplicacion.detener();

            iniciada = false;

            verificarArchivos(carpetaSede);

            verificarServicioNoDisponible(aplicacion);

        } catch (Exception e) {

            registrarError(e);

        } finally {

            cerrarAplicacion(aplicacion, iniciada);
        }

        finalizarEscenario(3, fallosIniciales);
    }


    //**********************************************************************
    // ESCENARIO 4 - INFORMACIÓN HISTÓRICA INCOMPLETA
    //**********************************************************************

    private static void escenario4() {

        int fallosIniciales = iniciarEscenario(
                "ESCENARIO 4 - ARCHIVOS HISTORICOS INCOMPLETOS"
        );

        // Se prueba la ausencia individual de cada uno
        // de los cinco archivos utilizados por ConviTEC.
        for (int i = 0; i < ARCHIVOS.length; i++) {

            AplicacionConviTEC aplicacion = null;

            boolean iniciada = false;

            mostrarTitulo("ARCHIVO FALTANTE: " + ARCHIVOS[i]);

            try {

                // 1. PREPARACIÓN DE INFORMACIÓN HISTÓRICA

                ConfiguracionSede config =
                        crearConfiguracion("ARCHIVO_FALTANTE_" + i);

                Path carpetaSede = prepararDatos(config);

                verificarArchivos(carpetaSede);

                String[] contenidoOriginal =
                        obtenerContenidoArchivos(carpetaSede);


                // 2. ELIMINACIÓN DE UN ARCHIVO DE PRUEBA

                // Clase Files, método delete().
                // Se elimina únicamente un archivo temporal
                // para simular la pérdida de información.
                Path archivoFaltante =
                        carpetaSede.resolve(ARCHIVOS[i]);

                Files.delete(archivoFaltante);

                verificar(
                        "Eliminación del archivo de prueba",
                        false,
                        Files.exists(archivoFaltante)
                );


                // 3. INTENTO DE INICIO DE CONVITEC

                aplicacion = new AplicacionConviTEC(config);

                try {

                    aplicacion.iniciar();

                    iniciada = true;

                    verificar(
                            "Rechazo del inicio con información incompleta",
                            true,
                            false
                    );

                } catch (IllegalStateException e) {

                    verificar(
                            "Rechazo del inicio con información incompleta",
                            true,
                            true
                    );

                    verificar(
                            "Identificación del archivo faltante",
                            true,
                            e.getMessage() != null
                                    && e.getMessage().contains(ARCHIVOS[i])
                    );

                    System.out.println(
                            "Excepción controlada: " + e.getMessage()
                    );
                }


                // 4. VALIDACIÓN DEL ESTADO DE LA APLICACIÓN

                if (!iniciada) {

                    verificarServicioNoDisponible(aplicacion);

                    verificarCierreNoPermitido(aplicacion);
                }


                // 5. CONSERVACIÓN DE LA INFORMACIÓN HISTÓRICA

                verificar(
                        "El archivo faltante no fue reemplazado",
                        false,
                        Files.exists(archivoFaltante)
                );

                // Se comprueba que los cuatro archivos restantes
                // conserven exactamente su contenido anterior.
                for (int j = 0; j < ARCHIVOS.length; j++) {

                    if (j != i) {

                        Path archivo =
                                carpetaSede.resolve(ARCHIVOS[j]);

                        verificar(
                                "Conservación de " + ARCHIVOS[j],
                                contenidoOriginal[j],
                                Files.readString(archivo)
                        );
                    }
                }

            } catch (Exception e) {

                registrarError(e);

            } finally {

                cerrarAplicacion(aplicacion, iniciada);
            }
        }

        finalizarEscenario(4, fallosIniciales);
    }


    //**********************************************************************
    // ESCENARIO 5 - ERROR DE CONEXIÓN CON RABBITMQ
    //**********************************************************************

    private static void escenario5() {

        int fallosIniciales = iniciarEscenario(
                "ESCENARIO 5 - ERRORES DE CONEXION CON RABBITMQ"
        );

        String[] hosts = {
                "servidor-convitec.invalid",
                "localhost",
                "localhost",
                "localhost"
        };

        int[] puertos = {
                5672, 1, 5672, 5672
        };

        String[] usuarios = {
                "guest",
                "guest",
                "usuario_prueba_inexistente",
                "guest"
        };

        String[] contrasenas = {
                "guest",
                "guest",
                "guest",
                "contrasena_prueba_incorrecta"
        };

        String[] descripciones = {
                "Servidor inexistente",
                "Puerto sin servicio RabbitMQ",
                "Usuario incorrecto",
                "Contraseña incorrecta"
        };

        for (int i = 0; i < descripciones.length; i++) {

            mostrarTitulo(descripciones[i]);

            AplicacionConviTEC aplicacion = null;

            boolean iniciada = false;

            try {

                // 1. PREPARACIÓN DE LA CONFIGURACIÓN

                Path carpeta = Files.createTempDirectory(
                        "PruebaConexionAplicacion_"
                );

                ConfiguracionSede config = new ConfiguracionSede(
                        "PRUEBA_CONEXION_" + System.nanoTime(),
                        "Alajuela",
                        hosts[i],
                        puertos[i],
                        usuarios[i],
                        contrasenas[i],
                        8080,
                        carpeta.toString(),
                        RUTA_GRAFO,
                        "Alajuela"
                );


                // 2. PREPARACIÓN DE INFORMACIÓN HISTÓRICA

                Path carpetaSede = prepararDatos(config);

                String[] contenidoOriginal =
                        obtenerContenidoArchivos(carpetaSede);


                // 3. INTENTO DE INICIO

                aplicacion = new AplicacionConviTEC(config);

                try {

                    aplicacion.iniciar();

                    iniciada = true;

                    verificar(
                            "Rechazo del inicio por error de conexión",
                            true,
                            false
                    );

                } catch (IllegalStateException e) {

                    verificar(
                            "Rechazo del inicio por error de conexión",
                            true,
                            true
                    );

                    verificar(
                            "Mensaje relacionado con la comunicación",
                            true,
                            e.getMessage() != null
                                    && e.getMessage().contains("comunicación")
                    );

                    System.out.println(
                            "Excepción controlada: " + e.getMessage()
                    );
                }


                // 4. VALIDACIÓN DEL ESTADO

                if (!iniciada) {

                    verificarServicioNoDisponible(aplicacion);

                    verificarCierreNoPermitido(aplicacion);
                }


                // 5. VALIDACIÓN DE LA INFORMACIÓN ALMACENADA

                verificarArchivos(carpetaSede);

                verificarContenidoArchivos(
                        carpetaSede,
                        contenidoOriginal
                );

            } catch (Exception e) {

                registrarError(e);

            } finally {

                cerrarAplicacion(aplicacion, iniciada);
            }
        }

        finalizarEscenario(5, fallosIniciales);
    }


    //**********************************************************************
    // ESCENARIO 6 - RECUPERACIÓN DESPUÉS DE UN INICIO FALLIDO
    //**********************************************************************

    private static void escenario6() {

        int fallosIniciales = iniciarEscenario(
                "ESCENARIO 6 - RECUPERACION DESPUES DE UN ERROR"
        );

        AplicacionConviTEC aplicacion = null;

        boolean iniciada = false;

        try {

            // 1. PREPARACIÓN DE LA INFORMACIÓN HISTÓRICA

            ConfiguracionSede config =
                    crearConfiguracion("RECUPERACION");

            Path carpetaSede = prepararDatos(config);

            String[] contenidoOriginal =
                    obtenerContenidoArchivos(carpetaSede);

            Path archivoReservas = carpetaSede.resolve(
                    GestorArchivos.ARCHIVO_RESERVAS
            );


            // 2. SIMULACIÓN DE UN ARCHIVO FALTANTE

            Files.delete(archivoReservas);

            aplicacion = new AplicacionConviTEC(config);

            // Se realizan dos intentos consecutivos de inicio
            // sin solucionar el problema de almacenamiento.
            for (int i = 1; i <= 2; i++) {

                try {

                    aplicacion.iniciar();

                    iniciada = true;

                    verificar(
                            "Rechazo del intento de inicio " + i,
                            true,
                            false
                    );

                    break;

                } catch (IllegalStateException e) {

                    verificar(
                            "Rechazo del intento de inicio " + i,
                            true,
                            true
                    );

                    verificar(
                            "Identificación de reservas.txt",
                            true,
                            e.getMessage() != null
                                    && e.getMessage().contains(
                                    GestorArchivos.ARCHIVO_RESERVAS
                            )
                    );

                    verificarServicioNoDisponible(aplicacion);

                    verificarCierreNoPermitido(aplicacion);
                }
            }

            if (iniciada) {

                throw new IllegalStateException(
                        "La aplicación inició con información incompleta."
                );
            }


            // 3. RESTAURACIÓN DEL ARCHIVO DE PRUEBA

            // Se restaura el contenido original del archivo
            // eliminado para solucionar el problema simulado.
            for (int i = 0; i < ARCHIVOS.length; i++) {

                if (ARCHIVOS[i].equals(
                        GestorArchivos.ARCHIVO_RESERVAS)) {

                    Files.writeString(
                            archivoReservas,
                            contenidoOriginal[i]
                    );
                }
            }

            verificarArchivos(carpetaSede);

            verificarContenidoArchivos(
                    carpetaSede,
                    contenidoOriginal
            );


            // 4. INICIO DE LA MISMA INSTANCIA

            aplicacion.iniciar();

            iniciada = true;

            ServicioWeb servicio =
                    aplicacion.obtenerServicioWeb();

            verificar(
                    "Recuperación de la misma instancia",
                    true,
                    servicio != null
            );

            verificarDatosHistoricos(servicio);


            // 5. REGISTRO DE NUEVAS TRANSACCIONES

            Pedido pedido1 = crearPedido(
                    "REC-001",
                    "Heredia",
                    new int[]{0, 1},
                    new int[]{8, 3}
            );

            registrarPedido(
                    servicio,
                    pedido1,
                    EstadoPedido.CONFIRMADO
            );

            Pedido pedido2 = crearPedido(
                    "REC-002",
                    "Cartago",
                    new int[]{0},
                    new int[]{6}
            );

            registrarPedido(
                    servicio,
                    pedido2,
                    EstadoPedido.CONFIRMADO
            );

            Pedido pedido3 = crearPedido(
                    "REC-003",
                    "Heredia",
                    new int[]{0},
                    new int[]{1}
            );

            registrarPedido(
                    servicio,
                    pedido3,
                    EstadoPedido.PENDIENTE
            );

            verificarInventario(
                    servicio,
                    new int[]{18, 13, 10, 25, 5},
                    new int[]{18, 3, 0, 0, 0}
            );

            verificarHistorial(servicio, 5, 1);


            // 6. CIERRE Y ALMACENAMIENTO

            String inventario =
                    servicio.consultarInventario();

            String pedidos =
                    servicio.consultarHistorialPedidos();

            String ventas =
                    servicio.consultarHistorialVentas();

            aplicacion.detener();

            iniciada = false;

            verificarArchivos(carpetaSede);


            // 7. REINICIO DESPUÉS DE LA RECUPERACIÓN

            aplicacion.iniciar();

            iniciada = true;

            ServicioWeb servicioReiniciado =
                    aplicacion.obtenerServicioWeb();

            verificar(
                    "Conservación del inventario actualizado",
                    inventario,
                    servicioReiniciado.consultarInventario()
            );

            verificar(
                    "Conservación de los pedidos nuevos e históricos",
                    pedidos,
                    servicioReiniciado.consultarHistorialPedidos()
            );

            verificar(
                    "Conservación de la venta histórica",
                    ventas,
                    servicioReiniciado.consultarHistorialVentas()
            );

            verificarHistorial(servicioReiniciado, 5, 1);


            // 8. CIERRE FINAL

            aplicacion.detener();

            iniciada = false;

            verificarServicioNoDisponible(aplicacion);

        } catch (Exception e) {

            registrarError(e);

        } finally {

            cerrarAplicacion(aplicacion, iniciada);
        }

        finalizarEscenario(6, fallosIniciales);
    }


    //**********************************************************************
    // ESCENARIO 7 - RECUPERACIÓN MEDIANTE UNA NUEVA INSTANCIA
    //**********************************************************************

    private static void escenario7() {

        int fallosIniciales = iniciarEscenario(
                "ESCENARIO 7 - RECUPERACION EN UNA NUEVA INSTANCIA"
        );

        AplicacionConviTEC aplicacion1 = null;
        AplicacionConviTEC aplicacion2 = null;
        AplicacionConviTEC aplicacion3 = null;

        boolean iniciada1 = false;
        boolean iniciada2 = false;
        boolean iniciada3 = false;

        try {

            // 1. PREPARACIÓN DE LA INFORMACIÓN HISTÓRICA

            ConfiguracionSede config =
                    crearConfiguracion("NUEVA_INSTANCIA");

            Path carpetaSede = prepararDatos(config);


            // 2. INICIO DE LA PRIMERA INSTANCIA

            aplicacion1 = new AplicacionConviTEC(config);

            aplicacion1.iniciar();

            iniciada1 = true;

            ServicioWeb servicio1 =
                    aplicacion1.obtenerServicioWeb();

            verificarDatosHistoricos(servicio1);


            // 3. REGISTRO DE PEDIDOS EN LA PRIMERA INSTANCIA

            registrarPedido(
                    servicio1,
                    crearPedido(
                            "INS-001",
                            "Heredia",
                            new int[]{0, 1},
                            new int[]{10, 5}
                    ),
                    EstadoPedido.CONFIRMADO
            );

            registrarPedido(
                    servicio1,
                    crearPedido(
                            "INS-002",
                            "Cartago",
                            new int[]{2, 3, 4},
                            new int[]{4, 7, 2}
                    ),
                    EstadoPedido.CONFIRMADO
            );

            verificarInventario(
                    servicio1,
                    new int[]{18, 13, 10, 25, 5},
                    new int[]{14, 5, 4, 7, 2}
            );

            verificarHistorial(servicio1, 4, 1);

            String inventario1 =
                    servicio1.consultarInventario();

            String pedidos1 =
                    servicio1.consultarHistorialPedidos();

            String ventas1 =
                    servicio1.consultarHistorialVentas();


            // 4. CIERRE DE LA PRIMERA INSTANCIA

            aplicacion1.detener();

            iniciada1 = false;

            verificarArchivos(carpetaSede);

            verificarServicioNoDisponible(aplicacion1);


            // 5. CREACIÓN DE UNA SEGUNDA INSTANCIA

            // Se crea un objeto diferente utilizando
            // la configuración y los archivos de la misma sede.
            aplicacion2 = new AplicacionConviTEC(config);

            verificar(
                    "Segunda instancia independiente",
                    true,
                    aplicacion2 != aplicacion1
            );

            aplicacion2.iniciar();

            iniciada2 = true;

            ServicioWeb servicio2 =
                    aplicacion2.obtenerServicioWeb();

            verificar(
                    "Servicio web independiente",
                    true,
                    servicio2 != servicio1
            );

            verificar(
                    "Recuperación del inventario",
                    inventario1,
                    servicio2.consultarInventario()
            );

            verificar(
                    "Recuperación de los pedidos",
                    pedidos1,
                    servicio2.consultarHistorialPedidos()
            );

            verificar(
                    "Recuperación de las ventas",
                    ventas1,
                    servicio2.consultarHistorialVentas()
            );

            verificarServicioNoDisponible(aplicacion1);


            // 6. NUEVAS TRANSACCIONES EN LA SEGUNDA INSTANCIA

            registrarPedido(
                    servicio2,
                    crearPedido(
                            "INS-003",
                            "Heredia",
                            new int[]{0},
                            new int[]{4}
                    ),
                    EstadoPedido.CONFIRMADO
            );

            registrarPedido(
                    servicio2,
                    crearPedido(
                            "INS-004",
                            "Cartago",
                            new int[]{0},
                            new int[]{1}
                    ),
                    EstadoPedido.PENDIENTE
            );

            registrarPedido(
                    servicio2,
                    crearPedido(
                            "INS-005",
                            "Heredia",
                            new int[]{1, 2, 4},
                            new int[]{3, 2, 1}
                    ),
                    EstadoPedido.CONFIRMADO
            );


            // 7. VALIDACIÓN DE PEDIDOS DUPLICADOS

            Pedido duplicado = crearPedido(
                    "INS-001",
                    "Cartago",
                    new int[]{4},
                    new int[]{1}
            );

            String respuesta =
                    servicio2.registrarPedido(duplicado);

            System.out.println(respuesta);

            verificar(
                    "Rechazo de un pedido registrado anteriormente",
                    true,
                    respuesta.startsWith("ERROR:")
            );

            verificarInventario(
                    servicio2,
                    new int[]{18, 13, 10, 25, 5},
                    new int[]{18, 8, 6, 7, 3}
            );

            verificarHistorial(servicio2, 7, 1);

            String inventario2 =
                    servicio2.consultarInventario();

            String pedidos2 =
                    servicio2.consultarHistorialPedidos();

            String ventas2 =
                    servicio2.consultarHistorialVentas();


            // 8. CIERRE DE LA SEGUNDA INSTANCIA

            aplicacion2.detener();

            iniciada2 = false;

            verificarArchivos(carpetaSede);


            // 9. CREACIÓN DE UNA TERCERA INSTANCIA

            aplicacion3 = new AplicacionConviTEC(config);

            aplicacion3.iniciar();

            iniciada3 = true;

            ServicioWeb servicio3 =
                    aplicacion3.obtenerServicioWeb();

            verificar(
                    "Recuperación del inventario final",
                    inventario2,
                    servicio3.consultarInventario()
            );

            verificar(
                    "Recuperación del historial completo de pedidos",
                    pedidos2,
                    servicio3.consultarHistorialPedidos()
            );

            verificar(
                    "Recuperación del historial completo de ventas",
                    ventas2,
                    servicio3.consultarHistorialVentas()
            );

            verificarInventario(
                    servicio3,
                    new int[]{18, 13, 10, 25, 5},
                    new int[]{18, 8, 6, 7, 3}
            );

            verificarHistorial(servicio3, 7, 1);

            verificarServicioNoDisponible(aplicacion1);

            verificarServicioNoDisponible(aplicacion2);


            // 10. CIERRE FINAL

            aplicacion3.detener();

            iniciada3 = false;

            verificarServicioNoDisponible(aplicacion3);

            verificarArchivos(carpetaSede);

        } catch (Exception e) {

            registrarError(e);

        } finally {

            cerrarAplicacion(aplicacion3, iniciada3);
            cerrarAplicacion(aplicacion2, iniciada2);
            cerrarAplicacion(aplicacion1, iniciada1);
        }

        finalizarEscenario(7, fallosIniciales);
    }


    //**********************************************************************
    // ESCENARIO 8 - VALIDACIÓN DEL MÉTODO MAIN
    //**********************************************************************

    private static void escenario8() {

        int fallosIniciales = iniciarEscenario(
                "ESCENARIO 8 - PARAMETROS DEL METODO MAIN"
        );

        try {

            // 1. EJECUCIÓN SIN PARÁMETROS

            verificarMain(
                    "Ejecución sin parámetros",
                    new String[0],
                    "Parámetros requeridos:"
            );


            // 2. EJECUCIÓN CON PARÁMETROS INCOMPLETOS

            verificarMain(
                    "Ejecución con un parámetro",
                    new String[]{"PRUEBA"},
                    "Parámetros requeridos:"
            );

            verificarMain(
                    "Ejecución con nueve parámetros",
                    new String[]{
                            "PRUEBA", "Alajuela", "localhost",
                            "5672", "guest", "guest", "8080",
                            "datos", RUTA_GRAFO
                    },
                    "Parámetros requeridos:"
            );


            // 3. EJECUCIÓN CON PARÁMETROS ADICIONALES

            verificarMain(
                    "Ejecución con once parámetros",
                    new String[]{
                            "PRUEBA", "Alajuela", "localhost",
                            "5672", "guest", "guest", "8080",
                            "datos", RUTA_GRAFO, "Alajuela",
                            "PARAMETRO_ADICIONAL"
                    },
                    "Parámetros requeridos:"
            );


            // 4. PREPARACIÓN DE PARÁMETROS VÁLIDOS

            ConfiguracionSede config =
                    crearConfiguracion("PRUEBA_MAIN");

            String[] parametros = {
                    config.getCodigoSede(),
                    config.getNombreSede(),
                    "localhost",
                    "5672",
                    "guest",
                    "guest",
                    "8080",
                    config.getRutaDatos(),
                    RUTA_GRAFO,
                    "Alajuela"
            };


            // 5. VALIDACIÓN DEL PUERTO DE RABBITMQ

            String[] puertosInvalidos = {
                    "abc",
                    "",
                    "5672.5",
                    "2147483648"
            };

            for (int i = 0; i < puertosInvalidos.length; i++) {

                parametros[3] = puertosInvalidos[i];

                verificarMain(
                        "Puerto RabbitMQ inválido: "
                                + puertosInvalidos[i],
                        parametros,
                        "valores numéricos enteros"
                );
            }

            parametros[3] = "5672";


            // 6. VALIDACIÓN DEL PUERTO WEB

            for (int i = 0; i < puertosInvalidos.length; i++) {

                parametros[6] = puertosInvalidos[i];

                verificarMain(
                        "Puerto web inválido: "
                                + puertosInvalidos[i],
                        parametros,
                        "valores numéricos enteros"
                );
            }

            parametros[6] = "8080";


            // 7. VALIDACIÓN DE LOS RANGOS DE LOS PUERTOS

            String[] puertosFueraRango = {
                    "-1", "0", "65536"
            };

            for (int i = 0; i < puertosFueraRango.length; i++) {

                parametros[3] = puertosFueraRango[i];

                verificarMain(
                        "Puerto RabbitMQ fuera de rango: "
                                + puertosFueraRango[i],
                        parametros,
                        "Detalle:",
                        "Motivo del error:"
                );
            }

            parametros[3] = "5672";

            for (int i = 0; i < puertosFueraRango.length; i++) {

                parametros[6] = puertosFueraRango[i];

                verificarMain(
                        "Puerto web fuera de rango: "
                                + puertosFueraRango[i],
                        parametros,
                        "Detalle:",
                        "Motivo del error:"
                );
            }

            parametros[6] = "8080";


            // 8. VALIDACIÓN DE PARÁMETROS OBLIGATORIOS

            int[] posicionesTexto = {
                    0, 1, 2, 4, 5, 7, 8, 9
            };

            String[] nombresParametros = {
                    "Código de sede",
                    "Nombre de sede",
                    "Host RabbitMQ",
                    "Usuario RabbitMQ",
                    "Contraseña RabbitMQ",
                    "Ruta de almacenamiento",
                    "Ruta del grafo",
                    "Vértice de origen"
            };

            for (int i = 0; i < posicionesTexto.length; i++) {

                int posicion = posicionesTexto[i];

                String valorOriginal = parametros[posicion];

                parametros[posicion] = "";

                verificarMain(
                        "Parámetro vacío: " + nombresParametros[i],
                        parametros,
                        "Detalle:",
                        "Motivo del error:"
                );

                parametros[posicion] = "   ";

                verificarMain(
                        "Parámetro en blanco: " + nombresParametros[i],
                        parametros,
                        "Detalle:",
                        "Motivo del error:"
                );

                parametros[posicion] = valorOriginal;
            }


            // 9. VALIDACIÓN DE LA INFORMACIÓN ALMACENADA

            // Ninguna ejecución con parámetros incorrectos
            // debe crear archivos de información de la sede.
            verificarArchivosInexistentes(
                    obtenerCarpetaSede(config)
            );

        } catch (Exception e) {

            registrarError(e);
        }

        finalizarEscenario(8, fallosIniciales);
    }


    //**********************************************************************
    // MÉTODO CREAR CONFIGURACIÓN
    //**********************************************************************

    // Permite crear una configuración independiente
    // para cada escenario de pruebas.
    private static ConfiguracionSede crearConfiguracion(
            String nombrePrueba) throws Exception {

        // Clase Files, método createTempDirectory().
        Path carpeta = Files.createTempDirectory(
                "PruebaConviTEC_" + nombrePrueba + "_"
        );

        String codigo =
                "PRUEBA_" + nombrePrueba + "_" + System.nanoTime();

        System.out.println("Código de sede: " + codigo);
        System.out.println("Carpeta de prueba: " + carpeta);

        // Clase ConfiguracionSede, constructor ConfiguracionSede().
        return new ConfiguracionSede(
                codigo,
                "Alajuela",
                "localhost",
                5672,
                "guest",
                "guest",
                8080,
                carpeta.toString(),
                RUTA_GRAFO,
                "Alajuela"
        );
    }


    //**********************************************************************
    // MÉTODO OBTENER CARPETA DE LA SEDE
    //**********************************************************************

    private static Path obtenerCarpetaSede(
            ConfiguracionSede config) {

        // Se reutiliza GestorArchivos para obtener
        // la ubicación correspondiente a la sede.
        Sede sede = new Sede(
                config.getCodigoSede(),
                config.getNombreSede()
        );

        GestorPedidos gestorPedidos = new GestorPedidos(sede);

        GestorArchivos gestorArchivos = new GestorArchivos(
                config.getRutaDatos(),
                sede,
                gestorPedidos
        );

        return gestorArchivos.getCarpetaSede();
    }


    //**********************************************************************
    // MÉTODO PREPARAR DATOS
    //**********************************************************************

    // Permite preparar cinco productos, una venta histórica
    // y un pedido confirmado con unidades reservadas.
    private static Path prepararDatos(
            ConfiguracionSede config) {

        // 1. CREACIÓN DE LA SEDE Y EL CATÁLOGO

        Sede sede = new Sede(
                config.getCodigoSede(),
                config.getNombreSede()
        );

        ArbolAVL<Producto> catalogo = new ArbolAVL<>();


        // 2. REGISTRO DE LOS PRODUCTOS

        for (int i = 0; i < CODIGOS.length; i++) {

            Producto producto = new Producto(
                    CODIGOS[i],
                    NOMBRES[i],
                    "Producto de prueba " + NOMBRES[i],
                    "Tecnologia",
                    new BigDecimal(PRECIOS[i])
            );

            verificar(
                    "Registro en catálogo: " + CODIGOS[i],
                    true,
                    catalogo.insertar(producto)
            );

            ExistenciaProducto existencia =
                    new ExistenciaProducto(
                            CODIGOS[i],
                            CANTIDADES[i]
                    );

            verificar(
                    "Registro en inventario: " + CODIGOS[i],
                    true,
                    sede.getInventario().registrarProducto(existencia)
            );
        }


        // 3. PREPARACIÓN DE UNA VENTA HISTÓRICA

        GestorPedidos gestorPedidos = new GestorPedidos(sede);

        Pedido pedidoHistorico = crearPedido(
                "HIST-001",
                "Heredia",
                new int[]{0, 1},
                new int[]{2, 2}
        );

        verificar(
                "Registro del pedido histórico",
                true,
                gestorPedidos.registrarPedido(pedidoHistorico)
        );

        verificar(
                "Confirmación del pedido histórico",
                true,
                gestorPedidos.confirmarPedido("HIST-001")
        );

        verificar(
                "Inicio de la entrega histórica",
                true,
                gestorPedidos.iniciarEntrega("HIST-001")
        );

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


        // 4. PREPARACIÓN DE UN PEDIDO CON RESERVAS ACTIVAS

        Pedido pedidoReservado = crearPedido(
                "HIST-002",
                "Cartago",
                new int[]{0},
                new int[]{4}
        );

        verificar(
                "Registro del pedido con reservas históricas",
                true,
                gestorPedidos.registrarPedido(pedidoReservado)
        );

        verificar(
                "Confirmación de las reservas históricas",
                true,
                gestorPedidos.confirmarPedido("HIST-002")
        );

        verificar(
                "Estado del pedido con reservas",
                EstadoPedido.CONFIRMADO,
                pedidoReservado.getEstado()
        );

        verificar(
                "Cantidad de ventas históricas",
                1,
                gestorPedidos.getCantidadVentas()
        );


        // 5. ALMACENAMIENTO DE LA INFORMACIÓN

        GestorArchivos gestorArchivos = new GestorArchivos(
                config.getRutaDatos(),
                sede,
                gestorPedidos
        );

        gestorArchivos.guardarCatalogo(catalogo);

        gestorArchivos.guardarTodo();

        return gestorArchivos.getCarpetaSede();
    }


    //**********************************************************************
    // MÉTODO CREAR PEDIDO
    //**********************************************************************

    private static Pedido crearPedido(
            String id,
            String destino,
            int[] productos,
            int[] cantidades) {

        // Clase Pedido, constructor Pedido().
        Pedido pedido = new Pedido(id, destino);

        for (int i = 0; i < productos.length; i++) {

            int posicion = productos[i];

            DetallePedido detalle = new DetallePedido(
                    CODIGOS[posicion],
                    cantidades[i],
                    new BigDecimal(PRECIOS[posicion])
            );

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
                "Respuesta del pedido " + pedido.getId(),
                true,
                respuesta.startsWith(
                        mensajeEsperado + pedido.getId()
                )
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR DATOS HISTÓRICOS
    //**********************************************************************

    private static void verificarDatosHistoricos(
            ServicioWeb servicio) {

        verificarInventario(
                servicio,
                new int[]{18, 13, 10, 25, 5},
                new int[]{4, 0, 0, 0, 0}
        );

        verificarHistorial(servicio, 2, 1);

        String pedidos =
                servicio.consultarHistorialPedidos();

        String ventas =
                servicio.consultarHistorialVentas();

        String pedido1 =
                obtenerBloque(pedidos, "Pedido: HIST-001");

        String pedido2 =
                obtenerBloque(pedidos, "Pedido: HIST-002");

        String venta =
                obtenerBloque(ventas, "Venta: VENTA-HIST-001");

        verificarContenido(
                "Estado del pedido histórico entregado",
                pedido1,
                "Estado: ENTREGADO"
        );

        verificarContenido(
                "Monto del pedido histórico entregado",
                pedido1,
                "Monto total (CRC): 730000"
        );

        verificarContenido(
                "Estado del pedido histórico confirmado",
                pedido2,
                "Estado: CONFIRMADO"
        );

        verificarContenido(
                "Monto del pedido histórico confirmado",
                pedido2,
                "Monto total (CRC): 1400000"
        );

        verificarContenido(
                "Pedido asociado a la venta histórica",
                venta,
                "Pedido asociado: HIST-001"
        );

        verificarContenido(
                "Monto de la venta histórica",
                venta,
                "Monto total (CRC): 730000"
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR INVENTARIO
    //**********************************************************************

    private static void verificarInventario(
            ServicioWeb servicio,
            int[] totales,
            int[] reservadas) {

        String inventario =
                servicio.consultarInventario();

        System.out.println(inventario);

        for (int i = 0; i < CODIGOS.length; i++) {

            String bloque = obtenerBloque(
                    inventario,
                    "Codigo: " + CODIGOS[i]
            );

            verificar(
                    "Existencia del producto " + CODIGOS[i],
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

        String pedidos =
                servicio.consultarHistorialPedidos();

        String ventas =
                servicio.consultarHistorialVentas();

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
    // MÉTODO VERIFICAR ARCHIVOS
    //**********************************************************************

    private static void verificarArchivos(
            Path carpetaSede) throws Exception {

        for (int i = 0; i < ARCHIVOS.length; i++) {

            Path archivo =
                    carpetaSede.resolve(ARCHIVOS[i]);

            boolean existe = Files.isRegularFile(archivo);

            verificar(
                    "Existencia de " + ARCHIVOS[i],
                    true,
                    existe
            );

            verificar(
                    "Contenido de " + ARCHIVOS[i],
                    true,
                    existe && Files.size(archivo) > 0
            );
        }
    }


    //**********************************************************************
    // MÉTODO VERIFICAR ARCHIVOS INEXISTENTES
    //**********************************************************************

    private static void verificarArchivosInexistentes(
            Path carpetaSede) {

        for (int i = 0; i < ARCHIVOS.length; i++) {

            verificar(
                    "Archivo todavía inexistente: " + ARCHIVOS[i],
                    false,
                    Files.exists(carpetaSede.resolve(ARCHIVOS[i]))
            );
        }
    }


    //**********************************************************************
    // MÉTODO OBTENER CONTENIDO DE LOS ARCHIVOS
    //**********************************************************************

    // Permite conservar el contenido de los archivos
    // antes de simular un error durante el inicio.
    private static String[] obtenerContenidoArchivos(
            Path carpetaSede) throws Exception {

        String[] contenido = new String[ARCHIVOS.length];

        for (int i = 0; i < ARCHIVOS.length; i++) {

            // Clase Files, método readString().
            contenido[i] = Files.readString(
                    carpetaSede.resolve(ARCHIVOS[i])
            );
        }

        return contenido;
    }


    //**********************************************************************
    // MÉTODO VERIFICAR CONTENIDO DE LOS ARCHIVOS
    //**********************************************************************

    private static void verificarContenidoArchivos(
            Path carpetaSede,
            String[] contenidoOriginal) throws Exception {

        for (int i = 0; i < ARCHIVOS.length; i++) {

            String contenidoActual = Files.readString(
                    carpetaSede.resolve(ARCHIVOS[i])
            );

            verificar(
                    "Conservación del contenido de " + ARCHIVOS[i],
                    contenidoOriginal[i],
                    contenidoActual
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

            System.out.println(
                    "Excepción controlada: " + e.getMessage()
            );
        }

        verificar(
                "Acceso al servicio web de una aplicación detenida",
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

            System.out.println(
                    "Excepción controlada: " + e.getMessage()
            );
        }

        verificar(
                "Rechazo del cierre de una aplicación detenida",
                true,
                excepcionDetectada
        );
    }


    //**********************************************************************
    // MÉTODO VERIFICAR MAIN
    //**********************************************************************

    // Permite capturar los mensajes generados por el método main
    // para comprobar el rechazo de parámetros incorrectos.
    private static void verificarMain(
            String descripcion,
            String[] parametros,
            String... mensajesEsperados) {

        PrintStream salidaOriginal = System.out;

        ByteArrayOutputStream contenido =
                new ByteArrayOutputStream();

        PrintStream salidaPrueba = new PrintStream(
                contenido,
                true,
                StandardCharsets.UTF_8
        );

        try {

            // Clase System, método setOut().
            // Se redirigen temporalmente los mensajes
            // de la consola para poder validarlos.
            System.setOut(salidaPrueba);

            AplicacionConviTEC.main(parametros);

        } finally {

            // Se restablece la salida original de la consola.
            System.setOut(salidaOriginal);

            salidaPrueba.close();
        }

        String respuesta =
                contenido.toString(StandardCharsets.UTF_8);

        System.out.println(respuesta);

        boolean mensajeDetectado = false;

        for (int i = 0; i < mensajesEsperados.length; i++) {

            if (respuesta.contains(mensajesEsperados[i])) {

                mensajeDetectado = true;
            }
        }

        verificar(
                descripcion,
                true,
                mensajeDetectado
        );

        verificar(
                "La aplicación no inició con parámetros incorrectos",
                false,
                respuesta.contains(
                        "ConviTEC se ha iniciado correctamente."
                )
        );
    }


    //**********************************************************************
    // MÉTODO OBTENER BLOQUE
    //**********************************************************************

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
    // MÉTODO CERRAR APLICACIÓN
    //**********************************************************************

    private static void cerrarAplicacion(
            AplicacionConviTEC aplicacion,
            boolean iniciada) {

        if (aplicacion != null && iniciada) {

            try {

                aplicacion.detener();

            } catch (RuntimeException e) {

                registrarError(e);
            }
        }
    }


    //**********************************************************************
    // MÉTODO REGISTRAR ERROR
    //**********************************************************************

    private static void registrarError(Exception e) {

        verificar(
                "Ejecución sin excepciones inesperadas",
                true,
                false
        );

        System.out.println(
                "Motivo del error: " + e.getMessage()
        );

        e.printStackTrace();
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
    // MÉTODO INICIAR ESCENARIO
    //**********************************************************************

    private static int iniciarEscenario(String titulo) {

        escenariosEjecutados++;

        mostrarTitulo(titulo);

        return pruebasFallidas;
    }


    //**********************************************************************
    // MÉTODO FINALIZAR ESCENARIO
    //**********************************************************************

    private static void finalizarEscenario(
            int numero,
            int fallosIniciales) {

        if (pruebasFallidas == fallosIniciales) {

            escenariosExitosos++;

            mostrarTitulo(
                    "RESULTADO DEL ESCENARIO " + numero + ": EXITOSO"
            );

        } else {

            escenariosFallidos++;

            mostrarTitulo(
                    "RESULTADO DEL ESCENARIO " + numero + ": FALLIDO"
            );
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

        System.out.println("ESCENARIOS");
        System.out.println("Escenarios esperados: 7");
        System.out.println("Escenarios ejecutados: " + escenariosEjecutados);
        System.out.println("Escenarios exitosos: " + escenariosExitosos);
        System.out.println("Escenarios fallidos: " + escenariosFallidos);

        System.out.println();

        System.out.println("VALIDACIONES");
        System.out.println("Pruebas ejecutadas: " + pruebasEjecutadas);
        System.out.println("Pruebas exitosas: " + pruebasExitosas);
        System.out.println("Pruebas fallidas: " + pruebasFallidas);

        System.out.println();

        if (pruebasFallidas == 0 && escenariosExitosos == 7) {

            System.out.println(
                    "RESULTADO GENERAL: PRUEBAS EXITOSAS"
            );

        } else {

            System.out.println(
                    "RESULTADO GENERAL: EXISTEN PRUEBAS FALLIDAS"
            );
        }

        System.out.println("==============================================");
    }
}
