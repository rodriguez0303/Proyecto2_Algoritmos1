# ConviTEC — Etapa 3 (propuesta de UML y contratos)

> **Estado: PROPUESTA.** Transcripción funcional del diagrama compartido por Luis el 26 de noviembre de 2026. Las firmas, dependencias y decisiones señaladas como pendientes deben consensuarse antes de programar. Esta propuesta no certifica el cumplimiento completo del enunciado.

## Distribución del UML: 9 clases nuevas, 3 por integrante

| Par | Área | Clases |
|---|---|---|
| Par 1 | Rutas y entregas | `PlanificadorEntregas`, `Entrega`, `CargadorGrafoJSON` |
| Par 2 | Ventas, estadísticas y servicios | `GestorVentas`, `EstadisticasVentas`, `ServicioWeb` |
| Par 3 | Persistencia de información | `GestorArchivos`, `PersistenciaInventario`, `PersistenciaPedidosVentas` |

Los pares del diagrama no asignan por sí solos una persona específica. Sugerencia por continuidad: Luis (rutas), José Miguel (ventas/servicio web), José (persistencia); confirmar entre los tres.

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

El cargador conserva el texto decodificado de cada código, incluidos mayúsculas, espacios y tildes. Un vértice que represente una sede debe coincidir exactamente con `Sede.getCodigo()`. Para un destino debe coincidir con el valor que devuelve `Pedido.getDestino()`, cuyo constructor recorta los extremos con `trim()`. Por ejemplo, el código `S001` y el nombre `Liberia` son identificadores distintos. La configuración de sedes y los pedidos deben usar los códigos adoptados por el archivo.

Los extremos de las conexiones registran automáticamente los vértices únicos. Cada par se registra una vez en ambos sentidos. Los campos desconocidos o repetidos, las conexiones repetidas (también invertidas) y las conexiones de un vértice consigo mismo son errores. Los componentes desconectados se conservan.

- `cargarGrafo(ruta)` lee el archivo, construye el grafo y guarda la ruta de la última carga correcta.
- `validarArchivo(ruta)` comprueba lectura, esquema y conexiones y devuelve un booleano.
- `construirGrafo(contenido)` analiza el texto y devuelve un grafo nuevo solo si todo el documento es válido.

El archivo `src/main/resources/rutas.json` es un **ejemplo provisional** con las 15 conexiones registradas en `PruebaDijkstra` y `PruebaDijkstraPedidos`. Liberia–Cañas permanece como componente separado. El enunciado original no está en el repositorio y queda pendiente cotejar el ejemplo con la tabla oficial.
