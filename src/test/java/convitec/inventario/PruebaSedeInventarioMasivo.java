package convitec.inventario;

import convitec.modelo.Sede;

//************************************************************
// PRUEBA DE INTEGRACIÓN MASIVA DE SEDES E INVENTARIOS
//************************************************************
// Comprueba crecimiento del arreglo, altas, actualizaciones,
// reservas, ventas, errores y aislamiento entre tres sedes.
// No modifica ninguna clase de producción.
public class PruebaSedeInventarioMasivo {

    // Guarda los resultados esperados de cada producto por sede.
    private static class Esperado {
        String codigo;
        int total;
        int reservadas;
        Esperado(String codigo, int total) {
            this.codigo = codigo;
            this.total = total;
        }
        int disponibles() { return total - reservadas; }
    }

    private static int validaciones = 0;
    private static int errores = 0;

    // Muestra un resultado individual y contabiliza los errores.
    private static void comprobar(String descripcion, boolean correcto) {
        validaciones++;
        if (!correcto) errores++;
        System.out.println("PRUEBA: " + descripcion + " | Resultado: "
                + (correcto ? "CORRECTO" : "ERROR"));
    }

    // Muestra el encabezado de cada etapa.
    private static void paso(String titulo) {
        System.out.println("\n============================================");
        System.out.println(titulo);
        System.out.println("============================================");
    }

    // Genera códigos compartidos entre sedes para comprobar aislamiento.
    private static String codigo(int numero) {
        return String.format("P%03d", numero);
    }

    // Comprueba que una operación inválida lance la excepción prevista.
    private static void esperarExcepcion(String descripcion, Runnable operacion) {
        boolean recibida = false;
        try {
            operacion.run();
        } catch (IllegalArgumentException e) {
            recibida = true;
        }
        comprobar(descripcion + " (excepción esperada)", recibida);
    }

    // Registra un rango de productos y comprueba el contador después
    // de CADA inserción para detectar errores durante el crecimiento.
    private static void registrar(Inventario inventario, Esperado[] esperados,
                                  int desde, int hasta, int base, String sede) {
        for (int n = desde; n <= hasta; n++) {
            int unidades = base + n;
            String id = codigo(n);
            boolean registrado = inventario.registrarProducto(
                    new ExistenciaProducto(id, unidades));
            esperados[n - 1] = new Esperado(id, unidades);
            comprobar(sede + " registra " + id, registrado);
            comprobar(sede + " contador tras " + id,
                    inventario.getCantidadProductos() == n);
            comprobar(sede + " contiene " + id,
                    inventario.contieneProducto(id));
        }
    }

    // Actualiza productos ya registrados sin aumentar el contador.
    private static void actualizar(Inventario inventario, Esperado[] esperados,
                                   int desde, int hasta, int incremento, String sede) {
        int cantidadAnterior = inventario.getCantidadProductos();
        for (int n = desde; n <= hasta; n++) {
            String id = codigo(n);
            inventario.agregarUnidades(id, incremento);
            esperados[n - 1].total += incremento;
            comprobar(sede + " actualiza " + id,
                    inventario.consultarCantidadTotal(id) == esperados[n - 1].total);
            comprobar(sede + " no duplica " + id,
                    inventario.getCantidadProductos() == cantidadAnterior);
        }
    }

    // Verifica todas las cantidades y la existencia de cada producto.
    private static void verificarTodo(Inventario inventario, Esperado[] esperados,
                                      String sede) {
        comprobar(sede + " total de productos", inventario.getCantidadProductos() == esperados.length);
        for (Esperado esperado : esperados) {
            boolean correcto = esperado != null
                    && inventario.contieneProducto(esperado.codigo)
                    && inventario.consultarCantidadTotal(esperado.codigo) == esperado.total
                    && inventario.consultarCantidadReservada(esperado.codigo) == esperado.reservadas
                    && inventario.consultarDisponibles(esperado.codigo) == esperado.disponibles();
            comprobar(sede + " verifica " + (esperado == null ? "NULL" : esperado.codigo)
                    + " [total/reservadas/disponibles]", correcto);
        }
    }

    // Ejecuta una reserva y comprueba que el total no disminuya.
    private static void reservar(Inventario inventario, Esperado esperado,
                                 int unidades, String sede) {
        boolean aceptada = inventario.reservarProducto(esperado.codigo, unidades);
        comprobar(sede + " reserva " + unidades + " de " + esperado.codigo, aceptada);
        if (aceptada) esperado.reservadas += unidades;
    }

    // Ejecuta una liberación y actualiza el resultado esperado.
    private static void liberar(Inventario inventario, Esperado esperado,
                                int unidades, String sede) {
        inventario.liberarReserva(esperado.codigo, unidades);
        esperado.reservadas -= unidades;
        comprobar(sede + " libera " + unidades + " de " + esperado.codigo,
                inventario.consultarCantidadReservada(esperado.codigo) == esperado.reservadas);
    }

    // Confirma la venta de unidades reservadas.
    private static void vender(Inventario inventario, Esperado esperado,
                               int unidades, String sede) {
        inventario.descontarReserva(esperado.codigo, unidades);
        esperado.reservadas -= unidades;
        esperado.total -= unidades;
        comprobar(sede + " vende " + unidades + " de " + esperado.codigo,
                inventario.consultarCantidadTotal(esperado.codigo) == esperado.total);
    }

    // Ejecuta el escenario solicitado con verificaciones adicionales.
    public static void main(String[] args) {
        paso("PASO 1: CREAR TRES SEDES INDEPENDIENTES");
        Sede sanJose = new Sede("S001", "San José");
        Sede cartago = new Sede("S002", "Cartago");
        Sede heredia = new Sede("S003", "Heredia");
        Inventario sj = sanJose.getInventario();
        Inventario ca = cartago.getInventario();
        Inventario he = heredia.getInventario();
        comprobar("Tres inventarios independientes", sj != ca && sj != he && ca != he);
        comprobar("Identificación de sedes", sanJose.getCodigo().equals("S001")
                && cartago.getNombre().equals("Cartago") && heredia.getCodigo().equals("S003"));

        Esperado[] productosSJ = new Esperado[50];
        Esperado[] productosCA = new Esperado[40];
        Esperado[] productosHE = new Esperado[60];

        paso("PASO 2: SAN JOSÉ REGISTRA 30 PRODUCTOS");
        registrar(sj, productosSJ, 1, 30, 100, "San José");
        verificarParcial(sj, productosSJ, 30, "San José inicial");

        paso("PASO 3: SAN JOSÉ ACTUALIZA 10 Y AGREGA 20");
        actualizar(sj, productosSJ, 1, 10, 25, "San José");
        registrar(sj, productosSJ, 31, 50, 100, "San José");
        verificarTodo(sj, productosSJ, "San José");

        paso("PASO 4: CARTAGO REGISTRA 40 PRODUCTOS NUEVOS");
        registrar(ca, productosCA, 1, 40, 200, "Cartago");
        verificarTodo(ca, productosCA, "Cartago");

        paso("PASO 5: HEREDIA REGISTRA 30, ACTUALIZA 30 Y AGREGA 30");
        registrar(he, productosHE, 1, 30, 300, "Heredia");
        actualizar(he, productosHE, 1, 30, 40, "Heredia");
        registrar(he, productosHE, 31, 60, 300, "Heredia");
        verificarTodo(he, productosHE, "Heredia");

        paso("PASO 6: DUPLICADOS, CÓDIGOS INVÁLIDOS Y PRODUCTOS AUSENTES");
        comprobar("San José rechaza código duplicado",
                !sj.registrarProducto(new ExistenciaProducto("P001", 9999)));
        comprobar("Cartago rechaza código duplicado",
                !ca.registrarProducto(new ExistenciaProducto("P040", 9999)));
        comprobar("Heredia rechaza código duplicado",
                !he.registrarProducto(new ExistenciaProducto("P060", 9999)));
        comprobar("Registrar null es rechazado", !sj.registrarProducto(null));
        comprobar("Código inexistente no está registrado", !sj.contieneProducto("P999"));
        comprobar("Código null no está registrado", !ca.contieneProducto(null));
        comprobar("Código vacío no está registrado", !he.contieneProducto("   "));
        comprobar("No se reserva producto inexistente", !sj.reservarProducto("P999", 2));
        comprobar("No se reserva cantidad negativa", !ca.reservarProducto("P001", -3));
        comprobar("No se reserva cantidad cero", !he.reservarProducto("P001", 0));
        esperarExcepcion("No se agregan unidades negativas", () -> sj.agregarUnidades("P001", -1));
        esperarExcepcion("No se agregan unidades a producto inexistente", () -> ca.agregarUnidades("P999", 1));
        esperarExcepcion("No se libera reserva inexistente", () -> he.liberarReserva("P001", 1));
        esperarExcepcion("No se confirma venta sin reserva", () -> sj.descontarReserva("P001", 1));
        esperarExcepcion("No se acepta producto con código vacío",
                () -> new ExistenciaProducto(" ", 1));
        esperarExcepcion("No se acepta cantidad inicial negativa",
                () -> new ExistenciaProducto("P999", -1));

        paso("PASO 7: RESERVAS, CANCELACIONES Y VENTAS DESPUÉS DEL CRECIMIENTO");
        // Se seleccionan productos antiguos y recién incorporados.
        reservar(sj, productosSJ[0], 20, "San José");
        reservar(sj, productosSJ[49], 15, "San José");
        reservar(ca, productosCA[0], 30, "Cartago");
        reservar(ca, productosCA[39], 25, "Cartago");
        reservar(he, productosHE[0], 40, "Heredia");
        reservar(he, productosHE[59], 35, "Heredia");
        liberar(sj, productosSJ[0], 5, "San José");
        liberar(ca, productosCA[39], 10, "Cartago");
        liberar(he, productosHE[0], 10, "Heredia");
        vender(sj, productosSJ[0], 10, "San José");
        vender(sj, productosSJ[49], 15, "San José");
        vender(ca, productosCA[0], 20, "Cartago");
        vender(ca, productosCA[39], 15, "Cartago");
        vender(he, productosHE[0], 25, "Heredia");
        vender(he, productosHE[59], 35, "Heredia");

        paso("PASO 8: REPOSICIÓN Y RESERVAS RECHAZADAS SIN CAMBIAR EXISTENCIAS");
        sj.agregarUnidades("P050", 50);
        productosSJ[49].total += 50;
        comprobar("Reposición de producto nuevo en San José",
                sj.consultarDisponibles("P050") == productosSJ[49].disponibles());
        ca.agregarUnidades("P001", 75);
        productosCA[0].total += 75;
        comprobar("Reposición de producto antiguo en Cartago",
                ca.consultarDisponibles("P001") == productosCA[0].disponibles());
        he.agregarUnidades("P060", 100);
        productosHE[59].total += 100;
        comprobar("Reposición de producto nuevo en Heredia",
                he.consultarDisponibles("P060") == productosHE[59].disponibles());
        comprobar("Reserva excesiva rechazada en San José",
                !sj.reservarProducto("P001", 10000));
        comprobar("Reserva excesiva rechazada en Cartago",
                !ca.reservarProducto("P040", 10000));
        comprobar("Reserva excesiva rechazada en Heredia",
                !he.reservarProducto("P060", 10000));

        paso("PASO 9: VERIFICAR TODOS LOS PRODUCTOS Y AISLAMIENTO");
        verificarTodo(sj, productosSJ, "San José final");
        verificarTodo(ca, productosCA, "Cartago final");
        verificarTodo(he, productosHE, "Heredia final");
        comprobar("Mismo código P001, cantidades independientes",
                sj.consultarCantidadTotal("P001") == productosSJ[0].total
                && ca.consultarCantidadTotal("P001") == productosCA[0].total
                && he.consultarCantidadTotal("P001") == productosHE[0].total);
        comprobar("P050 existe en San José y Heredia, pero no en Cartago",
                sj.contieneProducto("P050") && he.contieneProducto("P050")
                        && !ca.contieneProducto("P050"));
        comprobar("P060 solo existe en Heredia",
                !sj.contieneProducto("P060") && !ca.contieneProducto("P060")
                        && he.contieneProducto("P060"));
        comprobar("150 registros totales entre las sedes",
                sj.getCantidadProductos() + ca.getCantidadProductos()
                        + he.getCantidadProductos() == 150);

        paso("RESULTADO FINAL");
        System.out.println("San José: " + sj.getCantidadProductos() + " productos (esperado: 50)");
        System.out.println("Cartago: " + ca.getCantidadProductos() + " productos (esperado: 40)");
        System.out.println("Heredia: " + he.getCantidadProductos() + " productos (esperado: 60)");
        System.out.println("Validaciones realizadas: " + validaciones);
        System.out.println("Errores encontrados: " + errores);
        System.out.println(errores == 0 ? "RESULTADO: PRUEBA APROBADA"
                : "RESULTADO: PRUEBA FALLIDA");
        if (errores > 0) throw new AssertionError("La prueba detectó " + errores + " errores.");
    }

    // Verifica los productos existentes antes de completar el inventario.
    private static void verificarParcial(Inventario inventario, Esperado[] esperados,
                                        int cantidad, String sede) {
        comprobar(sede + " contador parcial", inventario.getCantidadProductos() == cantidad);
        for (int i = 0; i < cantidad; i++) {
            Esperado e = esperados[i];
            comprobar(sede + " conserva " + e.codigo,
                    inventario.contieneProducto(e.codigo)
                    && inventario.consultarCantidadTotal(e.codigo) == e.total
                    && inventario.consultarCantidadReservada(e.codigo) == 0
                    && inventario.consultarDisponibles(e.codigo) == e.total);
        }
    }
}
