FROM maven:3.9.6-eclipse-temurin-21-alpine AS build

WORKDIR /build

# 1. Build and install the shared library dependency (kvitt-events) first
COPY kvitt-events/pom.xml kvitt-events/
COPY kvitt-events/src kvitt-events/src
RUN mvn -B clean install -f kvitt-events/pom.xml -DskipTests

# 2. Copy analytics-service files and cache third-party dependencies
COPY analytics-service/pom.xml analytics-service/
RUN mvn -B -f analytics-service/pom.xml dependency:go-offline

# 3. Copy analytics-service source code and package the application
COPY analytics-service/src analytics-service/src
RUN mvn -B -f analytics-service/pom.xml clean package -DskipTests

# Run Stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /build/analytics-service/target/analytics-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "app.jar"]