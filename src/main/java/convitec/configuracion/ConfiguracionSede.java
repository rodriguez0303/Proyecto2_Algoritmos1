
package convitec.configuracion;

// Clase encargada de almacenar y validar la configuracion de cada sede.
public class ConfiguracionSede {

    // Atributos de identificacion de la sede.
    private final String codigoSede;
    private final String nombreSede;

    // Atributos para la conexion con RabbitMQ.
    private final String hostRabbitMQ;
    private final int puertoRabbitMQ;
    private final String usuarioRabbitMQ;
    private final String contrasenaRabbitMQ;

    // Atributo para la conexion con el servidor web.
    private final int puertoWeb;

    // Atributos para el almacenamiento y la red de distribucion.
    private final String rutaDatos;
    private final String rutaGrafo;
    private final String verticeOrigen;

    // Constructor encargado de recibir y validar los datos de configuracion.
    public ConfiguracionSede(String codigoSede,
                             String nombreSede,
                             String hostRabbitMQ,
                             int puertoRabbitMQ,
                             String usuarioRabbitMQ,
                             String contrasenaRabbitMQ,
                             int puertoWeb,
                             String rutaDatos,
                             String rutaGrafo,
                             String verticeOrigen) {

        // Se verifica que el código de la sede sea correcto.
        if (codigoSede == null || codigoSede.isBlank()) {
            throw new IllegalArgumentException("El código de la sede no puede estar vacío.");
        }

        // Se verifica que el nombre de la sede sea correcto.
        if (nombreSede == null || nombreSede.isBlank()) {
            throw new IllegalArgumentException("El nombre de la sede no puede estar vacío.");
        }

        // Se valida los datos de conexion con RabbitMQ no sea null.
        if (hostRabbitMQ == null || hostRabbitMQ.isBlank()) {
            throw new IllegalArgumentException("La dirección de RabbitMQ no puede estar vacía.");
        }
        // Valida que el puerto de RabbitMQ se encuentre dentro del rango permitido de 1 a 65535.
        if (puertoRabbitMQ < 1 || puertoRabbitMQ > 65535) {
            throw new IllegalArgumentException("El puerto de RabbitMQ no es valido.");
        }

        // Valida que se haya ingresado el nombre de usuario registrado en el servidor RabbitMQ.
        if (usuarioRabbitMQ == null || usuarioRabbitMQ.isBlank()) {
            throw new IllegalArgumentException(
                    "El usuario de RabbitMQ no puede estar vacio.");
        }
        // Se valida que se haya ingresado la contrasena correspondiente
            // al usuario registrado en el servidor RabbitMQ.
        if (contrasenaRabbitMQ == null || contrasenaRabbitMQ.isBlank()) {
            throw new IllegalArgumentException("La contrasena de RabbitMQ no puede estar vacia.");
        }

        // Se valida el puerto del servidor web.
            // Este puerto permite acceder a la aplicacion web de cada sede
                // desde un navegador. Por ejemplo, el puerto 8080.
        if (puertoWeb < 1 || puertoWeb > 65535) {
            throw new IllegalArgumentException("El puerto web no es valido.");
        }

        // Se Validan las rutas de almacenamiento y distribucion.
        if (rutaDatos == null || rutaDatos.isBlank()) {
            throw new IllegalArgumentException("La ruta de almacenamiento no puede estar vacia.");
        }
        // Se valida que se haya ingresado la ruta del archivo JSON
            // que contiene la informacion del grafo de distribución de la sede.
        if (rutaGrafo == null || rutaGrafo.isBlank()) {
            throw new IllegalArgumentException("La ruta del grafo no puede estar vacia.");
        }

        // Valida el punto de origen de la sede no sea null.
        if (verticeOrigen == null || verticeOrigen.isBlank()) {
            throw new IllegalArgumentException(
                    "El vértice de origen no puede estar vacío.");
        }


        // Una vez realizadas las validaciones, se almacenan los valores
            // recibidos por el constructor en los atributos de la clase.

        // Almacena los datos de identificacion de la sede.
        this.codigoSede = codigoSede.trim();
        this.nombreSede = nombreSede.trim();

        // Almacena la direccion del servidor RabbitMQ.
        this.hostRabbitMQ = hostRabbitMQ.trim();

        // Almacena el puerto de conexion con RabbitMQ.
        this.puertoRabbitMQ = puertoRabbitMQ;

        // Almacena las credenciales necesarias para conectarse a RabbitMQ.
        this.usuarioRabbitMQ = usuarioRabbitMQ;
        this.contrasenaRabbitMQ = contrasenaRabbitMQ;

        // Almacena el puerto que utilizara el servidor web de la sede.
        this.puertoWeb = puertoWeb;

        // Almacena la ruta donde se guardaran los archivos locales de la sede.
        this.rutaDatos = rutaDatos.trim();

        // Almacena la ruta del archivo JSON que contiene la red de distribucion.
        this.rutaGrafo = rutaGrafo.trim();

        // Almacena el vertice desde donde se iniciaran las rutas de entrega.
        this.verticeOrigen = verticeOrigen.trim();
    }

    // Retorna el codigo de la sede.
    public String getCodigoSede() {
        return codigoSede;
    }

    // Retorna el nombre de la sede.
    public String getNombreSede() {
        return nombreSede;
    }

    // Retorna la direccion del servidor RabbitMQ.
    public String getHostRabbitMQ() {
        return hostRabbitMQ;
    }

    // Retorna el puerto de conexion con RabbitMQ.
    public int getPuertoRabbitMQ() {
        return puertoRabbitMQ;
    }

    // Retorna el usuario de RabbitMQ.
    public String getUsuarioRabbitMQ() {
        return usuarioRabbitMQ;
    }

    // Retorna la contrasena de RabbitMQ.
    public String getContrasenaRabbitMQ() {
        return contrasenaRabbitMQ;
    }

    // Retorna el puerto del servidor web.
    public int getPuertoWeb() {
        return puertoWeb;
    }

    // Retorna la ruta de almacenamiento de los datos.
    public String getRutaDatos() {
        return rutaDatos;
    }

    // Retorna la ruta del archivo JSON del grafo.
    public String getRutaGrafo() {
        return rutaGrafo;
    }

    // Retorna el punto de origen de la sede.
    public String getVerticeOrigen() {
        return verticeOrigen;
    }
}
