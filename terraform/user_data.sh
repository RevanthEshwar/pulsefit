#!/bin/bash
# =============================================================
# PulseFit EC2 Bootstrap Script
# This runs once on first boot via EC2 User Data.
# =============================================================

set -euxo pipefail
exec > /var/log/pulsefit-setup.log 2>&1

# --- System Update ---
apt-get update -y
apt-get upgrade -y

# --- Install Docker ---
apt-get install -y ca-certificates curl gnupg lsb-release

install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | \
  gpg --dearmor -o /etc/apt/keyrings/docker.gpg
chmod a+r /etc/apt/keyrings/docker.gpg

echo \
  "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] \
  https://download.docker.com/linux/ubuntu $(lsb_release -cs) stable" \
  > /etc/apt/sources.list.d/docker.list

apt-get update -y
apt-get install -y docker-ce docker-ce-cli containerd.io docker-compose-plugin

# Allow ubuntu user to run docker without sudo
usermod -aG docker ubuntu

# Enable Docker on boot
systemctl enable docker
systemctl start docker

# --- Create app directory ---
mkdir -p /opt/pulsefit
cd /opt/pulsefit

# --- Write .env file ---
cat > .env <<'ENVEOF'
POSTGRES_PASSWORD=${postgres_password}
JWT_SECRET=${jwt_secret}
ENVEOF

# --- Write docker-compose.yml ---
cat > docker-compose.yml <<'COMPOSEEOF'
services:

  postgres:
    image: postgres:17
    container_name: pulsefit-postgres
    restart: unless-stopped
    environment:
      POSTGRES_USER: postgres
      POSTGRES_PASSWORD: $${POSTGRES_PASSWORD}
      POSTGRES_DB: postgres
    ports:
      - "127.0.0.1:5432:5432"
    volumes:
      - pulsefit-postgres-data:/var/lib/postgresql/data
      - ./init-databases.sql:/docker-entrypoint-initdb.d/init-databases.sql:ro
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres"]
      interval: 10s
      timeout: 5s
      retries: 10
    networks:
      - pulsefit-network

  eureka-server:
    image: revantheshwar/pulsefit-eureka:${docker_image_tag}
    container_name: pulsefit-eureka
    restart: unless-stopped
    ports:
      - "8761:8761"
    networks:
      - pulsefit-network

  auth-service:
    image: revantheshwar/pulsefit-auth:${docker_image_tag}
    container_name: pulsefit-auth
    restart: unless-stopped
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/auth_db
      DB_PASSWORD: $${POSTGRES_PASSWORD}
      JWT_SECRET: $${JWT_SECRET}
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka/
      EUREKA_INSTANCE_HOSTNAME: auth-service
    depends_on:
      postgres:
        condition: service_healthy
      eureka-server:
        condition: service_started
    networks:
      - pulsefit-network

  member-service:
    image: revantheshwar/pulsefit-member:${docker_image_tag}
    container_name: pulsefit-member
    restart: unless-stopped
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/member_db
      DB_PASSWORD: $${POSTGRES_PASSWORD}
      JWT_SECRET: $${JWT_SECRET}
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka/
      EUREKA_INSTANCE_HOSTNAME: member-service
    depends_on:
      postgres:
        condition: service_healthy
      eureka-server:
        condition: service_started
    networks:
      - pulsefit-network

  facility-service:
    image: revantheshwar/pulsefit-facility:${docker_image_tag}
    container_name: pulsefit-facility
    restart: unless-stopped
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/facility_db
      DB_PASSWORD: $${POSTGRES_PASSWORD}
      JWT_SECRET: $${JWT_SECRET}
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka/
      EUREKA_INSTANCE_HOSTNAME: facility-service
    depends_on:
      postgres:
        condition: service_healthy
      eureka-server:
        condition: service_started
    networks:
      - pulsefit-network

  subscription-service:
    image: revantheshwar/pulsefit-subscription:${docker_image_tag}
    container_name: pulsefit-subscription
    restart: unless-stopped
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/subscription_db
      DB_PASSWORD: $${POSTGRES_PASSWORD}
      JWT_SECRET: $${JWT_SECRET}
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka/
      EUREKA_INSTANCE_HOSTNAME: subscription-service
    depends_on:
      postgres:
        condition: service_healthy
      eureka-server:
        condition: service_started
    networks:
      - pulsefit-network

  attendance-service:
    image: revantheshwar/pulsefit-attendance:${docker_image_tag}
    container_name: pulsefit-attendance
    restart: unless-stopped
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/attendance_db
      DB_PASSWORD: $${POSTGRES_PASSWORD}
      JWT_SECRET: $${JWT_SECRET}
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka/
      EUREKA_INSTANCE_HOSTNAME: attendance-service
    depends_on:
      postgres:
        condition: service_healthy
      eureka-server:
        condition: service_started
    networks:
      - pulsefit-network

  notification-service:
    image: revantheshwar/pulsefit-notification:${docker_image_tag}
    container_name: pulsefit-notification
    restart: unless-stopped
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://postgres:5432/notification_db
      DB_PASSWORD: $${POSTGRES_PASSWORD}
      JWT_SECRET: $${JWT_SECRET}
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka/
      EUREKA_INSTANCE_HOSTNAME: notification-service
    depends_on:
      postgres:
        condition: service_healthy
      eureka-server:
        condition: service_started
    networks:
      - pulsefit-network

  api-gateway:
    image: revantheshwar/pulsefit-gateway:${docker_image_tag}
    container_name: pulsefit-gateway
    restart: unless-stopped
    environment:
      EUREKA_CLIENT_SERVICEURL_DEFAULTZONE: http://eureka-server:8761/eureka/
      EUREKA_INSTANCE_HOSTNAME: api-gateway
    depends_on:
      eureka-server:
        condition: service_started
    ports:
      - "8000:8000"
    networks:
      - pulsefit-network

volumes:
  pulsefit-postgres-data:

networks:
  pulsefit-network:
    driver: bridge
COMPOSEEOF

# --- Write DB init SQL ---
cat > init-databases.sql <<'SQLEOF'
CREATE DATABASE auth_db;
CREATE DATABASE member_db;
CREATE DATABASE facility_db;
CREATE DATABASE subscription_db;
CREATE DATABASE attendance_db;
CREATE DATABASE notification_db;
SQLEOF

# --- Pull images and start services ---
docker compose pull
docker compose --env-file .env up -d

echo "PulseFit deployment complete!"
