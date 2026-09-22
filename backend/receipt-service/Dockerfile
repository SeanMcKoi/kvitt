FROM maven:3.9.6-eclipse-temurin-21-alpine AS build

WORKDIR /build

# Build from the reactor root: this module depends on the shared kvitt-events
# contract, which is a sibling module rather than a published artifact.
# Every module the aggregator declares must be present, or Maven fails building
# the reactor graph even though -pl trims the build down to one module.
COPY pom.xml .
COPY kvitt-events/pom.xml       kvitt-events/
COPY kvitt-monolith/pom.xml     kvitt-monolith/
COPY auth-service/pom.xml       auth-service/
COPY receipt-service/pom.xml    receipt-service/
COPY analytics-service/pom.xml  analytics-service/
COPY budget-service/pom.xml     budget-service/
COPY api-gateway/pom.xml        api-gateway/

# Cache third-party dependencies in their own layer, so a source-only change
# does not re-download them. Reactor-internal artifacts are excluded because
# they are built below rather than downloaded.
RUN mvn -B -pl receipt-service -am dependency:go-offline -DexcludeGroupIds=com.backend

COPY kvitt-events/src kvitt-events/src
COPY receipt-service/src receipt-service/src

RUN mvn -B -pl receipt-service -am clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine

RUN apk add --no-cache \
    tesseract-ocr \
    tesseract-ocr-data-eng \
    tesseract-ocr-data-nor

WORKDIR /app

COPY --from=build /build/receipt-service/target/receipt-service-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "app.jar"]
