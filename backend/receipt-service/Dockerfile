# Steg 1: Bygg applikasjonen med Maven og Java 21
FROM maven:3.9.6-eclipse-temurin-21-alpine AS build
WORKDIR /app

# Kopier parent-pom og modul-pom-er (nødvendig for å løse parent POM)
COPY pom.xml .
COPY kvitt-monolith/pom.xml kvitt-monolith/
COPY receipt-service/pom.xml receipt-service/
RUN mvn dependency:go-offline -B -pl receipt-service -am

# Kopier kildekoden og bygg .jar-filen (skipper tester for å spare tid i Docker-bygget)
COPY receipt-service/src receipt-service/src
RUN mvn package -DskipTests -pl receipt-service -am

# Steg 2: Kjør applikasjonen i et minimalt Java-miljø
FROM eclipse-temurin:21-jre
WORKDIR /app

# Installer native Tesseract-avhengigheter (samme oppsett som kvitt-monolith)
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        tesseract-ocr \
        libtesseract-dev \
        libleptonica-dev && \
    rm -rf /var/lib/apt/lists/*

# Kopier OCR-språkmodeller
COPY receipt-service/src/main/resources/tessdata/eng.traineddata \
     /usr/share/tesseract-ocr/5/tessdata/eng.traineddata

COPY receipt-service/src/main/resources/tessdata/nor.traineddata \
     /usr/share/tesseract-ocr/5/tessdata/nor.traineddata

# Kopier den ferdigbygde jar-filen fra Steg 1
COPY --from=build /app/receipt-service/target/receipt-service-0.0.1-SNAPSHOT.jar app.jar

# Eksponer porten som Spring Boot kjører på
EXPOSE 8081

# Definer standard profil inni containeren. 
# Du kan endre denne til "kafka" når du starter containeren senere via docker-compose!
ENV SPRING_PROFILES_ACTIVE=local

# Startkommando for applikasjonen
ENTRYPOINT ["java", "-jar", "app.jar"]
