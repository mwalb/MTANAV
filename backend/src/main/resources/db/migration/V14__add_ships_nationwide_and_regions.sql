-- Migration V14: Add Tuma Mkoani (ships_nationwide) support & regional Tanzania demo businesses

ALTER TABLE businesses ADD COLUMN IF NOT EXISTS ships_nationwide BOOLEAN NOT NULL DEFAULT FALSE;

-- Mark key wholesale/electronics Dar es Salaam shops as shipping nationwide (Tuma Mkoani)
UPDATE businesses SET ships_nationwide = TRUE WHERE id IN (1, 2, 3, 8);

-- Ensure additional regional sample businesses across Tanzania exist for regional discovery
INSERT INTO businesses (id, owner_id, name, description, phone, email, verification_status, supports_delivery, supports_pickup, ships_nationwide, latitude, longitude, address, city, region, street, logo_url, rating, review_count, is_published, whatsapp, opening_hours)
VALUES
(20, 2, 'Arusha Clocktower Electronics & Phones', 'Original smartphones, laptops, accessories and nationwide parcel delivery from Arusha.', '+255711000020', 'arusha@mtanav.tz', 'VERIFIED', true, true, true, -3.3869, 36.6830, 'Sokoine Road, Clocktower, Arusha', 'Arusha', 'Arusha City', 'Sokoine Road', 'https://images.unsplash.com/photo-1526738549149-8e07eca6c147?w=400', 4.8, 34, true, '+255711000020', 'Mon–Sat: 08:00 AM – 07:30 PM'),
(21, 3, 'Mwanza Rock City Auto & Spare Garage', 'Full vehicle diagnostics, servicing, tires and genuine spare parts in Nyamagana.', '+255711000021', 'mwanza@mtanav.tz', 'VERIFIED', false, true, false, -2.5164, 32.9175, 'Kenyatta Road, Nyamagana, Mwanza', 'Mwanza', 'Nyamagana', 'Kenyatta Road', 'https://images.unsplash.com/photo-1503376780353-7e6692767b70?w=400', 4.7, 27, true, '+255711000021', 'Mon–Sat: 07:30 AM – 07:00 PM'),
(22, 2, 'Dodoma Capital Fashion & Textiles', 'Wholesale and retail clothing, shoes, and Kitenge fashion shipping across Tanzania.', '+255711000022', 'dodoma@mtanav.tz', 'VERIFIED', true, true, true, -6.1630, 35.7516, 'Nyerere Road, Dodoma City', 'Dodoma', 'Dodoma City', 'Nyerere Road', 'https://images.unsplash.com/photo-1555529669-e69e7aa0ba9a?w=400', 4.6, 19, true, '+255711000022', 'Mon–Sat: 08:00 AM – 07:00 PM'),
(23, 3, 'Mbeya Highlands Agro & Groceries', 'Direct Kyela Super Rice, avocados, beans and highland spices with Tuma Mkoani delivery.', '+255711000023', 'mbeya@mtanav.tz', 'VERIFIED', true, true, true, -8.9094, 33.4608, 'Mwanjelwa Market, Mbeya City', 'Mbeya', 'Mbeya City', 'Mwanjelwa', 'https://images.unsplash.com/photo-1586201375761-83865001e31c?w=400', 4.9, 41, true, '+255711000023', 'Mon–Sat: 07:00 AM – 07:00 PM'),
(24, 2, 'Stone Town Spice & Beauty Boutique', 'Authentic Zanzibar spices, skincare oils, perfumes and nationwide parcel dispatch.', '+255711000024', 'zanzibar@mtanav.tz', 'VERIFIED', true, true, true, -6.1659, 39.2026, 'Darajani Street, Stone Town, Zanzibar', 'Zanzibar', 'Mjini Magharibi', 'Darajani Street', 'https://images.unsplash.com/photo-1560066984-138dadb4c035?w=400', 4.8, 39, true, '+255711000024', 'Mon–Sun: 08:00 AM – 08:30 PM'),
(25, 3, 'Morogoro Msamvu Hardware & Printing Hub', 'Building supplies, tools, and fast document printing near Msamvu.', '+255711000025', 'morogoro@mtanav.tz', 'VERIFIED', true, true, false, -6.8278, 37.6591, 'Madaraka Road, Morogoro Municipal', 'Morogoro', 'Morogoro Municipal', 'Madaraka Road', 'https://images.unsplash.com/photo-1581235720704-06d3acfcb36f?w=400', 4.5, 18, true, '+255711000025', 'Mon–Sat: 08:00 AM – 07:00 PM')
ON CONFLICT (id) DO NOTHING;

SELECT setval(pg_get_serial_sequence('businesses', 'id'), GREATEST((SELECT COALESCE(MAX(id), 1) FROM businesses), 25));
