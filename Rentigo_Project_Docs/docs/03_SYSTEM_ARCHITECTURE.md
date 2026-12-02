# System Architecture

## High-level architecture
```text
React Web App
   |
   | HTTPS / JSON
   v
Spring Boot REST API
   |-- Auth & RBAC
   |-- User / Owner
   |-- Vehicle Catalog
   |-- Availability & Pricing
   |-- Booking Lifecycle
   |-- Payment Adapter
   |-- Notifications
   |-- Admin / Audit
   |
   +--> PostgreSQL
   +--> Object Storage (vehicle images/documents)
   +--> Razorpay (payment provider)
   +--> Maps provider
   +--> Email/SMS provider
```

## Architectural principles
- Start as a modular monolith. Do not introduce microservices for an MVP.
- Keep payment, availability, booking transitions, and pricing on the server.
- Use DTOs at API boundaries; do not expose JPA entities.
- Use migrations (Flyway or Liquibase); never rely on Hibernate auto-DDL in production.
- Store money as integer minor units (paise) or `NUMERIC(12,2)` with explicit currency. Never use floating point for money.
- Store timestamps in UTC; render in the user's local timezone.
- Keep provider integrations behind interfaces/adapters.
- Use an outbox or durable event mechanism for important notifications if needed.

## Suggested backend modules
- `identity`: users, roles, sessions, verification.
- `owners`: owner profiles and payout onboarding references.
- `vehicles`: listings, images, documents, specs.
- `availability`: calendars, blackout periods, reservation conflicts.
- `pricing`: quote calculation and policy snapshots.
- `bookings`: booking lifecycle and inspections.
- `payments`: payment intents, webhook processing, refunds.
- `notifications`: email/SMS/push.
- `admin`: moderation and support.
- `audit`: immutable record of sensitive actions.

## Booking concurrency
A simple “check availability then insert” can race under concurrent requests. Use a transaction and a database-backed overlap prevention strategy. For PostgreSQL, consider a range exclusion constraint for active reservation windows, or lock the vehicle row while checking and creating the reservation. Include buffer time in the reserved interval. Test two simultaneous booking attempts.

## Deployment baseline
- Docker Compose for local development: web, API, PostgreSQL.
- Separate secrets per environment.
- CI: formatting, unit tests, integration tests, frontend lint/typecheck, build.
- Production: managed database, backups, monitoring, error tracking, TLS, rate limiting.
