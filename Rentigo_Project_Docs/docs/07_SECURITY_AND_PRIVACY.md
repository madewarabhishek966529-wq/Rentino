# Security, Privacy & Operational Controls

## Authentication and authorization
- Hash passwords with Argon2id or BCrypt using secure parameters.
- Use short-lived access tokens and rotate refresh tokens.
- Store refresh tokens securely; revoke on logout/password reset.
- Enforce role-based and object-level authorization.
- Require MFA for administrators; consider it for owners.
- Rate-limit login, OTP, password reset, quote, and booking endpoints.

## Sensitive information
- Minimize collection of identity and licence data.
- Encrypt sensitive data at rest where appropriate.
- Store documents in private object storage, not public web paths.
- Use short-lived signed URLs.
- Define retention, deletion, access, and breach-response policies.
- Never log passwords, OTPs, full payment data, access tokens, or document contents.

## Payments
- Use a compliant payment provider; do not store card numbers or CVV.
- Verify webhook signatures against raw request body.
- Persist provider event IDs and reject duplicate processing.
- Reconcile provider transactions with internal payment records.
- Do not mark a booking paid based only on frontend redirect.

## Application security
- HTTPS everywhere.
- Validate and normalize inputs.
- Protect against SQL injection, XSS, CSRF (depending on auth model), SSRF, insecure file upload, and IDOR.
- Restrict upload MIME types, file sizes, and image dimensions; scan uploaded files where feasible.
- Keep secrets in environment/secret manager, never source control.
- Dependency scanning and regular patching.
- Audit admin actions and sensitive owner changes.

## India launch checks
Before accepting real bookings, obtain qualified advice on applicable vehicle rental rules, permits, insurance coverage, driver eligibility, identity checks, consumer disclosures, GST/tax treatment, payment settlement, data protection, and city/state requirements. This document is an engineering checklist, not legal advice.
