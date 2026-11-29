-- Migration V7: Add missing website_url column to businesses table
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS website_url VARCHAR(300);
