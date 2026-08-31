<img alt=logo src="frontend/public/logo.png" width="80" valign="middle">

# Kvitt — Receipt Management Application

### A full-stack application based on microservices.

## Technology Stack

Kvitt is split into a React frontend and a Spring Boot backend, with PostgreSQL as the database.

### Frontend

* React + TypeScript – UI and application logic
* Vite – Development server and build tool
* Tailwind CSS – Styling and responsive layouts
* React Router – Client-side navigation
* Fetch API – Communication with the backend REST API

### Backend

* Java 21 + Spring Boot – REST API and business logic
* Spring Security + JWT – Authentication and authorization
* Spring Data JPA / Hibernate – Database access and entity mapping
* Tess4J / Tesseract – Receipt OCR processing
* Maven – Build and dependency management

### Database

* PostgreSQL – Stores users, receipts, and receipt items
* Flyway – Database schema migrations
* HikariCP – Database connection pooling

### Data Flow
```
React
↓
REST API
↓
Spring Boot
↓
JPA / Hibernate
↓
PostgreSQL
```
**For receipt uploads:**
```
React
↓
Spring Boot
↓
Tesseract OCR
↓
Receipt Data
↓
PostgreSQL
```
---

## 📚 Documentation

For in-depth architectural details, setup guides, and development guidelines, refer to the **[Documentation](Documentation.md)**.

## 🚀 Quick Start (Recommended)

Manage your entire application stack using the automated automation scripts from the project root directory (`kvitt/`).

### 1. Start Everything
Run this command to clear database volumes, boot up the Docker container network, and launch the frontend dev server concurrently:
```bash
./start
```
* **Frontend UI:** [http://localhost:5173](http://localhost:5173) 
  * Log in with demo user, or sign up with any email to begin saving receipts
  * email: ***demo@user.com***
  * password: ***password123***
* **Backend API Docs:** [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)

### 2. Stop Everything
When you are finished working, run this command to cleanly spin down your active Docker container infrastructure and free up your local machine development ports:
```bash
./stop
```

---

## 🛠️ Manual Development Workflow

If you need to isolate or debug parts of the stack manually, use these steps.

### Step 1: Manage Database & Backend (Docker Container)
The backend and database run entirely inside Docker containers via configuration files located under the `backend/Docker/` workspace folder.

* **Start the backend stack:**
  ```bash
  cd backend/Docker && docker compose up -d
  ```
* **Check live container boot logs:**
  ```bash
  docker logs kvitt-backend
  ```
* **Rebuild after changing backend code:**
  If you make changes to Java files, you must force Docker to bypass the cache and rebuild the `.jar` executable:
  ```bash
  ./rebuild
  ```

### Step 2: Manage Frontend (Local Machine)
Run your frontend server locally to take advantage of hot-reloading. Open a separate terminal window and run:
```bash
 npm run dev
```

---

## API Testing Reference

### Quick Health Check via CLI
Verify that your database table relations are loading successfully by querying a user profile:
```bash
curl -X 'GET' 'http://localhost:8080/api/users/1' -H 'accept: */*'
```

---

## Connecting to PostgreSQL DB with IntelliJ

To browse database tables (`users`, `receipts`) directly within your IDE:

1. **Open Database Panel:** In IntelliJ, add a new **PostgreSQL** Data Source.
2. **Update Database Name:** Change the database field target from `postgres` to **`kvitt`**.
3. **Fill in Credentials:**
    * **User:** `postgres`
    * **Password:** `postgres`
    * **URL:** `jdbc:postgresql://localhost:5432/kvitt`
4. **Test and Enable Schemas:**
    * Click **Test Connection** at the bottom to ensure the driver establishes link access.
    * Go to the **Schemas** tab, check the box for **All schemas** (or select `public`), and click **OK**.
