# Multi-stage Dockerfile for record-service (Spring Boot 4.1.1, Java 21)
FROM maven:3.9.9-eclipse-temurin-21-alpine AS builder
WORKDIR /build

COPY pom.xml .
COPY src ./src

RUN --mount=type=cache,target=/root/.m2 \
    mvn clean package -DskipTests -B && \
    cp $(ls target/*.jar | grep -v original | head -n 1) /build/app.jar

# Runtime stage
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN apk add --no-cache curl

COPY --from=builder /build/app.jar app.jar

EXPOSE 2006

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
