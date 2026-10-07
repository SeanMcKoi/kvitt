# Build Stage
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /app

# 1. Build and install the shared library dependency (kvitt-events)
COPY kvitt-events/pom.xml kvitt-events/
COPY kvitt-events/src kvitt-events/src
RUN mvn clean install -f kvitt-events/pom.xml -DskipTests

# 2. Copy POM and pre-fetch third-party dependencies (cached unless pom.xml changes)
COPY receipt-service/pom.xml receipt-service/
RUN mvn -f receipt-service/pom.xml dependency:go-offline -DexcludeGroupIds=com.backend

# 3. Copy source code and package application
COPY receipt-service/src receipt-service/src
RUN mvn clean package -f receipt-service/pom.xml -Dmaven.test.skip=true

# Run Stage
FROM eclipse-temurin:21-jre

# Install native Tesseract dependencies
RUN apt-get update && \
    apt-get install -y --no-install-recommends \
        tesseract-ocr \
        libtesseract-dev \
        libleptonica-dev && \
    rm -rf /var/lib/apt/lists/*

# Install OCR language models
COPY receipt-service/src/main/resources/tessdata/eng.traineddata \
     /usr/share/tesseract-ocr/5/tessdata/eng.traineddata

COPY receipt-service/src/main/resources/tessdata/nor.traineddata \
     /usr/share/tesseract-ocr/5/tessdata/nor.traineddata

ENV TESSDATA_PREFIX=/usr/share/tesseract-ocr/5/tessdata

WORKDIR /app

COPY --from=build /app/receipt-service/target/receipt-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]