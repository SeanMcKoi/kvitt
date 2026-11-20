<img src="frontend/public/logo.png" width="80" valign="middle">

# Kvitt - Receipt Management Application

Kvitt turns photos of receipts into structured spending data. Upload a receipt, let OCR read the store, date and line items, correct anything it got wrong, and track your spending against a monthly budget.

The backend is a set of Spring Boot microservices behind an API gateway. Each service owns its own PostgreSQL database, and Kafka carries receipt events between them.

## Features

- **Accounts:** register and log in. The session is a JWT kept in the browser, valid for one hour.
- **Receipt scanning:** upload a photo of a receipt (iPhone HEIC images are converted to JPEG in the browser). The store, location, date, total and line items are extracted in the background, so you can keep using the app while it runs. Google Gemini reads the receipt when an API key is set. Without a key, or if Gemini fails, local Tesseract OCR set up for Norwegian receipts takes over.
- **Notifications:** when a scan finishes, a notification appears under the bell in the navbar. Clicking it opens the receipt editor with the scanned result, and you verify it before it is saved.
- **Manual entry:** add receipts by hand, and edit or delete existing ones.
- **Analytics:** spending by month, category and store for a period you choose, compared with the previous period. Click a month, category, store or day to drill down. You also get the most-bought items with each item's price history across stores, a spending calendar, rule-based insights (new stores, rising prices, categories that changed) and a forecast of the month's spending against your budget.
- **Budget:** set a monthly budget, register fixed expenses and see what is left. A snapshot of each month is saved automatically on the 1st of the next month.

## Architecture

```mermaid
flowchart TB
    ui["React frontend<br/>:5173"]
    gw["API gateway<br/>:8080"]
    consul[("Consul<br/>:8500")]

    ui -->|"sync: REST + JWT"| gw
    gw -.->|"service lookup"| consul

    gw -->|"sync: /api/auth/**"| auth["auth-service<br/>:8081"]
    gw -->|"sync: /api/receipts/**"| receipt["receipt-service<br/>:8082"]
    gw -->|"sync: /api/analytics/**"| analytics["analytics-service<br/>:8083"]
    gw -->|"sync: /api/budget/**"| budget["budget-service<br/>:8084"]
    gw -->|"sync: /api/notifications/**"| notification["notification-service<br/>:8085"]
    receipt ==>|"sync: POST /api/ocr"| ocr["ocr-service<br/>:8086"]

    auth --- authdb[("auth_db")]
    receipt --- receiptdb[("receipt_db")]
    analytics --- analyticsdb[("analytics_db")]
    budget --- budgetdb[("budget_db")]
    notification --- notificationdb[("notification_db")]

    receipt -->|"async: publishes"| kafka{{"Kafka<br/>receipt-events"}}
    kafka -->|"async"| analytics
    kafka -->|"async"| budget
    receipt -->|"async: publishes"| scankafka{{"Kafka<br/>receipt-scan-events"}}
    scankafka -->|"async"| notification
    notification -.->|"SSE: changed"| ui
```

Connections marked **sync** are REST calls where the caller waits for the answer, and connections marked **async** go through Kafka, so the publisher doesn't wait for or know about its consumers. The thick line is the one synchronous call between two backend services: receipt-service's scan workers send each image to **ocr-service** and wait for the parsed draft. The services also fetch auth-service's public key over REST to check tokens (not drawn).

The frontend only talks to the **API gateway**. The gateway checks the JWT and forwards each request to the right service, which it looks up in **Consul**. Every service registers itself there on startup and checks the token again itself. Each service has its own **PostgreSQL** database. When a receipt is created, changed or deleted, receipt-service publishes an event to **Kafka**, and analytics-service and budget-service keep their own copy of the data up to date from that stream.

### Services

| Service | Port | Responsibility | Database |
|---|---|---|---|
| [`api-gateway`](backend/api-gateway) | 8080 | Entry point for the frontend: validates JWTs, routes `/api/**` to the services, handles CORS and serves the combined Swagger UI | – |
| [`auth-service`](backend/auth-service) | 8081 | Registration, login, issuing RS256 JWTs and publishing their public key | `auth_db` |
| [`receipt-service`](backend/receipt-service) | 8082 | Receipt CRUD, receipt scans and item categories. Calls ocr-service and publishes receipt events | `receipt_db` |
| [`ocr-service`](backend/ocr-service) | 8086 | Reads receipt images with Gemini or Tesseract and parses them into a draft. Internal only: no gateway route | – |
| [`analytics-service`](backend/analytics-service) | 8083 | Spending statistics, built from receipt events | `analytics_db` |
| [`budget-service`](backend/budget-service) | 8084 | Budgets, fixed expenses and monthly history | `budget_db` |
| [`notification-service`](backend/notification-service) | 8085 | In-app notifications, built from receipt scan events | `notification_db` |
| [`kvitt-events`](backend/kvitt-events) | – | Shared library with the Kafka event contract (not a running service) | – |

The service ports above are only published with [`compose.dev.yml`](backend/Docker/compose.dev.yml), which `./start` includes, so a service can be called directly or run from your IDE. receipt-service and ocr-service run two instances each, so their ports are never published (a host port can only belong to one container). ocr-service is only called by receipt-service, inside the Docker network. The supporting infrastructure is also started by Docker Compose, and its Kafka and PostgreSQL host ports are likewise only published with `compose.dev.yml`:

| Component | Host port | Role |
|---|---|---|
| Consul 1.18 | 8500 (UI and API) | Service registry and health checks |
| Apache Kafka 4.1 | 29092 | Event bus: a single node that acts as both broker and controller. Containers connect to `kafka:9092` |
| PostgreSQL 17 | 5433–5437 | One container per service database |

### Requests and authentication

1. The frontend logs in with `POST /api/auth/login`. auth-service checks the password against its BCrypt hash and returns `{ id, email, token }`. Every login issues a new token.
2. The token is a JWT signed with auth-service's RSA private key (RS256). It holds the email as subject, a `userId` claim, the issuer `kvitt-auth-service` and an expiry one hour ahead. The frontend stores it in `localStorage`, sends it as `Authorization: Bearer <token>`, and logs out when it expires.
3. auth-service publishes the matching public key at `/.well-known/jwks.json` (the gateway has no route to it, so the services fetch it from `auth-service:8081` on the Docker network). The private key is created on the first start by the one-shot `jwt-keygen` container and kept in the `jwt-keys` volume, which only auth-service mounts. So only auth-service can issue tokens, while everyone else can only check them.
4. The gateway checks the token on every request except `/api/auth/login`, `/api/auth/register`, `/actuator/health` and the Swagger UI and API docs, and answers `401` when it is missing, expired or not signed by auth-service. It forwards valid requests, token included, to `lb://<service-name>`, which Spring Cloud LoadBalancer resolves through Consul. Only the routes in [`GatewayConfig`](backend/api-gateway/src/main/java/com/backend/apigateway/GatewayConfig.java) exist. Registering a service in Consul doesn't expose it automatically.
5. Each service checks the token again itself (signature, expiry, issuer and `userId` claim) and takes the caller's id from the `userId` claim through `@CurrentUserId`. No URL contains a user id: analytics and budget use `/me`. A request that reaches a service without passing the gateway still needs a valid token.
6. `compose.yml` only publishes the gateway and the Consul UI. [`compose.dev.yml`](backend/Docker/compose.dev.yml), which `./start` includes, also publishes the port of each service that runs a single instance, the databases and Kafka, for SQL clients and tests. Calling a service on its own port doesn't bypass authentication, because the service checks the token itself.

#### Known limitationsApl

- **Tokens can't be revoked before they expire.** auth-service keeps no record of issued tokens, so logging out only deletes the token from the browser, and any copy of it stays valid until it expires. The one-hour lifetime limits that window, at the cost of making users log in again every hour. A production version would pair access tokens that expire within minutes with rotating refresh tokens in an `HttpOnly` cookie: logging out revokes the refresh token on the server, and users stay logged in without re-entering their password.
- **The token is kept in `localStorage`,** where a cross-site scripting (XSS) bug in the frontend could read it.
- **Consul and Swagger are public on purpose.** Consul runs without access control, so anyone who can reach port 8500 can also change service registrations. A production setup would enable Consul ACLs and turn off Swagger.
- **Published ports listen on every network interface.** To keep them on your own machine, set `"ip": "127.0.0.1"` under Docker Desktop → Settings → Docker Engine.
- **Database passwords are development values** in `compose.yml`. Without `compose.dev.yml`, the databases can't be reached from outside Docker.
- **Plain HTTP:** a real deployment needs TLS in front of the gateway.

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
2. Scan workers in receipt-service pick the request up from the `receipt-scan-requests` topic and send the image to ocr-service with a synchronous `POST /api/ocr`, looked up in Consul as `http://ocr-service`. The worker waits up to two minutes for the parsed draft. More ocr-service instances mean more OCR capacity, and more receipt-service instances means more workers, up to the topic's 3 partitions.
3. receipt-service gives each item a category, stores the draft on the scan and publishes a `ReceiptScanEvent` to `receipt-scan-events`. Nothing is saved as a receipt yet.
4. notification-service turns the event into a notification and pushes it to the browser over Server-Sent Events, with polling as a fallback.
5. Clicking the notification opens the draft in the receipt editor. **Confirm & Save** submits the scan, which creates the receipt exactly once.

A scan goes `QUEUED` → `PROCESSING` → `READY_FOR_REVIEW` → `SUBMITTED`, or ends up `FAILED` or `DISCARDED`. If ocr-service answers `422`, the image holds no readable receipt. If it is down or too slow, the call fails. Either way the scan becomes `FAILED`, and the user can retry it. A sweep re-queues scans whose worker died, so a restart doesn't lose them. Without the `kafka` profile, scans run on a local thread pool instead.

### Reliable delivery

- **Transactional outbox:** receipt-service writes every event and scan request to `outbox_events` in the same transaction as the change. `OutboxRelay` publishes them to Kafka in order, and keeps them until Kafka is reachable. An event Kafka itself rejects (too large, for example) is retried a few times and then set aside with `failed_at`, so it can't hold back the events behind it.
- **Idempotent consumers:** delivery is at-least-once, so every consumer ignores events it has already applied. Scan events carry the scan's version (`scanVersion`), which notification-service compares instead of timestamps, because the events for one scan come from different receipt-service instances.
- **Dead-letter topics:** a message a consumer can't handle is retried with backoff, then moved to `<topic>.DLT`. See [Troubleshooting](#troubleshooting).

## Tech stack

- **Frontend:** React 19 with TypeScript, Vite, Tailwind CSS 4, React Router 7, heic2any (HEIC to JPEG)
- **Backend:** Java 21 and Maven, Spring Boot 4.1 (Spring Web, Spring Data JPA / Hibernate, Flyway), Spring for Apache Kafka, Spring Cloud Consul for service discovery, springdoc-openapi for Swagger UI and Lombok
- **Gateway:** Spring Cloud Gateway (reactive, on Spring Boot 3.4) with Spring Security's OAuth2 resource server for JWT validation
- **Auth:** Spring Security with BCrypt password hashing and jjwt for issuing RS256 tokens, which every service validates with Spring Security's OAuth2 resource server
- **OCR (ocr-service):** Google Gemini through the Gen AI SDK, with Tess4J / Tesseract and Norwegian language data as the fallback
- **Service-to-service calls:** Spring `RestClient` with Spring Cloud LoadBalancer, which finds the instances in Consul
- **Infrastructure:** Docker Compose, PostgreSQL 17, Apache Kafka 4.1, HashiCorp Consul 1.18

## Project structure

```text
kvitt/
├── start, stop, rebuild          # Bash scripts that run the whole stack
├── frontend/                     # React + Vite single-page app
│   ├── Dockerfile                # Builds the app and serves it with nginx
│   └── src/
│       ├── App.tsx               # Routes and the signed-in user's state
│       ├── layouts/              # AppLayout: navbar, notification bell, review modal
│       ├── pages/                # Dashboard, Receipts, Analytics, Budget, Login
│       ├── components/           # UI components (auth, layout, notifications, receipts)
│       ├── hooks/                # useNotifications (live updates for the bell)
│       ├── services/             # API clients, one per backend service, plus config.ts with the API URL
│       ├── types/                # TypeScript types for the API's requests and responses
│       └── utils/                # Image conversion and in-app receipt events
└── backend/
    ├── .env.example              # Template for backend/.env (GEMINI_API_KEY)
    ├── Docker/
    │   ├── compose.yml           # Frontend, gateway, services, databases, Kafka and Consul
    │   └── compose.dev.yml       # Also publishes the service, database and Kafka ports
    ├── api-gateway/              # Spring Cloud Gateway: JWT check and routing
    ├── auth-service/             # Accounts, login and token signing
    ├── receipt-service/          # Receipts, scanning and item categories (owns the receipt data)
    │   ├── scripts/              # Generates the mock receipts below
    │   └── src/test/resources/mock-receipts/  # Ready-made receipt images to upload
    ├── ocr-service/              # Reads receipt images (Gemini or Tesseract) for receipt-service
    ├── analytics-service/        # Spending statistics, built from receipt events
    ├── budget-service/           # Budgets, fixed expenses and monthly history
    ├── notification-service/     # In-app notifications and the live SSE stream
    ├── kvitt-events/             # Shared Kafka event contract (plain library jar)
    └── kvitt-monolith/           # The earlier single-application version, kept for reference
```

Each service is a standalone Maven project with its own `pom.xml`, Maven wrapper and `Dockerfile`. Inside a service the code is grouped by feature (`receipt/`, `scan/`, `ocr/`, `events/`, `security/` and so on) rather than by layer, so a controller, its service, entities and repository sit together. Services with a database keep their Flyway migrations in `src/main/resources/db/migration`.

`kvitt-monolith` is not started by `./start` or `compose.yml`.

### Architecture choices

#### Backend

- **Microservices split by business area.** Accounts, receipts, analytics, budgets and notifications change for different reasons and have different load: OCR is heavy, while analytics and budgets are mostly reads. As separate services they can be built, deployed, scaled and fail independently. More ocr-service instances mean more OCR capacity, for example, without touching the rest. The project started as a monolith (`kvitt-monolith`) and was split up from there.
- **A database per service.** No service reads another's tables, so each one can change its schema without breaking the others. The cost is that data is duplicated: analytics and budget keep their own copy of what they need from receipts.
- **Events for data that changed.** receipt-service publishes what happened to Kafka, and the other services update their copy from that. Showing analytics or a budget therefore never depends on receipt-service being up, at the cost of the numbers being updated a moment after a receipt is saved instead of instantly. The outbox pattern ensures an event is never lost when Kafka is down (see [Reliable delivery](#reliable-delivery)).
- **One entry point.** The frontend only knows the gateway, so services can move, restart or run as several instances without the frontend noticing. Consul tells the gateway where each service is and whether it is healthy.
- **Tokens signed with a private key (RS256).** Only auth-service holds the private key, so only it can issue tokens. Every other service verifies tokens with the public key, without calling auth-service on each request and without sharing a secret.
- **OCR as its own service, called synchronously.** Reading a receipt is heavy on CPU, and the OCR engine has already changed once (Tesseract, then Gemini with Tesseract as the fallback). In its own service it can be scaled and replaced without touching receipt-service, which owns the receipts. The call is synchronous because the scan worker can't continue without the draft: it is a question that needs an answer, not news that other services react to. The cost is that scanning depends on ocr-service being up. If it isn't, the scan fails and the user can retry it. ocr-service only parses images and keeps no data, so it has no database. It doesn't check tokens either: the call comes from a background worker that has no user token, ocr-service has no gateway route, and its port is never published.
- **Background scanning.** OCR takes seconds, so uploads return at once and are processed from a Kafka queue. The user can keep working, and a restart doesn't lose a scan in progress.
- **Standalone Maven projects with a shared contract.** Each service builds on its own. The only shared code is `kvitt-events`, the event classes, so producers and consumers agree on the message format without depending on each other's code.

#### Frontend

- **A single-page app built with React, TypeScript and Vite.** The whole UI loads once and then only talks to the API, so moving between pages is instant. TypeScript catches mismatches between the UI and the API's request and response shapes at compile time.
- **One API client per backend service** in `services/`, mirroring the backend. Each one wraps `fetch`, adds the token and turns error responses into exceptions, so pages and components never build URLs or headers themselves.
- **Pages and components.** `pages/` holds one component per route that loads its own data, and `components/` holds reusable pieces grouped by feature. `AppLayout` holds what every signed-in page shares: the navbar, the notification bell and the receipt review modal.
- **No global state library.** The only app-wide state is the signed-in user and token, kept in `App.tsx` and passed down. The few events that cross the component tree, such as a scan submitted on the dashboard that the notification bell needs to hear about, go through a small event bus in `utils/receiptEvents.ts`. That covers the app's needs without Redux or similar.
- **Live updates with a fallback.** `useNotifications` listens to notification-service's Server-Sent Events stream and falls back to polling if the stream drops, so notifications arrive instantly, and still arrive if the stream drops.
- **Tailwind CSS** for styling directly in the components, without separate stylesheets to keep in sync.

## Getting started

### Prerequisites

- [Docker](https://www.docker.com/) with Docker Compose v2.24 or newer (Docker Desktop on Windows and macOS)
- [Node.js](https://nodejs.org/) 20.19+ or 22.12+ (required by Vite), only for the development setup with `./start`
- A Bash shell for the scripts: any terminal on macOS or Linux, Git Bash or WSL on Windows
- Java 21, only if you want to run a service outside Docker

### Quick start: everything in Docker

Docker is all you need. From a fresh clone, without `npm install` and without `backend/.env`:

```bash
cd backend/Docker
docker compose up --build
```

This builds and starts the whole app, the frontend included. Open http://localhost:5173 once the gateway is up, or the [Swagger UI](#using-swagger-ui) at http://localhost:8080/swagger-ui.html. Without `backend/.env`, receipts are read with Tesseract only. To use Gemini, see [Gemini API key](#gemini-api-key-optional-but-recommended). Stop it with `Ctrl+C`, or `docker compose down` in `backend/Docker`.

The steps below set up the development environment instead, with the Vite dev server and hot reload, and the database, Kafka and service ports published.

### 1. Install frontend dependencies

Do this once, and again whenever `frontend/package.json` changes:

```bash
cd frontend
npm install
```

### 2. Create `backend/.env`

`backend/.env` is optional: Docker Compose starts without it. Create it from the template if you want to set a variable:

```bash
cp backend/.env.example backend/.env
```

Check [`backend/.env.example`](backend/.env.example) for reference: it lists every variable `backend/.env` can contain, with a comment explaining each one. At the moment that is only `GEMINI_API_KEY`.

#### Gemini API key (optional, but recommended)

ocr-service reads receipts in two ways:

- **With a key:** Google Gemini reads the photo. It handles crumpled receipts, busy backgrounds and unusual layouts much better, and gets the line items right far more often.
- **Without a key:** local Tesseract OCR with regex parsers is used. It works offline and costs nothing, but expect to correct more by hand.

Everything else works the same either way, and if a Gemini request fails the scan falls back to Tesseract automatically.

To use Gemini, create a free key at [Google AI Studio](https://aistudio.google.com/api-keys) and put it in `backend/.env`, in the same format as in `backend/.env.example`:

```bash
GEMINI_API_KEY=your-key-here
```

Leave the value empty to use Tesseract only. `backend/.env` is ignored by Git, so the key isn't committed. After changing it, restart ocr-service with `./start`.

### 3. Start the stack

From the repository root (`./start` checks that the folder is named `kvitt`):

```bash
./start
```

This builds and starts every container in `backend/Docker/compose.yml` except the frontend container, together with the database and Kafka ports from `compose.dev.yml`. It then starts the Vite dev server on port 5173 in the frontend container's place and follows the API gateway's logs. `Ctrl+C` stops the dev server and detaches from the logs, but the containers keep running.

The first build downloads Maven dependencies and base images, so it takes a few minutes. The gateway only starts once every service has passed its health check and registered with Consul.

| What | Where |
|---|---|
| Frontend | http://localhost:5173 |
| API gateway | http://localhost:8080/api |
| Consul UI | http://localhost:8500 |
| Swagger UI | http://localhost:8080/swagger-ui.html, for every service (see below) |

Log in with the demo user, or register a new account on the login page:

- Email: `demo@user.com`
- Password: `password123`

The demo user is created by auth-service's Flyway migrations, and receipt-service seeds it with four years of grocery receipts.

#### Using Swagger UI

The gateway serves one Swagger UI for all services at http://localhost:8080/swagger-ui.html. Pick a service under **Select a definition** at the top right. Each service's OpenAPI spec is fetched through the gateway at `/api-docs/<service>` (for example `/api-docs/receipt-service`), and **Try it out** sends its requests through the gateway too, so receipt-service is covered even though it runs two instances. ocr-service isn't listed because it has no gateway route. The combined Swagger UI works in every setup, the quick start included, since it only needs the gateway port.

Every endpoint except login and register needs a token, so get one first:

1. Select **auth-service**, expand `POST /api/auth/login` and click **Try it out**.
2. Enter `{ "email": "demo@user.com", "password": "password123" }` and click **Execute**.
3. Copy the `token` value from the response body, without the quotes.
4. Select any other service, click **Authorize**, paste the token (without `Bearer `) and click **Authorize**.

Swagger now sends the token with every request, and keeps it when you switch to another service or reload the page, since all services use the same `bearerAuth` scheme. The token is valid for one hour. After that, requests return `401` and you need a new one. auth-service has no **Authorize** button because its endpoints don't need a token.

With `./start`, each single-instance service also serves its own Swagger UI on its own port, for example http://localhost:8081/swagger-ui/index.html for auth-service.

#### Test receipts

To try scanning without photographing your own receipts, upload one of the mock receipts in [`backend/receipt-service/src/test/resources/mock-receipts`](backend/receipt-service/src/test/resources/mock-receipts):

- **`*.png`:** clean, flat scans of Norwegian grocery receipts (Bunnpris, Coop Extra, Kiwi, Meny and Rema 1000).
- **`*_photo.jpg`:** the same receipts made to look like phone photos, with tilt, uneven light and noise. These are harder to read and show how scanning copes with real photos.
- **`expected.json`:** what is actually printed on each receipt, so you can compare it with what the scan found.

The stores are real chains, so they are recognized, but the addresses, phone numbers and receipt numbers are made up. The images are generated by [`scripts/generate_mock_receipts.py`](backend/receipt-service/scripts/generate_mock_receipts.py) (needs Python and `pip install pillow`). It uses a fixed random seed, so running it again recreates the same files. To add receipts, edit the script, which explains its usage at the top.

### 4. Stop the stack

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

## User stories

These are the main scenarios to try once the stack is running. Log in at http://localhost:5173 as the demo user (`demo@user.com` / `password123`) or create an account. The demo user comes with about four years of grocery receipts, so analytics, insights and budgets have data straight away. A new account starts empty, so begin with story 1 or 2.

1. **Scan a receipt.** *As a shopper, I want to photograph a receipt and have the store, date, total and items read for me, so that I don't have to type them in.*

   On the Dashboard, choose a file from [`mock-receipts`](backend/receipt-service/src/test/resources/mock-receipts) under **Upload Receipt Image** and click **Upload & Scan**. You can keep using the app while it scans. When a notification appears under the bell, click it, compare the result with `expected.json`, correct anything that is wrong and click **Confirm & Save**. The `*_photo.jpg` files show how scanning copes with real photos.

2. **Add receipts by hand and keep them correct.** *As a user, I want to add, find, edit and delete receipts, so that my spending data stays accurate.*

   On the Dashboard, add a receipt under **Enter Manually**, or a cinema ticket or similar under **Add Entertainment**. On **Receipts**, search by store or item (for example `KIWI` or `egg`), filter by week, month or year, and edit or delete a receipt.

3. **See where the money goes.** *As a user, I want my spending broken down by month, category, store and item, so that I can see where to cut back.*

   Open **Analytics** once a few receipts are saved. New receipts show up a moment after saving, because analytics-service builds its data from Kafka events. Change the period at the top and compare it with the previous period in the cards. Click a month bar, a category in the donut chart, a store in the table or a day in the spending calendar to drill down, and remove filters with the chips at the top. Click an item under the most-bought items to see its price history across stores.

4. **Stay within a monthly budget.** *As a user, I want to set a monthly budget and fixed expenses and see what is left as I add receipts, so that I notice early when I'm about to overspend.*

   On **Budget**, set the monthly budget and add fixed expenses such as rent or streaming. Add a receipt dated this month and check that the amount spent and the remaining amount update. Each month is saved to the history on the 1st of the next month, so a fresh install has no history yet.

5. **Get insights and a forecast.** *As a user, I want the app to point out changes in my spending and project the month's total, so that I can react before the month ends.*

   With a budget set, open **Analytics** with a period that ends today, such as **This month** or **12 months**. The forecast card projects the month's spending against the budget minus fixed expenses. The insights at the top point out new stores, rising prices, the largest receipt and categories that changed, and clicking one opens the matching filter or price history. Category changes need receipts from the three periods before the selected one.

6. **Keep my data private.** *As a user, I want only my own receipts, analytics and budget to be visible to me, so that my data stays private.*

   Click **Create Account** on the login page to register a second account. It starts empty, and nothing from the first account shows up. Every service takes the user from the token, and requests without a valid token get `401`.

7. **Watch the services run.** *As an operator, I want to see the health of every service and run more instances of a busy one, so that the system keeps up with the load.*

   Open the Consul UI at http://localhost:8500 to see each service and its health check. receipt-service and ocr-service already run two instances each (`deploy.replicas` in `compose.yml`), so both show two healthy instances without any extra commands. Upload several receipts: the gateway spreads requests over the receipt-service instances, the scan workers share the topic's 3 partitions, and each worker's call to ocr-service goes to one of its instances. `docker compose logs receipt-service ocr-service` in `backend/Docker` shows which instance handled what. To run more instances, see [Rebuild a single service](#rebuild-a-single-service).

## Development

### Rebuild a single service

After changing one service, rebuild and restart just that container:

```bash
cd backend/Docker
docker compose up -d --build receipt-service
docker compose logs -f receipt-service
```

The service containers have no fixed names (`kvitt-receipt-service-1` and so on), so use `docker compose logs` in `backend/Docker` rather than `docker logs`. That also lets you run several instances of a service, which the gateway load-balances across through Consul. receipt-service and ocr-service run two instances by default (`deploy.replicas` in `compose.yml`), which `--scale` overrides. A host port can only belong to one container, so to scale the other services, use `compose.yml` on its own, without `compose.dev.yml` and its fixed service ports:

```bash
docker compose up -d --scale receipt-service=3 --scale ocr-service=3
```

Don't scale budget-service above one instance yet: every instance runs the monthly budget history job, and they would collide.

If you change `kvitt-events`, rebuild `receipt-service`, `analytics-service`, `budget-service` and `notification-service`. Each of them compiles its own copy of the library.

### Run a service from your IDE

Each service's `application.properties` defaults to `localhost` and the ports published by `compose.dev.yml`, so you can stop one container and run that service from IntelliJ or Maven against the rest of the stack. Services fetch auth-service's public key from `http://localhost:8081/.well-known/jwks.json`. To run auth-service itself, give it the signing key from the `jwt-keys` volume:

```bash
cd backend/Docker
export JWT_PRIVATE_KEY="$(docker compose run --rm --no-deps --entrypoint cat jwt-keygen /keys/jwt.private-key)"
```

Then:

1. Install the shared event library into your local Maven repository. receipt-, analytics-, budget- and notification-service depend on it, so do this before opening them in the IDE and after every change to the library:

   ```bash
   cd backend
   ./mvnw -f kvitt-events/pom.xml install
   ```

2. Stop the container you are replacing, for example `docker compose stop budget-service` in `backend/Docker`.
3. Run the service with the Spring profile `kafka` (`SPRING_PROFILES_ACTIVE=kafka`) so it connects to Kafka on `localhost:29092`. Without it, receipt-service only logs its events (`[LOCAL-MOCK]`), and analytics-, budget- and notification-service don't consume any (so scanned receipts never produce a notification).

You can call the local instance directly on its port. Once it has registered with Consul, the gateway sends requests to it too, provided the containers can reach your machine. A passing health check in the Consul UI confirms that they can. receipt-service finds ocr-service through Consul, and the address a container registers there can't be reached from your machine. So when you run receipt-service from the IDE, run ocr-service from the IDE too, and point its `kvitt.ocr.tessdata-path` at `backend/ocr-service/src/main/resources/tessdata`.

### Frontend

The frontend talks to the gateway at `http://localhost:8080/api`, set once as `API_URL` in [`frontend/src/services/config.ts`](frontend/src/services/config.ts). To point it elsewhere, set `VITE_API_URL` in `frontend/.env.local` for `npm run dev`, or pass it as a build argument to the frontend image. Vite fixes the value when the app is built. In Docker, nginx serves the built app on port 5173 (`frontend/Dockerfile`). The gateway's CORS configuration accepts any `http://localhost:*` origin. When the token expires, the app logs out and shows the login page.

```bash
cd frontend
npm run dev     # dev server with hot reload (also started by ./start)
npm run build   # type-check and build to dist/
npm run lint    # ESLint
```

## API reference

All endpoints are reached through the gateway on `http://localhost:8080`. Everything except login and register requires `Authorization: Bearer <token>`, and every endpoint works on the signed-in user's own data. The [Swagger UI](#using-swagger-ui) documents the request and response bodies.

**Auth** (public)

| Method | Path | Description |
|---|---|---|
| `POST` | `/api/auth/register` | Create an account from `{ "email", "password" }`. Returns `409` if the email is taken |
| `POST` | `/api/auth/login` | Log in with `{ "email", "password" }`. Returns `{ "id", "email", "token" }`, with a token that is valid for one hour |

**Receipts**

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/receipts` | The user's receipts, with line items |
| `POST` | `/api/receipts` | Create a receipt. The total is calculated from the line items |
| `GET` | `/api/receipts/{id}` | Get one receipt |
| `PUT` | `/api/receipts/{id}` | Replace a receipt and its line items |
| `DELETE` | `/api/receipts/{id}` | Delete a receipt |
| `POST` | `/api/receipts/scan` | Upload an image for background scanning (multipart field `file`, max 10 MB). Returns `202` with the scan, and the result arrives later as a notification |
| `GET` | `/api/receipts/scans` | The user's scans. Filter with `?status=QUEUED&status=PROCESSING`. Without a filter, it returns all scans that are queued, processing, ready for review or failed |
| `GET` | `/api/receipts/scans/{scanId}` | One scan, with the parsed `draft` once OCR has finished |
| `POST` | `/api/receipts/scans/{scanId}/submit` | Save the verified draft (same body as `POST /api/receipts`). Returns `201` with the new receipt, `200` with the same receipt if it was already submitted, or `409` if the scan isn't ready |
| `POST` | `/api/receipts/scans/{scanId}/retry` | Queue a failed scan again with its stored image. `409` unless the scan failed |
| `DELETE` | `/api/receipts/scans/{scanId}` | Discard a scan and its image. `409` if it was already submitted |
| `GET` | `/api/receipts/merchants` | Store names known to the OCR parser, also used for the store dropdown |

**Analytics**

Every analytics endpoint except `items/price-history` takes the optional query parameters `from` and `to` (ISO dates, both inclusive), `category` and `store`, for example `/api/analytics/me/by-store?from=2026-10-01&to=2026-10-31&category=DAIRY_AND_EGGS`. A `from` after `to` returns `400`.

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/analytics/me/summary` | Number of receipts, total spent and number of items |
| `GET` | `/api/analytics/me/by-category` | Amount spent and item count per category |
| `GET` | `/api/analytics/me/by-store` | Amount spent, receipt count and last visit per store |
| `GET` | `/api/analytics/me/by-month` | Amount spent per month |
| `GET` | `/api/analytics/me/by-month-category` | Amount spent per month and category, for the stacked monthly chart |
| `GET` | `/api/analytics/me/by-day` | Amount spent and receipt count per day, for the spending calendar |
| `GET` | `/api/analytics/me/items/top` | The most-bought items, with amount spent, times bought, quantity, average and last unit price, and last purchase date. Sort with `sort=spend` (default) or `sort=count`, and set `limit` from 1 to 50 (10 by default) |
| `GET` | `/api/analytics/me/items/price-history?name=<item>` | The unit price of one item each time it was bought, with the date and store. `name` is required and matched regardless of case |
| `GET` | `/api/analytics/me/insights` | Insights for the period: categories that changed compared with the average of the three previous periods of the same length, price increases, new stores, the share of uncategorized spending and the largest receipt. Each insight links to the matching filter or item. Only `from` and `to` apply |

**Budget**

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/budget/me` | The monthly budget, or `404` if none is set |
| `POST` | `/api/budget/me` | Set the monthly budget from `{ "amount" }` |
| `GET` | `/api/budget/me/summary` | Budget, spent this month, fixed expenses, remaining amount and percentage used |
| `GET` | `/api/budget/me/fixed-expenses` | List fixed expenses |
| `POST` | `/api/budget/me/fixed-expenses` | Add a fixed expense from `{ "amount", "category" }` |
| `DELETE` | `/api/budget/me/fixed-expenses/{expenseId}` | Remove a fixed expense |
| `GET` | `/api/budget/me/history` | Monthly snapshots, newest first |
| `GET` | `/api/budget/me/history/{year}/{month}` | The snapshot for one month, or `404` if there is none |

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

# List the demo user's receipts (receipt-service takes the user from the token)
curl http://localhost:8080/api/receipts \
  -H "Authorization: Bearer $TOKEN"
```

## Databases

Each service owns its database, and no service reads another service's tables. All five run PostgreSQL 17 with the username `postgres` and the password `postgres`. The host ports are published by `compose.dev.yml` (included by `./start`).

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

- **Token signing key:** created automatically in the `jwt-keys` volume on the first start, and only mounted into auth-service. To rotate it, run `docker compose down`, then `docker volume rm kvitt_jwt-keys`, then start again. Everyone has to log in again afterwards. `docker compose down -v` (and `./rebuild`) deletes it too.
- **`JWT_EXPIRATION`:** the token lifetime in milliseconds, `3600000` (one hour) by default.
- **`JWT_JWK_SET_URI`** and **`JWT_ISSUER`:** where the gateway and services fetch the public key, and the issuer they require. Docker sets the URI to `http://auth-service:8081/.well-known/jwks.json`, and outside Docker it defaults to `localhost:8081`.
- **`GEMINI_API_KEY`** (optional, but recommended) goes in the optional file `backend/.env` (see [`backend/.env.example`](backend/.env.example)), where ocr-service reads it. Without it, receipts are read with Tesseract only. See [Gemini API key](#gemini-api-key-optional-but-recommended).
- Database credentials and the Kafka and Consul hosts are environment variables in [`backend/Docker/compose.yml`](backend/Docker/compose.yml).
- The Spring profile `kafka` turns on the Kafka producer and consumers. Docker sets it for receipt-, analytics-, budget- and notification-service. receipt-service and analytics-service also have a `local` profile that switches Kafka off entirely.

## Troubleshooting

- **The gateway returns `503`:** no instance of the target service is registered in Consul, usually because it has crashed or was just restarted. Check the Consul UI at http://localhost:8500 and the service's logs with `docker compose logs -f <service>` in `backend/Docker`.
- **The gateway or a service returns `401`:** the token is missing or expired, or it was signed with a key that has since been replaced (after the `jwt-keys` volume was deleted). Log out and log in again.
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
- **Events seem stuck in receipt-service:** check the outbox. Unpublished rows usually mean Kafka is unreachable, and the relay then logs `Could not publish outbox event`. Rows with `failed_at` set are events Kafka rejected, which the relay gave up on (it logs `Giving up on outbox event`), and `last_error` says why.

  ```bash
  docker exec receipt-db psql -U postgres -d receipt_db -c "SELECT id, topic, event_type, created_at, attempts, failed_at, last_error FROM outbox_events WHERE published_at IS NULL ORDER BY id"
  ```

  To send a set-aside event again once the cause is fixed, clear `failed_at`: `UPDATE outbox_events SET failed_at = NULL, attempts = 0 WHERE id = <id>`.
- **OCR misreads a receipt:** ocr-service logs the raw Tesseract output for every scanned image (`docker compose logs ocr-service` in `backend/Docker`), which helps when tuning the parsers in `backend/ocr-service/src/main/java/com/backend/ocrservice/ocr/parser`.
- **A scan fails at once:** check that ocr-service is healthy in the Consul UI. receipt-service logs `Receipt scan … failed` with the cause, for example `No instances available for ocr-service`.
- **Check the gateway's routes:** they are defined in [`GatewayConfig`](backend/api-gateway/src/main/java/com/backend/apigateway/GatewayConfig.java). The actuator's route listing is switched off, so it doesn't reveal the routes to everyone.

## Team contributions

We split the work by service: each of us owned the services we built end to end, backend and frontend, and most changes went through pull requests on GitHub.

| Member | GitHub | Responsibilities |
|---|---|---|
| Sean Hansen | [SeanMcKoi](https://github.com/SeanMcKoi) | - The first monolith and the React frontend<br> - receipt-service, with Tesseract OCR, the receipt parsers, Gemini reading, item categories and HEIC conversion<br> - auth-service, with registration and RS256 tokens<br> - The API gateway, Consul discovery, health checks and load balancing<br> - Background scanning with the transactional outbox and dead-letter topics<br> - notification-service with live updates<br> - Swagger sign-in<br> - Much of the Docker setup |
| Isac Rahman | [IsacRahman](https://github.com/IsacRahman) | - Budgets, first in the monolith and then as budget-service: the monthly budget, fixed expenses and monthly history<br> - JWT validation in the gateway<br> - Editing receipts before and after saving, with the store dropdown<br> - Receipt search and date filters<br> - Entertainment and electricity expenses |
| Ole Bekkevold | [smaddicted](https://github.com/smaddicted) | - analytics-service and the Analytics page: receipt snapshots built from events, the analytics and insights endpoints, period filters and comparison, drill-down, charts, the spending calendar, price history and the forecast<br> - The Kafka broker, the receipt event flow and the shared `kvitt-events` contract<br> - budget-service as a Kafka consumer<br> - Tesseract tuning for photographed receipts and the mock receipts<br> - The README rewrite for the microservice version |
