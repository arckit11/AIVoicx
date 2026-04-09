FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY backend/core-platform/core-platform/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
