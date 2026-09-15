# Build:
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /app

# Keep the multi-module layout: the monolith inherits from the parent pom.
# Building the child with -f resolves the parent via relativePath without
# requiring the other modules (receipt-service, analytics-service) to exist.
COPY pom.xml .
COPY kvitt-monolith/pom.xml ./kvitt-monolith/pom.xml
COPY kvitt-monolith/src ./kvitt-monolith/src

RUN mvn -f kvitt-monolith/pom.xml clean package -DskipTests

# Run:
FROM eclipse-temurin:21-jre

# Install native Tesseract dependencies
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        tesseract-ocr \
        libtesseract-dev \
        libleptonica-dev && \
    rm -rf /var/lib/apt/lists/*

# Copy OCR language models
COPY kvitt-monolith/src/main/resources/tessdata/eng.traineddata \
     /usr/share/tesseract-ocr/5/tessdata/eng.traineddata

COPY kvitt-monolith/src/main/resources/tessdata/nor.traineddata \
     /usr/share/tesseract-ocr/5/tessdata/nor.traineddata

WORKDIR /app

COPY --from=build /app/kvitt-monolith/target/kvitt-monolith-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]