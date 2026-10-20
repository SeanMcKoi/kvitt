FROM maven:3.9.6-eclipse-temurin-21-alpine AS build

WORKDIR /build

# 1. Copy and install the shared library dependency (kvitt-events) first
COPY kvitt-events/pom.xml kvitt-events/
COPY kvitt-events/src kvitt-events/src
RUN mvn -B clean install -f kvitt-events/pom.xml -DskipTests

# 2. Copy notification-service files and cache third-party dependencies
COPY notification-service/pom.xml notification-service/
RUN mvn -B -f notification-service/pom.xml dependency:go-offline

# 3. Copy notification-service source code and package the application
COPY notification-service/src notification-service/src
RUN mvn -B -f notification-service/pom.xml clean package -DskipTests

# Run Stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /build/notification-service/target/notification-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8085

ENTRYPOINT ["java", "-jar", "app.jar"]
