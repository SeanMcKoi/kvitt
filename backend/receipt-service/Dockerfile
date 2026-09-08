# Steg 1: Bygg applikasjonen med Maven og Java 21
FROM maven:3.9.6-eclipse-temurin-21-alpine AS build
WORKDIR /app

# Kopier pom.xml og last ned avhengigheter (caches for raskere bygging senere)
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Kopier kildekoden og bygg .jar-filen (skipper tester for å spare tid i Docker-bygget)
COPY src ./src
RUN mvn package -DskipTests

# Steg 2: Kjør applikasjonen i et minimalt Java-miljø
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Kopier den ferdigbygde jar-filen fra Steg 1
COPY --from=build /app/target/receipt-service-0.0.1-SNAPSHOT.jar app.jar

# Eksponer porten som Spring Boot kjører på
EXPOSE 8080

# Definer standard profil inni containeren. 
# Du kan endre denne til "kafka" når du starter containeren senere via docker-compose!
ENV SPRING_PROFILES_ACTIVE=local

# Startkommando for applikasjonen
ENTRYPOINT ["java", "-jar", "app.jar"]
