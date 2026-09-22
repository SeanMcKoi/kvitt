FROM maven:3.9.6-eclipse-temurin-21-alpine AS build

WORKDIR /build

# Root Maven project
COPY pom.xml .

# Reactor modules needed to build receipt-service
COPY kvitt-events/pom.xml       kvitt-events/
COPY kvitt-monolith/pom.xml     kvitt-monolith/
COPY auth-service/pom.xml       auth-service/
COPY receipt-service/pom.xml    receipt-service/
COPY analytics-service/pom.xml  analytics-service/
COPY budget-service/pom.xml     budget-service/
COPY api-gateway/pom.xml        api-gateway/

# Cache third-party dependencies
RUN mvn -B -pl receipt-service -am dependency:go-offline -DexcludeGroupIds=com.backend

# Source code
COPY kvitt-events/src kvitt-events/src
COPY receipt-service/src receipt-service/src

# Build receipt-service and its reactor dependencies
RUN mvn -B -pl receipt-service -am clean package -DskipTests


FROM eclipse-temurin:21-jre-alpine

# Install Tesseract and Norwegian/English language data
RUN apk add --no-cache \
    tesseract-ocr \
    tesseract-ocr-data-eng \
    tesseract-ocr-data-nor

# Alpine stores the traineddata files here
ENV TESSDATA_PREFIX=/usr/share/tessdata

WORKDIR /app

COPY --from=build \
    /build/receipt-service/target/receipt-service-0.0.1-SNAPSHOT.jar \
    app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]