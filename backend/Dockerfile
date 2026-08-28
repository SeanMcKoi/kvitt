# Stage 1: Build the application jar file
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Execute the application jar file
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/kvitt-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
