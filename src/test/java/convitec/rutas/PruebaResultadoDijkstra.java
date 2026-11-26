package convitec.rutas;

import convitec.estructuras.ListaEnlazada;
import convitec.modelo.Sede;
import convitec.modelo.Pedido;
import convitec.modelo.DetallePedido;
import convitec.modelo.EstadoPedido;

import java.math.BigDecimal;

// Clase encargada de realizar las pruebas de ResultadoDijkstra
// y verificar su integración con las clases desarrolladas
// por los integrantes del proyecto ConviTEC.

public class PruebaResultadoDijkstra {

    // Contadores de las pruebas realizadas.
    private static int correctas = 0;
    private static int errores = 0;

    public static void main(String[] args) {

        //************************************************************
        // PASO 1: CREACIÓN DE LAS SUCURSALES
        //************************************************************

        encabezado("PASO 1: CREACIÓN DE LAS SUCURSALES");

        // Se utiliza el constructor de la clase Sede
        // para crear las cuatro sucursales de ConviTEC.

        Sede liberia = new Sede("S001", "Liberia");
        Sede alajuela = new Sede("S002", "Alajuela");
        Sede sanJose = new Sede("S003", "San José");
        Sede limon = new Sede("S004", "Limón");

        // Se utiliza getCodigo() y getNombre() de la clase Sede
        // para mostrar la información de las sucursales.

        System.out.println("Sucursal: " + liberia.getCodigo()
                + " - " + liberia.getNombre());

        System.out.println("Sucursal: " + alajuela.getCodigo()
                + " - " + alajuela.getNombre());

        System.out.println("Sucursal: " + sanJose.getCodigo()
                + " - " + sanJose.getNombre());

        System.out.println("Sucursal: " + limon.getCodigo()
                + " - " + limon.getNombre());


        //************************************************************
        // PASO 2: REGISTRO DE LAS SUCURSALES EN EL GRAFO
        //************************************************************

        encabezado("PASO 2: REGISTRO DE LAS SUCURSALES EN EL GRAFO");

        // Se utiliza el constructor de la clase GrafoDistribucion
        // para crear el grafo de distribución.

        GrafoDistribucion grafo = new GrafoDistribucion();

        // Se utiliza getCodigo() de la clase Sede
        // para obtener el código de cada sucursal.

        // Se utiliza agregarVertice() de GrafoDistribucion
        // para registrar las sucursales dentro del grafo.

        grafo.agregarVertice(liberia.getCodigo());
        grafo.agregarVertice(alajuela.getCodigo());
        grafo.agregarVertice(sanJose.getCodigo());
        grafo.agregarVertice(limon.getCodigo());

        // Se utiliza obtenerCantidadVertices() de GrafoDistribucion
        // para consultar la cantidad de sucursales registradas.

        int cantidadVertices = grafo.obtenerCantidadVertices();

        System.out.println("Cantidad esperada de sucursales: 4");
        System.out.println("Cantidad registrada: " + cantidadVertices);

        // Se utiliza verificar() de PruebaResultadoDijkstra
        // para comprobar el resultado de la prueba.

        verificar("Registro de las cuatro sucursales",
                cantidadVertices == 4);


        //************************************************************
        // PASO 3: REGISTRO DE LAS CONEXIONES
        //************************************************************

        encabezado("PASO 3: REGISTRO DE LAS CONEXIONES");

        // Se utiliza getCodigo() de la clase Sede
        // para obtener el código de cada sucursal.

        // Se utiliza buscarIndiceVertice() de GrafoDistribucion
        // para obtener la posición de cada sucursal en el grafo.

        int origen = grafo.buscarIndiceVertice(liberia.getCodigo());

        int intermedio = grafo.buscarIndiceVertice(alajuela.getCodigo());

        int destino = grafo.buscarIndiceVertice(sanJose.getCodigo());

        int indiceLimon = grafo.buscarIndiceVertice(limon.getCodigo());

        // Se utiliza agregarConexion() de GrafoDistribucion
        // para registrar los tiempos de traslado.

        grafo.agregarConexion(origen, intermedio, 180);
        grafo.agregarConexion(intermedio, destino, 30);
        grafo.agregarConexion(destino, indiceLimon, 150);

        // Se utiliza obtenerTiempo() de GrafoDistribucion
        // para consultar los tiempos registrados.

        int tiempoLiberiaAlajuela =
                grafo.obtenerTiempo(origen, intermedio);

        int tiempoAlajuelaSanJose =
                grafo.obtenerTiempo(intermedio, destino);

        int tiempoSanJoseLimon =
                grafo.obtenerTiempo(destino, indiceLimon);

        System.out.println("Liberia - Alajuela");
        System.out.println("Tiempo esperado: 180 minutos");
        System.out.println("Tiempo registrado: "
                + tiempoLiberiaAlajuela + " minutos");

        verificar("Conexión Liberia - Alajuela",
                tiempoLiberiaAlajuela == 180);


        System.out.println("\nAlajuela - San José");
        System.out.println("Tiempo esperado: 30 minutos");
        System.out.println("Tiempo registrado: "
                + tiempoAlajuelaSanJose + " minutos");

        verificar("Conexión Alajuela - San José",
                tiempoAlajuelaSanJose == 30);


        System.out.println("\nSan José - Limón");
        System.out.println("Tiempo esperado: 150 minutos");
        System.out.println("Tiempo registrado: "
                + tiempoSanJoseLimon + " minutos");

        verificar("Conexión San José - Limón",
                tiempoSanJoseLimon == 150);


        //************************************************************
        // PASO 4: CREACIÓN DEL PEDIDO
        //************************************************************

        encabezado("PASO 4: CREACIÓN DEL PEDIDO");

        // Se utiliza el constructor de la clase Pedido
        // para crear un pedido con destino a San José.

        // Se utiliza getCodigo() de la clase Sede
        // para obtener el código del destino.

        Pedido pedido = new Pedido("PED001", sanJose.getCodigo());

        // Se utiliza getId(), getDestino() y getEstado()
        // de la clase Pedido para consultar sus datos.

        System.out.println("Código del pedido: " + pedido.getId());

        System.out.println("Destino esperado: S003");

        System.out.println("Destino registrado: "
                + pedido.getDestino());

        System.out.println("Estado esperado: PENDIENTE");

        System.out.println("Estado registrado: "
                + pedido.getEstado());

        verificar("Registro del destino del pedido",
                pedido.getDestino().equals("S003"));

        verificar("Estado inicial del pedido",
                pedido.getEstado() == EstadoPedido.PENDIENTE);


        //************************************************************
        // PASO 5: REGISTRO DEL PRODUCTO SOLICITADO
        //************************************************************

        encabezado("PASO 5: REGISTRO DEL PRODUCTO SOLICITADO");

        // Se utiliza el constructor de DetallePedido
        // para registrar 10 unidades del producto P001.

        DetallePedido detalle = new DetallePedido(
                "P001", 10, new BigDecimal("1500"));

        // Se utiliza agregarDetalle() de la clase Pedido
        // para agregar el producto solicitado.

        pedido.agregarDetalle(detalle);

        // Se utiliza getDetalle() de la clase Pedido
        // para recuperar el producto registrado.

        DetallePedido productoRegistrado = pedido.getDetalle(0);

        // Se utilizan los métodos getCodigoProducto(),
        // getCantidad() y getPrecioUnitario() de DetallePedido
        // para consultar la información del producto.

        System.out.println("Producto esperado: P001");

        System.out.println("Producto registrado: "
                + productoRegistrado.getCodigoProducto());

        verificar("Código del producto solicitado",
                productoRegistrado.getCodigoProducto().equals("P001"));


        System.out.println("\nCantidad esperada: 10 unidades");

        System.out.println("Cantidad registrada: "
                + productoRegistrado.getCantidad() + " unidades");

        verificar("Cantidad del producto solicitado",
                productoRegistrado.getCantidad() == 10);


        System.out.println("\nPrecio unitario: CRC "
                + productoRegistrado.getPrecioUnitario());

        // Se utiliza getTotal() de la clase Pedido
        // para consultar el monto total del pedido.

        BigDecimal totalPedido = pedido.getTotal();

        System.out.println("Monto esperado: CRC 15000");
        System.out.println("Monto registrado: CRC " + totalPedido);

        // Se utiliza compareTo() de la clase BigDecimal
        // para comparar los montos del pedido.

        verificar("Monto total del pedido",
                totalPedido.compareTo(new BigDecimal("15000")) == 0);


        //************************************************************
        // PASO 6: CONSULTA DEL DESTINO DEL PEDIDO
        //************************************************************

        encabezado("PASO 6: CONSULTA DEL DESTINO DEL PEDIDO");

        // Se utiliza getDestino() de la clase Pedido
        // para obtener el destino solicitado por el cliente.

        String destinoPedido = pedido.getDestino();

        // Se utiliza buscarIndiceVertice() de GrafoDistribucion
        // para localizar el destino dentro del grafo.

        int indiceDestino = grafo.buscarIndiceVertice(destinoPedido);

        System.out.println("Destino solicitado: " + destinoPedido);
        System.out.println("Índice esperado en el grafo: 2");
        System.out.println("Índice encontrado: " + indiceDestino);

        verificar("Localización del destino del pedido en el grafo",
                indiceDestino == 2);


        //************************************************************
        // PASO 7: CONSTRUCCIÓN DE LA RUTA
        //************************************************************

        encabezado("PASO 7: CONSTRUCCIÓN DE LA RUTA");

        // Se utiliza el constructor de ListaEnlazada
        // para almacenar los códigos de los vértices del camino.

        ListaEnlazada<String> camino = new ListaEnlazada<>();

        // Se utiliza obtenerCodigoVertice() de GrafoDistribucion
        // para recuperar el código de cada vértice.

        // Se utiliza agregar() de ListaEnlazada
        // para registrar los vértices del recorrido.

        camino.agregar(grafo.obtenerCodigoVertice(origen));
        camino.agregar(grafo.obtenerCodigoVertice(intermedio));
        camino.agregar(grafo.obtenerCodigoVertice(indiceDestino));

        // Se utiliza getNombre() y getCodigo() de la clase Sede
        // para mostrar las sucursales del recorrido.

        System.out.println("Sucursal de origen: "
                + liberia.getNombre() + " - " + liberia.getCodigo());

        System.out.println("Sucursal intermedia: "
                + alajuela.getNombre() + " - " + alajuela.getCodigo());

        System.out.println("Sucursal de destino: "
                + sanJose.getNombre() + " - " + sanJose.getCodigo());

        // Se utiliza obtenerTiempo() de GrafoDistribucion
        // para consultar los tiempos de traslado.

        int primerTiempo =
                grafo.obtenerTiempo(origen, intermedio);

        int segundoTiempo =
                grafo.obtenerTiempo(intermedio, indiceDestino);

        int tiempoTotal = primerTiempo + segundoTiempo;

        System.out.println("\nTiempo Liberia - Alajuela: "
                + primerTiempo + " minutos");

        System.out.println("Tiempo Alajuela - San José: "
                + segundoTiempo + " minutos");

        System.out.println("Tiempo total esperado: 210 minutos");

        System.out.println("Tiempo total obtenido: "
                + tiempoTotal + " minutos");

        verificar("Tiempo total del recorrido",
                tiempoTotal == 210);


        //************************************************************
        // PASO 8: REGISTRO DEL RESULTADO
        //************************************************************

        encabezado("PASO 8: REGISTRO DEL RESULTADO");

        // Se utiliza el constructor de ResultadoDijkstra
        // para almacenar el tiempo de traslado, el camino
        // y si el destino es alcanzable.

        ResultadoDijkstra resultado = new ResultadoDijkstra(
                tiempoTotal, camino, true);

        // Se utiliza getDistancia() de ResultadoDijkstra
        // para consultar el tiempo almacenado.

        System.out.println("Tiempo esperado: 210 minutos");

        System.out.println("Tiempo almacenado: "
                + resultado.getDistancia() + " minutos");

        verificar("Almacenamiento del tiempo de traslado",
                resultado.getDistancia() == 210);


        // Se utiliza esAlcanzable() de ResultadoDijkstra
        // para consultar si el destino es alcanzable.

        System.out.println("\nDestino alcanzable esperado: true");

        System.out.println("Destino alcanzable registrado: "
                + resultado.esAlcanzable());

        verificar("Almacenamiento del estado alcanzable",
                resultado.esAlcanzable());


        //************************************************************
        // PASO 9: VALIDACIÓN DE LA RUTA ALMACENADA
        //************************************************************

        encabezado("PASO 9: VALIDACIÓN DE LA RUTA ALMACENADA");

        // Se utiliza getCamino() de ResultadoDijkstra
        // para recuperar la lista de vértices del recorrido.

        ListaEnlazada<String> ruta = resultado.getCamino();

        // Se utiliza tamaño() de ListaEnlazada
        // para consultar la cantidad de vértices.

        System.out.println("Cantidad esperada de vértices: 3");

        System.out.println("Cantidad registrada: " + ruta.tamaño());

        verificar("Cantidad de vértices del recorrido",
                ruta.tamaño() == 3);

        // Se utiliza tamaño() y obtener() de ListaEnlazada
        // para mostrar los códigos de la ruta almacenada.

        System.out.println("\nRuta esperada: S001 -> S002 -> S003");

        System.out.print("Ruta registrada: ");

        for (int i = 0; i < ruta.tamaño(); i++) {

            System.out.print(ruta.obtener(i));

            if (i < ruta.tamaño() - 1) {

                System.out.print(" -> ");
            }
        }

        System.out.println();

        // Se utiliza obtener() de ListaEnlazada
        // para verificar el orden de los vértices.

        verificar("Orden de los vértices del recorrido",
                ruta.tamaño() == 3
                        && ruta.obtener(0).equals("S001")
                        && ruta.obtener(1).equals("S002")
                        && ruta.obtener(2).equals("S003"));


        //************************************************************
        // PASO 10: VALIDACIÓN DE LA INTEGRACIÓN
        //************************************************************

        encabezado("PASO 10: VALIDACIÓN DE LA INTEGRACIÓN");

        // Se utiliza estaVacia(), obtener() y tamaño()
        // de ListaEnlazada para consultar el origen
        // y el destino de la ruta almacenada.

        if (!ruta.estaVacia()) {

            String origenRuta = ruta.obtener(0);

            String destinoRuta = ruta.obtener(ruta.tamaño() - 1);

            // Se utiliza getCodigo() de la clase Sede
            // para comparar el origen de la ruta.

            System.out.println("Código de la sucursal de origen: "
                    + liberia.getCodigo());

            System.out.println("Origen registrado en la ruta: "
                    + origenRuta);

            verificar("Coincidencia del origen de la ruta",
                    origenRuta.equals(liberia.getCodigo()));


            // Se utiliza getDestino() de la clase Pedido
            // para comparar el destino del pedido con la ruta.

            System.out.println("\nDestino solicitado en el pedido: "
                    + pedido.getDestino());

            System.out.println("Destino registrado en la ruta: "
                    + destinoRuta);

            verificar("Coincidencia del destino del pedido y la ruta",
                    destinoRuta.equals(pedido.getDestino()));

        } else {

            verificar("Coincidencia del origen de la ruta", false);

            verificar("Coincidencia del destino del pedido y la ruta",
                    false);
        }

        // Se utiliza getEstado() de la clase Pedido
        // para verificar que registrar una ruta no modifica
        // el estado original del pedido.

        System.out.println("\nEstado esperado del pedido: PENDIENTE");

        System.out.println("Estado actual del pedido: "
                + pedido.getEstado());

        verificar("El estado del pedido permanece sin cambios",
                pedido.getEstado() == EstadoPedido.PENDIENTE);


        //************************************************************
        // RESUMEN DE LAS PRUEBAS
        //************************************************************

        encabezado("RESUMEN FINAL DE LAS PRUEBAS");

        System.out.println("Total de pruebas realizadas: "
                + (correctas + errores));

        System.out.println("Pruebas correctas: " + correctas);

        System.out.println("Pruebas incorrectas: " + errores);

        if (errores == 0) {

            System.out.println("\nRESULTADO FINAL:");

            System.out.println(
                    "Todas las pruebas de integración fueron correctas.");

        } else {

            System.out.println("\nRESULTADO FINAL:");

            System.out.println(
                    "Se encontraron errores durante las pruebas.");
        }
    }


    //************************************************************
    // MÉTODO PARA MOSTRAR LOS ENCABEZADOS
    //************************************************************

    // Permite separar visualmente cada paso de las pruebas.

    private static void encabezado(String titulo) {

        System.out.println("\n========================================");

        System.out.println(titulo);

        System.out.println("========================================");
    }


    //************************************************************
    // MÉTODO PARA VERIFICAR LOS RESULTADOS
    //************************************************************

    // Recibe la descripción de la prueba y su resultado.
    // Incrementa el contador de pruebas correctas o incorrectas.

    private static void verificar(String descripcion,
                                  boolean resultado) {

        System.out.println("PRUEBA: " + descripcion);

        if (resultado) {

            correctas++;

            System.out.println("Resultado: CORRECTO");

        } else {

            errores++;

            System.out.println("Resultado: INCORRECTO");
        }
    }
}