# Rentigo — Product Requirements Document (PRD)

**Version:** 1.0  
**Status:** Build baseline  
**Product:** Rentigo car rental marketplace  
**Initial market assumption:** India; launch city to be selected  
**Primary model:** Self-drive rentals from verified vehicle owners / operators

## 1. Problem
Customers often need a car for a few hours or days but face fragmented listings, unclear pricing, uncertain availability, inconsistent vehicle quality, and manual booking coordination. Rental operators need a reliable way to publish fleet inventory and manage reservations.

## 2. Product vision
Make renting a suitable, verified car straightforward: transparent total price, reliable availability, clear eligibility rules, secure payment, and accountable pickup/return.

## 3. Goals
- Let a customer find an eligible car and request/book a time window.
- Prevent overlapping confirmed reservations for the same vehicle.
- Show an itemized price before payment.
- Give owners tools to manage vehicles, documents, pricing, and bookings.
- Give administrators visibility into verification, disputes, refunds, and platform health.

## 4. Non-goals for MVP
- Peer-to-peer car sharing with unattended smart-lock access.
- Real-time vehicle telematics or remote immobilization.
- AI-generated dynamic prices.
- International multi-currency support.
- Complex loyalty, referral, and subscription systems.
- Chauffeur/ride-hailing dispatch.

## 5. Personas
### Customer
Wants a safe, available, fairly priced vehicle for a defined pickup/return window.

### Owner / operator
Wants qualified bookings, control of availability and pricing, and clear operational records.

### Admin / support
Needs to verify users/listings, resolve exceptions, and audit money and booking state changes.

## 6. MVP features
### Customer
- Sign up, sign in, sign out, password reset.
- Profile and contact verification.
- Search by city/pickup area, dates, times, car type, seats, transmission, fuel, and price.
- Listing detail with photos, specifications, inclusions, exclusions, rules, pickup location, and owner information.
- Availability check.
- Booking quote with base rental, fees, taxes, deposit, discount, and total due.
- Booking creation and payment initiation.
- Booking status and history.
- Cancellation request and policy-based refund estimate.
- Support/contact flow.

### Owner
- Owner onboarding and profile.
- Add/edit vehicle listing.
- Upload vehicle images and required documents.
- Set hourly/daily pricing, minimum duration, buffer time, and blackout dates.
- Set pickup/return instructions and mileage/fuel policy.
- Review booking requests if approval mode is enabled.
- Confirm handover and return checklist.
- View booking history and earnings summary.

### Admin
- Dashboard: bookings, gross booking value, cancellations, pending verification.
- Verify/reject owner and vehicle documents.
- Suspend users/listings.
- Manage categories, service fees, cancellation policies, and support cases.
- View payment/refund events and audit logs.

## 7. Functional requirements
- Availability is calculated on the server, never trusted from the browser.
- Booking and payment state transitions are explicit and auditable.
- Price is calculated server-side and stored as a quote snapshot.
- Payment webhooks are signature-verified and idempotent.
- A vehicle cannot have overlapping active reservations.
- Customer sees the full amount and deposit policy before confirming.
- Owner cannot access another owner's vehicles or bookings.
- Admin actions require elevated authorization and audit logging.

## 8. Success metrics
- Search-to-listing-detail conversion.
- Listing-detail-to-booking conversion.
- Payment success rate.
- Booking cancellation rate.
- Vehicle utilization rate.
- Support contacts per completed booking.
- Dispute and refund rate.
- Owner listing activation time.

## 9. Risks and mitigations
| Risk | Mitigation |
|---|---|
| Double booking | Database-level conflict prevention and transactional booking flow |
| Fake listings / unsafe vehicles | Owner and vehicle verification before publication |
| Payment mismatch | Signed webhooks, idempotency, reconciliation |
| Disputes over damage/fuel | Timestamped pickup/return checklist and photos |
| Unclear pricing | Server-calculated itemized quote |
| Regulatory / insurance gaps | Local legal and insurance review before launch |

## 10. MVP release criteria
A customer can register, search, inspect a listing, receive an accurate quote, book an available car, pay in test mode, see the booking, and cancel according to policy. An owner can publish a verified listing and manage its availability. Admin can verify and suspend listings. Critical flows have automated tests.
