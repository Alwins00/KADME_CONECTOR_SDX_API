# Despliegue rápido de JAR Spring Boot en EC2 (Terraform)

## Requisitos
- Terraform >= 1.5
- AWS CLI configurado
- Un **Key Pair** en la región elegida (para SSH)
- Un **bucket S3** con tu JAR subido (ejemplo: `releases/app-1.0.0.jar`)
- Tu app Spring Boot debe ser ejecutable con `java -jar` (WebFlux/Netty funciona perfecto)

## Pasos

1) **Build del JAR**
```bash
./mvnw -DskipTests package
# target/tu-app.jar
```

2) **Sube el JAR a S3**
```bash
aws s3 cp target/tu-app.jar s3://TU_BUCKET/releases/app-1.0.0.jar
```

3) **Configura variables**
Crea `terraform.tfvars`:
```hcl
aws_region       = "us-east-1"
vpc_id           = "vpc-xxxxxxxx"
subnet_id        = "subnet-xxxxxxxx" # pública
key_pair_name    = "mi-keypair"
s3_bucket        = "mi-bucket"
s3_key           = "releases/app-1.0.0.jar"
app_port         = 9008
ssh_cidr_allowlist = ["TU.IP.PUBLICA/32"]
app_cidr_allowlist = ["0.0.0.0/0"]
```

> **Nota:** Si no conoces VPC/Subnet, puedes usar las por defecto. Busca con:
> `aws ec2 describe-vpcs` y `aws ec2 describe-subnets`.

4) **Despliega**
```bash
terraform init
terraform apply -auto-approve
```

5) **Accede**
Al terminar, Terraform mostrará:
```
app_url = http://IP_PUBLICA:9008
```

6) **Logs y control del servicio**
SSH:
```bash
ssh -i ./mi-keypair.pem ec2-user@IP_PUBLICA

# Logs
sudo journalctl -u springboot -f

# Reiniciar tras subir un nuevo JAR a S3
sudo systemctl restart springboot
```

7) **Actualizar versión**
- Sube un nuevo JAR al mismo `s3_key` o cambia `s3_key` en Terraform.
- En la VM:
  ```bash
  sudo aws s3 cp s3://TU_BUCKET/releases/app-1.0.1.jar /opt/app/app.jar
  sudo systemctl restart springboot
  ```

8) **Eliminar**
```bash
terraform destroy -auto-approve
```

## Puertos
- **9008** por defecto (`--server.port=9008`). Cambia `app_port` si prefieres `8080`.

## Seguridad
- **Restringe** `ssh_cidr_allowlist` a tu IP.
- Considera usar un **ALB** y **TLS** en producción.
- Para cero-downtime, usa **ASG** + **Launch Template** + **ALB**.
