FROM maven:3.9.6-eclipse-temurin-21-alpine AS build

WORKDIR /build

# 1. Copy and install the shared library dependency (kvitt-events) first
COPY kvitt-events/pom.xml kvitt-events/
COPY kvitt-events/src kvitt-events/src
RUN mvn -B clean install -f kvitt-events/pom.xml -DskipTests

# 2. Copy receipt-service files and cache third-party dependencies
COPY receipt-service/pom.xml receipt-service/
RUN mvn -B -f receipt-service/pom.xml dependency:go-offline

# 3. Copy receipt-service source code and package the application
COPY receipt-service/src receipt-service/src
RUN mvn -B -f receipt-service/pom.xml clean package -DskipTests

# Run Stage
FROM eclipse-temurin:21-jre-alpine

# Install Tesseract and Norwegian/English language data
RUN apk add --no-cache \
    tesseract-ocr \
    tesseract-ocr-data-eng \
    tesseract-ocr-data-nor

# Alpine stores the traineddata files here
ENV TESSDATA_PREFIX=/usr/share/tessdata

# Tesseract's OpenMP threads crawl inside the JVM (about 10x slower than the CLI per page)
ENV OMP_THREAD_LIMIT=1

WORKDIR /app

COPY --from=build \
    /build/receipt-service/target/receipt-service-0.0.1-SNAPSHOT.jar \
    app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]