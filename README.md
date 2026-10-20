<img src="frontend/public/logo.png" width="80" valign="middle">

# Kvitt — Receipt Management Application

Kvitt turns photos of receipts into structured spending data. Upload a receipt, let OCR read the store, date and line items, correct anything it got wrong, and track your spending against a monthly budget.

The backend is a set of Spring Boot microservices behind an API gateway. Each service owns its own PostgreSQL database, and Kafka carries receipt events between them.

## Features

- **Accounts:** register and log in. The session is a JWT kept in the browser.
- **Receipt scanning:** upload a photo of a receipt (iPhone HEIC images are converted to JPEG in the browser). Tesseract OCR, set up for Norwegian receipts, extracts the store, location, date, total and line items in the background, so you can keep using the app while it runs.
- **Notifications:** when a scan finishes, a notification appears under the bell in the navbar. Clicking it opens the receipt editor with the scanned result, and you verify it before it is saved.
- **Manual entry:** add receipts by hand, and edit or delete existing ones.
- **Analytics:** total spending, broken down by category, store and month.
- **Budget:** set a monthly budget, register fixed expenses and see what is left. A snapshot of each month is saved automatically on the 1st of the next month.

## Architecture

```mermaid
flowchart TB
    ui["React frontend<br/>:5173"]
    gw["API gateway<br/>:8080"]
    consul[("Consul<br/>:8500")]

    ui -->|"REST + JWT"| gw
    gw -.->|"service lookup"| consul

    gw -->|"/api/auth/**"| auth["auth-service<br/>:8081"]
    gw -->|"/api/receipts/**"| receipt["receipt-service<br/>:8082"]
    gw -->|"/api/analytics/**"| analytics["analytics-service<br/>:8083"]
    gw -->|"/api/budget/**"| budget["budget-service<br/>:8084"]
    gw -->|"/api/notifications/**"| notification["notification-service<br/>:8085"]

    auth --- authdb[("auth_db")]
    receipt --- receiptdb[("receipt_db")]
    analytics --- analyticsdb[("analytics_db")]
    budget --- budgetdb[("budget_db")]
    notification --- notificationdb[("notification_db")]

    receipt -->|"publishes"| kafka{{"Kafka<br/>receipt-events"}}
    kafka --> analytics
    kafka --> budget
    receipt -->|"publishes"| scankafka{{"Kafka<br/>receipt-scan-events"}}
    scankafka --> notification
    notification -.->|"SSE: changed"| ui
```

The frontend only talks to the **API gateway**. The gateway checks the JWT and forwards each request to the right service, which it looks up in **Consul**; every service registers itself there on startup. Each service has its own **PostgreSQL** database. When a receipt is created, changed or deleted, receipt-service publishes an event to **Kafka**, and analytics-service and budget-service keep their own copy of the data up to date from that stream.

### Services

| Service | Port | Responsibility | Database |
|---|---|---|---|
| [`api-gateway`](backend/api-gateway) | 8080 | Entry point for the frontend: validates JWTs, routes `/api/**` to the services, handles CORS | – |
| [`auth-service`](backend/auth-service) | 8081 | Registration, login and issuing JWTs | `auth_db` |
| [`receipt-service`](backend/receipt-service) | 8082 | Receipt CRUD and OCR; publishes receipt events | `receipt_db` |
| [`analytics-service`](backend/analytics-service) | 8083 | Spending statistics, built from receipt events | `analytics_db` |
| [`budget-service`](backend/budget-service) | 8084 | Budgets, fixed expenses and monthly history | `budget_db` |
| [`notification-service`](backend/notification-service) | 8085 | In-app notifications, built from receipt scan events | `notification_db` |
| [`kvitt-events`](backend/kvitt-events) | – | Shared library with the Kafka event contract (not a running service) | – |

Supporting infrastructure, also started by Docker Compose:

| Component | Host port | Role |
|---|---|---|
| Consul 1.18 | 8500 (UI and API) | Service registry and health checks |
| Apache Kafka 4.1 | 29092 | Event bus: a single broker in KRaft mode (no ZooKeeper). Containers connect to `kafka:9092` |
| PostgreSQL 17 | 5433–5437 | One container per service database |

### Requests and authentication

1. The frontend logs in with `POST /api/auth/login`. auth-service checks the password against its BCrypt hash and returns `{ id, email, token }`.
2. The token is an HS384-signed JWT with the email as subject and a `userId` claim, valid for 24 hours. The frontend stores it in `localStorage` and sends it as `Authorization: Bearer <token>`.
3. The gateway validates the signature and expiry on every request except `/api/auth/**` and `/actuator/**`, and answers `401` when the token is missing or invalid.
4. Valid requests are forwarded with their path unchanged to `lb://<service-name>`, which Spring Cloud LoadBalancer resolves through Consul.
5. The gateway makes the token the only source of the caller's identity ([`UserIdentityFilter`](backend/api-gateway/src/main/java/com/backend/apigateway/UserIdentityFilter.java)). It sets `X-User-Id` to the token's `userId` claim, replacing anything the client sent, and answers `403` when the `{userId}` in an analytics or budget path isn't the caller's own id.
6. The services don't check the token again. They take the user from the `X-User-Id` header (receipt- and notification-service) or the `{userId}` path segment (analytics- and budget-service). A request sent straight to a service's own port therefore skips authentication, and there the header is whatever you send, which is what makes the per-service Swagger UIs easy to use in development. That is why `compose.yml` binds the services' ports (and the databases, Consul and Kafka) to `127.0.0.1`: only the gateway on 8080 is reachable from other machines.

### Receipt events

receipt-service owns the receipt data. Every create, update and delete publishes a `ReceiptEvent` to the `receipt-events` topic:

- **Types:** `ReceiptCreated`, `ReceiptUpdated` and `ReceiptDeleted`.
- **Payload:** plain JSON with an event id, type and timestamp, the receipt and user ids, and for creates and updates the store, date, total and line items. Java type headers are switched off, so reading the topic doesn't depend on Java class names.
- **Ordering:** the topic has 3 partitions and events are keyed by receipt id, so the events for one receipt are always consumed in order.
- **Contract:** the event classes, topic name and event type constants live in [`backend/kvitt-events`](backend/kvitt-events).

Each consumer group keeps its own read model:

| Consumer group | Stores | Used for |
|---|---|---|
| `analytics-service` | A full copy of each receipt and its items (`receipt_snapshots`, `receipt_snapshot_items`) | All analytics endpoints. Duplicate and out-of-order events are ignored |
| `budget-service` | Id, user, date and total of each receipt (`receipt_spending`) | Money spent in the budget summary and monthly history |

Analytics and budget numbers are therefore updated shortly after a receipt is saved rather than within the same request, and reading them never calls receipt-service.

### Receipt scanning

OCR takes a few seconds, so uploads are scanned in the background:

1. `POST /api/receipts/scan` saves the image as a **scan** (`receipt_scans`) and answers `202` straight away.
2. Scan workers in receipt-service pick the request up from the `receipt-scan-requests` topic and run OCR. More receipt-service instances means more OCR capacity, up to the topic's 3 partitions.
3. The parsed draft is stored on the scan, and a `ReceiptScanEvent` is published to `receipt-scan-events`. Nothing is saved as a receipt yet.
4. notification-service turns the event into a notification and pushes it to the browser over Server-Sent Events, with polling as a fallback.
5. Clicking the notification opens the draft in the receipt editor. **Confirm & Save** submits the scan, which creates the receipt exactly once.

A scan goes `QUEUED` → `PROCESSING` → `READY_FOR_REVIEW` → `SUBMITTED`, or ends up `FAILED` (it can be retried) or `DISCARDED`. A sweep re-queues scans whose worker died, so a restart doesn't lose them. Without the `kafka` profile, scans run on a local thread pool instead.

### Reliable delivery

- **Transactional outbox:** receipt-service writes every event and scan request to `outbox_events` in the same transaction as the change. `OutboxRelay` publishes them to Kafka in order, and keeps them until Kafka is reachable. An event Kafka itself rejects (too large, for example) is retried a few times and then set aside with `failed_at`, so it can't hold back the events behind it.
- **Idempotent consumers:** delivery is at-least-once, so every consumer ignores events it has already applied. Scan events carry the scan's version (`scanVersion`), which notification-service compares instead of timestamps, because the events for one scan come from different receipt-service instances.
- **Dead-letter topics:** a message a consumer can't handle is retried with backoff, then moved to `<topic>.DLT`. See [Troubleshooting](#troubleshooting).

## Tech stack

- **Frontend:** React 19 with TypeScript, Vite, Tailwind CSS 4, React Router 7, heic2any (HEIC to JPEG)
- **Backend:** Java 21 and Maven; Spring Boot 4.1 with Spring Web, Spring Data JPA / Hibernate and Flyway; Spring for Apache Kafka; Spring Cloud Consul for service discovery; springdoc-openapi for Swagger UI; Lombok
- **Gateway:** Spring Cloud Gateway (reactive, on Spring Boot 3.4) with Spring Security's OAuth2 resource server for JWT validation
- **Auth:** Spring Security with BCrypt password hashing and jjwt for issuing tokens
- **OCR:** Tess4J / Tesseract with Norwegian language data
- **Infrastructure:** Docker Compose, PostgreSQL 17, Apache Kafka 4.1, HashiCorp Consul 1.18

## Project structure

```text
kvitt/
├── start, stop, rebuild        # Bash scripts that run the whole stack
├── frontend/                   # React + Vite app
│   └── src/
│       ├── pages/              # Dashboard, Receipts, Analytics, Budget, Login
│       ├── components/         # UI components (auth, layout, notifications, receipts)
│       ├── hooks/              # useNotifications (live updates for the bell)
│       └── services/           # API clients, one per backend service
└── backend/
    ├── Docker/compose.yml      # Gateway, services, databases, Kafka and Consul
    ├── api-gateway/
    ├── auth-service/
    ├── receipt-service/
    ├── analytics-service/
    ├── budget-service/
    ├── notification-service/
    └── kvitt-events/           # Shared Kafka event contract (plain library jar)
```

Each service is a standalone Maven project with its own `pom.xml`, Maven wrapper and `Dockerfile`. Services with a database keep their Flyway migrations in `src/main/resources/db/migration`.

## Getting started

### Prerequisites

- [Docker](https://www.docker.com/) with Docker Compose v2 (Docker Desktop on Windows and macOS)
- [Node.js](https://nodejs.org/) 20.19+ or 22.12+ (required by Vite)
- A Bash shell for the scripts: any terminal on macOS or Linux, Git Bash or WSL on Windows
- Java 21, only if you want to run a service outside Docker

### 1. Install frontend dependencies

Do this once, and again whenever `frontend/package.json` changes:

```bash
cd frontend
npm install
```

### 2. Start the stack

From the repository root (`./start` checks that the folder is named `kvitt`):

```bash
./start
```

This builds and starts every container in `backend/Docker/compose.yml`, starts the Vite dev server and then follows the API gateway's logs. `Ctrl+C` stops the dev server and detaches from the logs; the containers keep running.

The first build downloads Maven dependencies and base images, so it takes a few minutes. After the containers start, the services need a little time to boot and register with Consul before the gateway can reach them.

| What | Where |
|---|---|
| Frontend | http://localhost:5173 |
| API gateway | http://localhost:8080/api |
| Consul UI | http://localhost:8500 |
| Swagger UI | [auth](http://localhost:8081/swagger-ui/index.html) · [receipts](http://localhost:8082/swagger-ui/index.html) · [analytics](http://localhost:8083/swagger-ui/index.html) · [budget](http://localhost:8084/swagger-ui/index.html) · [notifications](http://localhost:8085/swagger-ui/index.html) |

Log in with the demo user, or register a new account on the login page:

- Email: `demo@user.com`
- Password: `password123`

The demo user is created by auth-service's Flyway migrations and starts with no receipts.

### 3. Stop the stack

```bash
./stop
```

This stops and removes the containers. The database volumes are kept, so your data is still there the next time you start.

### Reset all data

```bash
./rebuild
```

> [!WARNING]
> `./rebuild` runs `docker compose down -v`, which deletes **all data**: every database and the Kafka log. It then rebuilds every image without cache and starts the backend again (not the frontend). Flyway recreates the schemas and the demo user on startup.

You only need this for a clean slate. For everyday code changes `./start` is enough, because it rebuilds the images whose source has changed.

## Development

### Rebuild a single service

After changing one service, rebuild and restart just that container:

```bash
cd backend/Docker
docker compose up -d --build receipt-service
docker compose logs -f receipt-service
```

If you change `kvitt-events`, rebuild `receipt-service`, `analytics-service`, `budget-service` and `notification-service`. Each of them compiles its own copy of the library.

### Run a service from your IDE

Each service's `application.properties` defaults to `localhost` and the ports Docker publishes, so you can stop one container and run that service from IntelliJ or Maven against the rest of the stack:

1. Install the shared event library into your local Maven repository. receipt-, analytics-, budget- and notification-service depend on it, so do this before opening them in the IDE and after every change to the library:

   ```bash
   cd backend
   ./mvnw -f kvitt-events/pom.xml install
   ```

2. Stop the container you are replacing, for example `docker compose stop budget-service` in `backend/Docker`.
3. Run the service with the Spring profile `kafka` (`SPRING_PROFILES_ACTIVE=kafka`) so it connects to Kafka on `localhost:29092`. Without it, receipt-service only logs its events (`[LOCAL-MOCK]`), and analytics-, budget- and notification-service don't consume any (so scanned receipts never produce a notification).

You can call the local instance directly on its port. Once it has registered with Consul, the gateway sends requests to it too, provided the containers can reach your machine; a passing health check in the Consul UI confirms that. To use OCR outside Docker, point `kvitt.ocr.tessdata-path` at `backend/receipt-service/src/main/resources/tessdata`.

### Frontend

The frontend talks to the gateway at `http://localhost:8080/api`, set as `API_URL` at the top of each file in `frontend/src/services/`. The gateway's CORS configuration accepts any `http://localhost:*` origin.

```bash
cd frontend
npm run dev     # dev server with hot reload (also started by ./start)
npm run build   # type-check and build to dist/
npm run lint    # ESLint
```

## API reference

All endpoints are reached through the gateway on `http://localhost:8080`. Everything outside `/api/auth/**` requires `Authorization: Bearer <token>`. The Swagger UI of each service documents the request and response bodies.

**Auth** (public)

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/auth/register` | Create an account from `{ "email", "password" }`. Returns `409` if the email is taken |
| `POST` | `/api/auth/login` | Log in with `{ "email", "password" }`. Returns `{ "id", "email", "token" }` |
| `GET` | `/api/auth/users` | List users |
| `GET` | `/api/auth/users/{id}` | Get one user |

**Receipts**

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/receipts` | The user's receipts, with line items |
| `POST` | `/api/receipts` | Create a receipt. The total is calculated from the line items |
| `GET` | `/api/receipts/{id}` | Get one receipt |
| `PUT` | `/api/receipts/{id}` | Replace a receipt and its line items |
| `DELETE` | `/api/receipts/{id}` | Delete a receipt |
| `POST` | `/api/receipts/scan` | Upload an image for background scanning (multipart field `file`, max 10 MB). Returns `202` with the scan; the result arrives as a notification |
| `GET` | `/api/receipts/scans` | The user's scans. Filter with `?status=QUEUED&status=PROCESSING`; by default all scans that are queued, processing, ready for review or failed |
| `GET` | `/api/receipts/scans/{scanId}` | One scan, with the parsed `draft` once OCR has finished |
| `POST` | `/api/receipts/scans/{scanId}/submit` | Save the verified draft (same body as `POST /api/receipts`). `201` with the new receipt, or `200` with the same receipt if it was already submitted; `409` if the scan isn't ready |
| `POST` | `/api/receipts/scans/{scanId}/retry` | Queue a failed scan again with its stored image. `409` unless the scan failed |
| `DELETE` | `/api/receipts/scans/{scanId}` | Discard a scan and its image. `409` if it was already submitted |
| `POST` | `/api/receipts/ocr` | Scan an image and wait for the result. Returns a parsed draft. Nothing is saved until you `POST` it to `/api/receipts` |
| `GET` | `/api/receipts/merchants` | Store names known to the OCR parser, also used for the store dropdown |

**Analytics**

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/analytics/user/{userId}/summary` | Number of receipts and total spent |
| `GET` | `/api/analytics/user/{userId}/by-category` | Amount spent and item count per category |
| `GET` | `/api/analytics/user/{userId}/by-store` | Amount spent and receipt count per store |
| `GET` | `/api/analytics/user/{userId}/by-month` | Amount spent per month |

**Budget**

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/budget/{userId}` | The monthly budget, or `404` if none is set |
| `POST` | `/api/budget/{userId}` | Set the monthly budget from `{ "amount" }` |
| `GET` | `/api/budget/{userId}/summary` | Budget, spent this month, fixed expenses, remaining amount and percentage used |
| `GET` | `/api/budget/{userId}/fixed-expenses` | List fixed expenses |
| `POST` | `/api/budget/{userId}/fixed-expenses` | Add a fixed expense from `{ "amount", "category" }` |
| `DELETE` | `/api/budget/{userId}/fixed-expenses/{expenseId}` | Remove a fixed expense |
| `GET` | `/api/budget/{userId}/history` | Monthly snapshots, newest first |
| `GET` | `/api/budget/{userId}/history/{year}/{month}` | The snapshot for one month, or `404` if there is none |

**Notifications**

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/notifications` | The user's 50 newest notifications, newest first. Receipt notifications carry the `scanId` to load the draft from receipt-service |
| `PUT` | `/api/notifications/{id}/read` | Mark one notification as read |
| `PUT` | `/api/notifications/read-all` | Mark all of the user's notifications as read |
| `GET` | `/api/notifications/stream` | Server-Sent Events: `ready` when connected, then `changed` whenever the user's notifications change |
| `DELETE` | `/api/notifications/{id}` | Dismiss a notification. Receipt notifications are also resolved automatically when their scan is submitted, discarded or retried |

### Try it with curl

```bash
# Log in as the demo user and keep the token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email": "demo@user.com", "password": "password123"}' \
  | sed -E 's/.*"token":"([^"]+)".*/\1/')

# List the demo user's receipts (the gateway sets X-User-Id from the token)
curl http://localhost:8080/api/receipts \
  -H "Authorization: Bearer $TOKEN"
```

## Databases

Each service owns its database, and no service reads another service's tables. All five run PostgreSQL 17 with the username `postgres` and the password `postgres`.

| Database | Service | Host port | Tables |
|---|---|---|---|
| `auth_db` | auth-service | 5433 | `users` |
| `receipt_db` | receipt-service | 5434 | `receipts`, `receipt_items`, `receipt_scans`, `receipt_scan_items`, `receipt_scan_images`, `outbox_events` |
| `analytics_db` | analytics-service | 5435 | `receipt_snapshots`, `receipt_snapshot_items` |
| `budget_db` | budget-service | 5436 | `budgets`, `fixed_expenses`, `budget_history`, `receipt_spending` |
| `notification_db` | notification-service | 5437 | `notifications` |

The JDBC URL follows the pattern `jdbc:postgresql://localhost:<host port>/<database>`, for example `jdbc:postgresql://localhost:5434/receipt_db`.

- **IntelliJ:** add one PostgreSQL data source per database (Database tool window → **+** → **Data Source** → **PostgreSQL**) with the host port, database name and credentials above, then click **Test Connection**.
- **psql:** open a shell inside a database container:

  ```bash
  docker exec -it receipt-db psql -U postgres -d receipt_db
  ```

Flyway creates and migrates the schemas when each service starts.

## Configuration

Everything runs with development defaults, and all credentials in the repository are for local use only.

- **`JWT_SECRET`** is shared by auth-service, which signs tokens, and the gateway, which validates them. Export it before running `./start` to override the default. It must be 48 to 63 bytes long: auth-service picks the HMAC algorithm from the key length, and the gateway only accepts HS384.
- The token lifetime (`JWT_EXPIRATION`), database credentials and Kafka and Consul hosts are environment variables in [`backend/Docker/compose.yml`](backend/Docker/compose.yml).
- The Spring profile `kafka` turns on the Kafka producer and consumers. Docker sets it for receipt-, analytics-, budget- and notification-service. receipt-service and analytics-service also have a `local` profile that switches Kafka off entirely.

## Troubleshooting

- **The gateway returns `503`:** no instance of the target service is registered in Consul, usually because it is still starting or has crashed. Check the Consul UI at http://localhost:8500 and the service's logs with `docker logs -f <service>` (container names match the service names).
- **The gateway returns `401`:** the token is missing or expired, or it was signed with a different `JWT_SECRET`. Log out and log in again.
- **Analytics or budget doesn't reflect a receipt:** check that the event was published and consumed.

  ```bash
  # Print every event on the topic (Ctrl+C to stop)
  docker exec -it kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic receipt-events --from-beginning

  # Show how far each consumer group has read
  docker exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --all-groups
  ```

  In Git Bash on Windows, prefix these commands with `MSYS_NO_PATHCONV=1`. Otherwise Git Bash rewrites the container path into a Windows path.
- **A message ended up in a dead-letter topic:** a consumer gave up on it (see [Reliable delivery](#reliable-delivery)). The dead-letter topics are `receipt-events.DLT`, `receipt-scan-events.DLT`, `receipt-scan-requests.DLT` and `notification-changes.DLT`. To inspect one, including the exception headers:

  ```bash
  docker exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 \
    --topic receipt-scan-events.DLT --from-beginning --property print.key=true --property print.headers=true
  ```

  Once the cause is fixed, replay a message by sending it back to the original topic with the same key. Consumers ignore duplicates, so replaying is safe:

  ```bash
  docker exec kafka /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 \
    --topic receipt-scan-events.DLT --from-beginning --timeout-ms 5000 --property print.key=true --property key.separator='|' \
    | docker exec -i kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:9092 \
    --topic receipt-scan-events --property parse.key=true --property key.separator='|'
  ```
- **Events seem stuck in receipt-service:** check the outbox. Unpublished rows usually mean Kafka is unreachable; the relay logs `Could not publish outbox event`. Rows with `failed_at` set are events Kafka rejected, which the relay gave up on (it logs `Giving up on outbox event`); `last_error` says why.

  ```bash
  docker exec receipt-db psql -U postgres -d receipt_db -c "SELECT id, topic, event_type, created_at, attempts, failed_at, last_error FROM outbox_events WHERE published_at IS NULL ORDER BY id"
  ```

  To send a set-aside event again once the cause is fixed, clear `failed_at`: `UPDATE outbox_events SET failed_at = NULL, attempts = 0 WHERE id = <id>`.
- **OCR misreads a receipt:** receipt-service logs the raw Tesseract output for every scanned image (`docker logs receipt-service`), which helps when tuning the parsers in `backend/receipt-service/src/main/java/com/backend/receiptservice/ocr/parser`.
- **Check the gateway's routes:** `curl http://localhost:8080/actuator/gateway/routes`.
