variable "name" {
  description = "Nombre base de los recursos"
  type        = string
  default     = "springboot-jar-ec2_kadme"
}

variable "aws_region" {
  description = "Región AWS"
  type        = string
  default     = "us-east-2"
}

variable "vpc_id" {
  description = "VPC ID"
  type     = string
  default     = "vpc-0149a9acd01ca8f95"
}

variable "subnet_id" {
  description = "Subnet pública ID"
  type 		  = string
  default     = "subnet-0089e6102c0b54606"
}

variable "instance_type" {
  description = "Tipo de instancia EC2"
  type        = string
  default     = "t3.micro"
}

variable "key_pair_name" {
  description = "Nombre de Key Pair existente para SSH"
  type        = string
  default     = "key_app_file_view_kadme"
}

variable "ssh_cidr_allowlist" {
  description = "CIDRs permitidos para SSH kadme"
  type        = list(string)
  default     = ["0.0.0.0/0"]
}

variable "app_cidr_allowlist" {
  description = "CIDRs que pueden acceder a la app kadme"
  type        = list(string)
  default     = ["0.0.0.0/0"]
}

variable "open_8080" {
  description = "Abrir también 8080"
  type        = bool
  default     = false
}

variable "app_port" {
  description = "Puerto de la aplicación kadme"
  type        = number
  default     = 9008
}

variable "s3_bucket" {
  description = "Bucket S3 donde está el JAR"
  type        = string
  default     ="s3.bucket.kadme"
}

variable "s3_key" {
  description = "Ruta/clave del JAR en S3 (p.ej. releases/app-1.0.0.jar)"
  type        = string
  default     = "sdx-0.0.1-SNAPSHOT.jar"
}
