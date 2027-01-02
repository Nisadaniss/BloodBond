-- Uygulama bir kez açılıp hastane kullanıcıları oluştuktan sonra çalıştır
INSERT INTO hospitals (user_id, name, city)
SELECT id, 'Fırat Üniversitesi Hastanesi', 'Elazığ' FROM users
WHERE email = 'hastane@test.com' AND id NOT IN (SELECT user_id FROM hospitals);

INSERT INTO hospitals (user_id, name, city)
SELECT id, 'Elazig Sehir Hastanesi', 'Elazığ' FROM users
WHERE email = 'hastane2@test.com' AND id NOT IN (SELECT user_id FROM hospitals);
