# ConviTEC — Etapa 3 (propuesta de UML y contratos)

> **Estado: PROPUESTA.** Transcripción funcional del diagrama compartido por Luis el 26 de noviembre de 2026. Las firmas, dependencias y decisiones señaladas como pendientes deben consensuarse antes de programar. Esta propuesta no certifica el cumplimiento completo del enunciado.

## Distribución del UML: 9 clases nuevas, 3 por integrante

| Par | Responsable por rifa | Área | Clases |
|---|---|---|---|
| Par 1 | José Miguel | Rutas y entregas | `PlanificadorEntregas`, `Entrega`, `CargadorGrafoJSON` |
| Par 2 | Luis | Ventas, estadísticas y servicio web | `GestorVentas`, `EstadisticasVentas`, `ServicioWeb` |
| Par 3 | José | Persistencia | `GestorArchivos`, `PersistenciaInventario`, `PersistenciaPedidosVentas` |

## Diagrama de clases

```mermaid
classDiagram
direction LR
class PlanificadorEntregas {
  -GrafoDistribucion grafo
  -Dijkstra dijkstra
  -ListaEnlazada~Pedido~ pedidosPendientes
  +generarRecorrido() ListaEnlazada~Entrega~
  +seleccionarSiguienteDestino() Pedido
  +ejecutarEntregas() void
}
class Entrega {
  -String id
  -ListaEnlazada~String~ ruta
  -LocalTime horaSalida
  -LocalTime horaLlegada
  -int tiempoTraslado
  -ListaEnlazada~Pedido~ pedidos
  +agregarPedido(Pedido) void
  +calcularTiempoTotal() int
  +obtenerRuta() ListaEnlazada~String~
}
class CargadorGrafoJSON {
  -String rutaArchivo
  +cargarGrafo(String) GrafoDistribucion
  +validarArchivo(String) boolean
  +construirGrafo(String) GrafoDistribucion
}
class GestorVentas {
  -ListaEnlazada~Venta~ ventas
  -InventarioGlobal inventarioGlobal
  +registrarVenta(Venta) void
  +calcularRendimiento(Producto) double
  +obtenerVentasPorProducto(String) double
  +consultarVentas() ListaEnlazada~Venta~
}
class EstadisticasVentas {
  -ListaEnlazada~Venta~ ventas
  +obtenerProductoEstrella() Producto
  +obtenerPedidosMenorRendimiento() ListaEnlazada~Pedido~
  +calcularVentasTotales() double
  +generarReporte() String
}
class ServicioWeb {
  -GestorPedidos gestorPedidos
  -GestorVentas gestorVentas
  -PlanificadorEntregas planificador
  +registrarPedido(Pedido) String
  +consultarInventario() String
  +obtenerRutas() String
  +ejecutarEntrega(String) String
  +consultarEstadisticas() String
}
class GestorArchivos {
  -String rutaBase
  -PersistenciaInventario persistenciaInv
  -PersistenciaPedidosVentas persistenciaPedVen
  +guardarInventario() void
  +cargarInventario() void
  +guardarPedidos() void
  +cargarPedidos() void
  +guardarVentas() void
  +cargarVentas() void
}
class PersistenciaInventario {
  -String archivoInventario
  +guardar(Inventario) void
  +cargar() Inventario
  +existeArchivo() boolean
  +eliminarArchivo() boolean
}
class PersistenciaPedidosVentas {
  -String archivoPedidos
  -String archivoVentas
  +guardarPedidos(ListaEnlazada~Pedido~) void
  +cargarPedidos() ListaEnlazada~Pedido~
  +guardarVentas(ListaEnlazada~Venta~) void
  +cargarVentas() ListaEnlazada~Venta~
}
PlanificadorEntregas "1" *-- "0..*" Entrega
Entrega ..> CargadorGrafoJSON : usa
GestorVentas "1" *-- "1" EstadisticasVentas
EstadisticasVentas ..> ServicioWeb : expone
GestorArchivos "1" *-- "1" PersistenciaInventario
GestorArchivos "1" *-- "1" PersistenciaPedidosVentas
```

## Acuerdos a cerrar antes de implementar

1. **Montos:** el diagrama propone `double` en ventas y estadísticas. Los contratos previos de ConviTEC usan `BigDecimal` para dinero. Cambiar las firmas monetarias a `BigDecimal` antes de aprobar esta propuesta; usar `int` para unidades y `double` solo para porcentajes/rendimientos definidos expresamente.
2. **Una sola fuente de verdad de ventas:** `GestorPedidos` ya registra `Venta` al completar una entrega. `GestorVentas` debe utilizar ese mismo registro (interfaz/consulta/evento), no almacenar una segunda copia divergente ni permitir registrar dos veces una venta.
3. **Contratos entre pares:** definir métodos de consulta de pedidos/ventas sin exponer listas mutables; definir serialización de `Venta`, `Pedido`, `Reserva`, `Inventario` y estados, así como IDs únicos y persistencia de reservas.
4. **Ruta y entregas:** planificador debe recalcular Dijkstra después de cada parada; distinguir grafo alcanzable, pedidos pendientes y viajes programados a las 11:00 y 15:00; no entregar si la ruta no existe.
5. **Grafo JSON:** acordar un esquema de archivo con vértices y aristas con tiempos positivos; manejar errores y rutas desconectadas.
6. **Servicio web:** los métodos del UML son fachadas lógicas, no endpoints HTTP definidos. Concretar rutas HTTP, métodos, formatos JSON, códigos de estado y frontend.
7. **Persistencia:** guardar y cargar datos por sede, de forma segura frente a archivos incompletos, e impedir doble venta o pérdida de reservas al reiniciar. Definir dónde viven los archivos y qué ocurre ante errores de escritura.
8. **Mensajería:** integrar RabbitMQ en reservas intersedes con identificadores de solicitud, confirmación, repetidos y rollback; la atomicidad del inventario local no es una transacción distribuida.
9. **Pruebas:** empezar por cada par de forma aislada, luego ejecutar compilación de todo Java 21, pruebas de integración y prueba RabbitMQ con 4 instancias en al menos 2 equipos.

## Secuencia sugerida

- **Etapa 2 — rama de integración:** validar compilación completa, pruebas de rutas, inventario, pedidos y mensajería; después fusionar a `development`.
- **Etapa 3 — primeros contratos:** elegir responsables y aprobar firmas del diagrama, especialmente ventas, JSON y persistencia.
- **Etapa 3 — desarrollo paralelo:** cada integrante crea sus tres clases y pruebas en su rama; coordinación mediante contratos compartidos.
- **Etapa 3 — integración:** unir rutas/entregas + servicio web + persistencia y pruebas de extremo a extremo, con recuperación tras reinicio.

## Esquema de rutas de CargadorGrafoJSON

El documento UTF-8 contiene un objeto con un único campo `rutas`, cuyo valor es un arreglo. Cada elemento tiene exactamente tres campos en cualquier orden: `origen` y `destino` son cadenas no vacías ni en blanco, y `tiempo` es un entero positivo en minutos escrito sin fracción ni exponente. El máximo admitido es `Integer.MAX_VALUE - 1` porque Dijkstra reserva `Integer.MAX_VALUE` para destinos inalcanzables. El algoritmo también mantiene ese límite para el tiempo acumulado. Un arreglo vacío representa un grafo vacío.

El cargador conserva el texto decodificado de cada código, incluidos mayúsculas, espacios y tildes. El vértice de origen se configura explícitamente para cada sede. Para un destino, el código del vértice debe coincidir con el valor que devuelve `Pedido.getDestino()`, cuyo constructor recorta los extremos con `trim()`. Por ejemplo, el código `S001` y el nombre `Liberia` son identificadores distintos.

Los extremos de las conexiones registran automáticamente los vértices únicos. Cada par se registra una vez en ambos sentidos. Los campos desconocidos o repetidos, las conexiones repetidas (también invertidas) y las conexiones de un vértice consigo mismo son errores. Los componentes desconectados se conservan.

- `cargarGrafo(ruta)` lee el archivo, construye el grafo y guarda la ruta de la última carga correcta.
- `validarArchivo(ruta)` comprueba lectura, esquema y conexiones y devuelve un booleano.
- `construirGrafo(contenido)` analiza el texto y devuelve un grafo nuevo solo si todo el documento es válido.

El archivo `src/main/resources/rutas.json` contiene las mismas 15 conexiones de `PruebaDijkstra` y `PruebaDijkstraPedidos`, ya cotejadas con el enunciado oficial de ConviTEC. Liberia–Cañas permanece como componente separado.

## Planificación y ejecución de entregas

Cada instancia de `PlanificadorEntregas` recibe el grafo cargado, el gestor de una sede y el identificador exacto de su vértice de salida. Quien configura el planificador define la correspondencia. Por ejemplo, si la sede `S001` opera en Liberia, se pasa `"Liberia"` como origen. `agregarPedido` incorpora la instancia registrada en ese gestor, que es quien conserva los pedidos y sus reservas.

`generarRecorrido()` proyecta la próxima salida disponible. Devuelve una lista vacía o una sola `Entrega` con el recorrido completo, desde la sede hasta la última parada. En cada parada se atienden juntos los pedidos de ese destino y se vuelve a calcular Dijkstra desde la nueva ubicación para elegir el siguiente. En un empate se usa el orden de los vértices en el grafo. Los pedidos de una misma parada conservan su orden de incorporación. `seleccionarSiguienteDestino()` consulta la primera parada desde la sede. Las consultas conservan estados, reservas, inventarios y ventas. `obtenerIncidencias()` devuelve los motivos de los pedidos omitidos en la última operación, incluidos destinos desconocidos o inalcanzables.

El reloj es inyectable y el reloj predeterminado usa la zona de Costa Rica. Un invocador debe llamar a `ejecutarEntregas()` durante el minuto de las 11:00 o las 15:00. Cada turno se procesa una vez por instancia, aunque esté vacío. La ejecución simula las paradas en orden en la misma llamada, y las horas de llegada son proyecciones del recorrido. El gestor inicia y completa cada pedido, usando un identificador de venta por sede que se comprueba contra el registro del gestor. Si falla el inicio, el pedido sigue confirmado. Si falla el cierre, el pedido queda en entrega y esta instancia puede reintentar el cierre en otro turno.

El control de turnos y reintentos vive en memoria por instancia. Se debe usar una instancia por sede. Al reiniciar se pierde el historial de turnos y la asociación de los pedidos cuyo cierre quedó pendiente. El gestor sigue validando los estados y la unicidad de las ventas dentro de su registro. Si se omite el minuto de salida, los pedidos elegibles quedan para un turno posterior. El gestor actual solo atiende reservas locales. La integración de reservas entre sedes queda pendiente con `InventarioGlobal`.
