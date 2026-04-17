FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY backend/execution-layer/target/*-boot.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]
