-- Koşullu indeksler yalnızca PostgreSQL'de desteklenir
CREATE UNIQUE INDEX IF NOT EXISTS uq_slot ON blood_donations (hospital_id, appointment_at)
    WHERE status NOT IN ('CANCELLED','REJECTED');

CREATE UNIQUE INDEX IF NOT EXISTS uq_match ON brotherhood_matches (donor1_id, donor2_id)
    WHERE status IN ('PENDING','ACTIVE');
