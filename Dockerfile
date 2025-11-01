FROM maven:3-eclipse-temurin-25 AS builder

WORKDIR /app

COPY pom.xml .
RUN mvn dependency:go-offline

COPY src ./src
RUN mvn clean install

FROM eclipse-temurin:25

WORKDIR /app

COPY --from=builder /app/target/pismo-account-transaction-1.0-SNAPSHOT.jar ./app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]