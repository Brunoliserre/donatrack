# Build context: raíz del repositorio. Auth reutiliza recursos visuales de web-service y front.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY auth-service/pom.xml auth-service/pom.xml
COPY auth-service/src auth-service/src
COPY web-service/src/main/resources web-service/src/main/resources
COPY front front

WORKDIR /workspace/auth-service
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/auth-service/target/*.jar app.jar
EXPOSE 8085
ENTRYPOINT ["java", "-jar", "app.jar"]
