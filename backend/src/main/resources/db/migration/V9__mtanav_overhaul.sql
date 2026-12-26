-- Migration V9: MTANAV Full Platform Overhaul
-- 1. Upgrade image URL columns to TEXT so compressed base64 data URLs persist safely
ALTER TABLE businesses ALTER COLUMN logo_url TYPE TEXT;
ALTER TABLE business_images ALTER COLUMN image_url TYPE TEXT;
ALTER TABLE product_images ALTER COLUMN image_url TYPE TEXT;
ALTER TABLE promotions ALTER COLUMN image_url TYPE TEXT;

-- 2. Phone OTP table & user phone verification flag
CREATE TABLE IF NOT EXISTS auth_otp_codes (
    id BIGSERIAL PRIMARY KEY,
    phone_number VARCHAR(30) NOT NULL,
    code_hash VARCHAR(255) NOT NULL,
    purpose VARCHAR(30) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    consumed BOOLEAN NOT NULL DEFAULT FALSE,
    attempts INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS idx_auth_otp_phone_purpose ON auth_otp_codes(phone_number, purpose, consumed);

ALTER TABLE users ADD COLUMN IF NOT EXISTS phone_verified BOOLEAN NOT NULL DEFAULT FALSE;
CREATE INDEX IF NOT EXISTS idx_users_phone_number ON users(phone_number);

-- 3. Business verification starts UNVERIFIED, plus lightweight NIDA/TIN/GPS photo fields & real stats
ALTER TABLE businesses ALTER COLUMN verification_status SET DEFAULT 'UNVERIFIED';
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS verification_id_type VARCHAR(30);
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS verification_id_number VARCHAR(100);
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS verification_photo_url TEXT;
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS verification_latitude DOUBLE PRECISION;
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS verification_longitude DOUBLE PRECISION;
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS verification_submitted_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS shop_views INT NOT NULL DEFAULT 0;
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS map_clicks INT NOT NULL DEFAULT 0;
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS whatsapp_leads INT NOT NULL DEFAULT 0;

-- 4. Negotiable listings, 2-level categories, delivery fees & photos on products/services
ALTER TABLE business_products ADD COLUMN IF NOT EXISTS is_negotiable BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE business_products ADD COLUMN IF NOT EXISTS category VARCHAR(100);
ALTER TABLE business_products ADD COLUMN IF NOT EXISTS subcategory VARCHAR(100);
ALTER TABLE business_products ADD COLUMN IF NOT EXISTS delivery_fee DECIMAL(12,2);
ALTER TABLE business_products ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE business_products ADD COLUMN IF NOT EXISTS image_url TEXT;

ALTER TABLE business_services ADD COLUMN IF NOT EXISTS is_negotiable BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE business_services ADD COLUMN IF NOT EXISTS category VARCHAR(100);
ALTER TABLE business_services ADD COLUMN IF NOT EXISTS subcategory VARCHAR(100);
ALTER TABLE business_services ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE business_services ADD COLUMN IF NOT EXISTS image_url TEXT;

-- 5. Payment method tracking on orders & bookings
ALTER TABLE orders ADD COLUMN IF NOT EXISTS payment_method VARCHAR(50);
ALTER TABLE bookings ADD COLUMN IF NOT EXISTS payment_method VARCHAR(50);
