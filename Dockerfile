# ============================================================
# PulseFit — Multi-service Dockerfile
# Build arg SERVICE = subfolder name of the microservice
#
# Local build example:
#   docker build --build-arg SERVICE=member-service \
#     -t revantheshwar/pulsefit-member:1.0 .
# ============================================================

# ---- Stage 1: Build ----------------------------------------
FROM eclipse-temurin:21-jdk-jammy AS build

RUN apt-get update && apt-get install -y --no-install-recommends maven \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

ARG SERVICE

# Copy pom first → cache dependency downloads
COPY ${SERVICE}/pom.xml pom.xml
RUN mvn dependency:go-offline -B 2>/dev/null || true

# Copy source and build
COPY ${SERVICE}/src src
RUN mvn clean package -DskipTests -B

# ---- Stage 2: Runtime --------------------------------------
FROM eclipse-temurin:21-jre-jammy

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

# Default port — overridden by SERVER_PORT env var at runtime
EXPOSE ${SERVER_PORT:-8080}

ENTRYPOINT ["java", \
  "-Djava.security.egd=file:/dev/./urandom", \
  "-Dserver.port=${SERVER_PORT:-8080}", \
  "-jar", "app.jar"]
