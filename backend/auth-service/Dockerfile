FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app

COPY auth-service/pom.xml auth-service/
RUN mvn -B -f auth-service/pom.xml dependency:go-offline

COPY auth-service/src auth-service/src
RUN mvn -B -f auth-service/pom.xml clean package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/auth-service/target/auth-service-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]