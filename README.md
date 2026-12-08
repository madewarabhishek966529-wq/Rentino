# Rentigo — Self-Drive Car Rental Platform

React + TypeScript + Tailwind (`apps/web`) · Java 17+ / Spring Boot 3 / Flyway (`services/api`) · PostgreSQL

## Run everything with ONE command

```bash
npm start
```

Requirements: **JDK 17+** and **Node 18+**. Nothing else — PostgreSQL runs embedded (no Docker),
and Maven is downloaded automatically if you don't have it. The first run downloads dependencies, so it takes a few minutes.

| What      | URL                                      |
|-----------|------------------------------------------|
| Web app   | http://localhost:5173                    |
| API       | http://localhost:8080/api/v1/health      |
| Swagger   | http://localhost:8080/swagger-ui.html    |

Demo accounts (seeded): `admin@rentigo.com / admin123`, `owner@rentigo.com / owner123`, `customer@rentigo.com / customer123`.
Embedded database data is temporary (reset on every start). Press **Ctrl+C** to stop both servers.

## Using a real PostgreSQL instead (optional)

```bash
docker compose -f infra/docker-compose.yml up -d
cd services/api && mvn spring-boot:run        # default profile -> localhost:5432
cd apps/web && npm install && npm run dev
```
Configuration comes from environment variables (see `.env.example`); defaults work for local dev.

## Verification
```bash
cd services/api && mvn clean test
cd apps/web && npm run lint && npm run typecheck && npm run build
```

## Known limitations (MVP / Sandbox)
- Payments run in Razorpay sandbox mode; webhooks need a valid `X-Razorpay-Signature` (HMAC-SHA256).
- Image/document uploads store storage keys only; wire S3/Cloudinary before production.
- Legal, insurance, GST and KYC compliance must be finalised before live bookings.
