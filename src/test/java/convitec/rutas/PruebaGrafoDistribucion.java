
package convitec.rutas;

import convitec.estructuras.ListaEnlazada;
import convitec.modelo.Sede;
import convitec.inventario.Inventario;
import convitec.inventario.ExistenciaProducto;

// Clase encargada de realizar las pruebas funcionales
// y de integración de la clase GrafoDistribucion.
//
// Valida la integración con las clases:
// ListaEnlazada, Sede, Inventario y ExistenciaProducto.

public class PruebaGrafoDistribucion {

    // Contadores de los resultados de las pruebas.
    private static int correctas = 0;
    private static int errores = 0;

    public static void main(String[] args) {

        System.out.println("======================================");
        System.out.println(" PRUEBAS DEL GRAFO DE DISTRIBUCION");
        System.out.println("======================================");

        // Se utiliza el constructor de GrafoDistribucion
        // para crear un grafo vacío.
        GrafoDistribucion grafo = new GrafoDistribucion();


        //************************************************************
        // PASO 1: VALIDAR EL GRAFO VACIO
        //************************************************************

        encabezado("PASO 1: VALIDAR EL GRAFO VACIO");

        // Se utiliza GrafoDistribucion.obtenerCantidadVertices().
        verificar("Cantidad inicial de vertices igual a 0",
                grafo.obtenerCantidadVertices() == 0);

        // Se utiliza GrafoDistribucion.buscarIndiceVertice().
        verificar("Buscar un vertice en un grafo vacio",
                grafo.buscarIndiceVertice("S001") == -1);


        //************************************************************
        // PASO 2: CREAR LAS CUATRO SEDES
        //************************************************************

        encabezado("PASO 2: CREAR LAS CUATRO SEDES");

        // Se utiliza el constructor de la clase Sede.
        Sede liberia = new Sede("S001", "Liberia");
        Sede alajuela = new Sede("S002", "Alajuela");
        Sede sanJose = new Sede("S003", "San Jose");
        Sede limon = new Sede("S004", "Limon");

        // Se crea un arreglo con los objetos de tipo Sede.
        Sede[] sedes = {liberia, alajuela, sanJose, limon};

        for (int i = 0; i < sedes.length; i++) {

            // Se utiliza Sede.getCodigo() para obtener
            // el código de la sede.
            String codigo = sedes[i].getCodigo();

            // Se utiliza GrafoDistribucion.agregarVertice()
            // para registrar el código dentro del grafo.
            grafo.agregarVertice(codigo);

            // Se utiliza Sede.getNombre().
            System.out.println("Sede: " + sedes[i].getNombre());
            System.out.println("Codigo: " + codigo);

            // Se utiliza GrafoDistribucion.buscarIndiceVertice().
            verificar("Posicion correcta de la sede",
                    grafo.buscarIndiceVertice(codigo) == i);

            // Se utiliza GrafoDistribucion.obtenerCodigoVertice().
            verificar("Codigo recuperado correctamente",
                    codigo.equals(grafo.obtenerCodigoVertice(i)));
        }

        // Se utiliza GrafoDistribucion.obtenerCantidadVertices().
        verificar("Las cuatro sedes fueron registradas",
                grafo.obtenerCantidadVertices() == 4);


        //************************************************************
        // PASO 3: REGISTRAR CONEXIONES ENTRE SEDES
        //************************************************************

        encabezado("PASO 3: REGISTRAR CONEXIONES ENTRE SEDES");

        // Se utilizan Sede.getCodigo() y
        // GrafoDistribucion.buscarIndiceVertice()
        // para recuperar las posiciones de las sedes.
        int indiceLiberia =
                grafo.buscarIndiceVertice(liberia.getCodigo());

        int indiceAlajuela =
                grafo.buscarIndiceVertice(alajuela.getCodigo());

        int indiceSanJose =
                grafo.buscarIndiceVertice(sanJose.getCodigo());

        int indiceLimon =
                grafo.buscarIndiceVertice(limon.getCodigo());

        // Se utiliza GrafoDistribucion.agregarConexion().
        // Los tiempos de traslado se expresan en minutos.
        grafo.agregarConexion(indiceLiberia, indiceAlajuela, 180);
        grafo.agregarConexion(indiceAlajuela, indiceSanJose, 30);
        grafo.agregarConexion(indiceSanJose, indiceLimon, 150);

        // Se utiliza GrafoDistribucion.obtenerTiempo().
        verificar("Liberia - Alajuela: 180 minutos",
                grafo.obtenerTiempo(indiceLiberia, indiceAlajuela)
                        == 180);

        verificar("Alajuela - San Jose: 30 minutos",
                grafo.obtenerTiempo(indiceAlajuela, indiceSanJose)
                        == 30);

        verificar("San Jose - Limon: 150 minutos",
                grafo.obtenerTiempo(indiceSanJose, indiceLimon)
                        == 150);


        //************************************************************
        // PASO 4: VALIDAR EL GRAFO NO DIRIGIDO
        //************************************************************

        encabezado("PASO 4: VALIDAR EL GRAFO NO DIRIGIDO");

        // Se utiliza GrafoDistribucion.obtenerTiempo()
        // para consultar las conexiones en sentido contrario.
        verificar("Alajuela - Liberia: 180 minutos",
                grafo.obtenerTiempo(indiceAlajuela, indiceLiberia)
                        == 180);

        verificar("San Jose - Alajuela: 30 minutos",
                grafo.obtenerTiempo(indiceSanJose, indiceAlajuela)
                        == 30);

        verificar("Limon - San Jose: 150 minutos",
                grafo.obtenerTiempo(indiceLimon, indiceSanJose)
                        == 150);


        //************************************************************
        // PASO 5: REGISTRAR DESTINOS ADICIONALES
        //************************************************************

        encabezado("PASO 5: REGISTRAR DESTINOS ADICIONALES");

        // Se utiliza GrafoDistribucion.agregarVertice().
        grafo.agregarVertice("D001");
        grafo.agregarVertice("D002");
        grafo.agregarVertice("D003");
        grafo.agregarVertice("D004");

        // Se utiliza GrafoDistribucion.obtenerCantidadVertices().
        verificar("Cuatro sedes y cuatro destinos registrados",
                grafo.obtenerCantidadVertices() == 8);

        // Se utiliza GrafoDistribucion.buscarIndiceVertice().
        int destino1 = grafo.buscarIndiceVertice("D001");
        int destino2 = grafo.buscarIndiceVertice("D002");
        int destino3 = grafo.buscarIndiceVertice("D003");
        int destino4 = grafo.buscarIndiceVertice("D004");

        verificar("Posicion del destino D001", destino1 == 4);
        verificar("Posicion del destino D002", destino2 == 5);
        verificar("Posicion del destino D003", destino3 == 6);
        verificar("Posicion del destino D004", destino4 == 7);

        // Se utiliza GrafoDistribucion.agregarConexion().
        grafo.agregarConexion(indiceLiberia, destino1, 20);
        grafo.agregarConexion(indiceAlajuela, destino2, 15);
        grafo.agregarConexion(indiceSanJose, destino3, 25);

        // El destino D004 se deja sin conexiones
        // para realizar las pruebas de vértices aislados.

        // Se utiliza GrafoDistribucion.obtenerTiempo().
        verificar("Liberia - D001: 20 minutos",
                grafo.obtenerTiempo(indiceLiberia, destino1) == 20);

        verificar("Alajuela - D002: 15 minutos",
                grafo.obtenerTiempo(indiceAlajuela, destino2) == 15);

        verificar("San Jose - D003: 25 minutos",
                grafo.obtenerTiempo(indiceSanJose, destino3) == 25);


        //************************************************************
        // PASO 6: VALIDAR LA AMPLIACION DE LA MATRIZ
        //************************************************************

        encabezado("PASO 6: VALIDAR LA AMPLIACION DE LA MATRIZ");

        // Se utiliza GrafoDistribucion.obtenerTiempo()
        // para verificar que las conexiones anteriores
        // no se perdieron al agregar nuevos destinos.
        verificar("Se conserva Liberia - Alajuela",
                grafo.obtenerTiempo(indiceLiberia, indiceAlajuela)
                        == 180);

        verificar("Se conserva Alajuela - San Jose",
                grafo.obtenerTiempo(indiceAlajuela, indiceSanJose)
                        == 30);

        verificar("Se conserva San Jose - Limon",
                grafo.obtenerTiempo(indiceSanJose, indiceLimon)
                        == 150);

        verificar("Se conserva Limon - San Jose",
                grafo.obtenerTiempo(indiceLimon, indiceSanJose)
                        == 150);


        //************************************************************
        // PASO 7: VALIDAR CONEXIONES DIRECTAS
        //************************************************************

        encabezado("PASO 7: VALIDAR CONEXIONES DIRECTAS");

        // Se utiliza GrafoDistribucion.esAlcanzable().
        verificar("Liberia tiene conexion directa con Alajuela",
                grafo.esAlcanzable(indiceLiberia, indiceAlajuela));

        verificar("Alajuela tiene conexion directa con San Jose",
                grafo.esAlcanzable(indiceAlajuela, indiceSanJose));

        // Liberia puede llegar a San José pasando por Alajuela,
        // pero no tiene una conexión directa.
        verificar("Liberia no tiene conexion directa con San Jose",
                !grafo.esAlcanzable(indiceLiberia, indiceSanJose));

        verificar("D004 no tiene conexion directa con Liberia",
                !grafo.esAlcanzable(destino4, indiceLiberia));

        // Se utiliza GrafoDistribucion.obtenerTiempo().
        verificar("Conexion inexistente devuelve 0",
                grafo.obtenerTiempo(indiceLiberia, indiceSanJose)
                        == 0);


        //************************************************************
        // PASO 8: INTEGRACION CON LISTAENLAZADA
        //************************************************************

        encabezado("PASO 8: INTEGRACION CON LISTAENLAZADA");

        // Se utiliza GrafoDistribucion.obtenerVecinos()
        // para recuperar una lista de los vértices vecinos.
        ListaEnlazada<Integer> vecinos =
                grafo.obtenerVecinos(indiceAlajuela);

        // Se utiliza ListaEnlazada.tamaño().
        verificar("Alajuela tiene tres vecinos",
                vecinos.tamaño() == 3);

        // Se utilizan ListaEnlazada.tamaño(),
        // ListaEnlazada.obtener() y
        // GrafoDistribucion.obtenerCodigoVertice()
        // para consultar los códigos de los vecinos.
        for (int i = 0; i < vecinos.tamaño(); i++) {

            int indiceVecino = vecinos.obtener(i);

            String codigoVecino =
                    grafo.obtenerCodigoVertice(indiceVecino);

            System.out.println("Vecino: " + codigoVecino);

            // Se utiliza GrafoDistribucion.esAlcanzable().
            verificar("El vecino tiene una conexion directa",
                    grafo.esAlcanzable(indiceAlajuela, indiceVecino));
        }

        // Se utiliza ListaEnlazada.obtener()
        // para validar las posiciones de los vecinos.
        if (vecinos.tamaño() == 3) {

            verificar("Primer vecino: Liberia",
                    vecinos.obtener(0) == indiceLiberia);

            verificar("Segundo vecino: San Jose",
                    vecinos.obtener(1) == indiceSanJose);

            verificar("Tercer vecino: D002",
                    vecinos.obtener(2) == destino2);
        }

        // Se utiliza GrafoDistribucion.obtenerVecinos()
        // para consultar los vecinos del destino aislado.
        ListaEnlazada<Integer> vecinosAislados =
                grafo.obtenerVecinos(destino4);

        // Se utiliza ListaEnlazada.estaVacia().
        verificar("El destino D004 no tiene vecinos",
                vecinosAislados.estaVacia());

        // Se utiliza ListaEnlazada.agregar()
        // para modificar únicamente la lista devuelta.
        vecinos.agregar(destino4);

        // Se verifica que modificar la lista de vecinos
        // no modifica las conexiones del grafo.
        verificar("Modificar la lista no altera el grafo",
                !grafo.esAlcanzable(indiceAlajuela, destino4));

        verificar("El grafo conserva sus tres vecinos",
                grafo.obtenerVecinos(indiceAlajuela).tamaño() == 3);


        //************************************************************
        // PASO 9: INTEGRACION CON INVENTARIO Y EXISTENCIAS
        //************************************************************

        encabezado("PASO 9: INTEGRACION CON INVENTARIO");

        for (int i = 0; i < sedes.length; i++) {

            // Se utiliza Sede.getInventario()
            // para recuperar el inventario de cada sede.
            Inventario inventario = sedes[i].getInventario();

            // Se utiliza el constructor de ExistenciaProducto
            // para crear un producto con 100 unidades.
            ExistenciaProducto producto =
                    new ExistenciaProducto("P001", 100);

            // Se utiliza Inventario.registrarProducto().
            verificar("Registrar P001 en " + sedes[i].getNombre(),
                    inventario.registrarProducto(producto));

            // Se utiliza Inventario.consultarDisponibles().
            verificar("Cantidad disponible igual a 100",
                    inventario.consultarDisponibles("P001") == 100);
        }

        // Se utiliza Sede.getInventario().
        Inventario inventarioLiberia = liberia.getInventario();

        // Se utiliza Inventario.reservarProducto().
        verificar("Reservar 10 unidades en Liberia",
                inventarioLiberia.reservarProducto("P001", 10));

        // Se utiliza Inventario.consultarDisponibles().
        verificar("Liberia conserva 90 unidades disponibles",
                inventarioLiberia.consultarDisponibles("P001") == 90);

        // Se utiliza Inventario.consultarCantidadReservada().
        verificar("Liberia tiene 10 unidades reservadas",
                inventarioLiberia.consultarCantidadReservada("P001")
                        == 10);

        // Se verifica que la reserva realizada en Liberia
        // no modifique el inventario de las otras sedes.
        for (int i = 1; i < sedes.length; i++) {

            // Se utilizan Sede.getInventario() e
            // Inventario.consultarDisponibles().
            verificar("Inventario independiente de "
                            + sedes[i].getNombre(),
                    sedes[i].getInventario()
                            .consultarDisponibles("P001") == 100);
        }

        // Se utiliza GrafoDistribucion.obtenerTiempo()
        // para comprobar que las operaciones del inventario
        // no modifican las conexiones del grafo.
        verificar("La reserva no modifica el tiempo de traslado",
                grafo.obtenerTiempo(indiceLiberia, destino1) == 20);


        //************************************************************
        // PASO 10: SIMULAR UNA SOLICITUD DE DISTRIBUCION
        //************************************************************

        encabezado("PASO 10: SIMULAR SOLICITUD DE DISTRIBUCION");

        String codigoOrigen = liberia.getCodigo();
        String codigoDestino = "D001";
        String codigoProducto = "P001";
        int cantidadSolicitada = 10;

        // Se utiliza GrafoDistribucion.buscarIndiceVertice().
        int origen = grafo.buscarIndiceVertice(codigoOrigen);
        int destino = grafo.buscarIndiceVertice(codigoDestino);

        System.out.println("Origen: " + codigoOrigen);
        System.out.println("Destino: " + codigoDestino);
        System.out.println("Producto: " + codigoProducto);
        System.out.println("Cantidad solicitada: " + cantidadSolicitada);

        verificar("El origen existe en el grafo", origen != -1);

        verificar("El destino existe en el grafo", destino != -1);

        // Se utiliza Inventario.consultarCantidadReservada().
        verificar("El producto tiene las unidades reservadas",
                inventarioLiberia.consultarCantidadReservada(
                        codigoProducto) == cantidadSolicitada);

        // Se utiliza GrafoDistribucion.esAlcanzable().
        verificar("Existe una conexion directa al destino",
                grafo.esAlcanzable(origen, destino));

        // Se utiliza GrafoDistribucion.obtenerTiempo().
        int tiempoTraslado = grafo.obtenerTiempo(origen, destino);

        System.out.println("Tiempo de traslado: "
                + tiempoTraslado + " minutos");

        verificar("Tiempo de traslado esperado",
                tiempoTraslado == 20);

        // No se realiza una venta ni se confirma una entrega.
        // Únicamente se valida la compatibilidad entre las clases.


        //************************************************************
        // PASO 11: VALIDAR CODIGOS INEXISTENTES
        //************************************************************

        encabezado("PASO 11: VALIDAR CODIGOS INEXISTENTES");

        // Se utiliza GrafoDistribucion.buscarIndiceVertice().
        verificar("Buscar codigo inexistente",
                grafo.buscarIndiceVertice("D999") == -1);

        verificar("Buscar codigo null",
                grafo.buscarIndiceVertice(null) == -1);

        verificar("Buscar codigo vacio",
                grafo.buscarIndiceVertice("") == -1);

        verificar("Buscar codigo con espacios",
                grafo.buscarIndiceVertice("   ") == -1);


        //************************************************************
        // PASO 12: VALIDAR VERTICES INCORRECTOS
        //************************************************************

        encabezado("PASO 12: VALIDAR VERTICES INCORRECTOS");

        // Se utiliza GrafoDistribucion.agregarVertice().
        try {
            grafo.agregarVertice(null);
            verificar("Rechazar vertice null", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar vertice null", true);
        }

        try {
            grafo.agregarVertice("");
            verificar("Rechazar vertice vacio", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar vertice vacio", true);
        }

        try {
            grafo.agregarVertice("   ");
            verificar("Rechazar vertice con espacios", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar vertice con espacios", true);
        }

        try {
            grafo.agregarVertice("S001");
            verificar("Rechazar sede duplicada", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar sede duplicada", true);
        }

        try {
            grafo.agregarVertice("D001");
            verificar("Rechazar destino duplicado", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar destino duplicado", true);
        }

        verificar("Se conservan los ocho vertices originales",
                grafo.obtenerCantidadVertices() == 8);


        //************************************************************
        // PASO 13: VALIDAR CONEXIONES INCORRECTAS
        //************************************************************

        encabezado("PASO 13: VALIDAR CONEXIONES INCORRECTAS");

        // Se utiliza GrafoDistribucion.agregarConexion().
        try {
            grafo.agregarConexion(-1, 1, 20);
            verificar("Rechazar origen negativo", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar origen negativo", true);
        }

        try {
            grafo.agregarConexion(0, 8, 20);
            verificar("Rechazar destino inexistente", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar destino inexistente", true);
        }

        try {
            grafo.agregarConexion(0, 0, 20);
            verificar("Rechazar conexion consigo mismo", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar conexion consigo mismo", true);
        }

        try {
            grafo.agregarConexion(0, 1, 0);
            verificar("Rechazar tiempo igual a cero", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar tiempo igual a cero", true);
        }

        try {
            grafo.agregarConexion(0, 1, -20);
            verificar("Rechazar tiempo negativo", false);

        } catch (IllegalArgumentException e) {
            verificar("Rechazar tiempo negativo", true);
        }

        // Se comprueba que las operaciones rechazadas
        // no modificaron una conexión válida.
        verificar("La conexion original conserva sus 180 minutos",
                grafo.obtenerTiempo(0, 1) == 180);

        verificar("La conexion inversa conserva sus 180 minutos",
                grafo.obtenerTiempo(1, 0) == 180);


        //************************************************************
        // PASO 14: VALIDAR CONSULTAS INCORRECTAS
        //************************************************************

        encabezado("PASO 14: VALIDAR CONSULTAS INCORRECTAS");

        // Se utiliza GrafoDistribucion.obtenerTiempo().
        try {
            grafo.obtenerTiempo(-1, 1);
            verificar("Consultar tiempo con origen invalido", false);

        } catch (IllegalArgumentException e) {
            verificar("Consultar tiempo con origen invalido", true);
        }

        try {
            grafo.obtenerTiempo(0, 8);
            verificar("Consultar tiempo con destino invalido", false);

        } catch (IllegalArgumentException e) {
            verificar("Consultar tiempo con destino invalido", true);
        }

        // Se utiliza GrafoDistribucion.obtenerVecinos().
        try {
            grafo.obtenerVecinos(-1);
            verificar("Consultar vecinos de indice invalido", false);

        } catch (IllegalArgumentException e) {
            verificar("Consultar vecinos de indice invalido", true);
        }

        // Se utiliza GrafoDistribucion.obtenerCodigoVertice().
        try {
            grafo.obtenerCodigoVertice(8);
            verificar("Consultar codigo de vertice inexistente", false);

        } catch (IllegalArgumentException e) {
            verificar("Consultar codigo de vertice inexistente", true);
        }

        // Se utiliza GrafoDistribucion.esAlcanzable().
        try {
            grafo.esAlcanzable(0, 8);
            verificar("Consultar conexion con destino invalido", false);

        } catch (IllegalArgumentException e) {
            verificar("Consultar conexion con destino invalido", true);
        }


        //************************************************************
        // PASO 15: VALIDAR ACTUALIZACION DE UNA CONEXION
        //************************************************************

        encabezado("PASO 15: ACTUALIZAR UNA CONEXION");

        // Se utiliza GrafoDistribucion.agregarConexion().
        // La implementación actual reemplaza el tiempo
        // cuando la conexión ya se encuentra registrada.
        grafo.agregarConexion(indiceLiberia, indiceAlajuela, 170);

        // Se utiliza GrafoDistribucion.obtenerTiempo().
        verificar("Nuevo tiempo Liberia - Alajuela: 170 minutos",
                grafo.obtenerTiempo(indiceLiberia, indiceAlajuela)
                        == 170);

        verificar("Nuevo tiempo Alajuela - Liberia: 170 minutos",
                grafo.obtenerTiempo(indiceAlajuela, indiceLiberia)
                        == 170);

        verificar("Las otras conexiones no fueron modificadas",
                grafo.obtenerTiempo(indiceAlajuela, indiceSanJose)
                        == 30);

        verificar("La cantidad de vertices permanece igual",
                grafo.obtenerCantidadVertices() == 8);


        //************************************************************
        // RESUMEN FINAL
        //************************************************************

        encabezado("RESUMEN FINAL DE LAS PRUEBAS");

        System.out.println("Total de pruebas: " + (correctas + errores));
        System.out.println("Pruebas correctas: " + correctas);
        System.out.println("Pruebas incorrectas: " + errores);

        if (errores == 0) {

            System.out.println("RESULTADO FINAL: CORRECTO");

        } else {

            System.out.println("RESULTADO FINAL: REVISAR ERRORES");

            throw new AssertionError(
                    "Se encontraron pruebas incorrectas.");
        }
    }


    //************************************************************
    // METODO PARA MOSTRAR LOS ENCABEZADOS
    //************************************************************

    // Método propio de PruebaGrafoDistribucion.
    // Permite separar los diferentes pasos de las pruebas.
    private static void encabezado(String titulo) {

        System.out.println();
        System.out.println("======================================");
        System.out.println(titulo);
        System.out.println("======================================");
    }


    //************************************************************
    // METODO PARA VALIDAR LOS RESULTADOS
    //************************************************************

    // Método propio de PruebaGrafoDistribucion.
    // Recibe la descripción y el resultado de cada prueba.
    // Incrementa el contador correspondiente.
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

        System.out.println("--------------------------------------");
    }
}

