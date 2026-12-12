# Stage 1: Build Spring Boot JAR with Maven Wrapper
FROM eclipse-temurin:17-jdk-alpine AS builder
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw clean package -DskipTests -B

# Stage 2: Minimal runtime image (free-tier 512MB friendly)
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

ENV TZ=America/Sao_Paulo
RUN apk add --no-cache tzdata wget && \
    addgroup -S appgroup && adduser -S appuser -G appgroup

COPY --from=builder /app/target/*.jar app.jar
USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD wget -qO- "http://localhost:${PORT:-8080}/api/v1/health" || exit 1

ENTRYPOINT ["java", "-XX:+UseContainerSupport", "-XX:MaxRAMPercentage=75.0", "-Duser.timezone=America/Sao_Paulo", "-jar", "app.jar"]
