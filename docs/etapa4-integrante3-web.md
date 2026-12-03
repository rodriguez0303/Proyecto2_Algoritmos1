# Etapa 4 — Integrante 3: Servidor e interfaz web

## Responsabilidad y entregables

- **ServidorWeb**: servidor HTTP por sede, rutas, archivos estáticos, CORS, iniciar/detener.
- **ControladorWeb**: adapta solicitudes HTTP a ServicioWeb sin duplicar lógica de pedidos, inventario, rutas o ventas.
- **RespuestaWeb**: códigos HTTP, mensajes y datos JSON con escape correcto de cadenas.
- **Interfaz**: src/main/resources/convitec/web/index.html, app.css, app.js, sin bibliotecas externas.
- **Pruebas**: src/test/java/convitec/web/PruebaServidorWeb.java, con solicitudes HTTP reales.

El UML representa solicitudes/respuestas con tipos conceptuales HttpRequest y HttpResponse. Como el proyecto no usa un framework HTTP, se usa com.sun.net.httpserver.HttpExchange (JDK 21) para la petición y RespuestaWeb para la respuesta. Se conservan los nombres principales de los tres controladores.

## Integración con el Integrante 2

El inicializador de la sede, que desarrolla Luis, debe construir un ServicioWeb con las dependencias ya inicializadas de la sede y pasárselo al servidor:

~~~java
ServidorWeb servidor = new ServidorWeb(puerto, "/", servicioWeb);
servidor.iniciar();
System.out.println("Panel: http://localhost:" + servidor.getPuerto() + "/");
// Al cerrar la sede, después de guardar datos:
servidor.detener();
~~~

**No** se modifica Main.java ni se simula la recuperación de datos; eso corresponde a InicializadorSede y AplicacionConviTEC. ServidorWeb nunca toca los archivos de persistencia ni se comunica directamente con RabbitMQ. Se puede usar un contexto distinto de raíz, por ejemplo /sede.

## Compilación y recursos

~~~bash
mkdir -p out
find src/main/java src/test/java -name '*.java' -print0 | xargs -0 javac -encoding UTF-8 -cp 'lib/*' -d out
cp -R src/main/resources/* out/
java -cp 'out:lib/*' convitec.web.PruebaServidorWeb
~~~

En Windows, usar out;lib/* como classpath. Si se ejecuta desde la raíz del repositorio, el servidor puede leer el HTML, CSS y JS desde src/main/resources aunque no se hayan copiado al classpath.

## Endpoints

Toda respuesta JSON tiene codigo, mensaje y datos; los métodos heredados de ServicioWeb devuelven texto dentro de datos.resultado. Ejemplo:

~~~json
{"codigo":200,"mensaje":"OK","datos":{"resultado":"INVENTARIO LOCAL\n..."}}
~~~

| Método | Ruta | Descripción |
| --- | --- | --- |
| GET | /api/estado | Salud del servidor |
| GET | /api/catalogo | Catálogo y disponibilidad global |
| GET | /api/inventario | Inventario local |
| GET | /api/pedidos | Historial de pedidos |
| GET | /api/pedidos/pendientes | Pedidos pendientes |
| GET | /api/entregas | Entregas pendientes |
| GET | /api/rutas | Recorridos Dijkstra |
| GET | /api/rutas/siguiente | Próximo destino |
| GET | /api/ventas | Historial de ventas |
| GET | /api/estadisticas | Estadísticas |
| POST | /api/pedidos | Registrar y confirmar pedido |
| POST | /api/entregas | Solicitar ejecución de entrega |

Las peticiones POST utilizan Content-Type: application/x-www-form-urlencoded; charset=UTF-8.

Ejemplos:

~~~text
id=P-001&destino=Heredia&codigoProducto=P001&cantidad=2&precioUnitario=1500.00
idEntrega=ENT-...
~~~

El precio unitario debe coincidir con el catálogo, y ServicioWeb lo valida. El formulario web actual registra un detalle por pedido; el dominio Pedido y ServicioWeb pueden operar con varios detalles desde Java. El tamaño máximo del cuerpo es 16 KiB; las solicitudes no válidas se rechazan.

Los turnos son 11:00 y 15:00: el servidor solicita la ejecución al planificador, pero no fuerza ventas fuera de horario ni implementa aún un programador automático. Ese mecanismo se integrará con la configuración y el inicio de sedes.

## CORS y seguridad

- Misma procedencia por defecto; no se habilitan otros orígenes.
- Para desarrollo con otro origen, establecer CONVITEC_CORS_ORIGEN a un origen HTTP(S) exacto, por ejemplo http://localhost:4200.
- OPTIONS responde 204; rutas inexistentes 404, métodos inválidos 405.
- Se limita el tamaño del cuerpo, se escapan las cadenas de JSON, y el frontend presenta resultados mediante textContent, nunca mediante innerHTML.
- El servidor incorpora cabeceras nosniff, protección contra frames y política CSP.
- Esta etapa no contempla autenticación. Ejecutar únicamente en una red local de confianza y no publicar la API directamente en Internet.

## Límites y responsabilidades

1. Integrante 1: reservas distribuidas y abastecimiento remoto (CoordinadorReservas, AsignacionInventario, CoordinadorAbastecimiento). La API actual reutiliza ServicioWeb y su gestor local.
2. Integrante 2: configuración por sede, recuperación de archivos, ejecución automática de turnos, arranque/apagado (ConfiguracionSede, InicializadorSede, AplicacionConviTEC).
3. Integrante 3: servidor HTTP, endpoints, respuestas JSON e interfaz responsiva implementados en este cambio.

La persistencia del historial del planificador y el guardado de múltiples archivos ante una interrupción quedan pendientes de integración final.
