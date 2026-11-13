# ConviTEC — Contratos de la etapa inicial

**Curso:** CE1103 — Algoritmos y Estructuras de Datos 1  
**Proyecto:** ConviTEC — Inventario distribuido y sistema de pedidos  
**Lenguaje:** Java  
**Estado:** Contratos iniciales aprobados por los tres integrantes.

---

## 1. Objetivo

Establecer los contratos de programación y las convenciones compartidas para el desarrollo inicial de ConviTEC.

Estos acuerdos permitirán que los tres integrantes trabajen en módulos separados, utilizando nombres de clases, métodos y tipos de datos compatibles.

Cada integrante será responsable de implementar y probar su módulo después de realizar la distribución del trabajo.

## 2. Organización de módulos

### Par 1 — Gestión de sedes e inventarios

**Clases:**
- `Sede`
- `Inventario`
- `ExistenciaProducto`

**Responsabilidades:**
- Representar las sedes de ConviTEC.
- Administrar las existencias locales.
- Consultar la disponibilidad de productos.
- Incorporar nuevas unidades.
- Reservar y liberar cantidades de productos.
- Mantener la consistencia del inventario local.

### Par 2 — Productos y estructura jerárquica

**Clases:**
- `Producto`
- `ArbolAVL`
- `NodoAVL`

**Responsabilidades:**
- Representar los productos comercializados.
- Almacenar los productos mediante una estructura jerárquica.
- Implementar las operaciones de búsqueda, inserción y eliminación.
- Mantener el balance del árbol AVL.
- Gestionar los códigos únicos de productos.

### Par 3 — Gestión de pedidos

**Clases:**
- `Pedido`
- `DetallePedido`
- `EstadoPedido`
- `ListaEnlazada`
- `NodoLista`

**Responsabilidades:**
- Representar los pedidos registrados.
- Administrar los detalles de cada pedido.
- Controlar los estados de los pedidos.
- Implementar una lista enlazada propia.
- Permitir el almacenamiento y consulta de pedidos.

## 3. Contratos de clases

Los siguientes métodos constituyen la interfaz pública mínima acordada. Cada integrante podrá incorporar métodos auxiliares internos cuando sean necesarios, sin alterar los contratos compartidos.

### 3.1. Producto

Paquete: `convitec.modelo`

Implementa: `Identificable`

**Métodos públicos:**
- `getCodigo(): String`
- `getNombre(): String`
- `getPrecio(): BigDecimal`

El código identifica de manera única cada producto.

### 3.2. Inventario

Paquete: `convitec.inventario`

**Métodos públicos:**
- `consultarDisponibles(String codigo): int`
- `reservarProducto(String codigo, int cantidad): boolean`
- `liberarReserva(String codigo, int cantidad): void`

**Comportamiento esperado:**

`consultarDisponibles` devuelve la cantidad de unidades disponibles para nuevas reservas.

`reservarProducto` devuelve `true` cuando puede reservar la cantidad solicitada y `false` cuando el producto no existe, la cantidad es inválida o no hay suficientes unidades.

`liberarReserva` permite liberar unidades previamente reservadas. No puede producir cantidades reservadas negativas.

Las reservas deben distinguirse de las existencias totales para evitar utilizar unidades comprometidas por otros pedidos.

### 3.3. Sede

Paquete: `convitec.modelo`

**Métodos públicos:**
- `getCodigo(): String`
- `getNombre(): String`
- `getInventario(): Inventario`

Cada sede administra su propio inventario y posee un identificador único.

### 3.4. Pedido

Paquete: `convitec.modelo`

**Métodos públicos:**
- `getId(): String`
- `getDestino(): String`
- `getEstado(): EstadoPedido`
- `agregarDetalle(DetallePedido detalle): void`

Cada pedido tiene un identificador único y contiene uno o varios productos solicitados.

### 3.5. DetallePedido

Paquete: `convitec.modelo`

**Métodos públicos:**
- `getCodigoProducto(): String`
- `getCantidad(): int`
- `getPrecioUnitario(): BigDecimal`

El precio unitario debe conservar el valor correspondiente al momento de registrar el pedido.

### 3.6. ArbolAVL

Paquete: `convitec.estructuras`

**Definición genérica:**

`ArbolAVL<T extends Identificable>`

**Métodos públicos:**
- `insertar(T elemento): boolean`
- `buscar(String codigo): T`
- `eliminar(String codigo): boolean`

**Comportamiento esperado:**
- Los elementos se ordenan por su código mediante comparación lexicográfica.
- No se permiten códigos duplicados.
- `insertar` devuelve `false` si el código ya existe.
- `buscar` devuelve `null` si el código no existe.
- `eliminar` devuelve `false` si no encuentra el elemento.
- El árbol debe mantenerse balanceado mediante las rotaciones correspondientes.

### 3.7. ListaEnlazada

Paquete: `convitec.estructuras`

**Definición genérica:**

`ListaEnlazada<T>`

**Métodos públicos:**
- `agregar(T elemento): void`
- `obtener(int indice): T`
- `tamanio(): int`
- `estaVacia(): boolean`

La lista deberá implementar sus propios nodos y sus operaciones de almacenamiento y recorrido.

No se utilizarán colecciones nativas de Java como sustitutos.

## 4. Interfaz compartida Identificable

Paquete: `convitec.contratos`

**Definición:**

`public interface Identificable`

**Método obligatorio:**

`getCodigo(): String`

Esta interfaz establece que un objeto posee un código único de identificación.

La clase `Producto` implementará `Identificable`.

El árbol AVL utilizará este contrato para obtener y comparar los códigos de los elementos.

`Identificable` forma parte de la base común del proyecto y no pertenece exclusivamente a ninguno de los tres pares.

## 5. Convenciones generales

1. El proyecto se desarrollará utilizando Java y programación orientada a objetos.
2. Los nombres de paquetes se escribirán en minúsculas.
3. Los nombres de clases utilizarán PascalCase.
4. Los atributos y métodos utilizarán camelCase.
5. Los precios y montos monetarios se representarán mediante `BigDecimal`.
6. Las cantidades de productos se representarán mediante `int`.
7. Los códigos identificadores utilizarán `String`.
8. Las estructuras de datos deberán ser implementadas por los integrantes.
9. No se utilizarán `ArrayList`, `LinkedList`, `TreeMap`, `HashMap` ni otras colecciones nativas para administrar los datos del sistema.
10. Se podrán utilizar arreglos nativos para desarrollar estructuras propias.
11. Cada módulo deberá manejar entradas inválidas y casos especiales.
12. Los métodos públicos compartidos respetarán las firmas acordadas.
13. Los cambios en contratos compartidos deberán ser comunicados y aprobados por el equipo.

## 6. Organización de Git

El repositorio utilizará las siguientes ramas:

| Rama | Propósito |
|---|---|
| `main` | Versión estable del proyecto |
| `development` | Integración de módulos |
| `jose-miguel` | Desarrollo individual de José Miguel |
| `jose` | Desarrollo individual de José |
| `luis` | Desarrollo individual de Luis |

**Flujo de trabajo:**

1. Cada integrante desarrolla en su rama personal.
2. Los cambios se registran mediante commits descriptivos.
3. Los módulos se prueban antes de integrarse.
4. La integración se realiza mediante Pull Requests hacia `development`.
5. Las versiones estables pasan de `development` a `main`.

Cada integrante deberá realizar al menos cinco commits significativos durante el proyecto.

## 7. Dependencias entre módulos

Los módulos tendrán las siguientes dependencias:

- `Inventario` utilizará las clases de productos y sus estructuras de almacenamiento.
- `Sede` tendrá acceso a su inventario local.
- `Pedido` almacenará objetos `DetallePedido`.
- `Producto` implementará `Identificable`.
- `ArbolAVL` utilizará `Identificable` para obtener los códigos.
- `ListaEnlazada` podrá almacenar diferentes tipos de objetos.

Los integrantes deberán utilizar los contratos compartidos y evitar acceder directamente a los detalles internos de los módulos ajenos.

## 8. Alcance de la base común

La base común incluye:

- Estructura inicial de paquetes Java.
- Clase principal `Main`.
- Interfaz compartida `Identificable`.
- Documento de contratos.
- Configuración básica de Git.

**No incluye las implementaciones de los módulos individuales.**

Las funcionalidades de inventario, árbol AVL, pedidos y listas enlazadas se desarrollarán después de la distribución del trabajo.

## 9. Decisiones para etapas posteriores

La implementación de ConviTEC también requerirá definir:

- Comunicación entre sedes mediante mensajes.
- Identificadores de reservas y solicitudes distribuidas.
- Confirmación y cancelación de reservas.
- Persistencia local de la información.
- Representación del grafo mediante matriz de adyacencia.
- Implementación de Dijkstra.
- Planificación de entregas.
- Registro de ventas y estadísticas.
- Integración del frontend web.

Estas decisiones se desarrollarán en etapas posteriores y no forman parte de la implementación de la base común inicial.

## 10. Aprobación

Los tres integrantes han revisado y aceptado los contratos iniciales.

Los métodos y convenciones aquí establecidos serán la referencia para comenzar el desarrollo individual después de la rifa.

Los constructores, atributos internos y métodos auxiliares no especificados serán responsabilidad del integrante asignado, siempre que se mantenga la compatibilidad con los contratos compartidos.

---

**Estado final: Base común definida y aprobada. Implementaciones individuales pendientes de asignación.**