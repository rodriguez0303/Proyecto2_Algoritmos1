
package convitec.configuracion;

// Clase encargada de comprobar el funcionamiento de ConfiguracionSede.
// Se realizan pruebas de creacion, validaciones, valores limite,
// almacenamiento de datos y casos especiales.
public class PruebaConfiguracionSede {

    // Contadores utilizados para registrar los resultados de las pruebas.
    private static int exitosas = 0;
    private static int fallidas = 0;
    private static int numeroPrueba = 0;

    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("PRUEBAS DE CONFIGURACION DE SEDES");
        System.out.println("========================================");

        // Se ejecutan los siete grupos de pruebas.
        probarFuncionamientoGeneral();
        probarValoresString();
        probarPuertoRabbitMQ();
        probarPuertoWeb();
        probarEliminacionEspacios();
        probarConservacionCredenciales();
        probarCasosEspeciales();

        // Se muestran los resultados obtenidos.
        System.out.println("\n========================================");
        System.out.println("RESUMEN FINAL DE LAS PRUEBAS");
        System.out.println("========================================");
        System.out.println("Total de pruebas: " + numeroPrueba);
        System.out.println("Pruebas exitosas: " + exitosas);
        System.out.println("Pruebas fallidas: " + fallidas);
    }

    ////////////////////////////////////////////////////////////

    // Metodo que crea una configuracion con valores validos de prueba.
    // Permite reutilizar los mismos datos sin tener que escribir
    // los diez parametros cada vez que se realiza una prueba.
    private static ConfiguracionSede crearConfiguracionValida() {

        return new ConfiguracionSede(
                "LIBERIA",
                "Sede Liberia",
                "localhost",
                5672,
                "convitec",
                "clavePrueba",
                8080,
                "datos/liberia",
                "src/main/resources/rutas.json",
                "LIBERIA"
        );
    }

    ////////////////////////////////////////////////////////////

    // Metodo que muestra el encabezado de cada prueba.
    private static void iniciarPrueba(String descripcion) {

        // Incrementa el numero de prueba cada vez que se llama al metodo.
        numeroPrueba++;

        System.out.println("\n----------------------------------------");
        System.out.println("PRUEBA " + numeroPrueba + ": " + descripcion);
        System.out.println("----------------------------------------");
    }

    ////////////////////////////////////////////////////////////

    // Metodo que registra si el resultado obtenido coincide
    // con el resultado esperado de la prueba.
    private static void registrarResultado(boolean resultado) {

        // Si resultado es true, la prueba fue exitosa.
        if (resultado) {
            exitosas++;
            System.out.println("Resultado: PRUEBA EXITOSA.");
        } else {
            fallidas++;
            System.out.println("Resultado: PRUEBA FALLIDA.");
        }
    }

    ////////////////////////////////////////////////////////////

    // GRUPO 1: Pruebas de creacion y funcionamiento general.
    private static void probarFuncionamientoGeneral() {

        System.out.println("\n========================================");
        System.out.println("GRUPO 1: FUNCIONAMIENTO GENERAL");
        System.out.println("========================================");

        // PRUEBA 1: Creacion de una configuracion valida.
        iniciarPrueba("Crear una configuracion valida");

        try {
            ConfiguracionSede configuracion = crearConfiguracionValida();

            System.out.println("Sede creada: "
                    + configuracion.getNombreSede());

            System.out.println("Resultado esperado: objeto creado.");

            registrarResultado(configuracion != null);

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }

        // PRUEBA 2: Verificacion de los diez getters.
        iniciarPrueba("Verificar los diez getters");

        try {
            ConfiguracionSede configuracion = crearConfiguracionValida();

            System.out.println("Codigo: " + configuracion.getCodigoSede());
            System.out.println("Nombre: " + configuracion.getNombreSede());
            System.out.println("Host: " + configuracion.getHostRabbitMQ());
            System.out.println("Puerto RabbitMQ: "
                    + configuracion.getPuertoRabbitMQ());
            System.out.println("Usuario: "
                    + configuracion.getUsuarioRabbitMQ());

            // No se muestra la contrasena en la consola.
            System.out.println("Contrasena: valor protegido.");

            System.out.println("Puerto web: " + configuracion.getPuertoWeb());
            System.out.println("Ruta datos: " + configuracion.getRutaDatos());
            System.out.println("Ruta grafo: " + configuracion.getRutaGrafo());
            System.out.println("Vertice: " + configuracion.getVerticeOrigen());

            // El operador && significa "y".
            // Todas las comparaciones deben ser verdaderas
            // para considerar que los diez getters funcionan.
            boolean resultado =
                    configuracion.getCodigoSede().equals("LIBERIA")
                            && configuracion.getNombreSede().equals("Sede Liberia")
                            && configuracion.getHostRabbitMQ().equals("localhost")
                            && configuracion.getPuertoRabbitMQ() == 5672
                            && configuracion.getUsuarioRabbitMQ().equals("convitec")
                            && configuracion.getContrasenaRabbitMQ().equals("clavePrueba")
                            && configuracion.getPuertoWeb() == 8080
                            && configuracion.getRutaDatos().equals("datos/liberia")
                            && configuracion.getRutaGrafo().equals(
                            "src/main/resources/rutas.json")
                            && configuracion.getVerticeOrigen().equals("LIBERIA");

            System.out.println("Resultado esperado: diez valores correctos.");

            registrarResultado(resultado);

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }

        // PRUEBA 3: Creacion de cuatro configuraciones independientes.
        iniciarPrueba("Crear cuatro configuraciones independientes");

        // Se utiliza un arreglo nativo para almacenar las cuatro sedes.
        ConfiguracionSede[] sedes = new ConfiguracionSede[4];

        // Indica si las cuatro configuraciones fueron creadas.
        boolean sedesCreadas = false;

        try {
            sedes[0] = crearConfiguracionValida();

            sedes[1] = new ConfiguracionSede(
                    "ALAJUELA", "Sede Alajuela", "localhost",
                    5672, "convitec", "clavePrueba", 8081,
                    "datos/alajuela", "src/main/resources/rutas.json",
                    "ALAJUELA");

            sedes[2] = new ConfiguracionSede(
                    "SEDE03", "Sede 03", "localhost",
                    5672, "convitec", "clavePrueba", 8082,
                    "datos/sede03", "src/main/resources/rutas.json",
                    "SEDE03");

            sedes[3] = new ConfiguracionSede(
                    "SEDE04", "Sede 04", "localhost",
                    5672, "convitec", "clavePrueba", 8083,
                    "datos/sede04", "src/main/resources/rutas.json",
                    "SEDE04");

            // Recorre el arreglo para mostrar las sedes creadas.
            for (int i = 0; i < sedes.length; i++) {
                System.out.println("Sede " + (i + 1) + ": "
                        + sedes[i].getNombreSede());
            }

            sedesCreadas = true;

            System.out.println("Resultado esperado: cuatro sedes creadas.");
            registrarResultado(true);

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }

        // PRUEBA 4: Verificacion de los datos independientes.
        iniciarPrueba("Verificar independencia de los datos");

        if (sedesCreadas) {

            String[] codigosEsperados = {
                    "LIBERIA", "ALAJUELA", "SEDE03", "SEDE04"
            };

            String[] rutasEsperadas = {
                    "datos/liberia", "datos/alajuela",
                    "datos/sede03", "datos/sede04"
            };

            int[] puertosEsperados = {8080, 8081, 8082, 8083};

            boolean resultado = true;

            // Se verifica que cada objeto conserve su propio codigo,
            // puerto web, ruta de almacenamiento y vertice de origen.
            for (int i = 0; i < sedes.length; i++) {

                System.out.println("Codigo: " + sedes[i].getCodigoSede());
                System.out.println("Puerto: " + sedes[i].getPuertoWeb());
                System.out.println("Ruta: " + sedes[i].getRutaDatos());
                System.out.println("Vertice: " + sedes[i].getVerticeOrigen());
                System.out.println();

                if (!sedes[i].getCodigoSede().equals(codigosEsperados[i])
                        || sedes[i].getPuertoWeb() != puertosEsperados[i]
                        || !sedes[i].getRutaDatos().equals(rutasEsperadas[i])
                        || !sedes[i].getVerticeOrigen().equals(
                        codigosEsperados[i])) {

                    resultado = false;
                }
            }

            System.out.println("Resultado esperado: datos independientes.");
            registrarResultado(resultado);

        } else {
            System.out.println("No se pudieron crear las cuatro sedes.");
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // Metodo que permite modificar un solo parametro String
    // mientras los demas conservan valores validos.
    private static ConfiguracionSede crearConStringModificado(
            int posicion, String valor) {

        // Arreglo nativo que contiene los ocho parametros String.
        String[] datos = {
                "LIBERIA",
                "Sede Liberia",
                "localhost",
                "convitec",
                "clavePrueba",
                "datos/liberia",
                "src/main/resources/rutas.json",
                "LIBERIA"
        };

        // Reemplaza solamente el dato que se desea probar.
        datos[posicion] = valor;

        // Envia los datos al constructor respetando el orden
        // original de sus diez parametros.
        return new ConfiguracionSede(
                datos[0],
                datos[1],
                datos[2],
                5672,
                datos[3],
                datos[4],
                8080,
                datos[5],
                datos[6],
                datos[7]
        );
    }

    ////////////////////////////////////////////////////////////

    // GRUPO 2: Pruebas de valores nulos, vacios y espacios.
    private static void probarValoresString() {

        System.out.println("\n========================================");
        System.out.println("GRUPO 2: VALIDACION DE STRING");
        System.out.println("========================================");

        // Nombres de los ocho atributos que se van a validar.
        String[] atributos = {
                "codigoSede",
                "nombreSede",
                "hostRabbitMQ",
                "usuarioRabbitMQ",
                "contrasenaRabbitMQ",
                "rutaDatos",
                "rutaGrafo",
                "verticeOrigen"
        };

        // Mensajes que debe generar cada validacion del constructor.
        String[] mensajesEsperados = {
                "El código de la sede no puede estar vacío.",
                "El nombre de la sede no puede estar vacío.",
                "La dirección de RabbitMQ no puede estar vacía.",
                "El usuario de RabbitMQ no puede estar vacio.",
                "La contrasena de RabbitMQ no puede estar vacia.",
                "La ruta de almacenamiento no puede estar vacia.",
                "La ruta del grafo no puede estar vacia.",
                "El vértice de origen no puede estar vacío."
        };

        // Valores invalidos que se probaran en cada atributo.
        String[] valoresInvalidos = {null, "", "   "};

        // Descripciones para identificar los valores en la consola.
        String[] descripciones = {
                "Valor null",
                "Cadena vacia",
                "Solamente espacios"
        };

        // El primer for recorre los ocho atributos.
        for (int i = 0; i < atributos.length; i++) {

            // El segundo for prueba los tres valores invalidos
            // para cada atributo.
            // En total se realizan 8 x 3 = 24 pruebas.
            for (int j = 0; j < valoresInvalidos.length; j++) {

                iniciarPrueba(atributos[i] + " - " + descripciones[j]);

                System.out.println("Valor ingresado: " + descripciones[j]);
                System.out.println("Resultado esperado: IllegalArgumentException");

                try {

                    // Se modifica unicamente el atributo que se prueba.
                    crearConStringModificado(i, valoresInvalidos[j]);

                    // Si se crea el objeto, significa que la validacion
                    // no rechazo el valor invalido.
                    System.out.println("El objeto fue creado.");
                    registrarResultado(false);

                } catch (IllegalArgumentException e) {

                    System.out.println("Mensaje esperado: "
                            + mensajesEsperados[i]);

                    System.out.println("Mensaje obtenido: "
                            + e.getMessage());

                    // Se verifica que la excepcion corresponda
                    // exactamente al atributo que se esta probando.
                    registrarResultado(
                            mensajesEsperados[i].equals(e.getMessage()));

                } catch (Exception e) {

                    // Captura cualquier otra excepcion inesperada.
                    System.out.println("Error inesperado: " + e.getMessage());
                    registrarResultado(false);
                }
            }
        }
    }

    ////////////////////////////////////////////////////////////

    // GRUPO 3: Validacion del puerto RabbitMQ.
    private static void probarPuertoRabbitMQ() {

        System.out.println("\n========================================");
        System.out.println("GRUPO 3: PUERTO RABBITMQ");
        System.out.println("========================================");

        // Integer.MIN_VALUE representa el menor entero permitido por Java.
        // Integer.MAX_VALUE representa el mayor entero permitido por Java.
        int[] puertos = {
                -1, 0, 1, 5672, 65534, 65535, 65536,
                Integer.MIN_VALUE, Integer.MAX_VALUE
        };

        // Resultados esperados para cada valor del arreglo anterior.
        // true significa aceptado y false significa rechazado.
        boolean[] resultadosEsperados = {
                false, false, true, true, true,
                true, false, false, false
        };

        // Recorre los nueve valores que se desean probar.
        for (int i = 0; i < puertos.length; i++) {

            iniciarPrueba("Puerto RabbitMQ: " + puertos[i]);

            probarPuertos(
                    puertos[i],
                    8080,
                    resultadosEsperados[i],
                    "El puerto de RabbitMQ no es valido."
            );
        }
    }

    ////////////////////////////////////////////////////////////

    // GRUPO 4: Validacion del puerto web.
    private static void probarPuertoWeb() {

        System.out.println("\n========================================");
        System.out.println("GRUPO 4: PUERTO WEB");
        System.out.println("========================================");

        int[] puertos = {
                -1, 0, 1, 8080, 65534, 65535, 65536,
                Integer.MIN_VALUE, Integer.MAX_VALUE
        };

        boolean[] resultadosEsperados = {
                false, false, true, true, true,
                true, false, false, false
        };

        // Se modifica solamente el puerto web.
        // El puerto de RabbitMQ conserva su valor valido de 5672.
        for (int i = 0; i < puertos.length; i++) {

            iniciarPrueba("Puerto web: " + puertos[i]);

            probarPuertos(
                    5672,
                    puertos[i],
                    resultadosEsperados[i],
                    "El puerto web no es valido."
            );
        }
    }

    ////////////////////////////////////////////////////////////

    // Metodo auxiliar que permite comprobar los puertos
    // de RabbitMQ y del servidor web.
    private static void probarPuertos(
            int puertoRabbitMQ,
            int puertoWeb,
            boolean resultadoEsperado,
            String mensajeEsperado) {

        System.out.println("Puerto RabbitMQ: " + puertoRabbitMQ);
        System.out.println("Puerto web: " + puertoWeb);

        if (resultadoEsperado) {
            System.out.println("Resultado esperado: aceptado.");
        } else {
            System.out.println("Resultado esperado: rechazado.");
        }

        try {

            ConfiguracionSede configuracion = new ConfiguracionSede(
                    "LIBERIA",
                    "Sede Liberia",
                    "localhost",
                    puertoRabbitMQ,
                    "convitec",
                    "clavePrueba",
                    puertoWeb,
                    "datos/liberia",
                    "src/main/resources/rutas.json",
                    "LIBERIA"
            );

            System.out.println("Resultado obtenido: aceptado.");

            // Ademas de crear el objeto, se verifica que los getters
            // retornen exactamente los puertos ingresados.
            boolean resultado = resultadoEsperado
                    && configuracion.getPuertoRabbitMQ() == puertoRabbitMQ
                    && configuracion.getPuertoWeb() == puertoWeb;

            registrarResultado(resultado);

        } catch (IllegalArgumentException e) {

            System.out.println("Resultado obtenido: rechazado.");
            System.out.println("Mensaje: " + e.getMessage());

            // El operador ! invierte el valor booleano.
            // La prueba es exitosa si se esperaba un rechazo
            // y el mensaje corresponde a la validacion del puerto.
            registrarResultado(
                    !resultadoEsperado
                            && mensajeEsperado.equals(e.getMessage()));

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // Metodo auxiliar que obtiene un atributo String
    // segun la posicion utilizada en el arreglo de datos.
    private static String obtenerDato(
            ConfiguracionSede configuracion, int posicion) {

        // El switch permite seleccionar el getter correspondiente
        // segun el numero recibido como parametro.
        switch (posicion) {

            case 0:
                return configuracion.getCodigoSede();

            case 1:
                return configuracion.getNombreSede();

            case 2:
                return configuracion.getHostRabbitMQ();

            case 3:
                return configuracion.getUsuarioRabbitMQ();

            case 4:
                return configuracion.getContrasenaRabbitMQ();

            case 5:
                return configuracion.getRutaDatos();

            case 6:
                return configuracion.getRutaGrafo();

            case 7:
                return configuracion.getVerticeOrigen();

            default:
                throw new IllegalArgumentException(
                        "Posicion de prueba no valida.");
        }
    }

    ////////////////////////////////////////////////////////////

    // GRUPO 5: Verificacion de la eliminacion de espacios.
    private static void probarEliminacionEspacios() {

        System.out.println("\n========================================");
        System.out.println("GRUPO 5: VALIDACION DE TRIM()");
        System.out.println("========================================");

        // Posiciones de los seis atributos que utilizan trim().
        int[] posiciones = {0, 1, 2, 5, 6, 7};

        String[] atributos = {
                "codigoSede",
                "nombreSede",
                "hostRabbitMQ",
                "rutaDatos",
                "rutaGrafo",
                "verticeOrigen"
        };

        // Valores que contienen espacios al inicio y al final.
        String[] valoresIngresados = {
                " LIBERIA ",
                " Sede Liberia ",
                " localhost ",
                " datos/liberia ",
                " rutas.json ",
                " LIBERIA "
        };

        // Valores esperados despues de ejecutar trim().
        String[] valoresEsperados = {
                "LIBERIA",
                "Sede Liberia",
                "localhost",
                "datos/liberia",
                "rutas.json",
                "LIBERIA"
        };

        // Se realiza una prueba independiente para cada atributo.
        for (int i = 0; i < posiciones.length; i++) {

            iniciarPrueba("Eliminar espacios de " + atributos[i]);

            try {

                ConfiguracionSede configuracion =
                        crearConStringModificado(
                                posiciones[i], valoresIngresados[i]);

                // Obtiene el valor almacenado mediante su getter.
                String valorObtenido =
                        obtenerDato(configuracion, posiciones[i]);

                // Los corchetes permiten observar los espacios.
                System.out.println("Valor ingresado: ["
                        + valoresIngresados[i] + "]");

                System.out.println("Valor esperado: ["
                        + valoresEsperados[i] + "]");

                System.out.println("Valor obtenido: ["
                        + valorObtenido + "]");

                registrarResultado(
                        valoresEsperados[i].equals(valorObtenido));

            } catch (Exception e) {
                System.out.println("Error inesperado: " + e.getMessage());
                registrarResultado(false);
            }
        }
    }

    ////////////////////////////////////////////////////////////

    // GRUPO 6: Verificacion de la conservacion de credenciales.
    private static void probarConservacionCredenciales() {

        System.out.println("\n========================================");
        System.out.println("GRUPO 6: CONSERVACION DE CREDENCIALES");
        System.out.println("========================================");

        // PRUEBA 53: Usuario con espacios.
        iniciarPrueba("Conservar usuario original");

        try {

            String usuarioOriginal = " convitec ";

            ConfiguracionSede configuracion =
                    crearConStringModificado(3, usuarioOriginal);

            System.out.println("Usuario ingresado: ["
                    + usuarioOriginal + "]");

            System.out.println("Usuario obtenido: ["
                    + configuracion.getUsuarioRabbitMQ() + "]");

            System.out.println("Resultado esperado: conservar los espacios.");

            registrarResultado(usuarioOriginal.equals(
                    configuracion.getUsuarioRabbitMQ()));

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }

        // PRUEBA 54: Contrasena con espacios.
        iniciarPrueba("Conservar contrasena original");

        try {

            String contrasenaOriginal = " clavePrueba ";

            ConfiguracionSede configuracion =
                    crearConStringModificado(4, contrasenaOriginal);

            // No se imprime la contrasena en la consola.
            // Solamente se compara el valor original con el almacenado.
            System.out.println("Resultado esperado: contrasena sin cambios.");

            registrarResultado(contrasenaOriginal.equals(
                    configuracion.getContrasenaRabbitMQ()));

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // GRUPO 7: Casos especiales.
    // Estas pruebas permiten identificar las limitaciones
    // de ConfiguracionSede sin modificar su funcionamiento.
    private static void probarCasosEspeciales() {

        System.out.println("\n========================================");
        System.out.println("GRUPO 7: CASOS ESPECIALES");
        System.out.println("========================================");

        // PRUEBA 55: Dos sedes con el mismo codigo.
        probarDatoCompartido(0, "LIBERIA",
                "Dos sedes con el mismo codigo");

        // PRUEBA 56: Dos sedes con el mismo nombre.
        probarDatoCompartido(1, "Sede Liberia",
                "Dos sedes con el mismo nombre");

        // PRUEBA 57: Dos sedes con la misma carpeta.
        probarDatoCompartido(5, "datos/liberia",
                "Dos sedes con la misma carpeta de almacenamiento");

        // PRUEBA 58: Dos sedes con el mismo puerto web.
        iniciarPrueba("Dos sedes con el mismo puerto web");

        try {

            ConfiguracionSede sede1 = crearConfiguracionValida();

            ConfiguracionSede sede2 = new ConfiguracionSede(
                    "ALAJUELA", "Sede Alajuela", "localhost",
                    5672, "convitec", "clavePrueba", 8080,
                    "datos/alajuela", "src/main/resources/rutas.json",
                    "ALAJUELA");

            System.out.println("Puerto sede 1: " + sede1.getPuertoWeb());
            System.out.println("Puerto sede 2: " + sede2.getPuertoWeb());

            System.out.println("Resultado esperado: ambas aceptadas.");

            registrarResultado(
                    sede1.getPuertoWeb() == 8080
                            && sede2.getPuertoWeb() == 8080
                            && !sede1.getCodigoSede().equals(sede2.getCodigoSede()));

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }

        // PRUEBA 59: Dos sedes con el mismo servidor RabbitMQ.
        probarDatoCompartido(2, "localhost",
                "Dos sedes con el mismo servidor RabbitMQ");

        // PRUEBA 60: Codigo reservado por GestorMensajeria.
        probarValorEspecial(0, "TODAS",
                "Codigo reservado TODAS");

        // PRUEBA 61: Ruta de almacenamiento de prueba.
        probarValorEspecial(5, "datos/carpeta_inexistente_prueba",
                "Ruta de almacenamiento inexistente");

        // PRUEBA 62: Ruta de archivo JSON de prueba.
        probarValorEspecial(6, "archivo_inexistente_prueba.json",
                "Archivo JSON inexistente");

        // PRUEBA 63: Vertice que no se espera encontrar en el grafo.
        probarValorEspecial(7, "VERTICE_INEXISTENTE_PRUEBA",
                "Vertice inexistente");

        // PRUEBA 64: Host reservado para nombres no validos.
        probarValorEspecial(2, "servidor.invalid",
                "Host RabbitMQ inexistente");

        // PRUEBA 65: Credenciales de prueba no verificadas por RabbitMQ.
        iniciarPrueba("Credenciales incorrectas de RabbitMQ");

        try {

            ConfiguracionSede configuracion = new ConfiguracionSede(
                    "LIBERIA", "Sede Liberia", "localhost",
                    5672, "usuarioInexistentePrueba",
                    "contrasenaIncorrectaPrueba", 8080,
                    "datos/liberia", "src/main/resources/rutas.json",
                    "LIBERIA");

            System.out.println("Resultado esperado: configuracion aceptada.");
            System.out.println("No se realiza una conexion con RabbitMQ.");

            registrarResultado(
                    configuracion.getUsuarioRabbitMQ().equals(
                            "usuarioInexistentePrueba")
                            && configuracion.getContrasenaRabbitMQ().equals(
                            "contrasenaIncorrectaPrueba"));

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }

        // PRUEBA 66: Ambos puertos tienen el mismo valor.
        iniciarPrueba("Puerto web y RabbitMQ iguales");

        probarPuertos(5672, 5672, true, "");
    }

    ////////////////////////////////////////////////////////////

    // Metodo auxiliar que comprueba si dos configuraciones
    // pueden almacenar el mismo valor en un atributo.
    private static void probarDatoCompartido(
            int posicion, String valor, String descripcion) {

        iniciarPrueba(descripcion);

        try {

            ConfiguracionSede sede1 = crearConfiguracionValida();

            // La segunda sede comienza con datos diferentes.
            String[] datos = {
                    "ALAJUELA",
                    "Sede Alajuela",
                    "servidor-alajuela",
                    "convitec",
                    "clavePrueba",
                    "datos/alajuela",
                    "src/main/resources/rutas.json",
                    "ALAJUELA"
            };

            // Se modifica solamente el atributo que se desea compartir.
            datos[posicion] = valor;

            ConfiguracionSede sede2 = new ConfiguracionSede(
                    datos[0], datos[1], datos[2], 5672,
                    datos[3], datos[4], 8081,
                    datos[5], datos[6], datos[7]);

            String valorSede1 = obtenerDato(sede1, posicion);
            String valorSede2 = obtenerDato(sede2, posicion);

            System.out.println("Valor sede 1: " + valorSede1);
            System.out.println("Valor sede 2: " + valorSede2);
            System.out.println("Resultado esperado: ambas aceptadas.");

            // Se verifica que los objetos sean diferentes
            // y que ambos conserven el valor compartido.
            registrarResultado(
                    sede1 != sede2
                            && valor.equals(valorSede1)
                            && valor.equals(valorSede2));

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }

    ////////////////////////////////////////////////////////////

    // Metodo auxiliar que comprueba valores especiales
    // cuya validez depende de otras clases del sistema.
    private static void probarValorEspecial(
            int posicion, String valor, String descripcion) {

        iniciarPrueba(descripcion);

        try {

            ConfiguracionSede configuracion =
                    crearConStringModificado(posicion, valor);

            String valorObtenido = obtenerDato(configuracion, posicion);

            System.out.println("Valor ingresado: " + valor);
            System.out.println("Valor obtenido: " + valorObtenido);
            System.out.println("Resultado esperado: aceptado.");

            // Se verifica el comportamiento actual de ConfiguracionSede.
            // No significa que el valor sea valido para todo el sistema.
            registrarResultado(valor.equals(valorObtenido));

        } catch (Exception e) {
            System.out.println("Error inesperado: " + e.getMessage());
            registrarResultado(false);
        }
    }
}

