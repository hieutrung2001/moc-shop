# Mộc Shop — Docker Compose demo

## Services
- Frontend React + Nginx: http://localhost:18085
- Backend API: http://localhost:8080
- Payment demo: internal port 8082
- Inventory: http://localhost:8083
- Auth: http://localhost:8084
- Shipping: http://localhost:8085
- Notification consumer: internal port 8086
- PostgreSQL: localhost:5432 (demo credentials; change before use)
- Redis: internal port 6379
- RabbitMQ: localhost:5672; management UI http://localhost:15672

## Run
```bash
docker compose up --build -d
docker compose ps
docker compose logs -f backend notification
```
Stop while preserving named volumes:
```bash
docker compose down
```
`docker compose down -v` deletes persisted database, Redis and RabbitMQ data.

## Test APIs
Products: `curl http://localhost:8080/api/products`

Register (password minimum 10 chars):
```bash
curl -X POST http://localhost:8084/api/auth/register -H 'Content-Type: application/json' -d '{"email":"demo@example.com","password":"DemoPass123!"}'
```
Login: `POST http://localhost:8084/api/auth/login` with same JSON.

Create shipment:
```bash
curl -X POST http://localhost:8085/api/shipments -H 'Content-Type: application/json' -d '{"orderId":1,"address":"Ha Noi"}'
```
Update shipment status:
```bash
curl -X PATCH http://localhost:8085/api/shipments/1/status -H 'Content-Type: application/json' -d '{"status":"IN_TRANSIT"}'
```

Backend publishes `order.created` events to RabbitMQ exchange `shop.events`; Notification Service consumes them and writes a demo notification to its logs. No email/SMS provider is configured.

## Important demo limitations
- Payment is simulated, not a real payment provider.
- Auth exposes registration/login and signs HS256 demo JWTs, but the shop API does not yet enforce the token. Add authorization and rotate secrets before production.
- Backend attempts to create a shipment after order/payment creation; failures are logged only by service behavior and require operational retry. Carrier integration and shipment tracking provider are not configured.
- Notification consumer logs events only; connect SMTP/SMS provider for actual delivery.
- Use strong secrets, HTTPS, backups, migration tooling, rate limiting, idempotency, and security review before public deployment.


## Operations / local tools
- Nginx in Frontend also routes `/auth/*`, `/shipping/*`, and `/inventory/*` to the corresponding services.
- MinIO console: http://localhost:9001; API: http://localhost:9000 (demo credentials in `.env.example`). MinIO is provisioned as object storage; image upload API is not implemented in this demo.
- Prometheus: http://localhost:9090; Grafana: http://localhost:3000; Loki: http://localhost:3100. Prometheus scrapes Backend Actuator metrics. Grafana is provisioned with Prometheus as a datasource.
- Promtail tails Docker JSON log files. This path is Docker Engine/Linux-specific; on Docker Desktop, adjust the mounted log path if necessary.
- Set values from `.env.example` in a local `.env` before sharing or exposing ports. Defaults are for local demonstration only.
