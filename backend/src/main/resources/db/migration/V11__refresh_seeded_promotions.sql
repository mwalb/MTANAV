-- Migration V11: Refresh seeded demo promotions if expired so active deals feed is populated
UPDATE promotions
SET start_date = NOW() - INTERVAL '1 day',
    expiry_date = NOW() + INTERVAL '30 days',
    status = 'ACTIVE',
    updated_at = CURRENT_TIMESTAMP
WHERE title IN (
    'Mega Kitchen Sale — Stainless Steel Spoon Bundle',
    'Fast Charger Flash Sale — 30% Off',
    'Weekend Premium Car Wash & Wax — 15% OFF'
)
AND expiry_date < NOW();
