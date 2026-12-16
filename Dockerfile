# ==============================================================================
# Etapa 1: Compilacion del proyecto con Maven y JDK 21 (sin ejecutar tests)
# ==============================================================================
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Descargar dependencias primero para aprovechar la cache de capas en Render
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copiar el codigo fuente y generar el JAR ejecutable de Spring Boot
COPY src ./src
RUN mvn clean package -DskipTests -B

# ==============================================================================
# Etapa 2: Imagen ligera de produccion unicamente con el JRE 21
# ==============================================================================
FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/target/sillon-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "app.jar"]
