# Build context: raíz del repositorio. La web empaqueta estilos desde /front.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY web-service/pom.xml web-service/pom.xml
COPY web-service/src web-service/src
COPY front front

WORKDIR /workspace/web-service
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/web-service/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
