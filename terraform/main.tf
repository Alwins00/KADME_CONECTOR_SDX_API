terraform {
  required_version = ">= 1.5.0"
  required_providers {
    aws = { source = "hashicorp/aws", version = "~> 5.60" }
  }
}

provider "aws" {
  region = var.aws_region
}

# AMI Amazon Linux 2023
data "aws_ami" "al2023" {
  most_recent = true
  owners      = ["137112412989"] # Amazon
  filter {
    name   = "name"
    values = ["al2023-ami-*-x86_64"]
  }
}

# Security Group
resource "aws_security_group" "app_sg" {
  name        = "${var.name}-sg"
  description = "SG for Spring Boot JAR"
  vpc_id      = var.vpc_id

  ingress {
    description = "SSH"
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = var.ssh_cidr_allowlist
  }

  ingress {
    description = "App"
    from_port   = var.app_port
    to_port     = var.app_port
    protocol    = "tcp"
    cidr_blocks = var.app_cidr_allowlist
  }

  egress {
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }

  tags = { Name = "${var.name}-sg" }
}

# IAM para leer JAR desde S3
resource "aws_iam_role" "ec2_role" {
  name = "${var.name}-ec2-role"
  assume_role_policy = jsonencode({
    Version = "2012-10-17",
    Statement = [{
      Effect = "Allow",
      Principal = { Service = "ec2.amazonaws.com" },
      Action   = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_policy" "s3_read_policy" {
  name        = "${var.name}-s3-read"
  description = "Permite a EC2 leer el JAR desde S3"
  policy = jsonencode({
    Version = "2012-10-17",
    Statement = [{
      Effect   = "Allow",
      Action   = ["s3:GetObject", "s3:ListBucket"],
      Resource = [
        "arn:aws:s3:::${var.s3_bucket}",
        "arn:aws:s3:::${var.s3_bucket}/${var.s3_key}"
      ]
    }]
  })
}

resource "aws_iam_role_policy_attachment" "attach_s3_read" {
  role       = aws_iam_role.ec2_role.name
  policy_arn = aws_iam_policy.s3_read_policy.arn
}

resource "aws_iam_instance_profile" "ec2_profile" {
  name = "${var.name}-instance-profile"
  role = aws_iam_role.ec2_role.name
}

# Key Pair existente
data "aws_key_pair" "ssh_key" {
  key_name = var.key_pair_name
}

# Instancia EC2 (¡ojo al nombre!)
resource "aws_instance" "app_file_view_kadme" {
  ami                         = data.aws_ami.al2023.id
  instance_type               = var.instance_type
  subnet_id                   = var.subnet_id
  associate_public_ip_address = true
  key_name                    = data.aws_key_pair.ssh_key.key_name
  vpc_security_group_ids      = [aws_security_group.app_sg.id]
  iam_instance_profile        = aws_iam_instance_profile.ec2_profile.name

  # Importante: evita ${...} para no confundir a Terraform
  user_data = <<-EOF
    #!/bin/bash
    set -euo pipefail

    APP_USER=appuser
    APP_DIR=/opt/app
    JAR_NAME=app.jar
    S3_BUCKET=${var.s3_bucket}
    S3_KEY=${var.s3_key}
    APP_PORT=${var.app_port}

    dnf update -y
    dnf install -y java-17-amazon-corretto awscli

    id -u "$APP_USER" &>/dev/null || useradd -r -s /sbin/nologin "$APP_USER"
    mkdir -p "$APP_DIR"
    chown -R "$APP_USER":"$APP_USER" "$APP_DIR"

    aws s3 cp "s3://$S3_BUCKET/$S3_KEY" "$APP_DIR/$JAR_NAME"
    chown "$APP_USER":"$APP_USER" "$APP_DIR/$JAR_NAME"
    chmod 500 "$APP_DIR/$JAR_NAME"

    cat >/etc/systemd/system/springboot.service <<UNIT
    [Unit]
    Description=Spring Boot App (JAR)
    After=network.target

    [Service]
    Type=simple
    User=$APP_USER
    WorkingDirectory=$APP_DIR
    Environment=JAVA_OPTS="-Xms256m -Xmx512m"
    ExecStart=/usr/bin/java $JAVA_OPTS -jar $APP_DIR/$JAR_NAME --server.port=$APP_PORT
    Restart=always
    RestartSec=5
    LimitNOFILE=65535

    [Install]
    WantedBy=multi-user.target
    UNIT

    systemctl daemon-reload
    systemctl enable springboot
    systemctl start springboot
  EOF

  tags = { Name = var.name }
}