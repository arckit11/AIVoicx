FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY backend/ai-platform/ai-platform/target/*-boot.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
