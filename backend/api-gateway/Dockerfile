FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app

COPY api-gateway/pom.xml api-gateway/
RUN mvn -B -f api-gateway/pom.xml dependency:go-offline

COPY api-gateway/src api-gateway/src
RUN mvn -B -f api-gateway/pom.xml clean package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/api-gateway/target/api-gateway-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]