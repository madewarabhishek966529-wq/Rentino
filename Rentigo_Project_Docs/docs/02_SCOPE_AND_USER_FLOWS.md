# Scope, Roles & User Flows

## Roles
- `CUSTOMER`
- `OWNER`
- `ADMIN`
- Optional later: `SUPPORT_AGENT`, `FLEET_MANAGER`

A user may have more than one role only if explicitly supported by the authorization model. Do not infer owner privileges from a submitted listing.

## Customer booking flow
1. Choose pickup area and rental start/end date-time.
2. Search matching vehicles.
3. Apply filters and sort.
4. Open listing details.
5. Server checks availability and eligibility.
6. Server creates a time-limited quote.
7. Customer reviews itemized total, deposit, mileage/fuel rules, and cancellation policy.
8. Customer confirms and payment is initiated.
9. Payment provider returns to frontend; backend verifies status through signed webhook.
10. Booking becomes `CONFIRMED` only after authoritative payment confirmation (or approved cash/manual policy).
11. Customer receives booking confirmation and pickup instructions.
12. Pickup inspection is recorded.
13. Rental is active.
14. Return inspection is recorded; booking is completed and deposit settlement is handled.

## Owner onboarding flow
1. Create account and choose owner onboarding.
2. Submit identity/contact and payout details through a secure provider/workflow.
3. Submit vehicle registration, insurance, permit/fitness/pollution documents as applicable.
4. Admin reviews and approves/rejects.
5. Add listing, photos, specifications, pickup instructions, policies, and price.
6. Listing becomes searchable only after required checks pass.
7. Manage calendar and booking requests.

## Booking states
`DRAFT → PENDING_PAYMENT → CONFIRMED → ACTIVE → COMPLETED`

Possible exception states:
`PAYMENT_FAILED`, `CANCELLED`, `EXPIRED`, `NO_SHOW`, `DISPUTED`, `REFUND_PENDING`, `REFUNDED`.

Define legal transitions centrally in the backend. Never allow arbitrary status updates from clients.

## Vehicle listing states
`DRAFT`, `PENDING_REVIEW`, `ACTIVE`, `REJECTED`, `SUSPENDED`, `ARCHIVED`.

## Operational policies requiring product decisions
- Minimum driver age and license tenure.
- Accepted driving licence / identity documents.
- Security deposit amount and collection/refund method.
- Mileage allowance and excess-kilometre charge.
- Fuel / charge level policy.
- Late return grace period and fee.
- Cancellation windows and refund percentages.
- Pickup radius and delivery fees.
- Owner response timeout.
- Cleaning, smoking, pets, and out-of-state travel rules.
- Accident, breakdown, theft, and roadside assistance process.

These are policy configuration items, not hard-coded assumptions. Validate local law and insurance terms.
