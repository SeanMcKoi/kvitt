
## Starting Application:
### Start PostgreSQL:

``docker compose -f Docker/compose.yaml up -d``

### Start Spring Boot:

``./mvnw spring-boot:run``

### You're now ready to check REST on Swagger!
http://localhost:8080/swagger-ui/index.html#/


### In CLI:
``curl http://localhost:8080/api/receipts``



## Connecting to PostgreSQL DB with IntelliJ:

1. Update the Database Name
   - In the IntelliJ window from your screenshot, find the Database field.
   - Change postgres to kvitt. 
   
 
2. Fill in the Credentials 
    - User: postgres
   - Password: postgres
   

3. Test and Enable Schemas
   - Click Test Connection at the bottom to ensure it succeeds.
   - Go to the Schemas tab (right next to Options in your screenshot).
   - Check the box for All schemas or your specific application schema (usually public).
   - Click OK to save.