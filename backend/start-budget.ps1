.\mvnw.cmd -f budget-service\pom.xml clean package -DskipTests
if ($LASTEXITCODE -ne 0) {
    exit $LASTEXITCODE
}

java -jar budget-service\target\budget-service-0.0.1-SNAPSHOT.jar