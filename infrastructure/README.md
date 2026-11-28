# Infrastructure

| Path | Purpose |
|---|---|
| `../docker-compose.yml` | Full local stack (the recommended way to run the project) |
| `kubernetes/` | Deployment, Service, HPA, Secret and Ingress templates for the backend and frontend (SSE/WebSocket-aware ingress settings) |
| `terraform/` | AWS template: ECR repositories, encrypted private S3 bucket for reports, CloudWatch log group |

The Kubernetes and Terraform files are reference templates: image names, hostnames and secrets must be replaced and
the manifests were not applied to a real cluster as part of this project. Stateful services (PostgreSQL, MongoDB,
Elasticsearch, Kafka) should use managed offerings (RDS, DocumentDB/Atlas, OpenSearch, MSK) in production.
