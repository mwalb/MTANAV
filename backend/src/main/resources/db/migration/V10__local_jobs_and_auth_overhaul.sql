-- Migration V10: Local Jobs Overhaul, Quick Apply, Urgent Flags & Google Sign-In

-- 1. Enhance local_jobs table with direct contact toggle, urgency flags & optional contact phone
ALTER TABLE local_jobs
    ADD COLUMN IF NOT EXISTS allow_direct_contact BOOLEAN NOT NULL DEFAULT TRUE,
    ADD COLUMN IF NOT EXISTS is_urgent BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS starts_today BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS contact_phone VARCHAR(30);

-- 2. Enhance job_applications table with area/neighbourhood & optional CV URL
ALTER TABLE job_applications
    ADD COLUMN IF NOT EXISTS applicant_area VARCHAR(150),
    ADD COLUMN IF NOT EXISTS cv_url TEXT;

-- 3. Add Google Sign-In subject identifier on users
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS google_sub VARCHAR(128);

CREATE UNIQUE INDEX IF NOT EXISTS idx_users_google_sub
    ON users(google_sub)
    WHERE google_sub IS NOT NULL;

-- 4. Update seeded demo jobs idempotently
UPDATE local_jobs
SET allow_direct_contact = TRUE
WHERE title IN (
    'Delivery Rider & Courier',
    'Shop Sales Assistant',
    'Smartphone & Tablet Repair Technician',
    'Casual Loading & Unloading Assistant'
);

UPDATE local_jobs
SET is_urgent = TRUE
WHERE title = 'Delivery Rider & Courier';

UPDATE local_jobs
SET is_urgent = TRUE, starts_today = TRUE
WHERE title = 'Casual Loading & Unloading Assistant';
