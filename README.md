# BloodBond

Kan Bağışı, Kan Kardeşliği ve Acil Talep Yönetim Sistemi

## Özellikler

- Bağışçı profili, bağış randevusu ve uygunluk kontrolü
- Hastane tarafında bağış onayı, kan stoğu ve hastaneler arası transfer
- Kan talebi, acil çağrı ve bildirimler
- Kan kardeşliği eşleşmesi
- Kampanyalar, personel yetkileri ve raporlar

**Teknolojiler:** Java 25, Spring Boot, Spring Security, Spring Data JPA, PostgreSQL, H2, JUnit, Mockito, Selenium, GitHub Actions

## Kurulum

Gerekenler: Java 25, Maven (veya IntelliJ IDEA), PostgreSQL 15. E2E testleri için Google Chrome.

1. PostgreSQL'de `bloodbond_db` veritabanını oluştur.
2. Proje kök klasörüne `application-local.properties` dosyası ekle (Git'e gönderilmez):

   ```properties
   spring.datasource.password=KENDI_SIFREN
   ```

3. `BloodbondApplication` sınıfını çalıştır ve http://localhost:8080 adresini aç.
4. Hastane hesapları ilk açılışta oluşur. Hastane kayıtları için uygulama bir kez açıldıktan sonra `src/main/resources/db/seed.sql` dosyasını `bloodbond_db` üzerinde çalıştır.

Deneme için hastane hesabı: `hastane@test.com` / `Hastane123!`

## Testler

```powershell
# Birim ve Mockito testleri
mvn test

# Entegrasyon testleri (H2)
mvn test-compile failsafe:integration-test failsafe:verify "-Dit.test=*IT"
```

PostgreSQL testleri için önce `bloodbond_test` adında ayrı bir veritabanı oluştur:

```powershell
$env:DB_PASSWORD="KENDI_SIFREN"

# Entegrasyon testleri (PostgreSQL)
mvn test-compile failsafe:integration-test failsafe:verify -Ppostgres "-Dit.test=*IT"

# E2E testleri
mvn test-compile failsafe:integration-test failsafe:verify -Ppostgres '-Dit.test=BloodBondE2E*,BloodBondE2E$*'
```

## CI/CD pipeline

`main` dalına her push'ta `.github/workflows/ci.yml` çalışır:

**Code Commit → Unit Test → Integration Test → E2E Test → AI Agent Test → Deploy**

| Aşama | Yaptığı iş |
|---|---|
| Unit Test | Birim ve Mockito testleri, JaCoCo kapsam raporu |
| Integration Test | H2 ve PostgreSQL üzerinde entegrasyon testleri |
| E2E Test | Selenium ile tarayıcı testleri |
| AI Agent Test | Test sonuçlarını ve kapsamı inceler, uygulama üzerinde senaryo çalıştırır, rapor üretir |
| Deploy | Uygulamayı paketler, geçici test ortamında çalıştırır ve doğrular |

Bir aşama başarısız olursa Deploy çalışmaz. AI Agent Test, önceki aşamalar kalsa da hatayı raporlamak için çalışır.

### AI Agent

Kod: `src/test/java/org/example/agent/QualityAgent.java`

Pipeline'ı durduran durumlar: başarısız test, sabit kural ihlali, sunucu hatası (5xx), %90 altında birim testi satır kapsamı veya ajanın bir adımının çökmesi. Yapay zekânın (Gemini) ürettiği senaryolar ve öneriler yalnızca rapora yazılır; sunucu hatası dışında pipeline'ı durdurmaz.

Gemini için GitHub deposunda `GEMINI_API_KEY` adında bir secret gerekir. Anahtar yoksa veya servise ulaşılamazsa yapay zekâ adımı uyarıyla atlanır.
