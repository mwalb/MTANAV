CREATE TABLE business_settings (
    business_id BIGINT PRIMARY KEY REFERENCES businesses(id) ON DELETE CASCADE,
    auto_confirm_orders BOOLEAN NOT NULL DEFAULT TRUE,
    whatsapp_notifications BOOLEAN NOT NULL DEFAULT TRUE,
    default_negotiable BOOLEAN NOT NULL DEFAULT FALSE,
    low_stock_threshold INTEGER NOT NULL DEFAULT 5,
    auto_out_of_stock BOOLEAN NOT NULL DEFAULT TRUE,
    accepted_payment_methods VARCHAR(255) NOT NULL DEFAULT 'Cash on Delivery / Store Pickup',
    merchant_payment_number VARCHAR(100),
    delivery_pricing_rule VARCHAR(50) NOT NULL DEFAULT 'Calculated / Negotiated via WhatsApp',
    delivery_flat_fee DOUBLE PRECISION,
    is_paused BOOLEAN NOT NULL DEFAULT FALSE,
    pause_note VARCHAR(255),
    display_language VARCHAR(50) NOT NULL DEFAULT 'English',
    data_saver_mode BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITHOUT TIME ZONE DEFAULT CURRENT_TIMESTAMP
);
