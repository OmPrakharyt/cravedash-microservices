# Dockerfile for Payment Transaction Service
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar
EXPOSE 8083
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -q --spider http://localhost:8083/actuator/health || exit 0
ENTRYPOINT ["java", "-jar", "app.jar"]
