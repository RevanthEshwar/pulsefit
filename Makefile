# ==========================================
# PulseFit — Build & Deploy Scripts
# ==========================================

# Build all Docker images locally
build-all:
	docker build --build-arg SERVICE=eureka-server     -t revantheshwar/pulsefit-eureka:1.0       .
	docker build --build-arg SERVICE=auth-service       -t revantheshwar/pulsefit-auth:1.0         .
	docker build --build-arg SERVICE=member-service     -t revantheshwar/pulsefit-member:1.0       .
	docker build --build-arg SERVICE=facility-service   -t revantheshwar/pulsefit-facility:1.0     .
	docker build --build-arg SERVICE=subscription-service -t revantheshwar/pulsefit-subscription:1.0 .
	docker build --build-arg SERVICE=attendance-service -t revantheshwar/pulsefit-attendance:1.0   .
	docker build --build-arg SERVICE=notification-service -t revantheshwar/pulsefit-notification:1.0 .
	docker build --build-arg SERVICE=api-gateway        -t revantheshwar/pulsefit-gateway:1.0      .

# Push all images to Docker Hub
push-all:
	docker push revantheshwar/pulsefit-eureka:1.0
	docker push revantheshwar/pulsefit-auth:1.0
	docker push revantheshwar/pulsefit-member:1.0
	docker push revantheshwar/pulsefit-facility:1.0
	docker push revantheshwar/pulsefit-subscription:1.0
	docker push revantheshwar/pulsefit-attendance:1.0
	docker push revantheshwar/pulsefit-notification:1.0
	docker push revantheshwar/pulsefit-gateway:1.0

# Build and push
release: build-all push-all

# Start all services locally
up:
	docker compose --env-file .env up -d

# Stop all services
down:
	docker compose down

# View logs
logs:
	docker compose logs -f --tail=100

# Terraform: plan deployment
tf-plan:
	cd terraform && terraform init && terraform plan -var-file=terraform.tfvars

# Terraform: apply deployment
tf-apply:
	cd terraform && terraform init && terraform apply -var-file=terraform.tfvars -auto-approve

# Terraform: destroy
tf-destroy:
	cd terraform && terraform destroy -var-file=terraform.tfvars -auto-approve
