variable "aws_region" {
  description = "AWS region to deploy resources"
  type        = string
  default     = "us-east-1"
}

variable "instance_type" {
  description = "EC2 instance type (t3.medium recommended for all 8 services)"
  type        = string
  default     = "t3.medium"
}

variable "public_key_path" {
  description = "Path to your SSH public key file (e.g. ~/.ssh/pulsefit_key.pub)"
  type        = string
  default     = "~/.ssh/pulsefit_key.pub"
}

variable "postgres_password" {
  description = "PostgreSQL database password"
  type        = string
  sensitive   = true
}

variable "jwt_secret" {
  description = "JWT signing secret key"
  type        = string
  sensitive   = true
}

variable "docker_image_tag" {
  description = "Docker image tag for all PulseFit service images"
  type        = string
  default     = "1.0"
}
