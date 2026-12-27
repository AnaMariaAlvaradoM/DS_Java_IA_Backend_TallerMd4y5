# Etapa 1: Maven con Java 17 compila el .jar. Los tests no corren aquí porque necesitan MySQL
FROM maven:3.9-eclipse-temurin-17 AS compilacion
WORKDIR /app
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp -Dmaven.test.skip=true package

# Etapa 2: solo el JRE 17 y el .jar
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --no-create-home sillon
COPY --from=compilacion /app/target/sillon-*.jar sillon.jar
USER sillon
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "sillon.jar"]
