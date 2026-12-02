# API Contract (Proposed)

Base path: `/api/v1`

## Authentication
- `POST /auth/register`
- `POST /auth/login`
- `POST /auth/refresh`
- `POST /auth/logout`
- `POST /auth/forgot-password`
- `POST /auth/reset-password`
- `GET /users/me`
- `PATCH /users/me`

## Public vehicle discovery
- `GET /vehicles` — filters: `city`, `pickupLat`, `pickupLng`, `startAt`, `endAt`, `type`, `transmission`, `fuel`, `seats`, `minPrice`, `maxPrice`, `sort`, `page`, `size`
- `GET /vehicles/{vehicleId}`
- `POST /availability/check`

## Customer bookings
- `POST /quotes` — vehicle ID, start/end, pickup/return option; server returns itemized quote and expiry.
- `POST /bookings` — quote ID and idempotency key.
- `GET /bookings`
- `GET /bookings/{bookingId}`
- `POST /bookings/{bookingId}/cancel`
- `POST /bookings/{bookingId}/pickup-confirmation`
- `POST /bookings/{bookingId}/return-confirmation`

## Payments
- `POST /payments/intent`
- `POST /payments/webhooks/razorpay` — signature verification required; no JWT requirement if provider webhook authentication is used.
- `GET /payments/{paymentId}`
- `POST /payments/{paymentId}/refund` — admin/service authorized only.

## Owner
- `POST /owner/profile`
- `GET /owner/vehicles`
- `POST /owner/vehicles`
- `PATCH /owner/vehicles/{vehicleId}`
- `POST /owner/vehicles/{vehicleId}/images`
- `POST /owner/vehicles/{vehicleId}/documents`
- `POST /owner/vehicles/{vehicleId}/blackouts`
- `GET /owner/bookings`
- `POST /owner/bookings/{bookingId}/approve` (if approval mode is enabled)

## Admin
- `GET /admin/dashboard`
- `GET /admin/verifications`
- `POST /admin/vehicles/{vehicleId}/approve`
- `POST /admin/vehicles/{vehicleId}/reject`
- `POST /admin/users/{userId}/suspend`
- `GET /admin/audit-logs`

## API rules
- Validate request DTOs with Bean Validation.
- Use consistent error body: `code`, `message`, `fieldErrors`, `traceId`.
- Use pagination for collection endpoints.
- Use idempotency keys for booking/payment creation.
- Enforce object-level authorization for every owner/customer resource.
- Return `409 Conflict` for availability conflicts.
- Never trust client-submitted totals, payment status, owner ID, or booking status.
