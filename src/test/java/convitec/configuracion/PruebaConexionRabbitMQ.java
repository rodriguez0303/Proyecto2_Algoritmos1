
package convitec.configuracion;

import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.Channel;

// Comprueba que Java pueda establecer una conexion
// con el servidor RabbitMQ instalado localmente.
public class PruebaConexionRabbitMQ {

    public static void main(String[] args) {

        //*****************************************************
        // OBJETIVO DE LA PRUEBA
        //*****************************************************

        // Verificar que ConviTEC pueda establecer una conexion
        // con el servidor RabbitMQ instalado en la computadora.
        //
        // Condiciones de la prueba:
        // 1. RabbitMQ debe estar ejecutandose.
        // 2. La direccion del servidor es localhost.
        // 3. El puerto de comunicacion es 5672.
        // 4. El usuario de prueba es guest.
        // 5. La contrasena de prueba es guest.
        //
        // Tambien se verifica que:
        // Java pueda comunicarse con RabbitMQ.
        // Las credenciales sean aceptadas.
        // La conexion pueda establecerse correctamente.
        // Se pueda crear un canal de comunicacion.
        // La conexion y el canal puedan cerrarse correctamente.
        //
        // Esta prueba no depende de la interfaz web de RabbitMQ.
        // Tampoco modifica los inventarios ni los pedidos
        // de las sedes de ConviTEC.

        System.out.println("========================================");
        System.out.println("PRUEBA DE CONEXION CON RABBITMQ");
        System.out.println("========================================");

        // Define los datos de conexion.
        String host = "localhost";
        int puerto = 5672;
        String usuario = "guest";
        String contrasena = "guest";

        System.out.println("Servidor: " + host);
        System.out.println("Puerto: " + puerto);
        System.out.println("Usuario: " + usuario);

        // Crea el objeto encargado de configurar la conexion.
        ConnectionFactory factory = new ConnectionFactory();

        // Establece los datos necesarios para conectarse.
        factory.setHost(host);
        factory.setPort(puerto);
        factory.setUsername(usuario);
        factory.setPassword(contrasena);

        // Establece un tiempo maximo de conexion de 5 segundos.
        factory.setConnectionTimeout(5000);

        // Establece un tiempo maximo para la negociacion inicial.
        factory.setHandshakeTimeout(5000);

        // Desactiva la reconexion automatica para esta prueba.
        factory.setAutomaticRecoveryEnabled(false);

        boolean resultado = false;

        try {

            System.out.println("\nIntentando establecer conexion...");

            // Abre la conexion y el canal de comunicacion.
            // Ambos recursos se cierran automaticamente
            // al finalizar este bloque.
            try (
                    Connection conexion = factory.newConnection();
                    Channel canal = conexion.createChannel()
            ) {

                // Verifica que la conexion este abierta.
                boolean conexionActiva = conexion.isOpen();

                // Verifica que el canal este abierto.
                boolean canalActivo = canal.isOpen();

                System.out.println("Conexion establecida: "
                        + conexionActiva);

                System.out.println("Canal de comunicacion activo: "
                        + canalActivo);

                // Comprueba que ambos componentes funcionen.
                resultado = conexionActiva && canalActivo;
            }

            System.out.println("Conexion y canal cerrados correctamente.");

        } catch (Exception e) {

            // Registra cualquier error de conexion o cierre.
            resultado = false;

            System.out.println("\nERROR DETECTADO");

            System.out.println("Tipo de error: "
                    + e.getClass().getSimpleName());

            System.out.println("Mensaje: " + e.getMessage());

            // Muestra los detalles del error para su revision.
            e.printStackTrace(System.out);
        }

        System.out.println("\n========================================");
        System.out.println("RESULTADO FINAL");
        System.out.println("========================================");

        System.out.println("Resultado esperado: conexion y canal activos.");

        if (resultado) {

            System.out.println("Resultado: PRUEBA EXITOSA.");
            System.out.println("Java puede comunicarse con RabbitMQ.");

        } else {

            System.out.println("Resultado: PRUEBA FALLIDA.");
            System.out.println("No se pudo completar la prueba de conexion.");
        }

        System.out.println("\nTotal de pruebas: 1");
        System.out.println("Pruebas exitosas: " + (resultado ? 1 : 0));
        System.out.println("Pruebas fallidas: " + (resultado ? 0 : 1));
    }
}
