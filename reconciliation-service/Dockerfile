FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /workspace

COPY pom.xml .
COPY common-events/pom.xml common-events/pom.xml
COPY core-api-service/pom.xml core-api-service/pom.xml
COPY ledger-service/pom.xml ledger-service/pom.xml
COPY reconciliation-service/pom.xml reconciliation-service/pom.xml

RUN mvn -B -pl reconciliation-service -am dependency:go-offline

COPY common-events/src common-events/src
COPY reconciliation-service/src reconciliation-service/src

RUN mvn -B -pl reconciliation-service -am -DskipTests package

FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /workspace/reconciliation-service/target/reconciliation-service-*.jar app.jar

EXPOSE 8082

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
