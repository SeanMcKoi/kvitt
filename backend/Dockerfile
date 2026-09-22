# Build
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /app

COPY pom.xml .

COPY kvitt-events/pom.xml kvitt-events/
COPY kvitt-events/src kvitt-events/src

COPY receipt-service/pom.xml receipt-service/
COPY receipt-service/src receipt-service/src

RUN mvn clean package -DskipTests -pl receipt-service -am


# Run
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