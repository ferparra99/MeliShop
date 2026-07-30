# Seller Dashboard

A full-stack application that lets sellers manage their orders and answer buyer questions in one place.

## Stack

- **Backend**: Java 17 · Spring Boot 3.2 · Gradle · H2 (in-memory)
- **Frontend**: React 18 · TypeScript · Vite · Ant Design · React Router

---

## Quick Start

### Prerequisites

- Java 17+
- Node.js 18+

### Run both together (from `frontend/`)

```bash
cd frontend
npm install
npm start
```

This starts:
- Backend on **http://localhost:8080**
- Frontend on **http://localhost:3000**

### Run separately

**Backend:**
```bash
cd backend
./gradlew bootRun
```

**Frontend:**
```bash
cd frontend
npm run dev
```

---

## API Endpoints

| Method | Path | Description |
|--------|------|-------------|
| `GET` | `/api/sellers` | List all sellers |
| `GET` | `/api/orders?sellerId=&status=&dateFrom=&dateTo=&buyer=` | Orders with filters |
| `GET` | `/api/orders/:id` | Order detail |
| `PATCH` | `/api/orders/:id/status` | Update order status |
| `GET` | `/api/orders/:id/questions` | Questions on an order |
| `POST` | `/api/orders/:id/questions` | Submit a buyer question |
| `POST` | `/api/questions/:id/reply` | Seller replies to a question |
| `GET` | `/api/questions/unresolved?sellerId=` | Unresolved questions sorted by priority |

H2 console available at `http://localhost:8080/h2-console` (URL: `jdbc:h2:mem:sellerdb`, no password).

---

## Design Decisions

### Order Lifecycle

```
NEW → CONFIRMED → PROCESSING → SHIPPED → DELIVERED
 ↘          ↘           ↘
         CANCELLED
```

Invalid transitions are rejected with HTTP 409.

### Question Priority Algorithm

Questions are scored 0–100 using four weighted signals:

| Signal | Max pts | Logic |
|--------|---------|-------|
| Order value | 30 | `min(orderTotal × 0.15, 30)` |
| Wait time | 30 | `min(hoursSinceCreated × 0.5, 30)` |
| Keyword urgency | 25 | Highest-scoring keyword in question text |
| Order complexity | 15 | `min(itemCount × 3, 15)` |

**Keywords** (highest score wins): `refund / urgent` = 25 pts · `damaged / broken / defective` = 20 pts · `missing / not received` = 15 pts · `problem / issue` = 10 pts · `help` = 5 pts. Spanish equivalents included.

**Priority levels**: CRITICAL ≥ 75 · HIGH ≥ 50 · MEDIUM ≥ 25 · LOW < 25

### Notification System (Strategy Pattern)

`NotificationService` holds a list of `NotificationChannel` implementations and calls each in order.

- **`EmailNotificationChannel`** — active, logs to console (simulates email send)
- **`SlackNotificationChannel`** — stub, enable by adding `@Component`
- **`SmsNotificationChannel`** — stub, enable by adding `@Component`

Adding a new channel requires only implementing `NotificationChannel` and annotating with `@Component`.

---

## Running Tests

```bash
cd backend
./gradlew test
```

55 tests · unit + integration · ≥ 80% coverage across services and notification layer.
