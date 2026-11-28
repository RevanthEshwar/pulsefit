
# Stage 1: Build using Java 25 and Maven
FROM eclipse-temurin:25-jdk-noble AS build

RUN apt-get update && apt-get install -y maven \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

ARG SERVICE

COPY ${SERVICE}/pom.xml pom.xml
COPY ${SERVICE}/src src

RUN mvn clean package -DskipTests

# Stage 2: Run using Java 25 JRE
FROM eclipse-temurin:25-jre-noble

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8761

ENTRYPOINT ["java", "-jar", "app.jar"]
