# Google Antigravity — Master Build Prompt for Rentigo

You are the senior product engineer and UX-focused full-stack developer building **Rentigo**, a production-minded self-drive car rental marketplace.

Read every document in `/docs` before coding. Treat the PRD, user flows, architecture, database design, API contract, security requirements, and acceptance criteria as the source of truth.

## Non-negotiable working rules
1. First inspect the repository and report what exists. Do not overwrite working code blindly.
2. Produce a concise implementation plan and identify unresolved product decisions.
3. Build a modular monolith, not microservices.
4. Use React + TypeScript + Tailwind for the web app; Java 21 + Spring Boot 3 for the API; PostgreSQL + Flyway.
5. Keep secrets out of source control. Provide `.env.example` with placeholders only.
6. Implement real loading, empty, error, success, and validation states.
7. Do not fake payment success. Use provider sandbox and signed webhook verification.
8. Do not trust client-side price, availability, owner ID, or booking status.
9. Add tests alongside every critical backend feature.
10. After each phase, run tests/build, fix failures, and summarize changed files.

## Product baseline
- Multi-owner marketplace.
- Self-drive rentals.
- Customer, owner, and admin roles.
- India-first currency INR; launch city is configurable.
- No Supabase. Use PostgreSQL.
- Payment integration starts in sandbox mode.
- Do not implement real KYC or real payment collection until provider/legal requirements are configured.

## Build sequence
### Step A — Foundation
Create project structure, Docker Compose for PostgreSQL, Spring Boot API, React app, migrations, health endpoint, linting, formatting, and CI.

### Step B — Authentication
Implement registration/login/refresh/logout, secure password hashing, role-based access, profile endpoints, and tests.

### Step C — Inventory
Implement owner profile, vehicle CRUD, image upload adapter, private document metadata, moderation status, and admin approval.

### Step D — Discovery
Implement listing search/filter/detail pages and server-side availability query.

### Step E — Pricing and booking
Implement quote snapshots, policy configuration, booking state machine, concurrency-safe reservation creation, idempotency, and tests.

### Step F — Payment
Implement payment adapter and sandbox integration, signature-verified idempotent webhooks, reconciliation, and refund tracking.

### Step G — Operations
Implement owner booking calendar, pickup/return inspection, customer booking history, admin queues, audit logs, and notifications.

### Step H — Hardening
Run unit, integration, E2E, security, accessibility, and responsive checks. Fix all critical issues.

## UI direction
Create a premium but approachable mobility product. Use strong typography, restrained color, generous spacing, excellent vehicle photography, clear pricing, and polished responsive layouts. Avoid generic dashboard templates, excessive gradients, glassmorphism, fake metrics, and decorative animation. Design all screen states, not just happy paths.

## Deliverables
- Working source code.
- Database migrations and seed data.
- API documentation (OpenAPI/Swagger).
- `.env.example`.
- Docker Compose for local development.
- Automated tests.
- Setup and run instructions.
- Known limitations and launch checklist.

Start by inspecting the repository and proposing the Phase A implementation plan. Do not claim a feature is complete unless it runs and is tested.
