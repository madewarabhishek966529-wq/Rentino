# Delivery Roadmap

## Phase 0 — Decisions and setup (2–4 days)
- Confirm self-drive vs chauffeur, marketplace vs single operator, launch city, and policies.
- Create repository, branching, code style, environment files, Docker Compose.
- Create UI design system and initial wireframes.

## Phase 1 — Foundation (1 week)
- React app shell, routing, design tokens, reusable components.
- Spring Boot modular monolith, PostgreSQL, Flyway.
- Auth, user profile, role checks, CI pipeline.

## Phase 2 — Inventory and discovery (1–2 weeks)
- Owner onboarding and vehicle CRUD.
- Image/document upload.
- Admin verification.
- Search, filters, vehicle details, listing status.

## Phase 3 — Availability, pricing, booking (1–2 weeks)
- Calendar and blackout periods.
- Server-side availability and concurrency controls.
- Quote engine and policy snapshots.
- Booking state machine.

## Phase 4 — Payments and operations (1–2 weeks)
- Razorpay sandbox integration.
- Signed webhook handling and reconciliation.
- Cancellation/refund workflow.
- Pickup/return inspection and notifications.

## Phase 5 — Quality and pilot (1–2 weeks)
- Security review, integration and E2E tests.
- Seed realistic demo data.
- Pilot with a small, verified inventory set.
- Monitor conversion, failure, cancellation, and support metrics.

## Release gates
Do not launch publicly until: legal/insurance checks are complete; payment reconciliation works; support and breakdown procedures exist; owners and vehicles are verified; backup/restore is tested; and incident contacts are defined.
