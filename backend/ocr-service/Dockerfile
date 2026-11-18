FROM maven:3.9.6-eclipse-temurin-21-alpine AS build
WORKDIR /build

COPY ocr-service/pom.xml ocr-service/
RUN mvn -B -f ocr-service/pom.xml dependency:go-offline

COPY ocr-service/src ocr-service/src
RUN mvn -B -f ocr-service/pom.xml clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine

RUN apk add --no-cache \
    tesseract-ocr \
    tesseract-ocr-data-eng \
    tesseract-ocr-data-nor

ENV TESSDATA_PREFIX=/usr/share/tessdata

# Tesseract's OpenMP threads crawl inside the JVM (about 10x slower than the CLI per page)
ENV OMP_THREAD_LIMIT=1

WORKDIR /app

COPY --from=build \
    /build/ocr-service/target/ocr-service-0.0.1-SNAPSHOT.jar \
    app.jar

EXPOSE 8086
ENTRYPOINT ["java", "-jar", "app.jar"]
