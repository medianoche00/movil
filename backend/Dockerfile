# Etapa 1: Compilacion del Fat JAR con JDK 21
FROM gradle:8.11.1-jdk21 AS builder
WORKDIR /app
COPY . .
RUN gradle buildFatJar --no-daemon

# Etapa 2: Imagen liviana para EC2 (Amazon Corretto 21 Alpine)
FROM amazoncorretto:21-alpine
WORKDIR /app
COPY --from=builder /app/build/libs/emprendepiura-backend-all.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-Xmx384m", "-jar", "app.jar"]
