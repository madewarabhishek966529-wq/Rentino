# Database Design

Use PostgreSQL. The accompanying `database/schema.sql` is a starting point, not a production migration. Review constraints and indexes before deployment.

## Main entities
- `users`: account identity and status.
- `user_roles`: role mapping.
- `owner_profiles`: owner onboarding and payout provider reference.
- `vehicles`: searchable listing and specifications.
- `vehicle_images`: ordered media.
- `vehicle_documents`: private verification documents and review status.
- `vehicle_blackouts`: owner-defined unavailable periods.
- `bookings`: rental reservation and lifecycle.
- `booking_price_items`: immutable quote breakdown.
- `payments`: provider payment references and states.
- `refunds`: refund tracking.
- `pickup_return_inspections`: handover/return condition evidence.
- `reviews`: completed-booking reviews.
- `audit_logs`: sensitive admin and owner actions.

## Important design rules
- Keep private identity/vehicle documents in private storage; use signed URLs with short expiry.
- Public listing responses must not reveal private documents, exact owner personal details, or internal moderation notes.
- A booking stores snapshots of price and policy at booking time so later policy changes do not rewrite history.
- Use unique provider event IDs to make webhook processing idempotent.
- Keep payment records separate from booking state.
- Add soft-delete/archive semantics where legal and operationally appropriate.
