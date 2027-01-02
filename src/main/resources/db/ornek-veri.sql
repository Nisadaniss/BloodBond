-- BloodBond örnek verileri (tamamen hayali). Uygulama en az bir kez açıldıktan sonra
-- pgAdmin'de bloodbond_db üzerinde bütün dosyayı çalıştır. İkinci kez çalıştırmak bir şey eklemez.
-- Örnek bağışçıların şifresi: Ornek123!
DO $$
DECLARE
    sifre CONSTANT text := '$2a$10$dZngaQxd.YiaX165p.xnVO5PVlNtscmtBLX31VI3F94hUEHRuuD0O';
    h1 bigint; h2 bigint;
    elif_id bigint; mert_id bigint; zeynep_id bigint; can_id bigint;
    istek bigint;
BEGIN
    IF EXISTS (SELECT 1 FROM users WHERE email = 'elif@test.com') THEN
        RAISE NOTICE 'Örnek veriler zaten ekli.';
        RETURN;
    END IF;

    -- Hastaneler
    INSERT INTO hospitals (user_id, name, city)
    SELECT id, CASE email WHEN 'hastane@test.com' THEN 'Fırat Üniversitesi Hastanesi'
                          ELSE 'Elazig Sehir Hastanesi' END, 'Elazığ'
    FROM users WHERE email IN ('hastane@test.com', 'hastane2@test.com')
                 AND id NOT IN (SELECT user_id FROM hospitals);
    SELECT h.id INTO h1 FROM hospitals h JOIN users u ON u.id = h.user_id WHERE u.email = 'hastane@test.com';
    SELECT h.id INTO h2 FROM hospitals h JOIN users u ON u.id = h.user_id WHERE u.email = 'hastane2@test.com';
    IF h1 IS NULL OR h2 IS NULL THEN
        RAISE EXCEPTION 'Önce uygulamayı bir kez çalıştır (hastane hesapları oluşsun).';
    END IF;

    -- Bağışçılar
    INSERT INTO users (email, password_hash, role) VALUES
        ('elif@test.com', sifre, 'DONOR'), ('mert@test.com', sifre, 'DONOR'),
        ('zeynep@test.com', sifre, 'DONOR'), ('can@test.com', sifre, 'DONOR');
    INSERT INTO donor_profiles (user_id, full_name, phone, birth_date, blood_group, weight_kg, city, brotherhood_consent)
    SELECT u.id, v.ad, v.tel, v.dogum, v.grup, v.kilo, 'Elazığ', v.riza
    FROM (VALUES
        ('elif@test.com',   'Elif Örnek',   '05550000001', DATE '1998-04-12', 'A_POS', 61, TRUE),
        ('mert@test.com',   'Mert Örnek',   '05550000002', DATE '1995-09-03', 'O_NEG', 78, TRUE),
        ('zeynep@test.com', 'Zeynep Örnek', '05550000003', DATE '2000-01-25', 'A_POS', 57, FALSE),
        ('can@test.com',    'Can Örnek',    '05550000004', DATE '1992-11-17', 'B_POS', 84, FALSE)
    ) AS v(email, ad, tel, dogum, grup, kilo, riza)
    JOIN users u ON u.email = v.email;
    SELECT p.id INTO elif_id FROM donor_profiles p JOIN users u ON u.id = p.user_id WHERE u.email = 'elif@test.com';
    SELECT p.id INTO mert_id FROM donor_profiles p JOIN users u ON u.id = p.user_id WHERE u.email = 'mert@test.com';
    SELECT p.id INTO zeynep_id FROM donor_profiles p JOIN users u ON u.id = p.user_id WHERE u.email = 'zeynep@test.com';
    SELECT p.id INTO can_id FROM donor_profiles p JOIN users u ON u.id = p.user_id WHERE u.email = 'can@test.com';

    -- Geçmiş ve bekleyen bağışlar
    INSERT INTO blood_donations (donor_id, hospital_id, component, appointment_at, status) VALUES
        (elif_id, h1, 'ERYTHROCYTE', CURRENT_DATE - 300 + TIME '09:10', 'APPROVED'),
        (elif_id, h1, 'ERYTHROCYTE', CURRENT_DATE - 120 + TIME '09:20', 'APPROVED'),
        (mert_id, h1, 'ERYTHROCYTE', CURRENT_DATE - 280 + TIME '10:10', 'APPROVED'),
        (mert_id, h1, 'ERYTHROCYTE', CURRENT_DATE - 100 + TIME '10:20', 'APPROVED'),
        (zeynep_id, h1, 'PLATELET', CURRENT_DATE + TIME '11:10', 'PENDING'),
        (can_id, h2, 'PLASMA', CURRENT_DATE + 3 + TIME '14:10', 'PENDING');

    -- Kan kardeşliği (Elif ve Mert, aktif)
    INSERT INTO brotherhood_matches (donor1_id, donor2_id, donor1_approved, donor2_approved, status)
    VALUES (LEAST(elif_id, mert_id), GREATEST(elif_id, mert_id), TRUE, TRUE, 'ACTIVE');

    -- Stoklar
    WITH yeni AS (
        INSERT INTO blood_stocks (hospital_id, blood_group, component, units, expires_on) VALUES
            (h1, 'A_POS', 'ERYTHROCYTE', 8, CURRENT_DATE + 30),
            (h1, 'O_NEG', 'ERYTHROCYTE', 3, CURRENT_DATE + 25),
            (h1, 'B_POS', 'PLASMA', 5, CURRENT_DATE + 180),
            (h2, 'A_POS', 'ERYTHROCYTE', 6, CURRENT_DATE + 20),
            (h2, 'AB_NEG', 'PLATELET', 2, CURRENT_DATE + 4)
        ON CONFLICT DO NOTHING
        RETURNING id, units
    )
    INSERT INTO stock_movements (stock_id, quantity, reason) SELECT id, units, 'Örnek stok girişi' FROM yeni;

    -- Kan talepleri (biri acil)
    INSERT INTO blood_requests (hospital_id, blood_group, component, units)
    VALUES (h1, 'A_POS', 'ERYTHROCYTE', 2) RETURNING id INTO istek;
    INSERT INTO emergency_requests (request_id, description) VALUES (istek, 'Ameliyat için acil ihtiyaç');
    INSERT INTO blood_requests (hospital_id, blood_group, component, units)
    VALUES (h2, 'B_POS', 'PLASMA', 1);

    -- Bekleyen transfer isteği: Fırat, Şehir Hastanesinden istiyor
    INSERT INTO blood_transfers (from_hospital_id, to_hospital_id, blood_group, component, units)
    VALUES (h2, h1, 'AB_NEG', 'PLATELET', 1);

    -- Kampanyalar
    INSERT INTO campaigns (hospital_id, title, event_date, capacity) VALUES
        (h1, 'Kampüste Kan Bağışı Günü', CURRENT_DATE + 10, 50),
        (h1, 'Bahar Dayanışma Kampanyası', CURRENT_DATE + 75, 100),
        (h2, 'Mahalle Bağış Buluşması', CURRENT_DATE + 21, 30);

    -- Bildirimler
    INSERT INTO notifications (user_id, message)
    SELECT id, 'Acil A+ kan ihtiyacı var' FROM users WHERE email IN ('elif@test.com', 'zeynep@test.com');
END $$;
