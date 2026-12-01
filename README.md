# ConviTEC — Proyecto 2 de CE1103

Sistema de inventarios, pedidos y ventas distribuidas en Java 21, con estructuras propias, rutas Dijkstra, persistencia local, RabbitMQ, HTTP y frontend HTML/CSS/JavaScript.

## Requisitos

JDK 21, RabbitMQ (normalmente puerto 5672), navegador y terminal abierta en la raíz del repositorio. Las dependencias Java están en lib/.

## Ejecutar en Windows (PowerShell)

~~~powershell
New-Item -ItemType Directory -Force out | Out-Null
$archivos = Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib/*" -d out $archivos
Copy-Item src/main/resources/* out/ -Recurse -Force
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "ALA" "Alajuela" "localhost" 5672 "guest" "guest" 8082 "datos" "src/main/resources/rutas.json" "Alajuela"
~~~

Con RabbitMQ levantado, abrir **http://localhost:8082/** en el navegador. Pulsar Enter en la consola para detener la sede, cerrar HTTP y RabbitMQ y guardar los datos.

Para compilar también las pruebas:

~~~powershell
$archivos = Get-ChildItem src/main/java,src/test/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib/*" -d out $archivos
java -cp "out;lib/*" convitec.web.PruebaServidorWeb
java -cp "out;lib/*" convitec.configuracion.PruebaIntegracionServidorAplicacion
~~~

El último comando requiere RabbitMQ. GitHub Actions también ejecuta la batería completa con un broker real.

## Ejecutar en Linux/macOS

~~~bash
mkdir -p out
find src/main/java -name '*.java' -print0 | xargs -0 javac -encoding UTF-8 -cp 'lib/*' -d out
cp -R src/main/resources/. out/
java -cp 'out:lib/*' convitec.configuracion.AplicacionConviTEC ALA Alajuela localhost 5672 guest guest 8082 datos src/main/resources/rutas.json Alajuela
~~~

## Cuatro sedes

Ejecutar **cuatro procesos Java independientes**, preferiblemente primero en una computadora para depuración y luego **al menos dos computadoras** para la defensa. Todos apuntan al mismo host/IP RabbitMQ, pero cada uno tiene código, carpeta de persistencia y puerto web propios.

| Sede | Código de ejemplo | Vértice en rutas.json | Puerto HTTP sugerido |
| --- | --- | --- | --- |
| Liberia | LIB | Liberia | 8081 |
| Alajuela | ALA | Alajuela | 8082 |
| San José | SJO | San José | 8083 |
| Limón | LIM | Limón | 8084 |

Los diez argumentos de AplicacionConviTEC son: (1) código de sede; (2) nombre; (3) host de RabbitMQ; (4) puerto de RabbitMQ; (5) usuario de RabbitMQ; (6) contraseña de RabbitMQ; (7) puerto HTTP; (8) ruta base de datos locales; (9) ruta del grafo JSON; (10) vértice de origen **exactamente igual** al del JSON.

Para conectar sedes desde computadoras distintas, crear en RabbitMQ un usuario dedicado con permisos; guest normalmente se restringe a localhost. Utilizar red local o VPN privada; no exponer RabbitMQ ni la API HTTP directamente a Internet.

## Interfaz y API

El servidor HTTP publica los recursos de src/main/resources/convitec/web.

| Método | Ruta | Función |
| --- | --- | --- |
| GET | /api/estado | Salud de la sede |
| GET | /api/inventario | Inventario local |
| GET | /api/catalogo | Catálogo global conocido |
| GET | /api/pedidos | Historial de pedidos |
| GET | /api/pedidos/pendientes | Pedidos pendientes |
| POST | /api/pedidos | Registrar y confirmar un pedido |
| GET | /api/entregas | Entregas pendientes |
| POST | /api/entregas | Solicitar ejecución |
| GET | /api/rutas | Rutas Dijkstra |
| GET | /api/rutas/siguiente | Siguiente destino |
| GET | /api/ventas | Ventas |
| GET | /api/estadisticas | Estadísticas |

Los POST utilizan application/x-www-form-urlencoded; el formulario actual permite un detalle de producto por pedido. El modelo Java permite más detalles. Los resultados se devuelven como JSON con codigo, mensaje y datos.

**Para sedes recién creadas:** el catálogo y el inventario pueden empezar vacíos. Hay que poblarlos con datos de demostración o con los componentes Java; la interfaz web no proporciona aún un formulario de creación de productos.

## UML simplificado de integración

~~~mermaid
classDiagram
    class AplicacionConviTEC
    class ConfiguracionSede
    class InicializadorSede
    class ServidorWeb
    class ControladorWeb
    class RespuestaWeb
    class ServicioWeb
    class CoordinadorReservas
    class AsignacionInventario
    class CoordinadorAbastecimiento
    class InventarioGlobal
    class GestorMensajeria
    class GestorPedidos
    class GestorArchivos
    class PlanificadorEntregas
    class GrafoDistribucion
    class Dijkstra
    class GestorVentas
    class EstadisticasVentas
    AplicacionConviTEC --> ConfiguracionSede
    AplicacionConviTEC --> InicializadorSede
    AplicacionConviTEC --> ServidorWeb
    ServidorWeb --> ControladorWeb
    ControladorWeb --> RespuestaWeb
    ControladorWeb --> ServicioWeb
    InicializadorSede --> ServicioWeb
    InicializadorSede --> CoordinadorReservas
    InicializadorSede --> GestorArchivos
    CoordinadorReservas --> AsignacionInventario
    CoordinadorReservas --> CoordinadorAbastecimiento
    CoordinadorAbastecimiento --> InventarioGlobal
    InventarioGlobal --> GestorMensajeria
    ServicioWeb --> GestorPedidos
    ServicioWeb --> PlanificadorEntregas
    ServicioWeb --> GestorVentas
    ServicioWeb --> EstadisticasVentas
    PlanificadorEntregas --> GrafoDistribucion
    PlanificadorEntregas --> Dijkstra
~~~

Es una vista resumida; el informe DI1–DI4 debe incluir el UML completo con métodos, atributos y multiplicidades.

## Limitaciones pendientes

- La interfaz llama a ServicioWeb para registrar pedidos, que aún utiliza el flujo local. Falta conectarla a CoordinadorReservas para pedidos abastecidos entre sedes desde el navegador.
- Las salidas a las 11:00 y 15:00 requieren comprobar la activación automática del planificador desde la aplicación principal.
- Se debe verificar la recuperación de turnos y cierres pendientes del planificador después de reiniciar.
- La escritura de varios archivos de persistencia no constituye una única transacción atómica.
- El servidor HTTP no tiene autenticación; usar solo en una red de confianza.
- Faltan una prueba manual real de cuatro procesos entre al menos dos computadoras, datos de demostración y el documento de diseño completo DI1–DI4.
