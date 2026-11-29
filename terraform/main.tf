terraform {
  required_version = ">= 1.6"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
}

# ============================================================
# VPC & Networking
# ============================================================

resource "aws_vpc" "pulsefit_vpc" {
  cidr_block           = "10.0.0.0/16"
  enable_dns_support   = true
  enable_dns_hostnames = true

  tags = {
    Name    = "pulsefit-vpc"
    Project = "pulsefit"
  }
}

resource "aws_internet_gateway" "igw" {
  vpc_id = aws_vpc.pulsefit_vpc.id

  tags = {
    Name    = "pulsefit-igw"
    Project = "pulsefit"
  }
}

resource "aws_subnet" "public_subnet" {
  vpc_id                  = aws_vpc.pulsefit_vpc.id
  cidr_block              = "10.0.1.0/24"
  availability_zone       = "${var.aws_region}a"
  map_public_ip_on_launch = true

  tags = {
    Name    = "pulsefit-public-subnet"
    Project = "pulsefit"
  }
}

resource "aws_route_table" "public_rt" {
  vpc_id = aws_vpc.pulsefit_vpc.id

  route {
    cidr_block = "0.0.0.0/0"
    gateway_id = aws_internet_gateway.igw.id
  }

  tags = {
    Name    = "pulsefit-public-rt"
    Project = "pulsefit"
  }
}

resource "aws_route_table_association" "public_rta" {
  subnet_id      = aws_subnet.public_subnet.id
  route_table_id = aws_route_table.public_rt.id
}

# ============================================================
# Security Groups
# ============================================================

resource "aws_security_group" "pulsefit_sg" {
  name        = "pulsefit-sg"
  description = "Security group for PulseFit EC2 instance"
  vpc_id      = aws_vpc.pulsefit_vpc.id

  # SSH access
  ingress {
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "SSH"
  }

  # API Gateway (public)
  ingress {
    from_port   = 8000
    to_port     = 8000
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "API Gateway"
  }

  # HTTP (optional reverse proxy)
  ingress {
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "HTTP"
  }

  # Eureka dashboard (restrict to your IP in production)
  ingress {
    from_port   = 8761
    to_port     = 8761
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
    description = "Eureka Dashboard"
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
    description = "Allow all outbound"
  }

  tags = {
    Name    = "pulsefit-sg"
    Project = "pulsefit"
  }
}

# ============================================================
# Key Pair
# ============================================================

resource "aws_key_pair" "pulsefit_key" {
  key_name   = "pulsefit-key"
  public_key = file(var.public_key_path)

  tags = {
    Name    = "pulsefit-key"
    Project = "pulsefit"
  }
}

# ============================================================
# EC2 Instance
# ============================================================

data "aws_ami" "ubuntu" {
  most_recent = true
  owners      = ["099720109477"] # Canonical

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd/ubuntu-jammy-22.04-amd64-server-*"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

resource "aws_instance" "pulsefit_ec2" {
  ami                    = data.aws_ami.ubuntu.id
  instance_type          = var.instance_type
  key_name               = aws_key_pair.pulsefit_key.key_name
  subnet_id              = aws_subnet.public_subnet.id
  vpc_security_group_ids = [aws_security_group.pulsefit_sg.id]

  root_block_device {
    volume_size = 30
    volume_type = "gp3"
  }

  user_data = templatefile("${path.module}/user_data.sh", {
    postgres_password = var.postgres_password
    jwt_secret        = var.jwt_secret
    docker_image_tag  = var.docker_image_tag
  })

  tags = {
    Name    = "pulsefit-ec2"
    Project = "pulsefit"
  }
}

# ============================================================
# Elastic IP
# ============================================================

resource "aws_eip" "pulsefit_eip" {
  instance = aws_instance.pulsefit_ec2.id
  domain   = "vpc"

  tags = {
    Name    = "pulsefit-eip"
    Project = "pulsefit"
  }
}
