ALTER TABLE businesses ADD COLUMN IF NOT EXISTS is_published BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS whatsapp VARCHAR(30);
ALTER TABLE businesses ADD COLUMN IF NOT EXISTS opening_hours VARCHAR(160);

ALTER TABLE business_products ADD COLUMN IF NOT EXISTS is_published BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE business_products ADD COLUMN IF NOT EXISTS display_title VARCHAR(180);
ALTER TABLE business_products ADD COLUMN IF NOT EXISTS condition_label VARCHAR(40);
ALTER TABLE business_products ADD COLUMN IF NOT EXISTS specifications_json TEXT;

-- Populate opening hours & WhatsApp on seeded demo businesses
UPDATE businesses SET whatsapp = phone, opening_hours = 'Mon–Sat: 08:00 – 20:00' WHERE id IN (1, 2, 3, 4, 5) AND opening_hours IS NULL;

-- Enrich seeded demo business_products with concrete titles, photos, categories, condition & JSON specs
UPDATE business_products SET
    display_title = 'Stainless Steel Dining Spoon Set',
    category = 'Household',
    condition_label = 'New',
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=600'),
    specifications_json = '[{"key":"Material","value":"304 Stainless Steel"},{"key":"Finish","value":"Mirror Polish"},{"key":"Grade","value":"Heavy Gauge"}]'
WHERE id = 1 AND display_title IS NULL;

UPDATE business_products SET
    display_title = 'Kyela Super Aromatic Rice (Grade 1)',
    category = 'Groceries',
    condition_label = 'Fresh Harvest',
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1586201375761-83865001e31c?w=600'),
    specifications_json = '[{"key":"Origin","value":"Kyela, Mbeya"},{"key":"Grade","value":"Super Grade 1"},{"key":"Packaging","value":"1kg – 50kg"}]'
WHERE id = 2 AND display_title IS NULL;

UPDATE business_products SET
    display_title = 'Samsung Galaxy S24 Ultra 5G',
    category = 'Phones',
    condition_label = 'New',
    is_negotiable = TRUE,
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?w=600'),
    specifications_json = '[{"key":"Storage","value":"256GB"},{"key":"RAM","value":"12GB RAM"},{"key":"Display","value":"6.8\" Dynamic AMOLED"},{"key":"Warranty","value":"1 Year Official"}]'
WHERE id = 3 AND display_title IS NULL;

UPDATE business_products SET
    display_title = 'Anker 65W USB-C PD Fast Charger',
    category = 'Accessories',
    condition_label = 'New',
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=600'),
    specifications_json = '[{"key":"Output","value":"65W USB-C PD"},{"key":"Technology","value":"GaN II Fast Charge"},{"key":"Warranty","value":"6 Months"}]'
WHERE id = 4 AND display_title IS NULL;

UPDATE business_products SET
    display_title = 'HP EliteBook 840 G6',
    category = 'Laptops',
    condition_label = 'Used',
    is_negotiable = TRUE,
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1496181133206-80ce9b88a853?w=600'),
    specifications_json = '[{"key":"Storage","value":"512GB SSD"},{"key":"RAM","value":"16GB RAM"},{"key":"Processor","value":"Core i7"},{"key":"Warranty","value":"6 Months Shop Warranty"}]'
WHERE id = 5 AND display_title IS NULL;

UPDATE business_products SET
    display_title = 'Premium Hotel Stainless Spoon Set',
    category = 'Household',
    condition_label = 'New',
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1584308666744-24d5c474f2ae?w=600'),
    specifications_json = '[{"key":"Material","value":"18/10 Stainless"},{"key":"Pack","value":"Retail & Bulk"},{"key":"Condition","value":"Original"}]'
WHERE id = 6 AND display_title IS NULL;

UPDATE business_products SET
    display_title = 'Ergonomic Mesh Executive Office Chair',
    category = 'Furniture',
    condition_label = 'New',
    is_negotiable = TRUE,
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1505843490538-5133c6c7d0e1?w=600'),
    specifications_json = '[{"key":"Material","value":"Breathable Mesh"},{"key":"Max Load","value":"130 kg"},{"key":"Adjustment","value":"Lumbar & Height"}]'
WHERE id = 7 AND display_title IS NULL;

UPDATE business_products SET
    display_title = '25W Super Fast Type-C Wall Charger',
    category = 'Accessories',
    condition_label = 'New',
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1583863788434-e58a36330cf0?w=600'),
    specifications_json = '[{"key":"Output","value":"25W PD PPS"},{"key":"Cable","value":"USB-C to USB-C"},{"key":"Condition","value":"Original"}]'
WHERE id = 8 AND display_title IS NULL;

UPDATE business_products SET
    display_title = 'Men''s Genuine Leather Oxford Shoes',
    category = 'Shoes',
    condition_label = 'New',
    is_negotiable = TRUE,
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600'),
    specifications_json = '[{"key":"Size","value":"Size 40–44"},{"key":"Material","value":"Original Leather"},{"key":"Color","value":"Black / Brown"}]'
WHERE id = 9 AND display_title IS NULL;

UPDATE business_products SET
    display_title = 'Classic Everyday Comfort Sneakers',
    category = 'Shoes',
    condition_label = 'New',
    image_url = COALESCE(image_url, 'https://images.unsplash.com/photo-1549298916-b41d501d3772?w=600'),
    specifications_json = '[{"key":"Size","value":"Size 39–45"},{"key":"Material","value":"Breathable Knit"},{"key":"Sole","value":"Anti-Slip Rubber"}]'
WHERE id = 10 AND display_title IS NULL;
