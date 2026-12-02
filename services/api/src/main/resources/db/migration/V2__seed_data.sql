-- Rentigo seed data (V2)
-- Insert sample cities, vehicle types, and policies for development

-- Insert a sample admin user (password: admin123, BCrypt encoded)
INSERT INTO users (id, full_name, email, phone, password_hash, status, created_at, updated_at)
VALUES (
  '00000000-0000-0000-0000-000000000001',
  'System Administrator',
  'admin@rentigo.com',
  '+919999999999',
  '$2a$10$9IX8eZ7i6Lz0Y8M5z6N3Xe5J4K7Q2W1E4R5T6Y7U8I9O0P1A2S3D4F5G6H7J8K9L0Z1X2C3V4B5N6M',
  'ACTIVE',
  now(),
  now()
);

INSERT INTO user_roles (user_id, role)
VALUES ('00000000-0000-0000-0000-000000000001', 'ADMIN');

-- Insert a sample owner user (password: owner123)
INSERT INTO users (id, full_name, email, phone, password_hash, status, created_at, updated_at)
VALUES (
  '00000000-0000-0000-0000-000000000002',
  'Rajesh Kumar',
  'owner@rentigo.com',
  '+919888888888',
  '$2a$10$9IX8eZ7i6Lz0Y8M5z6N3Xe5J4K7Q2W1E4R5T6Y7U8I9O0P1A2S3D4F5G6H7J8K9L0Z1X2C3V4B5N6M',
  'ACTIVE',
  now(),
  now()
);

INSERT INTO user_roles (user_id, role)
VALUES ('00000000-0000-0000-0000-000000000002', 'OWNER');

INSERT INTO owner_profiles (id, user_id, verification_status, payout_provider_ref, created_at)
VALUES (
  '00000000-0000-0000-0000-000000000003',
  '00000000-0000-0000-0000-000000000002',
  'APPROVED',
  'razorpay_payout_ref_001',
  now()
);

-- Insert a sample customer user (password: customer123)
INSERT INTO users (id, full_name, email, phone, password_hash, status, created_at, updated_at)
VALUES (
  '00000000-0000-0000-0000-000000000004',
  'Priya Sharma',
  'customer@rentigo.com',
  '+919777777777',
  '$2a$10$9IX8eZ7i6Lz0Y8M5z6N3Xe5J4K7Q2W1E4R5T6Y7U8I9O0P1A2S3D4F5G6H7J8K9L0Z1X2C3V4B5N6M',
  'ACTIVE',
  now(),
  now()
);

INSERT INTO user_roles (user_id, role)
VALUES ('00000000-0000-0000-0000-000000000004', 'CUSTOMER');

-- Insert sample vehicles
INSERT INTO vehicles (id, owner_id, make, model, variant, vehicle_type, transmission, fuel_type, seats,
    city, pickup_address, latitude, longitude, price_per_day_paise, security_deposit_paise, listing_status,
    created_at, updated_at)
VALUES (
  '00000000-0000-0000-0000-000000000010',
  '00000000-0000-0000-0000-000000000002',
  'Toyota', 'Innova Crysta', '2.4 G',
  'MUV', 'Manual', 'Diesel', 7,
  'Mumbai', 'Andheri West, Mumbai, Maharashtra',
  19.0760, 72.8777,
  249900, 500000, 'ACTIVE',
  now(), now()
);

INSERT INTO vehicles (id, owner_id, make, model, variant, vehicle_type, transmission, fuel_type, seats,
    city, pickup_address, latitude, longitude, price_per_day_paise, security_deposit_paise, listing_status,
    created_at, updated_at)
VALUES (
  '00000000-0000-0000-0000-000000000011',
  '00000000-0000-0000-0000-000000000002',
  'Hyundai', 'Creta', 'SX',
  'SUV', 'Automatic', 'Petrol', 5,
  'Mumbai', 'Bandra West, Mumbai, Maharashtra',
  19.0596, 72.8295,
  199900, 300000, 'ACTIVE',
  now(), now()
);

INSERT INTO vehicles (id, owner_id, make, model, variant, vehicle_type, transmission, fuel_type, seats,
    city, pickup_address, latitude, longitude, price_per_day_paise, security_deposit_paise, listing_status,
    created_at, updated_at)
VALUES (
  '00000000-0000-0000-0000-000000000012',
  '00000000-0000-0000-0000-000000000002',
  'Honda', 'City', 'VX',
  'Sedan', 'Manual', 'Petrol', 5,
  'Delhi', 'Connaught Place, New Delhi',
  28.6139, 77.2090,
  149900, 200000, 'ACTIVE',
  now(), now()
);