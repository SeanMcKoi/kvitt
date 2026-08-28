
## Starting Application:
### Start PostgreSQL:

``docker compose -f Docker/compose.yml up -d``

### Start Spring Boot:

``./mvnw spring-boot:run``

### You're now ready to check REST on Swagger!
http://localhost:8080/swagger-ui/index.html#/


### In CLI:
``curl http://localhost:8080/api/receipts``



## Connecting to PostgreSQL DB with IntelliJ:

1. Update the Database Name
   - In the IntelliJ window, find the Database field.
   - Change postgres to kvitt. 
   
 
2. Fill in the Credentials 
    - User: postgres
   - Password: postgres
   

3. Test and Enable Schemas
   - Click Test Connection at the bottom to ensure it succeeds.
   - Go to the Schemas tab (right next to Options in your screenshot).
   - Check the box for All schemas or your specific application schema (usually public).
   - Click OK to save.


# DEV

## Daily Development Workflow

### In Root folder (kvitt/)
```./start```

This command will spin up Docker containers and start npm run dev.

You can now open http://localhost:5173 in your browser, log in with an email, and start saving receipts directly into your Docker PostgreSQL database!

### Alternatively:
#### Step 1: Start your backend infrastructure
 Run from your project root folder to start your DB and Java app

```cd backend && docker compose -f Docker/compose.yml up -d```

#### Step 2: Start your frontend server 
Open new terminal window (from root) and write

```cd frontend && npm run dev```

### Editing backend code
Whenever you update backend code, you just need to pass the --build flag to reconstruct the container binary:

```docker compose -f Docker/compose.yml up -d --build```