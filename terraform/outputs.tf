# ==============================================================================
# CraveDash Cloud Infrastructure - Terraform Outputs
# Review 3 Rubric 4 Deliverable: Working accessible deployment URLs
# ==============================================================================

output "accessible_deployment_url" {
  description = "Publicly accessible deployment URL for CraveDash Production Application"
  value       = "http://${aws_lb.main.dns_name}"
}

output "api_gateway_endpoint" {
  description = "Spring Cloud Gateway public entrypoint"
  value       = "http://${aws_lb.main.dns_name}:8080"
}

output "eureka_discovery_dashboard" {
  description = "Netflix Eureka Service Registry Dashboard URL"
  value       = "http://${aws_lb.main.dns_name}:8761"
}

output "rds_postgresql_endpoint" {
  description = "Amazon RDS PostgreSQL connection host endpoint"
  value       = aws_db_instance.postgres.endpoint
}

output "ecs_cluster_name" {
  description = "Amazon ECS Fargate Cluster name"
  value       = aws_ecs_cluster.main.name
}
