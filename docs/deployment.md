# Deployment

## 1. Docker Compose (local / single host)

```bash
cp .env.example .env
docker compose up --build -d
docker compose ps
docker compose logs -f analytics-backend
```
Start order is handled by health checks (PostgreSQL, MongoDB, Elasticsearch must be healthy before the backend starts).
Elasticsearch is limited to 512 MB heap; allow ~4 GB RAM for the full stack. Stop with `docker compose down` (add `-v` to delete data).

## 2. Kubernetes

Templates in `infrastructure/kubernetes/`:
1. Build and push images (`analytics-backend`, `analytics-frontend`, ...) and edit the `image:` fields.
2. Replace the secrets in `backend.yaml` (or create them with `kubectl create secret`).
3. Point `R2DBC_URL`, `MONGODB_URI`, `ELASTICSEARCH_URI` at managed services.
4. `kubectl apply -f infrastructure/kubernetes/`
The ingress disables proxy buffering and raises the read timeout so SSE and WebSocket connections stay open.

## 3. AWS (Terraform)

`infrastructure/terraform/` creates ECR repositories, a private encrypted S3 bucket and a CloudWatch log group.
```bash
cd infrastructure/terraform
terraform init && terraform plan && terraform apply
```
Suggested production mapping: ECS Fargate or EKS for services, RDS PostgreSQL, DocumentDB or MongoDB Atlas, OpenSearch Service, MSK (Kafka), ALB with ACM certificate (TLS).

## 4. Serverless functions

```bash
cd serverless-functions
npm install -g serverless@3
serverless deploy --region ap-south-1
```
Creates: HTTP API `POST /aggregate`, an SQS-triggered normaliser and a daily scheduled report that writes to S3.
Local test without AWS: `pytest`.

## 5. Configuration reference

| Variable | Default | Used by |
|---|---|---|
| `JWT_SECRET` | demo value | backend (>= 32 characters) |
| `ADMIN_PASSWORD`, `ANALYST_PASSWORD`, `VIEWER_PASSWORD`, `SERVICE_PASSWORD` | demo values | backend, pipeline, alerting |
| `R2DBC_URL`, `POSTGRES_USER`, `POSTGRES_PASSWORD` | local Postgres | backend |
| `MONGODB_URI` | `mongodb://localhost:27017/analytics` | backend |
| `ELASTICSEARCH_URI` | `http://localhost:9200` | backend |
| `ML_SERVICE_URL`, `EXTERNAL_API_URL` | localhost | backend |
| `SIMULATION_ENABLED` | `true` | backend (turn off when real feeds exist) |
| `ALLOWED_ORIGINS` | localhost:5173,3000 | backend CORS |
| `ALERT_WEBHOOK_URL`, `SMTP_HOST`, `ALERT_EMAIL_TO`, `EXPO_PUSH_TOKENS` | unset | alerting-service channels |
| `EXPO_PUBLIC_API_URL` | `http://10.0.2.2:8080` | mobile |

## 6. Troubleshooting

| Symptom | Check |
|---|---|
| Dashboard shows "reconnecting" | Backend not up yet, or a proxy buffers SSE (`proxy_buffering off`) |
| Search returns 0 hits | Elasticsearch still starting; indexing is retried with every batch. Run `search-service/setup.sh` before the backend creates the index |
| No SQL/Mongo metrics | Start `processor` - it creates the rows/documents those sources count |
| Predictions return 404 | Less than 5 points of history yet - wait ~10 s |
| Phone cannot reach the backend | Use the computer's LAN IP in `EXPO_PUBLIC_API_URL`, same Wi-Fi, firewall open on 8080 |
