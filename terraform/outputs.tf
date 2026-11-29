output "ec2_instance_id" {
  description = "EC2 Instance ID"
  value       = aws_instance.precisionauto_ec2.id
}

output "ec2_public_ip" {
  description = "Public IPv4 address of the PrecisionAuto server"
  value       = aws_instance.precisionauto_ec2.public_ip
}

output "frontend_url" {
  description = "Public Frontend URL"
  value       = "http://${aws_instance.precisionauto_ec2.public_ip}"
}

output "api_gateway_url" {
  description = "Public API Gateway URL"
  value       = "http://${aws_instance.precisionauto_ec2.public_ip}:8080"
}
