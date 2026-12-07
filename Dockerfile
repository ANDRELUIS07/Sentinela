# Etapa 1: compila com Maven e JDK 21; testes são executados separadamente na CI.
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
RUN mvn -B package -DskipTests
# Etapa 2: somente JRE e JAR, sem compilador nem dependências de build.
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/sentinela-0.1.0-SNAPSHOT.jar app.jar
# A função do processo é escolhida por SPRING_PROFILES_ACTIVE no ambiente.
ENTRYPOINT ["java","-jar","app.jar"]
