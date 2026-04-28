FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace

COPY pom.xml mvnw ./
COPY .mvn .mvn
COPY backend backend

RUN chmod +x mvnw && ./mvnw -pl backend/ai-platform/ai-platform -am package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/backend/ai-platform/ai-platform/target/*-boot.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
