# Dockerfile for Eureka Discovery Server
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar
EXPOSE 8761
HEALTHCHECK --interval=30s --timeout=5s --start-period=40s --retries=3 \
  CMD wget -q --spider http://localhost:8761/actuator/health || exit 0
ENTRYPOINT ["java", "-jar", "app.jar"]
