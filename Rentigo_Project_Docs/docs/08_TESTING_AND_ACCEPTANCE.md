# Testing Plan & Acceptance Criteria

## Unit tests
- Price calculation: duration, hourly/daily slabs, fees, tax, discount, deposit.
- Cancellation/refund calculation for every configured policy window.
- Booking state transition validation.
- Eligibility and listing visibility.
- Role and object-level authorization.

## Integration tests
- PostgreSQL repositories and migrations.
- Availability overlap and buffer logic.
- Two concurrent booking requests for the same vehicle/time.
- Payment webhook signature, duplicate event, and out-of-order event handling.
- File upload validation and private access.
- Owner cannot access another owner's data.

## End-to-end tests
1. Customer registers and logs in.
2. Customer searches a date range.
3. Customer opens a listing and creates a quote.
4. Customer attempts a booking for an unavailable vehicle and receives conflict.
5. Customer books available vehicle in payment sandbox.
6. Signed webhook confirms payment and booking.
7. Customer views booking and cancels within policy.
8. Owner creates listing and submits verification.
9. Admin approves listing.
10. Owner blocks dates; search no longer returns vehicle for those dates.

## Acceptance criteria
- No overlapping active bookings can be committed for a vehicle.
- Quote totals are calculated by backend and persisted as a snapshot.
- Booking is not confirmed until payment/approval rules are satisfied.
- Webhook replay does not duplicate payment or booking side effects.
- Every protected endpoint checks ownership/role.
- Customer sees pickup/return, deposit, mileage, fuel, fees, and cancellation terms before payment.
- Responsive layouts work at common mobile, tablet, and desktop widths.
- Critical flows have automated tests and useful error messages.
