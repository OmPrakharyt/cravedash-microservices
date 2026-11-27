# ==============================================================================
# CraveDash Cloud Infrastructure - Terraform Variables
# Course: 24SDCS03A - SOA PROGRAMMING AND MICROSERVICES
# Project: PS034 CraveDash Mobility Services
# Team: PS34-S-03-02 (Om Prakhar, Mradul Dixit, Abhinav Singh)
# ==============================================================================

variable "aws_region" {
  description = "AWS deployment region"
  type        = string
  default     = "ap-south-1"
}

variable "environment" {
  description = "Environment identifier (dev, staging, production)"
  type        = string
  default     = "production"
}

variable "project_name" {
  description = "Project identifier"
  type        = string
  default     = "cravedash"
}

variable "vpc_cidr" {
  description = "CIDR block for CraveDash VPC"
  type        = string
  default     = "10.0.0.0/16"
}

variable "public_subnet_cidrs" {
  description = "CIDR blocks for public subnets (ALB & Gateway)"
  type        = list(string)
  default     = ["10.0.1.0/24", "10.0.2.0/24"]
}

variable "private_subnet_cidrs" {
  description = "CIDR blocks for private subnets (ECS Microservices & RDS)"
  type        = list(string)
  default     = ["10.0.10.0/24", "10.0.11.0/24"]
}

variable "db_name" {
  description = "PostgreSQL database name"
  type        = string
  default     = "cravedash"
}

variable "db_username" {
  description = "PostgreSQL administrator username"
  type        = string
  default     = "cravedash_admin"
}

variable "db_password" {
  description = "PostgreSQL master password"
  type        = string
  default     = "CraveDashSec2026!Prod"
  sensitive   = true
}

variable "fargate_cpu" {
  description = "Fargate instance CPU units (256 = 0.25 vCPU)"
  type        = string
  default     = "256"
}

variable "fargate_memory" {
  description = "Fargate instance Memory in MiB"
  type        = string
  default     = "512"
}
