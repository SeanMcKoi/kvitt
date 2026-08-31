# KvittDocs
## Table of Contents
* [1. Overview](#1-overview)
* [2. High-Level Architecture](#2-high-level-architecture)
    * [2.1 Architectural style](#21-architectural-style)
* [3. Technology Stack](#3-technology-stack)
* [4. Backend Architecture](#4-backend-architecture)
    * [4.1 Controllers](#41-controllers)
    * [4.2 Services](#42-services)
* [5. Persistence Architecture](#5-persistence-architecture)
* [6. Database Model](#6-database-model)
    * [6.1 Users](#61-users)
    * [6.2 Receipts](#62-receipts)
    * [6.3 Receipt Items](#63-receipt-items)
* [7. Why Receipt Items Are Separate](#7-why-receipt-items-are-separate)
* [8. Authentication Architecture](#8-authentication-architecture)


## 1. Overview

Kvitt is a full-stack receipt management and spending-analysis
application.

The core workflow is:

1.  A user creates an account or logs in.
2.  The frontend receives a JWT from the backend.
3.  The user can add receipts manually or upload a receipt image.
4.  Uploaded receipt images are processed through OCR.
5.  The backend converts the extracted information into domain objects.
6.  Receipts and receipt items are persisted in PostgreSQL.
7.  The frontend retrieves the authenticated user's receipts and
    presents them for inspection.
8.  The same receipt data forms the foundation for future analytics and
    budgeting functionality.

The system is intentionally split into a React frontend, a Spring Boot
REST API, and a PostgreSQL database.

------------------------------------------------------------------------

## 2. High-Level Architecture

``` text
┌──────────────────────────────┐
│          React UI            │
│       Vite + TypeScript      │
│                              │
│ Login / Register             │
│ Receipt upload               │
│ Manual receipt entry         │
│ Receipt list                 │
│ Dashboard / Analytics /      │
│ Budget views                 │
└──────────────┬───────────────┘
               │ HTTP / JSON
               │ Multipart + JWT
               ▼
┌──────────────────────────────┐
│       Spring Boot API        │
│                              │
│ Controllers                  │
│     ↓                        │
│ Services                     │
│     ↓                        │
│ Repositories                 │
│     ↓                        │
│ JPA / Hibernate              │
└──────────────┬───────────────┘
               │
               ▼
┌──────────────────────────────┐
│         PostgreSQL           │
│                              │
│ users                        │
│ receipts                     │
│ receipt_items                │
└──────────────────────────────┘

Receipt image flow:

React
  │
  │ multipart/form-data
  ▼
Receipt OCR endpoint
  │
  ▼
OCR service / Tess4j
  │
  ▼
Receipt parsing
  │
  ▼
Receipt + ReceiptItems
  │
  ▼
PostgreSQL
```

### 2.1 Architectural style

Kvitt currently follows a **layered monolithic architecture**.

The backend is deployed and executed as one Spring Boot application, but
responsibilities are separated into:

-   API/controller layer
-   service/business layer
-   persistence/repository layer
-   database layer
-   OCR/integration functionality

This is preferable to introducing microservices at the current project
size because the domain is still relatively small and the main
complexity is domain functionality rather than infrastructure scale.

------------------------------------------------------------------------

# 3. Technology Stack

## Frontend

-   React
-   TypeScript
-   Vite
-   React Router
-   Tailwind CSS
-   Browser Fetch API

The frontend is responsible for:

-   user interaction
-   client-side routing
-   form state
-   authentication state
-   receipt presentation
-   uploading receipt images
-   displaying API responses

The frontend does **not** directly access PostgreSQL.

## Backend

-   Java 21
-   Spring Boot
-   Spring Web
-   Spring Security
-   Spring Data JPA
-   Hibernate
-   Flyway
-   PostgreSQL
-   Tess4j / Tesseract OCR
-   Maven

The backend owns:

-   authentication
-   authorization
-   business logic
-   OCR processing
-   persistence
-   domain relationships
-   validation of server-side operations

## Database

PostgreSQL is used as the persistent data store.

Flyway owns schema evolution so that database changes are version
controlled and reproducible.

------------------------------------------------------------------------

# 4. Backend Architecture

The backend follows the conventional Spring layering:

``` text
HTTP Request
     │
     ▼
Controller
     │
     ▼
Service
     │
     ▼
Repository
     │
     ▼
JPA / Hibernate
     │
     ▼
PostgreSQL
```

## 4.1 Controllers

Controllers expose REST endpoints to the frontend.

Examples include:

``` text
/api/auth/login
/api/users
/api/users/{id}
/api/users/{id}/receipts
/api/users/email/{email}

/api/receipts
/api/receipts/{id}
/api/receipts/ocr
```

Controllers should remain relatively thin.

Their responsibility is to:

-   receive HTTP requests
-   deserialize request data
-   validate basic request requirements
-   call the appropriate service
-   return an HTTP response

Business rules should live in services rather than controllers.

------------------------------------------------------------------------

## 4.2 Services

Services contain the application's business logic.

Relevant service responsibilities include:

### UserService

Responsible for operations such as:

-   retrieving users
-   creating users
-   finding users by ID
-   finding users by email
-   retrieving receipts belonging to a user

### ReceiptService

Responsible for:

-   creating receipts
-   retrieving receipts
-   retrieving receipts for a user
-   processing OCR-derived receipt data
-   coordinating receipt persistence

The service layer provides an important boundary between HTTP concerns
and domain logic.

This means the same business logic can later be reused by:

-   REST endpoints
-   scheduled jobs
-   import functionality
-   administrative tools
-   tests

without duplicating logic inside controllers.

------------------------------------------------------------------------

# 5. Persistence Architecture

Spring Data JPA is used for persistence.

Repositories extend `JpaRepository`, providing standard CRUD operations
while allowing custom queries where needed.

Example conceptual structure:

``` text
ReceiptRepository
        │
        ├── findAll()
        ├── findById()
        ├── save()
        └── findByUserId(...)
```

The persistence layer is deliberately kept separate from business logic.

This makes it possible to change persistence details without rewriting
the REST layer.

------------------------------------------------------------------------

# 6. Database Model

The current core schema contains three main entities.

``` text
┌──────────────┐
│    users     │
├──────────────┤
│ id PK        │
│ email UNIQUE │
│ password     │
└──────┬───────┘
       │ 1
       │
       │ N
┌──────▼──────────┐
│    receipts     │
├─────────────────┤
│ id PK           │
│ store_name      │
│ receipt_date    │
│ total_amount    │
│ user_id FK      │
└──────┬──────────┘
       │ 1
       │
       │ N
┌──────▼──────────────┐
│   receipt_items     │
├─────────────────────┤
│ id PK               │
│ name                │
│ quantity            │
│ price               │
│ receipt_id FK       │
└─────────────────────┘
```

## 6.1 Users

``` sql
users
-----
id
email
password
```

`email` is unique.

Passwords are stored as password hashes rather than plaintext passwords.

------------------------------------------------------------------------

## 6.2 Receipts

``` sql
receipts
--------
id
store_name
receipt_date
total_amount
user_id
```

Each receipt belongs to exactly one user.

This creates:

``` text
User 1 ──────── N Receipts
```

The foreign key ensures that a receipt cannot reference a non-existent
user.

------------------------------------------------------------------------

## 6.3 Receipt Items

``` sql
receipt_items
-------------
id
name
quantity
price
receipt_id
```

A receipt can contain many receipt items:

``` text
Receipt 1 ──────── N ReceiptItems
```

`ON DELETE CASCADE` is used for receipt items so that deleting a receipt
also removes its child items.

This prevents orphaned line items.

------------------------------------------------------------------------

# 7. Why Receipt Items Are Separate

Receipt items are intentionally modeled as a separate entity rather than
storing all purchased products in a JSON column or a single text field.

This decision is important for the application's long-term purpose.

For example:

``` text
Receipt
  ├── Milk
  ├── Bread
  ├── Chicken
  └── Coffee
```

Each item can later be used for analytics.

This enables future features such as:

-   spending by product
-   spending by category
-   purchase frequency
-   average item price
-   quantity analysis
-   recurring purchases
-   price development
-   category budgets

A denormalized receipt-text approach would make these queries
considerably harder.

------------------------------------------------------------------------

# 8. Authentication Architecture

Kvitt uses JWT-based authentication.

The authentication flow is:

``` text
React
  │
  │ POST /api/auth/login
  │ email + password
  ▼
Spring Boot
  │
  │ validate credentials
  │
  │ generate JWT
  ▼
React
  │
  │ receives:
  │ {
  │   id,
  │   email,
  │   token
  │ }
  ▼
Client authentication state
```

The login response is represented by:

``` java
public record LoginResponse(
    Long id,
    String email,
    String token
) {}
```

The token is subsequently sent using:

``` http
Authorization: Bearer <token>
```

for protected API requests.

------------------------------------------------------------------------

# 9. Registration Flow

Registration is implemented as two sequential operations.

``` text
User
 │
 ▼
POST /api/users
 │
 ▼
Create user
 │
 ▼
POST /api/auth/login
 │
 ▼
Receive JWT
 │
 ▼
Authenticated application state
```

The frontend therefore does not require the user to manually log in
again after registration.

The design also keeps account creation and authentication conceptually
separate:

-   `/users` creates the account
-   `/auth/login` authenticates the account

This is a clean separation of responsibilities.

------------------------------------------------------------------------

# 10. Authentication Data Flow

For protected requests:

``` text
React
  │
  │ Authorization: Bearer JWT
  ▼
Spring Security
  │
  ├── verify token
  │
  └── authenticate request
          │
          ▼
      Controller
          │
          ▼
        Service
          │
          ▼
       Database
```

The frontend should not be considered the authority for authorization.

A user ID supplied by the browser is treated as request data, while the
backend/security context should ultimately determine which resources the
authenticated user is allowed to access.

This distinction becomes particularly important as the application
grows.

------------------------------------------------------------------------

# 11. Receipt Creation --- Manual Entry

Manual receipt creation follows this flow:

``` text
User enters:
    store name
    total amount
    ↓
React creates JSON payload
    ↓
POST /api/receipts
    ↓
Authorization: Bearer JWT
    ↓
ReceiptController
    ↓
ReceiptService
    ↓
ReceiptRepository
    ↓
PostgreSQL
    ↓
Created Receipt
    ↓
JSON response
    ↓
React state updated
```

The frontend currently generates the receipt date using the current
client date.

Example payload:

``` json
{
  "storeName": "KIWI",
  "receiptDate": "2026-08-30",
  "totalAmount": 249.90
}
```

The backend remains responsible for persistence and domain validation.

------------------------------------------------------------------------

# 12. Receipt Creation --- OCR

OCR receipt processing follows a different input path.

``` text
User
 │
 │ selects image
 ▼
React
 │
 │ multipart/form-data
 │ image
 │ userId
 ▼
POST /api/receipts/ocr
 │
 ▼
ReceiptController
 │
 ▼
ReceiptService
 │
 ▼
Tess4j / Tesseract
 │
 ▼
Raw OCR text
 │
 ▼
Receipt parsing
 │
 ├── store
 ├── date
 ├── total
 └── line items
 │
 ▼
Receipt + ReceiptItems
 │
 ▼
PostgreSQL
 │
 ▼
Receipt JSON
 │
 ▼
React
```

The OCR pipeline is intentionally part of the backend rather than the
frontend.

This provides several advantages:

1.  OCR implementation details are hidden from clients.
2.  The OCR library can be replaced without changing the frontend API.
3.  Image processing remains centralized.
4.  Business rules can be applied after OCR.
5.  Different clients can use the same OCR API.

------------------------------------------------------------------------

# 13. OCR as an Integration Boundary

Tess4j/Tesseract is treated as an external processing dependency.

Conceptually:

``` text
Receipt image
     │
     ▼
OCR adapter
     │
     ▼
Raw text
     │
     ▼
Domain parser
     │
     ▼
Receipt domain model
```

This separation is important.

OCR output is inherently unreliable and should not be treated as
already-valid domain data.

For example, OCR may return:

``` text
KIWI
29/08/26
MILK 22,90
BREAD 39,90
TOTAL 62,80
```

The application must transform that into structured data:

``` text
Receipt
 ├── storeName = KIWI
 ├── receiptDate = 2026-08-29
 ├── totalAmount = 62.80
 │
 └── items
      ├── Milk   × 1   22.90
      └── Bread  × 1   39.90
```

------------------------------------------------------------------------

# 14. Receipt Retrieval Flow

When a user logs in, the frontend retrieves the user's receipts.

``` text
Login succeeds
    │
    ▼
React stores user + JWT
    │
    ▼
useEffect detects authenticated state
    │
    ▼
GET /api/users/{userId}/receipts
    │
    │ Authorization: Bearer JWT
    ▼
UserController
    │
    ▼
UserService
    │
    ▼
ReceiptRepository
    │
    ▼
PostgreSQL
    │
    ▼
Receipts + items
    │
    ▼
JSON
    │
    ▼
React receipt state
```

The frontend then renders the receipts from local React state.

------------------------------------------------------------------------

# 15. Fetching Receipt Items

Receipt retrieval uses a fetch strategy that loads receipt items
together with their parent receipts.

The repository uses a `LEFT JOIN FETCH` approach.

Conceptually:

``` sql
SELECT r
FROM Receipt r
LEFT JOIN FETCH r.items
WHERE r.user.id = :userId
```

The purpose is to avoid returning receipts without their associated
items and to reduce the risk of lazy-loading problems after the
persistence context has closed.

The `LEFT JOIN` is also important because a receipt is allowed to exist
without OCR-detected items.

That means:

``` text
Receipt A
 ├── item 1
 ├── item 2
 └── item 3

Receipt B
 └── no items
```

Both receipts remain valid domain objects.

------------------------------------------------------------------------

# 16. Frontend Architecture

The frontend is a client-side React application.

The application is responsible for presentation and interaction while
the backend remains the source of truth for persisted data.

The intended component structure is approximately:

``` text
src/
├── components/
│   ├── Navbar
│   ├── ProtectedRoute
│   ├── ReceiptCard
│   ├── ReceiptList
│   └── ManualReceiptForm
│
├── pages/
│   ├── LoginPage
│   ├── DashboardPage
│   ├── ReceiptsPage
│   ├── AnalyticsPage
│   └── BudgetPage
│
├── services/
│   ├── authService
│   └── receiptService
│
├── types/
│   ├── auth
│   └── receipt
│
└── App.tsx
```

The exact folder structure may evolve, but the architectural principle
should remain:

> UI components should not contain backend business logic.

------------------------------------------------------------------------

# 17. Client-Side State

The frontend maintains transient application state such as:

``` text
user
token
receipts
selectedReceiptId
form values
upload status
```

Receipt data received from the API is stored in React state for
rendering.

For example:

``` text
API response
    ↓
setReceipts(...)
    ↓
React state
    ↓
ReceiptList
    ↓
ReceiptCard
```

This means the UI can immediately display a newly-created receipt
without requiring a complete page reload.

------------------------------------------------------------------------

# 18. Authentication State Decision

The current implementation keeps the authenticated user and JWT in React
state.

Conceptually:

``` text
Login
  ↓
setUser(...)
setToken(...)
  ↓
Authenticated UI
```

Logout clears this state:

``` text
setUser(null)
setToken(null)
setReceipts([])
```

This is simple and appropriate for the current development-stage
implementation.

A persistent login mechanism can later move authentication state into a
dedicated authentication provider/context and persist a suitable session
mechanism.

The important architectural rule is that receipt data should not be
treated as permanent client state: PostgreSQL remains the source of
truth.

------------------------------------------------------------------------

# 19. API Design

The API follows REST-style resource separation.

## Authentication

``` text
POST /api/auth/login
```

Used to authenticate an existing user and return a JWT.

## Users

``` text
GET    /api/users
POST   /api/users
GET    /api/users/{id}
GET    /api/users/{id}/receipts
GET    /api/users/email/{email}
```

## Receipts

``` text
GET    /api/receipts
POST   /api/receipts
GET    /api/receipts/{id}
POST   /api/receipts/ocr
```

The frontend communicates exclusively with these HTTP interfaces rather
than accessing backend classes directly.

------------------------------------------------------------------------

# 20. Data Ownership

A key architectural decision is to define a clear source of truth.

``` text
Frontend
    = presentation state

Backend
    = business logic + authorization

Database
    = persistent source of truth
```

The frontend can optimistically update its display after successful API
responses, but a page reload should reconstruct the application state
from the backend.

This prevents divergence between client state and persistent state.

------------------------------------------------------------------------

# 21. User Data Isolation

Receipts are associated with users using:

``` text
receipts.user_id
```

Therefore:

``` text
User A
 ├── Receipt 1
 ├── Receipt 2
 └── Receipt 3

User B
 ├── Receipt 4
 └── Receipt 5
```

The backend must ensure that authenticated users can only access their
own receipts.

This is an important security invariant:

> A valid JWT for User A must never grant access to User B's receipts.

The frontend's `userId` is therefore not sufficient as an authorization
mechanism.

------------------------------------------------------------------------

# 22. Why PostgreSQL

PostgreSQL is appropriate because Kvitt contains strongly relational
data.

The relationships are clear:

``` text
User
  └── Receipts
        └── Receipt Items
```

A relational database provides:

-   foreign-key integrity
-   transactions
-   numeric types for monetary values
-   indexed lookups
-   structured queries
-   aggregation for analytics

These properties are particularly useful for the application's future
analytics features.

------------------------------------------------------------------------

# 23. Monetary Data

Receipt amounts use PostgreSQL `NUMERIC` types:

``` sql
NUMERIC(12, 2)
```

rather than floating-point database types.

This is intentional because monetary values should not rely on binary
floating-point representation.

The application should continue to treat money as decimal values
throughout the domain and persistence layers.

------------------------------------------------------------------------

# 24. Database Migration Strategy

Flyway is responsible for database schema migrations.

Migrations use versioned files:

``` text
V1__create_users.sql
V2__create_receipts.sql
V3__create_receipt_items.sql
...
```

Each migration should be:

-   versioned
-   deterministic
-   reproducible
-   applied in order
-   committed to source control

Database changes should be made through migrations rather than manually
modifying the development database.

This makes a fresh environment reproducible.

------------------------------------------------------------------------

# 25. Demo / Seed Data

The project uses seed data for development and demonstration.

The demo account is intended to contain realistic receipt data,
including receipt items.

This is useful because analytics functionality requires meaningful data
rather than an empty database.

Seed data should remain clearly separated from production data and
should never contain real user information.

------------------------------------------------------------------------

# 26. Error Handling

The frontend checks HTTP response status codes.

Examples include:

``` text
200 / 201
    successful operation

401
    invalid or missing authentication

409
    account already exists

4xx
    invalid client request

5xx
    backend/server failure
```

The frontend then converts these failures into user-facing messages.

The backend should ideally return consistent error responses as the
application matures.

A future standard error format could be:

``` json
{
  "timestamp": "...",
  "status": 400,
  "error": "Bad Request",
  "message": "Invalid receipt data",
  "path": "/api/receipts"
}
```

------------------------------------------------------------------------

# 27. CORS

During local development the frontend and backend run on different
origins.

Typical development setup:

``` text
Frontend: http://localhost:5173
Backend:  http://localhost:8080
```

Because these are different origins, CORS configuration is required.

The backend therefore permits the frontend origin to call the REST API.

CORS should be configured explicitly for deployment rather than leaving
a permissive development configuration enabled in production.

------------------------------------------------------------------------

# 28. Security Decisions

Current security responsibilities are divided as follows:

``` text
Frontend
 └── sends credentials / JWT

Spring Security
 └── authenticates requests

Application services
 └── enforce business rules

Database
 └── enforces relational integrity
```

Important rules:

-   passwords must never be stored as plaintext
-   JWTs must be validated server-side
-   protected endpoints require authentication
-   user ownership must be enforced server-side
-   CORS should be restricted in production
-   OCR uploads should eventually have file-size/type validation

------------------------------------------------------------------------

# 29. Data Flow Principles

The project follows several important data-flow principles.

## Principle 1 --- Clients communicate through the API

``` text
React → REST API → Database
```

not:

``` text
React → Database
```

This keeps security and business rules centralized.

## Principle 2 --- OCR produces input, not truth

``` text
Image
 ↓
OCR
 ↓
Parsed data
 ↓
Validation
 ↓
Domain object
 ↓
Database
```

OCR results should therefore be considered untrusted extracted data.

## Principle 3 --- Database is the source of truth

React state is temporary.

PostgreSQL contains the authoritative persisted state.

## Principle 4 --- Authorization happens server-side

The frontend can hide UI elements, but hiding a button is not security.

The backend must determine whether the authenticated user is allowed to
perform the operation.

## Principle 5 --- Domain relationships remain normalized

Users, receipts and receipt items are separate entities.

This supports analytics without requiring large-scale refactoring later.

------------------------------------------------------------------------

# 30. End-to-End Example

Consider a user uploading a receipt from a grocery store.

### Step 1 --- Authentication

``` text
POST /api/auth/login
```

The backend validates the password and returns a JWT.

### Step 2 --- Image selection

The user selects:

``` text
receipt.jpg
```

### Step 3 --- Upload

React sends:

``` text
POST /api/receipts/ocr
Authorization: Bearer <JWT>
Content-Type: multipart/form-data
```

### Step 4 --- Authentication

Spring Security validates the JWT.

### Step 5 --- OCR

Tess4j/Tesseract processes the image.

### Step 6 --- Parsing

The extracted text is converted into structured receipt data.

### Step 7 --- Persistence

The backend stores:

``` text
users
  ↓
receipts
  ↓
receipt_items
```

### Step 8 --- Response

The newly created receipt is returned as JSON.

### Step 9 --- UI update

React adds the returned receipt to its local receipt state.

The user can immediately see the receipt.

------------------------------------------------------------------------

# 31. Analytics Data Flow

Analytics is built on top of the existing receipt model.

Conceptually:

``` text
Receipt Items
     │
     ▼
Aggregation / Query Layer
     │
     ├── spending by month
     ├── spending by store
     ├── spending by category
     ├── average receipt
     └── purchase frequency
     │
     ▼
Analytics API
     │
     ▼
React charts
```

This is one of the main reasons the normalized receipt-item model was
chosen.

The analytics layer should query persisted data rather than calculate
important historical metrics solely from frontend state.

------------------------------------------------------------------------

# 32. Budget Data Flow

The planned budget functionality can use the same source data:

``` text
Receipts
   │
   ▼
Spending totals
   │
   ▼
Budget comparison
   │
   ├── budget limit
   ├── actual spending
   └── remaining amount
   │
   ▼
Budget UI
```

Budget logic should eventually live in the backend so that calculations
remain consistent between clients.

------------------------------------------------------------------------

# 33. Architectural Decisions Summary

  -----------------------------------------------------------------------
  Decision                            Reason
  ----------------------------------- -----------------------------------
  React frontend                      Component-based UI and strong
                                      TypeScript support

  Spring Boot backend                 Clear REST and layered architecture

  PostgreSQL                          Strong relational model and
                                      analytics support

  JPA/Hibernate                       Reduces persistence boilerplate

  Flyway                              Version-controlled database schema

  JWT authentication                  Stateless API authentication

  Separate OCR service boundary       Isolates unreliable external
                                      processing

  Separate receipt items              Enables detailed analytics

  `NUMERIC(12,2)` for money           Avoids floating-point monetary
                                      precision issues

  Layered monolith                    Lower complexity than microservices
                                      at current scale

  Backend as authorization boundary   Prevents client-side authorization
                                      bypass

  Database as source of truth         Prevents client state from becoming
                                      authoritative

  `LEFT JOIN FETCH` for receipt items Retrieves receipts with optional
                                      child items efficiently
  -----------------------------------------------------------------------

------------------------------------------------------------------------

# 34. Current Limitations / Technical Debt

The current architecture is suitable for the project, but several areas
should be strengthened before production deployment.

### Authentication persistence

The current client implementation keeps authentication state in memory.
A browser refresh can therefore require authentication state to be
reconstructed.

A production implementation should use a deliberate session/token
persistence strategy.

### User ID in OCR requests

The current OCR upload sends a `userId` form field.

The stronger design is to derive the user identity from the
authenticated JWT/security context rather than trusting a
client-supplied user ID.

Conceptually:

``` text
Current:

JWT + userId
       ↓
backend


Preferred:

JWT
 ↓
SecurityContext
 ↓
authenticated user
```

### API consistency

The API can be further standardized around DTOs, validation and
consistent error responses.

### OCR reliability

OCR parsing should eventually include:

-   confidence handling
-   validation
-   fallback parsing
-   malformed receipt handling
-   manual correction

### Configuration

API URLs and other environment-specific settings should be externalized
rather than hardcoded.

For example:

``` text
VITE_API_URL
```

for the frontend.

### Production CORS

Development CORS settings should not be reused unchanged in production.

------------------------------------------------------------------------

# 35. Future Architecture

The project should initially remain a modular monolith.

A possible future structure is:

``` text
kvitt/
├── auth/
├── user/
├── receipt/
├── ocr/
├── analytics/
├── budget/
└── shared/
```

Each module can own its:

-   controller
-   service
-   repository
-   DTOs
-   domain logic

If the system eventually becomes large enough, modules can be extracted
into separate services.

For example:

``` text
                  ┌──────────────┐
                  │ React Client │
                  └──────┬───────┘
                         │
                    API Gateway
                         │
        ┌────────────────┼────────────────┐
        ▼                ▼                ▼
   Auth Service    Receipt Service   Analytics Service
                         │
                         ▼
                    OCR Service
```

However, this should be considered a future scaling option rather than
the current architecture.

------------------------------------------------------------------------

# 36. Development Philosophy

The architecture prioritizes **clear boundaries over premature
complexity**.

The main boundaries are:

``` text
UI
 │
 │ HTTP
 ▼
API
 │
 │ method calls
 ▼
Business logic
 │
 │ repository operations
 ▼
Persistence
 │
 ▼
Database
```

External processing such as OCR is isolated behind a backend boundary.

This makes the system easier to test, debug and evolve.

------------------------------------------------------------------------

# 37. Final Architecture

The resulting system can be summarized as:

``` text
                        ┌──────────────────────┐
                        │      React/Vite      │
                        │     TypeScript UI    │
                        └──────────┬───────────┘
                                   │
                         HTTPS / JSON / Multipart
                                   │
                                   ▼
                        ┌──────────────────────┐
                        │     Spring Boot      │
                        │                      │
                        │  Spring Security     │
                        │        ↓             │
                        │    Controllers       │
                        │        ↓             │
                        │     Services         │
                        │        ↓             │
                        │    Repositories      │
                        └──────┬───────┬───────┘
                               │       │
                         JPA   │       │ OCR
                               │       ▼
                               │   ┌─────────┐
                               │   │ Tess4j  │
                               │   │Tesseract│
                               │   └────┬────┘
                               │        │
                               ▼        │
                        ┌──────────────────────┐
                        │      PostgreSQL       │
                        │                      │
                        │ users                │
                        │ receipts             │
                        │ receipt_items        │
                        └──────────────────────┘
```

The core architectural idea is simple:

> **React handles interaction, Spring Boot handles business logic and
> security, OCR handles extraction, and PostgreSQL stores the
> authoritative structured data.**

This structure gives Kvitt a clean foundation for expanding from receipt
capture into spending analytics and budgeting without requiring a
fundamental rewrite of the system.
