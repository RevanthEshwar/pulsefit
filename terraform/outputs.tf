output "instance_public_ip" {
  description = "Public IP address of the EC2 instance"
  value       = aws_eip.pulsefit_eip.public_ip
}

output "instance_public_dns" {
  description = "Public DNS of the EC2 instance"
  value       = aws_instance.pulsefit_ec2.public_dns
}

output "api_gateway_url" {
  description = "PulseFit API Gateway URL"
  value       = "http://${aws_eip.pulsefit_eip.public_ip}:8000"
}

output "eureka_dashboard_url" {
  description = "Eureka Service Registry Dashboard"
  value       = "http://${aws_eip.pulsefit_eip.public_ip}:8761"
}

output "ssh_command" {
  description = "SSH command to connect to the instance"
  value       = "ssh -i ~/.ssh/pulsefit_key ubuntu@${aws_eip.pulsefit_eip.public_ip}"
}
