# Rentigo — Car Rental Platform

Rentigo is a responsive car-rental marketplace and fleet-management platform. This starter documentation is designed to guide implementation in Google Antigravity.

## Product direction
- Customers discover vehicles, check availability, book, pay, and manage rentals.
- Vehicle owners / rental operators list vehicles, manage availability, approve bookings, and track earnings.
- Administrators verify listings and users, manage disputes, refunds, pricing rules, and platform operations.

## Recommended stack
- Frontend: React, TypeScript, Vite, Tailwind CSS
- Backend: Java 21, Spring Boot 3, Spring Security, Spring Data JPA
- Database: PostgreSQL
- Authentication: JWT access + refresh tokens; role-based authorization
- Payments: Razorpay (India; use test mode first)
- Maps: Google Maps or Mappls (select after evaluating pricing and coverage)
- Images: Cloudinary or S3-compatible object storage
- Tests: JUnit 5, Testcontainers, Playwright
- Deployment: Docker; managed PostgreSQL; HTTPS reverse proxy

## Repository layout (suggested)
```text
rentigo/
  apps/web/
  services/api/
  infra/
  docs/
  database/
  prompts/
```

## Read in this order
1. `docs/01_PRODUCT_REQUIREMENTS.md`
2. `docs/02_SCOPE_AND_USER_FLOWS.md`
3. `docs/03_SYSTEM_ARCHITECTURE.md`
4. `docs/04_DATABASE_DESIGN.md`
5. `docs/05_API_CONTRACT.md`
6. `docs/06_UI_UX_GUIDELINES.md`
7. `docs/07_SECURITY_AND_PRIVACY.md`
8. `docs/08_TESTING_AND_ACCEPTANCE.md`
9. `docs/09_DELIVERY_ROADMAP.md`
10. `prompts/ANTIGRAVITY_MASTER_PROMPT.md`

## Critical product decisions to make before launch
- Self-drive only, chauffeur-driven, or both? This baseline assumes **self-drive**.
- Marketplace of independent owners, single rental company, or hybrid? This baseline assumes **multi-owner marketplace**.
- Who handles vehicle handover, inspection, fuel policy, tolls, late returns, deposits, damage claims, and cancellations?
- Confirm local legal, insurance, tax, vehicle-permit, identity-verification, and consumer-protection requirements with qualified professionals before operating.

## MVP boundary
Build the customer booking journey and owner operations first. Do not start with AI recommendations, loyalty, subscriptions, or complex dynamic pricing. Those features do not compensate for weak availability, payment, cancellation, and handover workflows.
