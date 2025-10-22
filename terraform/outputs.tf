output "public_ip" {
  description = "IP pública de la EC2 Service File View KADME"
  value       = aws_instance.app_file_view_kadme.public_ip
}

output "app_url" {
  description = "URL HTTP de la app Service File View KADME"
  value       = "http://${aws_instance.app_file_view_kadme.public_ip}:${var.app_port}"
}
