# Seller Dashboard — Documentación Completa del Proyecto

> Versión: 1.0.0  
> Stack: Java 17 + Spring Boot 3.2 (Backend) · React 18 + Vite + Ant Design (Frontend)  
> Base de datos: H2 en memoria (modo desarrollo)

---

## Índice

1. [Descripción General](#1-descripción-general)
2. [Stack Tecnológico](#2-stack-tecnológico)
3. [Requisitos y Arranque](#3-requisitos-y-arranque)
4. [Estructura del Proyecto](#4-estructura-del-proyecto)
5. [Backend — Modelo de Datos](#5-backend--modelo-de-datos)
6. [Backend — Repositorios](#6-backend--repositorios)
7. [Backend — Servicios](#7-backend--servicios)
8. [Backend — Controladores REST](#8-backend--controladores-rest)
9. [Backend — DTOs](#9-backend--dtos)
10. [Backend — Sistema de Notificaciones](#10-backend--sistema-de-notificaciones)
11. [Backend — Configuración](#11-backend--configuración)
12. [Frontend — Punto de Entrada](#12-frontend--punto-de-entrada)
13. [Frontend — App y Routing](#13-frontend--app-y-routing)
14. [Frontend — API Client](#14-frontend--api-client)
15. [Frontend — Páginas](#15-frontend--páginas)
16. [Frontend — Componentes](#16-frontend--componentes)
17. [Frontend — Estilos](#17-frontend--estilos)
18. [API Endpoints (Referencia Rápida)](#18-api-endpoints-referencia-rápida)
19. [Algoritmo de Prioridad](#19-algoritmo-de-prioridad)
20. [Order Lifecycle](#20-order-lifecycle)
21. [Tests](#21-tests)

---

## 1. Descripción General

Aplicación full-stack para que **vendedores** (sellers) gestionen sus órdenes y respondan preguntas de compradores desde un solo lugar.

Funcionalidades clave:

- Listado de órdenes con filtros por estado, fecha y comprador
- Detalle de orden con items, total y preguntas asociadas
- Transiciones de estado validadas (lifecycle finito)
- Sistema de preguntas con cola de prioridad automatizada
- Notificaciones multicanal (email activo, Slack/SMS como stubs)
- Dashboard con métricas (órdenes totales, revenue, preguntas abiertas)

---

## 2. Stack Tecnológico

### Backend

| Tecnología | Versión | Propósito |
|---|---|---|
| Java | 17 | Lenguaje |
| Spring Boot | 3.2.4 | Framework |
| Spring Data JPA | — | Persistencia / ORM |
| H2 Database | — | BD en memoria (dev) |
| Lombok | — | Reducción de boilerplate |
| Gradle | — | Build tool |
| JUnit 5 + Mockito | — | Tests |

### Frontend

| Tecnología | Versión | Propósito |
|---|---|---|
| React | 18.3.1 | UI library |
| Vite | 5.3.1 | Bundler / dev server |
| Ant Design | 5.17.0 | Design system |
| React Router | 6.23.1 | Routing SPA |
| Axios | 1.7.2 | HTTP client |
| dayjs | 1.11.11 | Fechas / relative time |
| Vitest | 1.6.0 | Test runner (futuro) |

---

## 3. Requisitos y Arranque

### Prerrequisitos

- Java 17+
- Node.js 18+

### Arranque conjunto (recomendado)

```bash
cd frontend
npm install
npm start
```

Esto levanta:
- **Backend** en `http://localhost:8080`
- **Frontend** en `http://localhost:3000`

### Arranque por separado

```bash
# Backend
cd backend
./gradlew bootRun

# Frontend
cd frontend
npm run dev
```

### H2 Console

`http://localhost:8080/h2-console` · JDBC URL: `jdbc:h2:mem:sellerdb` · sin password

---

## 4. Estructura del Proyecto

```
dashboard_sellers/
├── README.md
├── DOCUMENTATION.md              ← este archivo
├── .claude/settings.local.json   # Config local de Claude AI
│
├── backend/                      # Proyecto Gradle (Java 17)
│   ├── build.gradle
│   ├── settings.gradle
│   ├── gradlew
│   └── src/
│       ├── main/
│       │   ├── resources/application.yml
│       │   └── java/com/dashboard/
│       │       ├── SellerDashboardApplication.java
│       │       ├── config/          # CorsConfig, DataSeeder, GlobalExceptionHandler
│       │       ├── api/
│       │       │   ├── controller/  # OrderController, QuestionController, SellerController
│       │       │   └── dto/         # 7 clases DTO
│       │       ├── domain/
│       │       │   ├── model/       # 7 entidades JPA + enums
│       │       │   ├── repository/  # 4 interfaces JpaRepository
│       │       │   └── service/     # OrderService, QuestionService, PriorityCalculator
│       │       └── infrastructure/
│       │           └── notification/ # NotificationChannel (interface), Email, Slack, Sms, NotificationService
│       └── test/                    # 5 clases de test (~55 tests)
│           └── java/com/dashboard/
│               ├── SellerDashboardApplicationTest.java   # Integration tests (15 tests)
│               ├── domain/service/
│               │   ├── OrderServiceTest.java             # Unit tests (8 tests)
│               │   ├── QuestionServiceTest.java          # Unit tests (10 tests)
│               │   └── PriorityCalculatorTest.java       # Unit tests (15 tests)
│               └── infrastructure/notification/
│                   └── NotificationServiceTest.java      # Unit tests (7 tests)
│
└── frontend/                     # Proyecto Vite + React
    ├── package.json
    ├── vite.config.js
    ├── index.html
    ├── .npmrc
    └── src/
        ├── main.jsx              # Entry point React
        ├── App.jsx               # Layout + Router
        ├── api/client.js         # Axios instance + API functions
        ├── styles/global.css     # Estilos globales
        ├── pages/
        │   ├── OrdersPage.jsx        # Listado de órdenes
        │   ├── OrderDetailPage.jsx   # Detalle de orden + preguntas
        │   └── PriorityQueuePage.jsx # Cola de prioridad de preguntas
        └── components/
            ├── StatusTag.jsx     # Tags coloreados para estados
            ├── PriorityBadge.jsx # Badge de prioridad con score
            └── ReplyModal.jsx    # Modal para responder preguntas
```

---

## 5. Backend — Modelo de Datos

### Diagrama de Relaciones

```
Seller (1) ──── (N) Order
Order  (1) ──── (N) OrderItem
OrderItem (N) ── (1) Product
Order  (1) ──── (N) Question
Question (1) ─── (1) Answer (opcional)
Product (N) ──── (1) Seller
```

### Entidades JPA

#### `Seller`

| Campo | Tipo | Restricción |
|---|---|---|
| id | Long | PK, auto |
| name | String | NOT NULL |
| email | String | NOT NULL, UNIQUE |

#### `Product`

| Campo | Tipo | Restricción |
|---|---|---|
| id | Long | PK, auto |
| name | String | NOT NULL |
| description | String | — |
| basePrice | BigDecimal | NOT NULL |
| category | String | — |
| seller | Seller (ManyToOne) | NOT NULL, LAZY |

#### `Order`

| Campo | Tipo | Restricción |
|---|---|---|
| id | Long | PK, auto |
| buyerName | String | NOT NULL |
| buyerEmail | String | NOT NULL |
| status | OrderStatus (Enum) | NOT NULL |
| createdAt | LocalDateTime | NOT NULL |
| seller | Seller (ManyToOne) | NOT NULL, LAZY |
| items | List\<OrderItem\> (OneToMany) | Cascade ALL, orphanRemoval |
| questions | List\<Question\> (OneToMany) | Cascade ALL, orphanRemoval |

- Método calculado: `getTotal()` = suma de `(unitPrice × quantity)` de todos los items

#### `OrderItem`

| Campo | Tipo | Restricción |
|---|---|---|
| id | Long | PK, auto |
| order | Order (ManyToOne) | NOT NULL, LAZY |
| product | Product (ManyToOne) | NOT NULL, EAGER |
| quantity | Integer | NOT NULL |
| unitPrice | BigDecimal | NOT NULL |

#### `Question`

| Campo | Tipo | Restricción |
|---|---|---|
| id | Long | PK, auto |
| order | Order (ManyToOne) | NOT NULL, LAZY |
| referencedProduct | Product (ManyToOne) | nullable, EAGER |
| buyerName | String | NOT NULL |
| text | String (TEXT) | NOT NULL |
| status | QuestionStatus (Enum) | NOT NULL |
| priority | Priority (Enum) | NOT NULL |
| priorityScore | Double | NOT NULL |
| createdAt | LocalDateTime | NOT NULL |
| answer | Answer (OneToOne) | Cascade ALL, nullable |

#### `Answer`

| Campo | Tipo | Restricción |
|---|---|---|
| id | Long | PK, auto |
| question | Question (OneToOne) | NOT NULL, LAZY |
| text | String (TEXT) | NOT NULL |
| answeredAt | LocalDateTime | NOT NULL |

### Enums

**`OrderStatus`**: `NEW`, `CONFIRMED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED`

**`QuestionStatus`**: `OPEN`, `IN_PROGRESS`, `RESOLVED`

**`Priority`**: `LOW`, `MEDIUM`, `HIGH`, `CRITICAL`

---

## 6. Backend — Repositorios

### `SellerRepository`

- Extiende `JpaRepository<Seller, Long>`
- Sin métodos adicionales

### `ProductRepository`

- Extiende `JpaRepository<Product, Long>`
- `findBySellerId(Long sellerId)`

### `OrderRepository`

- Extiende `JpaRepository<Order, Long>`
- **`findWithFilters(sellerId, status, dateFrom, dateTo, buyer)`**: JPQL con `LEFT JOIN FETCH` items y productos. Filtros opcionales por estado, rango de fecha y búsqueda por nombre/email de comprador (LIKE case-insensitive). Ordenado por `createdAt DESC`.

### `QuestionRepository`

- Extiende `JpaRepository<Question, Long>`
- **`findByOrderId(orderId)`**: JPQL con `LEFT JOIN FETCH` referencedProduct y answer. Ordenado por `createdAt DESC`.
- **`findUnresolvedBySellerId(sellerId)`**: JPQL con múltiples joins para traer orden, items y productos. Filtra preguntas no resueltas (`status != RESOLVED`). Ordenado por `priorityScore DESC, createdAt ASC`.

---

## 7. Backend — Servicios

### `OrderService`

**Dependencia**: `OrderRepository`

**Métodos**:

| Método | Descripción |
|---|---|
| `findOrders(sellerId, status, dateFrom, dateTo, buyer)` | Busca órdenes con filtros (solo lectura) |
| `findById(id)` | Busca por ID, lanza `NoSuchElementException` si no existe |
| `updateStatus(orderId, newStatus)` | Cambia estado validando transiciones permitidas |
| `getValidTransitions()` | Retorna el mapa completo de transiciones válidas |

**Lógica de transiciones** (mapeo `Map<OrderStatus, Set<OrderStatus>>`):

```
NEW       → CONFIRMED, CANCELLED
CONFIRMED → PROCESSING, CANCELLED
PROCESSING→ SHIPPED, CANCELLED
SHIPPED   → DELIVERED
DELIVERED → (ninguna)
CANCELLED → (ninguna)
```

Transiciones inválidas retornan HTTP 409 (Conflict) con mensaje descriptivo.

### `QuestionService`

**Dependencias**: `QuestionRepository`, `PriorityCalculator`, `NotificationService`

**Métodos**:

| Método | Descripción |
|---|---|
| `findByOrderId(orderId)` | Preguntas de una orden |
| `findUnresolved(sellerId)` | Preguntas no resueltas ordenadas por prioridad |
| `create(order, referencedProduct, buyerName, text)` | Crea pregunta, calcula prioridad, guarda, notifica si es alta prioridad |
| `reply(questionId, replyText)` | Responde y marca como RESOLVED. Rechaza si ya está resuelta |
| `updateStatus(questionId, newStatus)` | Cambia estado manualmente |

### `PriorityCalculator`

**Anotación**: `@Component` (no es servicio transaccional)

Calcula un score de 0 a 100 usando 4 señales (ver [sección 19](#19-algoritmo-de-prioridad) para detalle completo).

---

## 8. Backend — Controladores REST

### `OrderController` — `/api/orders`

| Método | Ruta | Parámetros | Descripción |
|---|---|---|---|
| GET | `/api/orders` | `sellerId` (req), `status`, `dateFrom`, `dateTo`, `buyer` (opc) | Lista órdenes filtradas |
| GET | `/api/orders/{id}` | — | Detalle de una orden |
| PATCH | `/api/orders/{id}/status` | Body: `{ "status": "..." }` | Cambia estado (validado) |
| GET | `/api/orders/statuses` | — | Mapa de transiciones válidas |

### `QuestionController` — rutas mixtas

| Método | Ruta | Parámetros | Descripción |
|---|---|---|---|
| GET | `/api/orders/{orderId}/questions` | — | Preguntas de una orden |
| POST | `/api/orders/{orderId}/questions` | Body: `{ "buyerName", "text", "referencedProductId"? }` | Crea pregunta |
| POST | `/api/questions/{id}/reply` | Body: `{ "text" }` | Responde y resuelve |
| GET | `/api/questions/unresolved` | `sellerId` (req) | Preguntas no resueltas ordenadas por prioridad |

### `SellerController` — `/api/sellers`

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/sellers` | Lista todos los vendedores |

### Manejo de errores (GlobalExceptionHandler)

| Excepción | Código HTTP | Formato respuesta |
|---|---|---|
| `NoSuchElementException` | 404 | `{ "error": "mensaje" }` |
| `IllegalStateException` | 409 | `{ "error": "mensaje" }` |
| `MethodArgumentNotValidException` | 400 | `{ "error": "campo1: msg; campo2: msg" }` |

---

## 9. Backend — DTOs

Todos los DTOs son inmutables (solo getters) con patrón Builder y método estático `from(Entity)`.

| DTO | Campos clave | Notas |
|---|---|---|
| `SellerResponse` | id, name, email | — |
| `OrderResponse` | id, buyerName, buyerEmail, status, createdAt, total, itemCount, openQuestions, items[] | `total` y `openQuestions` son calculados |
| `OrderItemResponse` | id, productId, productName, productCategory, quantity, unitPrice, subtotal | `subtotal` = unitPrice × quantity |
| `QuestionResponse` | id, orderId, referencedProductId, referencedProductName, buyerName, text, status, priority, priorityScore, createdAt, answer | `answer` puede ser null |
| `AnswerResponse` | id, text, answeredAt | `from()` retorna null si answer es null |
| `UpdateStatusRequest` | status (OrderStatus, @NotNull) | — |
| `CreateQuestionRequest` | buyerName (@NotBlank), text (@NotBlank), referencedProductId (opcional) | — |
| `ReplyRequest` | text (@NotBlank) | — |

---

## 10. Backend — Sistema de Notificaciones

### Patrón: **Strategy**

**Interface**: `NotificationChannel`
```java
void send(NotificationMessage message);
String getChannelName();
```

**`NotificationMessage`**: record/value object con `recipient`, `subject`, `body`.

**`NotificationService`**: inyecta `List<NotificationChannel>`. Método `notifyIfHighPriority(question)`:

1. Si la prioridad no es HIGH ni CRITICAL, no hace nada
2. Construye un `NotificationMessage` con datos del seller y la pregunta
3. Itera sobre todos los canales e invoca `send()`
4. Si un canal falla, captura la excepción y loguea el error sin interrumpir los demás canales

### Canales existentes

| Clase | @Component | Estado | Comportamiento |
|---|---|---|---|
| `EmailNotificationChannel` | Sí | **Activo** | Logea `[EMAIL NOTIFICATION]` con To, Subject, Body |
| `SlackNotificationChannel` | No (comentado) | **Stub** | Logea `[SLACK NOTIFICATION]` con canal ficticio |
| `SmsNotificationChannel` | No (comentado) | **Stub** | Logea `[SMS NOTIFICATION]` |

Agregar un nuevo canal: implementar `NotificationChannel`, anotar con `@Component`.

---

## 11. Backend — Configuración

### `application.yml`

- Puerto: `8080`
- BD: H2 en memoria (`jdbc:h2:mem:sellerdb`), consola habilitada en `/h2-console`
- JPA: `ddl-auto: create-drop` (esquema se crea y destruye con cada inicio)
- Logging: nivel INFO para `com.dashboard`

### `CorsConfig`

- Permite orígenes `*` (pattern)
- Métodos: GET, POST, PUT, PATCH, DELETE, OPTIONS
- Credenciales: false

### `DataSeeder`

Implementa `ApplicationRunner`. Se ejecuta al iniciar la aplicación si la tabla de sellers está vacía.

**Datos sembrados**:

- **1 Seller**: "Tech Store" (seller@techstore.com)
- **5 Productos**: ProBook Laptop, NoiseCancelling Headphones, SmartPhone Z9 Pro, TabPad 10.5", FastCharge 65W USB-C
- **6 Órdenes** en distintos estados (NEW → CANCELLED) con 1-3 items cada una
- **8 Preguntas** (5 abiertas, 3 resueltas) con prioridades calculadas por `PriorityCalculator`

---

## 12. Frontend — Punto de Entrada

### `main.jsx`

Renderiza `<App />` dentro de `<React.StrictMode>` en el elemento `#root`.

### `index.html`

HTML mínimo con `<div id="root">` y script module apuntando a `src/main.jsx`.

---

## 13. Frontend — App y Routing

### `App.jsx` — Componente principal

**Estructura**:

```
ConfigProvider (Ant Design)
└── AntApp
    └── BrowserRouter (React Router)
        └── AppLayout
            ├── Sider (220px, tema dark)
            │   ├── Avatar + nombre/email del seller
            │   └── Menu: "Orders" → /, "Priority Queue" → /priority
            └── Layout
                ├── Header (blanco, título "Seller Dashboard")
                └── Content (fondo #f5f7fa)
                    └── Routes
                        ├── /                → OrdersPage
                        ├── /orders/:id      → OrderDetailPage
                        └── /priority        → PriorityQueuePage
```

**Flujo de carga**:
1. Al montar, llama a `sellersApi.getAll()` y toma el primer seller
2. Mientras carga, muestra un spinner full-screen
3. Pasa `seller.id` como prop a las páginas

**Tema Ant Design**: color primario `#1677ff`, border-radius `8`.

---

## 14. Frontend — API Client

### `client.js`

**Configuración Axios**:
- `baseURL` dinámico: reemplaza puerto `3000` por `8080` en la URL actual
- Esto permite que funcione en cualquier host (localhost, red local, etc.)

**Módulos exportados**:

`sellersApi`:
- `getAll()` → GET `/api/sellers`

`ordersApi`:
- `getAll(filters)` → GET `/api/orders?sellerId=&status=&dateFrom=&dateTo=&buyer=`
- `getById(id)` → GET `/api/orders/{id}`
- `updateStatus(id, status)` → PATCH `/api/orders/{id}/status`

`questionsApi`:
- `getByOrder(orderId)` → GET `/api/orders/{orderId}/questions`
- `getUnresolved(sellerId)` → GET `/api/questions/unresolved?sellerId=`
- `create(orderId, payload)` → POST `/api/orders/{orderId}/questions`
- `reply(questionId, text)` → POST `/api/questions/{id}/reply`

---

## 15. Frontend — Páginas

### `OrdersPage.jsx` — Listado de Órdenes

**Ruta**: `/`  
**Prop**: `sellerId`

**Cards de estadísticas** (fila superior):
- Total Orders (cantidad)
- Revenue (suma de totales, 2 decimales)
- Open Questions (suma de preguntas abiertas, naranja si > 0)

**Filtros** (card debajo de estadísticas):
- Input de texto: busca por nombre o email de comprador
- Select: filtrar por estado (NEW, CONFIRMED, PROCESSING, SHIPPED, DELIVERED, CANCELLED)
- RangePicker: filtrar por rango de fechas

Todos los filtros aplican en tiempo real al cambiar.

**Tabla de órdenes** (Ant Design Table):

| Columna | Descripción |
|---|---|
| Order # | ID con formato `#id` |
| Buyer | Nombre + email (secondary) |
| Status | Tag coloreado (OrderStatusTag) |
| Date | Formato "MMM D, YYYY HH:mm", ordenable |
| Items | Conteo de items |
| Total | Precio con $, ordenable |
| Questions | Badge naranja si hay abiertas, "—" si no |

- Filas con preguntas abiertas tienen clase `row-has-questions` (fondo amarillo)
- Click en fila navega a `/orders/{id}`
- Paginación: 10 por página

### `OrderDetailPage.jsx` — Detalle de Orden

**Ruta**: `/orders/:id`  
**Params**: `id` de la orden

**Carga**:
1. Obtiene detalle de la orden via `ordersApi.getById()`
2. Obtiene preguntas via `questionsApi.getByOrder()`
3. Muestra "Order not found" si falla

**Header del Card**:
- Título: Order #id + StatusTag + badge de preguntas abiertas
- Botones de transición (siguientes estados válidos):
  - "Move to: [CONFIRMED] [CANCELLED]" dependiendo del estado actual
  - CANCELLED aparece como botón danger

**Secciones**:

1. **Order Info**: Descriptions con buyer, email, fecha, total
2. **Order Items**: Tabla con columnas Product, Qty, Unit Price, Subtotal. Summary row con total
3. **Buyer Questions**: Collapse con cada pregunta:
   - Header: PriorityBadge + QuestionStatusTag + buyerName + tiempo relativo + producto referenciado (tag)
   - Body: texto de la pregunta + respuesta (si existe) o botón "Reply"
   - Al responder, abre `ReplyModal`

### `PriorityQueuePage.jsx` — Cola de Prioridad

**Ruta**: `/priority`  
**Prop**: `sellerId`

**Header del Card**: "Unresolved Questions — Priority Queue"
- Muestra conteo de preguntas críticas (rojo) y altas (naranja)

**Tabla**:

| Columna | Descripción |
|---|---|
| Priority | Badge con color y score, ordenable descendente por defecto |
| Status | Tag de estado (OPEN, IN_PROGRESS) |
| Buyer | Nombre + "Re: [producto]" |
| Question | Texto con ellipsis (2 líneas), tooltip, click navega a orden |
| Order | Link a `#id` |
| Waiting | Tiempo relativo, rojo si > 24h |
| Action | Link "Reply" |

- Filas CRITICAL → clase `row-critical` (fondo rojo claro)
- Filas HIGH → clase `row-high` (fondo naranja claro)
- Paginación: 15 por página
- Estado vacío: "No unresolved questions — all caught up!"
- Al responder exitosamente, la pregunta se elimina de la tabla y muestra "Question resolved"

---

## 16. Frontend — Componentes

### `StatusTag.jsx`

**`OrderStatusTag({ status })`**: Tag coloreado según el estado:
- NEW: blue, CONFIRMED: cyan, PROCESSING: orange, SHIPPED: purple, DELIVERED: green, CANCELLED: red

**`QuestionStatusTag({ status })`**: Tag coloreado según estado de pregunta:
- OPEN: red, IN_PROGRESS: orange, RESOLVED: green
- Reemplaza `_` por espacio en el label

### `PriorityBadge.jsx`

**`PriorityBadge({ priority, score })`**: Tag con color y label:
- CRITICAL: red, HIGH: orange, MEDIUM: blue, LOW: green
- Muestra score numérico si está presente: `"Critical (85)"`

### `ReplyModal.jsx`

**`ReplyModal({ question, onClose, onReplied })`**:

- Modal de Ant Design
- Muestra la pregunta en un bloque gris
- Formulario con TextArea para la respuesta (validación: no vacío)
- Botón "Send Reply"
- Loading state mientras se envía
- Mensajes de éxito/error via `App.useApp().message`
- Al éxito: llama a `onReplied` con la pregunta actualizada y resetea el form
- `destroyOnClose`: limpia el estado al cerrar

---

## 17. Frontend — Estilos

### `global.css`

```css
* { box-sizing: border-box; }

body { margin: 0; font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', sans-serif; }

/* Filas de tabla con preguntas abiertas */
.row-has-questions td { background-color: #fffbe6 !important; }

/* Filas con prioridad crítica */
.row-critical td { background-color: #fff1f0 !important; }

/* Filas con prioridad alta */
.row-high td { background-color: #fff7e6 !important; }

/* Hover en filas de tabla */
.ant-table-row:hover td { background-color: #e6f4ff !important; }

/* Ajuste trigger del sider colapsable */
.ant-layout-sider-zero-width-trigger { top: 12px !important; }
```

---

## 18. API Endpoints (Referencia Rápida)

| Método | Ruta | Parámetros | Respuesta | Códigos |
|---|---|---|---|---|
| GET | `/api/sellers` | — | `SellerResponse[]` | 200 |
| GET | `/api/orders` | `sellerId` (req), `status`, `dateFrom`, `dateTo`, `buyer` | `OrderResponse[]` | 200 |
| GET | `/api/orders/{id}` | — | `OrderResponse` | 200, 404 |
| PATCH | `/api/orders/{id}/status` | `{ "status": "..." }` | `OrderResponse` | 200, 400, 404, 409 |
| GET | `/api/orders/statuses` | — | `Map<OrderStatus, Set<OrderStatus>>` | 200 |
| GET | `/api/orders/{orderId}/questions` | — | `QuestionResponse[]` | 200 |
| POST | `/api/orders/{orderId}/questions` | `{ "buyerName", "text", "referencedProductId"? }` | `QuestionResponse` | 201, 400, 404 |
| POST | `/api/questions/{id}/reply` | `{ "text" }` | `QuestionResponse` | 200, 400, 404, 409 |
| GET | `/api/questions/unresolved` | `sellerId` (req) | `QuestionResponse[]` | 200 |

---

## 19. Algoritmo de Prioridad

### Fórmula

```
score = min(orderValueScore + waitTimeScore + keywordScore + complexityScore, 100)
```

### Señales

| Señal | Máx | Cálculo |
|---|---|---|
| **Order Value** | 30 pts | `min(orderTotal × 0.15, 30)` — órdenes de mayor valor merecen atención más rápida |
| **Wait Time** | 30 pts | `min(hoursSinceCreated × 0.5, 30)` — preguntas abiertas por más tiempo acumulan urgencia |
| **Keyword Urgency** | 25 pts | Palabra clave con mayor puntaje en el texto de la pregunta |
| **Order Complexity** | 15 pts | `min(itemCount × 3, 15)` — más items → más riesgo de ambigüedad |

### Palabras Clave (bilingüe español/inglés)

| Puntaje | Palabras |
|---|---|
| 25 pts | refund, reembolso, urgent, urgente, fraud, fraude |
| 20 pts | damaged, dañado, broken, roto, defective, defectuoso |
| 15 pts | wrong, equivocado, missing, faltante, not received, no llegó |
| 10 pts | problem, problema, issue, complaint, queja |
| 5 pts | help, ayuda |

Solo la palabra de **mayor puntaje** se aplica (no se suman). Coincidencia es case-insensitive.

### Umbrales de Prioridad

| Nivel | Rango | ¿Notifica? |
|---|---|---|
| CRITICAL | ≥ 75 | Sí |
| HIGH | ≥ 50 | Sí |
| MEDIUM | ≥ 25 | No |
| LOW | < 25 | No |

---

## 20. Order Lifecycle

```
                        ┌──────────────┐
                        │     NEW      │
                        └──────┬───────┘
                      ┌────────┴────────┐
                      ▼                 ▼
               ┌──────────────┐  ┌──────────────┐
               │  CONFIRMED   │  │  CANCELLED   │
               └──────┬───────┘  └──────────────┘
                      │
               ┌──────▼───────┐
               │  PROCESSING  │
               └──────┬───────┘
          ┌───────────┴───────────┐
          ▼                       ▼
   ┌──────────────┐       ┌──────────────┐
   │   SHIPPED    │       │  CANCELLED   │
   └──────┬───────┘       └──────────────┘
          │
   ┌──────▼───────┐
   │  DELIVERED   │
   └──────────────┘
```

- Las flechas discontinuas a CANCELLED existen desde NEW, CONFIRMED y PROCESSING
- Una vez DELIVERED o CANCELLED, **no se permiten más transiciones**
- Transiciones inválidas → HTTP 409 con mensaje

---

## 21. Tests

### Backend — 55 tests

Ejecución: `cd backend && ./gradlew test`

| Archivo | Tipo | Tests | Cobertura |
|---|---|---|---|
| `PriorityCalculatorTest` | Unit (JUnit 5) | 15 | Cálculo de score, keywords (inglés/español), límites, boundary de prioridades |
| `OrderServiceTest` | Unit (Mockito) | 8 | CRUD, validación de transiciones, errores |
| `QuestionServiceTest` | Unit (Mockito) | 10 | CRUD, reply, notificación, producto referenciado, errores |
| `NotificationServiceTest` | Unit (Mockito) | 7 | Notificación por prioridad, canales múltiples, tolerancia a fallos |
| `SellerDashboardApplicationTest` | Integration (Spring Boot + MockMvc) | 15 | Smoke test, endpoints CRUD, validación, transiciones, filtros |

**Cobertura declarada**: ≥ 80% en servicios y capa de notificación.

### Frontend — Sin tests implementados

El `package.json` incluye `vitest` como dependencia y script `"test": "vitest run"` pero no hay archivos de test aún.
