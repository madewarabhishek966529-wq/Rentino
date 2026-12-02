-- Rentigo initial schema (Flyway migration V1)
-- Based on database/schema.sql from docs

CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE users (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  full_name VARCHAR(160) NOT NULL,
  email VARCHAR(255) NOT NULL UNIQUE,
  phone VARCHAR(32) UNIQUE,
  password_hash TEXT NOT NULL,
  status VARCHAR(24) NOT NULL DEFAULT 'ACTIVE',
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE user_roles (
  user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
  role VARCHAR(32) NOT NULL CHECK (role IN ('CUSTOMER','OWNER','ADMIN')),
  PRIMARY KEY (user_id, role)
);

CREATE TABLE owner_profiles (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  user_id UUID NOT NULL UNIQUE REFERENCES users(id),
  verification_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
  payout_provider_ref TEXT,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE vehicles (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  owner_id UUID NOT NULL REFERENCES users(id),
  make VARCHAR(80) NOT NULL,
  model VARCHAR(100) NOT NULL,
  variant VARCHAR(100),
  registration_number_encrypted TEXT,
  vehicle_type VARCHAR(40) NOT NULL,
  transmission VARCHAR(24) NOT NULL,
  fuel_type VARCHAR(24) NOT NULL,
  seats SMALLINT NOT NULL CHECK (seats BETWEEN 1 AND 20),
  city VARCHAR(100) NOT NULL,
  pickup_address TEXT NOT NULL,
  latitude NUMERIC(9,6),
  longitude NUMERIC(9,6),
  price_per_day_paise BIGINT NOT NULL CHECK (price_per_day_paise >= 0),
  security_deposit_paise BIGINT NOT NULL DEFAULT 0 CHECK (security_deposit_paise >= 0),
  listing_status VARCHAR(24) NOT NULL DEFAULT 'DRAFT',
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_vehicles_search ON vehicles(city, listing_status, vehicle_type, seats);
CREATE INDEX idx_vehicles_owner ON vehicles(owner_id);

CREATE TABLE vehicle_images (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
  storage_key TEXT NOT NULL,
  display_order INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE vehicle_documents (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
  document_type VARCHAR(40) NOT NULL,
  private_storage_key TEXT NOT NULL,
  review_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
  reviewed_by UUID REFERENCES users(id),
  reviewed_at TIMESTAMPTZ
);

CREATE TABLE vehicle_blackouts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  vehicle_id UUID NOT NULL REFERENCES vehicles(id) ON DELETE CASCADE,
  starts_at TIMESTAMPTZ NOT NULL,
  ends_at TIMESTAMPTZ NOT NULL,
  reason VARCHAR(160),
  CHECK (ends_at > starts_at)
);

CREATE TABLE bookings (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  customer_id UUID NOT NULL REFERENCES users(id),
  vehicle_id UUID NOT NULL REFERENCES vehicles(id),
  starts_at TIMESTAMPTZ NOT NULL,
  ends_at TIMESTAMPTZ NOT NULL,
  reserved_starts_at TIMESTAMPTZ NOT NULL,
  reserved_ends_at TIMESTAMPTZ NOT NULL,
  status VARCHAR(32) NOT NULL,
  currency CHAR(3) NOT NULL DEFAULT 'INR',
  subtotal_paise BIGINT NOT NULL,
  fees_paise BIGINT NOT NULL DEFAULT 0,
  tax_paise BIGINT NOT NULL DEFAULT 0,
  discount_paise BIGINT NOT NULL DEFAULT 0,
  deposit_paise BIGINT NOT NULL DEFAULT 0,
  total_paise BIGINT NOT NULL,
  policy_snapshot JSONB NOT NULL,
  idempotency_key VARCHAR(120) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  CHECK (ends_at > starts_at),
  CHECK (reserved_ends_at > reserved_starts_at),
  UNIQUE(customer_id, idempotency_key)
);

CREATE INDEX idx_bookings_vehicle_window ON bookings(vehicle_id, reserved_starts_at, reserved_ends_at);
CREATE INDEX idx_bookings_customer ON bookings(customer_id, created_at DESC);

CREATE TABLE booking_price_items (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_id UUID NOT NULL REFERENCES bookings(id) ON DELETE CASCADE,
  label VARCHAR(120) NOT NULL,
  amount_paise BIGINT NOT NULL,
  item_type VARCHAR(32) NOT NULL
);

CREATE TABLE payments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_id UUID NOT NULL REFERENCES bookings(id),
  provider VARCHAR(40) NOT NULL,
  provider_order_id TEXT,
  provider_payment_id TEXT,
  amount_paise BIGINT NOT NULL,
  status VARCHAR(24) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE payment_webhook_events (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  provider_event_id TEXT NOT NULL UNIQUE,
  event_type VARCHAR(100) NOT NULL,
  received_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  processed_at TIMESTAMPTZ,
  processing_status VARCHAR(24) NOT NULL DEFAULT 'RECEIVED'
);

CREATE TABLE refunds (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  payment_id UUID NOT NULL REFERENCES payments(id),
  provider_refund_id TEXT,
  amount_paise BIGINT NOT NULL,
  status VARCHAR(24) NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE pickup_return_inspections (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  booking_id UUID NOT NULL REFERENCES bookings(id),
  inspection_type VARCHAR(12) NOT NULL CHECK (inspection_type IN ('PICKUP','RETURN')),
  odometer_km INTEGER,
  fuel_level VARCHAR(32),
  notes TEXT,
  photo_storage_keys JSONB NOT NULL DEFAULT '[]'::jsonb,
  completed_by UUID NOT NULL REFERENCES users(id),
  completed_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE audit_logs (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  actor_user_id UUID REFERENCES users(id),
  action VARCHAR(120) NOT NULL,
  entity_type VARCHAR(80) NOT NULL,
  entity_id UUID,
  metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);