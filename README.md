# ConviTEC — Proyecto 2 de CE1103

**Inventario distribuido, pedidos, distribución y ventas para cuatro sedes de Costa Rica.**

ConviTEC está desarrollado en **Java 21**, con una interfaz web en HTML, CSS y JavaScript. Utiliza estructuras de datos propias, un catálogo jerárquico AVL, un grafo ponderado con matriz de adyacencia, el algoritmo de Dijkstra, archivos locales para persistencia y **RabbitMQ** para intercambiar mensajes entre sedes.

El proyecto corresponde al curso **CE1103 — Algoritmos y Estructuras de Datos 1**, Instituto Tecnológico de Costa Rica.

## 1. Funcionalidades implementadas

- **Sedes independientes:** Liberia (`LIB`), Alajuela (`ALA`), San José (`SJO`) y Limón (`LIM`). Cada proceso administra su inventario, pedidos y ventas.
- **Inventario local y catálogo global:** registrar productos, agregar unidades, consultar cantidades por sede y sincronizar cambios mediante RabbitMQ.
- **Pedidos distribuidos:** registrar uno o varios productos desde la interfaz web, incluso cuando el inventario pertenece a otra sede. El sistema coordina el abastecimiento, valida existencias y actualiza las sedes involucradas.
- **Validación y cancelación:** rechazar destinos inalcanzables, falta de inventario y pedidos duplicados, sin dejar descuentos indebidos. El dependiente también puede **cancelar desde la web** un pedido pendiente o confirmado (todavía no en entrega); se liberan sus reservas y sale de la planificación de rutas.
- **Rutas:** cargar el grafo desde `src/main/resources/rutas.json` y calcular recorridos con Dijkstra a partir del vértice de origen de la sede y los destinos pendientes. Las ubicaciones del grafo no son necesariamente sedes operativas.
- **Despacho programado:** salidas diarias a las **11:00** y **15:00**, hora de Costa Rica. El proceso principal comprueba automáticamente el horario cada 10 segundos mientras está funcionando el servidor web.
- **Ventas y estadísticas:** registrar pedidos entregados y ventas, consultar historiales, identificar el producto estrella y calcular rendimiento como **monto vendido / tiempo de traslado**.
- **Persistencia:** cada sede intenta guardar los cambios tras las operaciones exitosas del panel web, periódicamente cada 30 segundos y durante un cierre normal (Enter o señal de terminación gestionada por Java). Si falla el guardado de una operación web, el servidor responde **500** y advierte que el cambio **puede haberse aplicado en memoria**, por lo que no se debe repetir sin comprobar su estado. Al reiniciar recupera catálogo, inventario, pedidos, reservas y ventas mediante archivos locales, snapshots recuperables y mecanismos de recuperación de entregas interrumpidas. Un corte de energía o cierre forzado no garantiza la ejecución del guardado final.
- **Interfaz HTTP:** panel por sede y API para las operaciones principales.
- **Modo demo e inicio rápido:** opción para ejecutar entregas sin esperar el horario y archivos `.bat` en `ConviTEC-sedes/` para abrir cada sede con doble clic, en una sola computadora o en la configuración distribuida (sección 4).

> **Alcance:** las cuatro sedes pueden ejecutarse en una sola computadora durante las pruebas, pero el enunciado exige **al menos dos computadoras conectadas por red** durante la demostración.

## 2. Requisitos

- **JDK 21** (comandos `java` y `javac` disponibles).
- **RabbitMQ** accesible por TCP, normalmente en el puerto `5672`. Se puede ejecutar con Docker Desktop.
- Navegador moderno.
- Terminal situada en la **raíz del repositorio**. Los archivos JAR necesarios están en `lib/`.
- Para usar dos computadoras: ambas deben tener el proyecto, Java 21 y acceso por red al mismo broker RabbitMQ.

No se requiere una base de datos externa ni ejecutar un servidor Node.js. El frontend se sirve directamente desde la aplicación Java.

## 3. RabbitMQ con Docker

En la computadora que alojará RabbitMQ:

~~~powershell
# Primera instalación del contenedor (ejecutar solamente una vez).
docker run -d --name convitec-rabbit -p 5672:5672 -p 127.0.0.1:15672:15672 rabbitmq:4-management

# Si el contenedor ya existe pero está detenido:
docker start convitec-rabbit

# Comprobar estado y conectividad:
docker ps
Test-NetConnection localhost -Port 5672
~~~

No es necesario volver a ejecutar `docker run` si ya existe el contenedor. En ese caso, utilizar `docker start`. Si el contenedor se creó con otro nombre (por ejemplo `rabbitmq`), usar ese nombre: `docker start rabbitmq`. `docker ps -a` muestra los contenedores existentes.

**Versión de RabbitMQ:** el ejemplo anterior instala `rabbitmq:4-management`. Las pruebas automáticas de GitHub Actions utilizan `rabbitmq:3-management`; ambas configuraciones se muestran con fines de despliegue y pruebas, pero la CI valida específicamente la versión 3. Para reproducir exactamente ese entorno de pruebas en una instalación nueva, sustituir `rabbitmq:4-management` por `rabbitmq:3-management` en el comando `docker run`. No cambiar de versión un contenedor existente sin planificar la migración de sus datos.

El panel de administración está en **http://localhost:15672/**. Para una prueba realizada **únicamente en la misma computadora**, las credenciales locales predeterminadas son `guest` / `guest`.

**Para dos computadoras:** crear desde la administración de RabbitMQ un usuario específico de ConviTEC, con permisos de configuración, escritura y lectura para el virtual host `/`. Usar ese usuario en todas las sedes. RabbitMQ restringe normalmente `guest` a conexiones desde localhost, por lo que **no sirve para conectarse desde la segunda computadora**.

Mantener el puerto `5672` accesible solo en la red privada de la demostración, según las reglas del firewall. No exponer RabbitMQ ni el servidor HTTP a Internet. El panel `15672` del ejemplo queda limitado a la propia computadora.

## 4. Compilación y ejecución en Windows (PowerShell)

> **Forma rápida en Windows:** doble clic en `ConviTEC-sedes/0-COMPILAR.bat` y luego en el `.bat` de cada sede (ver *Inicio rápido* más abajo). Los comandos siguientes hacen lo mismo de forma manual.

En la raíz del repositorio:

~~~powershell
# Compilar código de producción.
New-Item -ItemType Directory -Force out | Out-Null
$archivos = Get-ChildItem src/main/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib/*" -d out $archivos

# Copiar los recursos que utiliza la interfaz.
Copy-Item src/main/resources/* out/ -Recurse -Force

# Iniciar Alajuela (RabbitMQ en esta misma computadora).
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "ALA" "Alajuela" "localhost" 5672 "guest" "guest" 8082 "datos" "src/main/resources/rutas.json" "Alajuela"
~~~

Abrir **http://localhost:8082/**. Mantener la terminal abierta: el proceso Java es el backend y el servidor del panel web.

Para finalizar correctamente, **presionar Enter en la terminal de la sede**. Esto detiene el servidor HTTP, cierra la conexión con RabbitMQ y guarda los datos locales. `Ctrl+C` también dispone de un gancho de cierre que intenta guardar, pero para una prueba reproducible de cierre normal se recomienda Enter. Un apagado forzado, cierre abrupto del proceso o fallo eléctrico puede impedir el guardado final; por eso también hay guardados inmediatos y periódicos.

**Estructura de archivos:** la ruta base `datos` contiene subcarpetas por código de sede, por ejemplo `datos/ALA` y `datos/SJO`. No compartir carpetas de persistencia entre computadoras.

### Ejecutar más sedes en la misma computadora

Abrir una terminal por sede después de compilar. Todos los procesos usan el mismo RabbitMQ; cada uno necesita un puerto HTTP diferente:

| Sede | Código | Puerto web | Vértice de origen |
| --- | --- | --- | --- |
| Liberia | `LIB` | `8081` | `Liberia` |
| Alajuela | `ALA` | `8082` | `Alajuela` |
| San José | `SJO` | `8083` | `San José` |
| Limón | `LIM` | `8084` | `Limón` |

**Alcance del grafo:** `rutas.json` tiene 13 ubicaciones y 15 conexiones. **Liberia y Cañas forman un componente desconectado** de las otras 11 ubicaciones; por tanto, un pedido creado en Liberia no puede entregarse a Alajuela, San José, Limón ni a los otros destinos de ese componente. Esta limitación se debe al grafo suministrado, no al algoritmo de Dijkstra.

~~~powershell
# Terminal: Liberia
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "LIB" "Liberia" "localhost" 5672 "guest" "guest" 8081 "datos" "src/main/resources/rutas.json" "Liberia"

# Terminal: San José
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "SJO" "San José" "localhost" 5672 "guest" "guest" 8083 "datos" "src/main/resources/rutas.json" "San José"

# Terminal: Limón
java -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "LIM" "Limón" "localhost" 5672 "guest" "guest" 8084 "datos" "src/main/resources/rutas.json" "Limón"
~~~

### Modo demo (entregas sin esperar el horario)

Las entregas normalmente salen solo a las **11:00** y **15:00**. Para pruebas o la defensa, agregar `"-Dconvitec.modoDemo=true"` después de `java`; así, "Solicitar ejecución" en **Entregas** ejecuta de inmediato el recorrido pendiente de la sede (el ID aparece en **Rutas**).

> **Importante en PowerShell:** la opción debe ir **entre comillas**. Sin comillas, PowerShell la corta en el punto y Java muestra `Could not find or load main class .modoDemo=true`.

~~~powershell
java "-Dconvitec.modoDemo=true" -cp "out;lib/*" convitec.configuracion.AplicacionConviTEC "SJO" "San José" "localhost" 5672 "guest" "guest" 8083 "datos" "src/main/resources/rutas.json" "San José"
~~~

Sin la opción, la sede funciona en **modo normal**: "Solicitar ejecución" fuera de horario no entrega, y a las 11:00 o 15:00 la salida ocurre sola (el programador revisa cada 10 segundos). Cada horario se ejecuta **una sola vez por día** en cada proceso: para repetir una prueba retrocediendo el reloj de la PC, reiniciar la sede o usar el otro horario.

**Nota sobre la interfaz:** el texto de ayuda del formulario de entregas menciona el horario de salida normal; si la sede arrancó con `-Dconvitec.modoDemo=true`, prevalece el comportamiento de ejecución inmediata descrito aquí.

### Inicio rápido en Windows: carpeta `ConviTEC-sedes`

La carpeta [`ConviTEC-sedes/`](ConviTEC-sedes/) tiene archivos `.bat` para compilar y abrir sedes con **doble clic**, sin escribir comandos. Se pueden abrir desde fuera de la raíz porque los scripts cambian al directorio del proyecto. **Limitación conocida:** `0-COMPILAR.bat` puede fallar cuando la ruta completa del repositorio contiene espacios; en ese caso, mover el proyecto a una ruta sin espacios o compilar con los comandos PowerShell de esta sección.

**Orden de inicio:**

1. Abrir Docker Desktop e iniciar RabbitMQ (`docker start convitec-rabbit`, o el nombre del contenedor, ver sección 3). Sin RabbitMQ las sedes no se comunican. En la configuración distribuida, RabbitMQ corre solo en una computadora y las demás usan `config-local.bat` (ver *Configuración de los `.bat`* más abajo).
2. Doble clic en **`0-COMPILAR.bat`** (después de cada `git pull` o cambio de código).
3. Doble clic en el `.bat` de cada sede. **Cada sede abre su propia ventana de terminal**, que es su proceso independiente: no cerrarla mientras se usa.
4. Abrir el panel web de cada sede en el navegador: `http://localhost:PUERTO/`.

**Sedes de la demostración:** el enunciado pide **cuatro sedes**. Para la defensa se usan **Liberia, San José, Limón y Alajuela** (tabla siguiente). Las demás ubicaciones del grafo también tienen su `.bat` por si se quiere mostrar una sede adicional, pero son **opcionales** y no forman parte de las cuatro requeridas.

| Sede | Código | Puerto | Modo demo | Modo normal |
| --- | --- | --- | --- | --- |
| Liberia | `LIB` | 8081 | `1-Liberia-DEMO.bat` | `4-Liberia-NORMAL.bat` |
| San José | `SJO` | 8083 | `2-SanJose-DEMO.bat` | `5-SanJose-NORMAL.bat` |
| Limón | `LIM` | 8084 | `3-Limon-DEMO.bat` | `6-Limon-NORMAL.bat` |
| Alajuela | `ALA` | 8082 | `7-Alajuela-DEMO.bat` | `8-Alajuela-NORMAL.bat` |

**Diferencia entre los modos:**

| | Modo demo (`*-DEMO.bat`) | Modo normal (`*-NORMAL.bat`) |
| --- | --- | --- |
| Uso | Explicar el flujo completo en la defensa sin esperar el horario | Mostrar el comportamiento real del enunciado |
| Salidas de entrega | Al presionar "Solicitar ejecución" en **Entregas**, a cualquier hora | Solo a las **11:00** y **15:00**, automáticamente |
| "Solicitar ejecución" fuera de horario | Entrega de inmediato | No entrega ("No se registraron pedidos entregados") |
| Mensaje al iniciar | `MODO DEMO: ...` | Ninguno |
| Datos | Los mismos (`CARPETA_DATOS/CODIGO`) | Los mismos (`CARPETA_DATOS/CODIGO`) |

Sugerencia para la defensa: iniciar en **demo** para recorrer pedido → ruta → entrega → venta → estadísticas, y luego reiniciar una sede en **normal** para mostrar que fuera de horario no entrega.

También hay archivos (opcionales) para las otras 9 ubicaciones del grafo (Cañas, Puntarenas, Orotina, Heredia, Cartago, Paraíso, Turrialba, Guápiles y Siquirres, puertos 8085 a 8093) y `9-OTRA-SEDE.bat`, que pregunta ubicación, código, puerto y modo. La lista completa está en `ConviTEC-sedes/00-LEEME.txt`.

- **No presionar Enter** en la ventana de una sede mientras se usa: Enter la guarda y la cierra.
- Una sede se abre **una sola vez**, en demo o en normal. Para cambiar de modo: cerrar con Enter y abrir el otro `.bat`; los datos se conservan.
- Las sedes extra crean su carpeta en `CARPETA_DATOS` y su cola en RabbitMQ, y aparecen en el catálogo global de las demás.

#### Configuración de los `.bat` (local o distribuida)

Ningún `.bat` de sede tiene la conexión escrita a mano: todos llaman a [`ConviTEC-sedes/config.bat`](ConviTEC-sedes/config.bat), que define estas variables:

| Variable | Valor por defecto | Uso |
| --- | --- | --- |
| `RABBIT_HOST` | `localhost` | Host o IP de RabbitMQ |
| `RABBIT_PUERTO` | `5672` | Puerto AMQP |
| `RABBIT_USUARIO` / `RABBIT_CLAVE` | `guest` / `guest` | Credenciales de RabbitMQ |
| `CARPETA_DATOS` | `datos` | Carpeta base de los datos de las sedes |
| `RUTA_GRAFO` | `src/main/resources/rutas.json` | JSON del grafo |

- **Una sola computadora:** no hay que cambiar nada; se usan los valores por defecto.
- **Configuración distribuida (Tailscale o red local):** en **cada** computadora copiar `ConviTEC-sedes/config-local.EJEMPLO.bat` como `ConviTEC-sedes/config-local.bat` y poner la IP del equipo con RabbitMQ (por ejemplo su IP de Tailscale `100.x.y.z`), el **usuario dedicado** con su contraseña y `CARPETA_DATOS=datos-distribuido`. Todas las computadoras deben apuntar al **mismo** RabbitMQ con el **mismo** usuario, y cada una abre solo sus propias sedes.
- `config-local.bat` está en `.gitignore`: las credenciales **no se suben** al repositorio. Tampoco se versionan las carpetas `datos/` ni `datos-distribuido/`.
- Al abrir una sede, la ventana muestra el RabbitMQ, el usuario y la carpeta de datos en uso, y si se leyó `config-local.bat`. **Revisarlo antes de operar**: si una sede abre con otra carpeta de datos, verá datos distintos a los esperados.
- Las variables también pueden definirse como variables de entorno antes de abrir el `.bat`; `config-local.bat`, si existe, tiene prioridad.
- En la contraseña no usar los caracteres `!` ni `%`, porque los `.bat` los interpretan.

### Argumentos de la aplicación

La clase `convitec.configuracion.AplicacionConviTEC` recibe, en este orden:

1. Código de la sede.
2. Nombre de la sede.
3. Host o IP de RabbitMQ.
4. Puerto de RabbitMQ.
5. Usuario de RabbitMQ.
6. Contraseña de RabbitMQ.
7. Puerto del panel HTTP.
8. Carpeta base de datos locales.
9. Ruta del JSON del grafo.
10. Vértice de origen **exactamente igual al nombre usado en el grafo**.

## 5. Ejecutar en dos computadoras — defensa

**Topología sugerida** (distribución ilustrativa; las sedes pueden repartirse de otra forma):

| Equipo | Componentes que ejecuta |
| --- | --- |
| PC 1 | RabbitMQ, Liberia (`8081`), San José (`8083`) |
| PC 2 | Alajuela (`8082`), Limón (`8084`) |

1. Conectar ambas computadoras a la **misma red privada** (red local o **Tailscale**). En la PC 1 obtener su IP: `ipconfig` en red local, o la IP `100.x.y.z` que muestra Tailscale.
2. Iniciar RabbitMQ en la PC 1 y crear un **usuario dedicado** con permisos en el virtual host `/`. Permitir TCP `5672` únicamente desde la red privada.
3. Clonar o actualizar el proyecto en **ambas computadoras** y compilarlo localmente, usando las instrucciones del apartado 4. El JSON de rutas debe existir en cada equipo.
4. Con los `.bat`: crear `ConviTEC-sedes/config-local.bat` en **ambas** computadoras con la IP de la PC 1, el usuario dedicado y `CARPETA_DATOS=datos-distribuido` (sección 4, *Configuración de los `.bat`*). Con comandos manuales: sustituir `localhost` por la **IP de la PC 1**, `guest` / `guest` por las credenciales del usuario dedicado y `datos` por `datos-distribuido`.
5. Iniciar dos sedes en cada equipo, con sus respectivos códigos y puertos del apartado 4. Usar una terminal independiente por proceso.
6. Comprobar desde la PC 2 que RabbitMQ responde:

~~~powershell
# PC 2. Sustituir por la IPv4 real de la PC 1.
Test-NetConnection IP_PC_1 -Port 5672
~~~

7. Abrir los paneles de ambas computadoras y crear un producto en una sede. Consultar el catálogo global desde otra sede y registrar un pedido que utilice ese inventario.
8. Verificar descuentos de existencias, rechazo de un destino inalcanzable y recuperación al reiniciar una sede.

Desde un navegador en la propia computadora, utilizar `http://localhost:PUERTO/`. Desde el otro equipo, utilizar `http://IP_DE_ESE_EQUIPO:PUERTO/`, siempre dentro de la red privada y si el firewall permite el puerto. El servidor HTTP escucha en todas las interfaces, pero **no implementa autenticación**.

> **Estado de la demostración:** ya se probaron cuatro procesos independientes con RabbitMQ y el flujo manual de dos sedes en una computadora. La demostración **real en dos computadoras** sigue pendiente de validación presencial.

## 6. Ejecución en Linux/macOS

Con Java 21 y RabbitMQ accesible:

~~~bash
mkdir -p out
find src/main/java -name '*.java' -print0 | xargs -0 javac -encoding UTF-8 -cp 'lib/*' -d out
cp -R src/main/resources/. out/
java -cp 'out:lib/*' convitec.configuracion.AplicacionConviTEC ALA Alajuela localhost 5672 guest guest 8082 datos src/main/resources/rutas.json Alajuela
~~~

En una ejecución distribuida reemplazar el host y las credenciales como se explica en el apartado 5.

## 7. Uso del panel web

Cada sede dispone de sus propias consultas y formularios:

- **Administrar sede:** crear productos con código, nombre, descripción, categoría y precio; después agregar unidades al inventario local.
- **Inventario local:** consultar existencias de la sede.
- **Catálogo global:** consultar productos y disponibilidad conocida de otras sedes.
- **Registrar pedido:** indicar ID, destino y productos. Se permiten varios productos, **uno por línea**, con formato `codigo,cantidad,precio` y un máximo de **24 líneas**. El precio debe coincidir con el catálogo.
- **Cancelar pedido:** indicar el ID de un pedido **pendiente o confirmado**. Pide confirmación, libera sus reservas y lo quita de las rutas. Un pedido en entrega, entregado o ya cancelado no se puede cancelar. Si el pedido usó unidades de otra sede, esas unidades ya fueron trasladadas y quedan disponibles en la sede del pedido.
- **Pedidos:** historial completo y pendientes de entrega.
- **Rutas y entregas:** visualizar recorridos programados y solicitar una entrega por ID.
- **Ventas y estadísticas:** consultar historial, producto estrella y rendimiento.

Las entregas se ejecutan únicamente durante el minuto de salida de las **11:00** y **15:00**, según la zona `America/Costa_Rica`. Pulsar el botón de solicitud de entrega **fuera de horario no fuerza una venta** (salvo en modo demo, ver sección 4).

### Prueba manual reproducible (Alajuela y San José)

1. Iniciar **SJO** en `8083` y **ALA** en `8082`, conectadas al mismo RabbitMQ.
2. En San José crear producto: código `REM001`, nombre `Café`, categoría `Bebidas`, precio `1500`. Después agregar **10 unidades**.
3. En Alajuela abrir el catálogo global y comprobar que aparece `REM001` con disponibilidad en San José.
4. En Alajuela registrar el pedido `PED-001`, destino `Heredia` y línea de detalle `REM001,2,1500.00`.
5. Comprobar que se confirma por **₡3000** y que San José pasa de **10 a 8 unidades**.
6. Intentar `PED-002` con destino `Cañas` y detalle `REM001,1,1500.00`. Debe rechazarse por destino inalcanzable y mantener **8 unidades** en San José.
7. Detener ambas sedes con Enter y reiniciarlas con la **misma carpeta de datos**. Verificar que el catálogo, las existencias y los estados de pedidos se recuperan.

Utilizar IDs de producto y pedido nuevos si ya existen datos de una prueba anterior. Los pedidos confirmados **no cuentan como ventas entregadas** hasta que se ejecute su salida.

## 8. API HTTP

El frontend se sirve desde `src/main/resources/convitec/web/`. Las respuestas de la API son JSON con campos `codigo`, `mensaje` y `datos`.

| Método | Endpoint | Operación |
| --- | --- | --- |
| GET | `/api/estado` | Estado del servidor |
| GET | `/api/inventario` | Inventario local |
| GET | `/api/catalogo` | Catálogo global |
| POST | `/api/productos` | Crear un producto local |
| POST | `/api/inventario/unidades` | Agregar existencias |
| GET | `/api/pedidos` | Historial de pedidos |
| POST | `/api/pedidos` | Registrar y coordinar un pedido distribuido |
| POST | `/api/pedidos/cancelar` | Cancelar un pedido pendiente o confirmado (campo `id`) y liberar sus reservas |
| GET | `/api/pedidos/pendientes` | Pedidos no entregados |
| GET | `/api/entregas` | Entregas pendientes |
| POST | `/api/entregas` | Solicitar ejecución de una entrega programada |
| GET | `/api/rutas` | Recorridos programados |
| GET | `/api/rutas/siguiente` | Siguiente destino |
| GET | `/api/ventas` | Historial de ventas |
| GET | `/api/estadisticas` | Estadísticas por sede |

Las solicitudes POST utilizan `application/x-www-form-urlencoded`. Para pedidos, el campo `detalles` acepta líneas en formato `codigo,cantidad,precio`; alternativamente se admiten campos individuales para un producto. La validación y autorización de inventario permanecen en el backend.

**Códigos de respuesta de las operaciones POST:**

| Código | Significado |
| --- | --- |
| `200` / `201` | Operación procesada correctamente y guardada en disco cuando está activo el autoguardado de la aplicación |
| `202` | Pedido aceptado pero aún **pendiente**, cuando el controlador no pudo confirmarlo; no representa una entrega ni una venta |
| `400` | Formulario inválido o campo faltante |
| `404` | Pedido inexistente (`/api/pedidos/cancelar`) |
| `405` | Método no permitido |
| `409` | Operación rechazada por una regla del negocio (pedido duplicado, sin existencias, destino inalcanzable, pedido que ya no se puede cancelar…) |
| `413` | Formulario demasiado grande (límite de 16 KiB para el cuerpo del POST) |
| `500` | Error interno, o la operación se aplicó en memoria pero **no pudo guardarse en disco**. En ese caso no repetirla: revisar la consola de la sede y la carpeta de datos |

## 9. Compilar y ejecutar pruebas

En PowerShell, desde la raíz del repositorio:

~~~powershell
# Compilar producción y pruebas.
New-Item -ItemType Directory -Force out | Out-Null
$archivos = Get-ChildItem src/main/java,src/test/java -Recurse -Filter *.java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -cp "lib/*" -d out $archivos
Copy-Item src/main/resources/* out/ -Recurse -Force

# Las pruebas distribuidas requieren RabbitMQ disponible.
$env:CONVITEC_REQUIERE_RABBITMQ = "true"

java -cp "out;lib/*" convitec.web.PruebaFlujoDistribuidoHTTP
java -cp "out;lib/*" convitec.web.PruebaCancelacionYGuardadoWeb
java -cp "out;lib/*" convitec.configuracion.PruebaCuatroProcesosWeb
java -cp "out;lib/*" convitec.rutas.PruebaSalidasAutomaticas
java -cp "out;lib/*" convitec.rutas.PruebaReanudarEnEntrega
java -cp "out;lib/*" convitec.ventas.PruebaEstadisticasVentas
java -cp "out;lib/*" convitec.persistencia.PruebaPersistenciaRendimiento
java -cp "out;lib/*" convitec.persistencia.PruebaRecuperacionSnapshot
~~~

**Verificaciones automatizadas:** los resultados detallados a continuación constan en las ejecuciones CI y pruebas de integración de la versión incorporada a `main`. La ejecución más reciente verificada de `main` es del **3 de diciembre de 2026** (ver enlace de GitHub Actions más abajo):

| Prueba | Resultado comprobado |
| --- | --- |
| `PruebaFlujoDistribuidoHTTP` | **21/21**, incluye cancelar desde la web un pedido con abastecimiento remoto; sin errores de `basicAck` al finalizar |
| `PruebaCancelacionYGuardadoWeb` | **27/27**: cancelación (200/404/409/405), liberación de reservas, salida de la planificación, y respuesta 500 cuando el guardado en disco falla |
| `PruebaCuatroProcesosWeb` | **19/19** |
| `PruebaSalidasAutomaticas` | **10/10** |
| `PruebaReanudarEnEntrega` | **13/13** |
| `PruebaEstadisticasVentas` y `PruebaPersistenciaRendimiento` | Ejecutadas correctamente de forma local |
| Persistencia manual de ALA/SJO | Inventario, pedidos y catálogo recuperados tras reiniciar |

**Pruebas manuales con LIB, SJO, LIM y sedes extra (2 de diciembre de 2026), iniciadas con `ConviTEC-sedes/`:**

| Prueba | Resultado comprobado |
| --- | --- |
| Persistencia al cerrar y reabrir una sede | Productos, unidades, reservas, pedidos y ventas se conservan |
| Pedido con productos de otra sede | Las unidades se reservan en la sede proveedora y el catálogo muestra la información del producto |
| Modo demo | "Solicitar ejecución" entrega de inmediato y registra la venta en la sede del pedido |
| Modo normal fuera de horario | No entrega ni registra venta |
| Modo normal a las 11:00 y 15:00 | La salida ocurre sola; pedido con varios productos entregado y venta de ₡5000 registrada |
| Misma salida dos veces en el día | No se repite (protección contra entregas duplicadas) |
| Destino inválido (`Limon` sin tilde) y ID de pedido repetido | Rechazados sin reservar unidades |
| Producto estrella | El producto con más ingresos (TV, ₡450 000) |
| Pedidos de menor rendimiento | Chicle a Limón: ₡750 / 180 min = ₡4,17 por minuto, menor que TV a Heredia (₡22 500 por minuto) |

Las cinco primeras pruebas suman **90 verificaciones correctas y 0 fallidas**, sin contar las restantes suites ni las pruebas manuales.

**Integración continua:** el workflow `.github/workflows/etapa2-integracion.yml` compila producción y pruebas con Java 21, utiliza RabbitMQ 3 en GitHub Actions y ejecuta las clases de prueba con método `main`. La ejecución verificada del commit `f49119e` de `main` terminó **correctamente**: [GitHub Actions — main (3 de diciembre de 2026)](https://github.com/rodriguez0303/Proyecto2_Algoritmos1/actions/runs/47036215445). Se ejecutaron **69 clases de prueba, 0 fallidas**; sus verificaciones individuales pueden ser varias por clase.

Los avisos `SLF4J: Defaulting to no-operation (NOP) logger implementation` pueden aparecer en algunas pruebas: indican falta de un backend de logging, no necesariamente un fallo de integración.

## 10. Organización del proyecto

| Ruta | Responsabilidad |
| --- | --- |
| `src/main/java/convitec/estructuras/` | Estructuras de datos propias, como el árbol AVL y listas |
| `src/main/java/convitec/inventario/` | Existencias locales y catálogo global |
| `src/main/java/convitec/coordinacion/` | Reservas y abastecimiento entre sedes |
| `src/main/java/convitec/mensajeria/` | RabbitMQ y mensajes de inventario |
| `src/main/java/convitec/pedidos/` | Ciclo de vida y estados de pedidos |
| `src/main/java/convitec/rutas/` | Grafo, Dijkstra y planificador de entregas |
| `src/main/java/convitec/ventas/` | Ventas y estadísticas |
| `src/main/java/convitec/persistencia/` | Guardado, restauración y recuperación |
| `src/main/java/convitec/configuracion/` | Inicio, configuración y cierre de sedes |
| `src/main/java/convitec/web/` | API HTTP y servicio web |
| `src/main/resources/convitec/web/` | Interfaz HTML/CSS/JS |
| `src/main/resources/rutas.json` | Red de distribución |
| `src/test/java/` | Pruebas automatizadas |
| `docs/` | Documentación final en Word, documentos técnicos y diagramas UML (`docs/uml/`) |
| `ConviTEC-sedes/` | Archivos `.bat` para compilar e iniciar sedes con doble clic |

### Documentación final

El documento final del equipo **ya está incorporado a `main`**: [`docs/Documentacion_proyecto_2_FINALFinal.docx`](docs/Documentacion_proyecto_2_FINALFinal.docx). Incluye la documentación entregada por el equipo; **su cobertura exacta de los apartados DI1–DI4 debe cotejarse contra el enunciado antes de la entrega**, ya que la presencia del archivo por sí sola no demuestra su contenido.

### Diagrama UML de clases

El diagrama UML completo de las entidades principales y sus relaciones está en [`docs/uml/`](docs/uml/):

- Imagen: [`docs/uml/DiagramaUML_ConviTECfinal.svg`](docs/uml/DiagramaUML_ConviTECfinal.svg)
- Código fuente PlantUML: [`docs/uml/DiagramaUML_ConviTEC.puml`](docs/uml/DiagramaUML_ConviTEC.puml) (se puede regenerar con PlantUML o abrir en https://www.plantuml.com/plantuml)

![Diagrama UML de clases de ConviTEC](docs/uml/DiagramaUML_ConviTECfinal.svg)

### UML simplificado de integración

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

Esta vista es **resumida** y muestra solo cómo se conectan los módulos al iniciar una sede. El detalle de atributos, métodos y relaciones está en el diagrama UML de clases anterior. **Antes de la entrega**, conviene actualizar el PlantUML y regenerar el SVG para reflejar los métodos añadidos recientemente, por ejemplo `ServicioWeb.cancelarPedido()`, `PlanificadorEntregas.retirarPedido()` y `AplicacionConviTEC.guardarDatos()`.

## 11. Pendientes y limitaciones conocidas

- **Demostración física:** validar cuatro sedes distribuidas en **al menos dos computadoras** con RabbitMQ real y una red privada.
- **Verificación del documento de diseño (DI1–DI4):** el archivo final ya está en `docs/`; revisar que cubra los requerimientos con identificador, al menos dos alternativas de solución con diagrama, comparativa, selección, diseño de la solución y validación, según el enunciado.
- **UML actualizado:** revisar la correspondencia entre el diagrama PlantUML/SVG y los métodos añadidos en los últimos commits.
- **Seguridad:** el servidor HTTP actual no tiene autenticación; usarlo exclusivamente en una red de confianza.
- **Consistencia distribuida:** la recuperación local de archivos y las reservas por mensajes están implementadas y probadas, pero esto no equivale a una transacción ACID global entre todas las sedes.
- **Registro de eventos:** el aviso del logger SLF4J puede limpiarse incorporando una implementación compatible, sin ser requisito para ejecutar las funcionalidades ya verificadas.

**Estado de integración:** la programación y la documentación final ya se fusionaron en `main` mediante las PR [#19](https://github.com/rodriguez0303/Proyecto2_Algoritmos1/pull/19) y [#20](https://github.com/rodriguez0303/Proyecto2_Algoritmos1/pull/20). Antes de la entrega, validar las condiciones de la defensa y comprobar que el documento y los diagramas correspondan a la versión final.
