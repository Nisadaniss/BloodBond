package org.example.it;

import org.example.dto.*;
import org.example.entity.*;
import org.example.enums.*;
import org.example.service.*;
import org.example.support.DatabaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/** Eş zamanlı istekler ve işlemin geri alınması. Yalnızca PostgreSQL. */
@Tag("postgres")
class ConcurrencyIT extends DatabaseTest {
    @Autowired DonationService donationService;
    @Autowired HospitalDonationService hospitalService;
    @Autowired BloodRequestService requestService;
    @Autowired TransferService transferService;
    @Autowired BrotherhoodService brotherhoodService;
    @Autowired CampaignService campaignService;

    private Hospital h;
    private Hospital other;

    @BeforeEach
    void data() {
        h = hospital("h@test.com", "Fırat", "Elazığ");
        other = hospital("o@test.com", "Diğer", "Elazığ");
    }

    /**
     * İki işlemi aynı anda çalıştırır. Verilen tablo yazmaya kilitlenir; ikisi de
     * bir kilitte beklemeye başlayınca kilit bırakılır. Böylece çakışma şansa kalmaz.
     * Dönen liste: her işlemin hatası (başarılıysa null).
     */
    private List<Throwable> race(String table, Runnable first, Runnable second) throws Exception {
        try (ExecutorService pool = Executors.newFixedThreadPool(2);
             Connection gate = jdbc.getDataSource().getConnection()) {
            gate.setAutoCommit(false);
            List<Future<?>> futures;
            try {
                gate.createStatement().execute("LOCK TABLE " + table + " IN SHARE MODE");
                futures = List.of(pool.submit(first), pool.submit(second));
                Instant limit = Instant.now().plus(Duration.ofSeconds(10));
                while (jdbc.queryForObject("SELECT COUNT(DISTINCT pid) FROM pg_locks WHERE NOT granted",
                        Integer.class) < 2 && futures.stream().noneMatch(Future::isDone)
                        && Instant.now().isBefore(limit)) {
                    Thread.onSpinWait();
                }
            } finally {
                gate.rollback();
                gate.setAutoCommit(true);
            }
            return futures.stream().map(f -> {
                try {
                    f.get(20, TimeUnit.SECONDS);
                    return (Throwable) null;
                } catch (ExecutionException e) {
                    return e.getCause();
                } catch (InterruptedException | TimeoutException e) {
                    throw new IllegalStateException(e);
                }
            }).toList();
        }
    }

    private static long successes(List<Throwable> results) {
        return results.stream().filter(r -> r == null).count();
    }

    private int units(Hospital hospital) {
        return jdbc.queryForObject("SELECT COALESCE(SUM(units), 0) FROM blood_stocks WHERE hospital_id = ?",
                Integer.class, hospital.getId());
    }

    private DonorProfile aDonor(String email) {
        return donor(email, BloodGroup.A_POS, "Elazığ", false);
    }

    private AppointmentRequest appointment(LocalDateTime at) {
        return new AppointmentRequest(h.getId(), BloodComponent.ERYTHROCYTE, at, true);
    }

    @Test
    @DisplayName("Kampanyanın son yeri iki kişiye verilmez")
    void join_whenSonYer_yalnizcaBiri() throws Exception {
        aDonor("a@test.com");
        aDonor("b@test.com");
        Long id = campaignService.create("h@test.com",
                new CampaignRequest("K", LocalDate.now().plusDays(3), 1)).getId();

        var results = race("campaign_participants",
                () -> campaignService.join("a@test.com", id),
                () -> campaignService.join("b@test.com", id));

        assertEquals(1, successes(results));
        assertEquals(1, count("campaign_participants"));
    }

    @Test
    @DisplayName("Aynı saate iki randevu kaydedilmez")
    void create_whenAyniSaat_tekKayit() throws Exception {
        aDonor("a@test.com");
        aDonor("b@test.com");
        LocalDateTime at = LocalDate.now().plusDays(3).atTime(10, 0);

        var results = race("blood_donations",
                () -> donationService.create("a@test.com", appointment(at)),
                () -> donationService.create("b@test.com", appointment(at)));

        assertEquals(1, successes(results));
        assertEquals(1, count("blood_donations"));
    }

    @Test
    @DisplayName("Aynı saati kaybeden kullanıcı anlaşılır uyarı alır")
    void create_whenAyniSaat_kaybedeneSaatDoluMesaji() throws Exception {
        aDonor("a@test.com");
        aDonor("b@test.com");
        LocalDateTime at = LocalDate.now().plusDays(3).atTime(10, 0);

        var results = race("blood_donations",
                () -> donationService.create("a@test.com", appointment(at)),
                () -> donationService.create("b@test.com", appointment(at)));

        Throwable loser = results.stream().filter(r -> r != null).findFirst().orElseThrow();
        assertInstanceOf(IllegalArgumentException.class, loser, loser.toString());
    }

    @Test
    @DisplayName("Bir bağışçının aynı anda iki bekleyen randevusu olmaz")
    void create_whenAyniBagisciIkiIstek_tekBekleyen() throws Exception {
        aDonor("a@test.com");
        LocalDateTime at = LocalDate.now().plusDays(3).atTime(10, 0);

        race("blood_donations",
                () -> donationService.create("a@test.com", appointment(at)),
                () -> donationService.create("a@test.com", appointment(at.plusHours(1))));

        assertEquals(1, count("blood_donations"));
    }

    @Test
    @DisplayName("Aynı bağış iki kez onaylanmaz")
    void approve_whenAyniBagis_tekOnay() throws Exception {
        Long id = donation(aDonor("a@test.com"), h, LocalDate.now().atStartOfDay()).getId();
        Runnable approve = () -> hospitalService.approve("h@test.com", id, BloodGroup.A_POS);

        var results = race("stock_movements", approve, approve);

        assertEquals(1, successes(results));
        assertEquals(1, units(h));
    }

    @Test
    @DisplayName("İki farklı bağış aynı stoğa aynı anda eklenince ünite kaybolmaz")
    void approve_whenAyniStokSatiri_uniteKaybolmaz() throws Exception {
        Long first = donation(aDonor("a@test.com"), h, LocalDate.now().atStartOfDay()).getId();
        Long second = donation(aDonor("b@test.com"), h, LocalDate.now().atTime(0, 30)).getId();
        stock(h, BloodGroup.A_POS, 1, 35);

        var results = race("stock_movements",
                () -> hospitalService.approve("h@test.com", first, BloodGroup.A_POS),
                () -> hospitalService.approve("h@test.com", second, BloodGroup.A_POS));

        assertEquals(1 + successes(results), units(h));
        assertEquals(2, successes(results));
    }

    @Test
    @DisplayName("Stok satırı yokken iki onay tek satırda toplanır")
    void approve_whenStokSatiriYok_ikiOnayDaKaydedilir() throws Exception {
        Long first = donation(aDonor("a@test.com"), h, LocalDate.now().atStartOfDay()).getId();
        Long second = donation(aDonor("b@test.com"), h, LocalDate.now().atTime(0, 30)).getId();

        var results = race("stock_movements",
                () -> hospitalService.approve("h@test.com", first, BloodGroup.A_POS),
                () -> hospitalService.approve("h@test.com", second, BloodGroup.A_POS));

        assertEquals(2, successes(results), results.toString());
        assertEquals(2, units(h));
        assertEquals(1, count("blood_stocks"));
    }

    @Test
    @DisplayName("Karşılıklı iki transfer birbirini kilitlemez")
    void approveTransfer_whenKarsilikli_ikisiDeTamamlanir() throws Exception {
        stock(h, BloodGroup.A_POS, 5, 10);
        stock(other, BloodGroup.A_POS, 5, 10);
        Long fromH = transferService.create("o@test.com", h.getId(), BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, 2).getId();
        Long fromOther = transferService.create("h@test.com", other.getId(), BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, 1).getId();

        var results = race("stock_movements",
                () -> transferService.approve("h@test.com", fromH),
                () -> transferService.approve("o@test.com", fromOther));

        assertEquals(2, successes(results), results.toString());
        assertEquals(4, units(h));
        assertEquals(6, units(other));
    }

    @Test
    @DisplayName("Son ünite iki talebe birden verilmez")
    void fulfill_whenTekUnite_yalnizcaBiri() throws Exception {
        stock(h, BloodGroup.A_POS, 1, 10);
        var body = new BloodRequestCreate(BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, 1, false, null);
        Long first = requestService.create("h@test.com", body).getId();
        Long second = requestService.create("h@test.com", body).getId();

        var results = race("stock_movements",
                () -> requestService.fulfill("h@test.com", first),
                () -> requestService.fulfill("h@test.com", second));

        assertEquals(1, successes(results));
        assertEquals(0, units(h));
    }

    @Test
    @DisplayName("Aynı transfer iki kez onaylanmaz")
    void approveTransfer_whenAyniTransfer_tekOnay() throws Exception {
        stock(h, BloodGroup.A_POS, 5, 10);
        Long id = transferService.create("o@test.com", h.getId(), BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, 2).getId();
        Runnable approve = () -> transferService.approve("h@test.com", id);

        var results = race("stock_movements", approve, approve);

        assertEquals(1, successes(results));
        assertEquals(3, units(h));
        assertEquals(2, units(other));
    }

    @Test
    @DisplayName("Acil kardeş bildirimi aynı anda iki kez gönderilmez")
    void alert_whenEsZamanli_tekBildirim() throws Exception {
        DonorProfile a = aDonor("a@test.com");
        DonorProfile b = aDonor("b@test.com");
        jdbc.update("INSERT INTO brotherhood_matches (donor1_id, donor2_id, status) VALUES (?, ?, 'ACTIVE')",
                a.getId(), b.getId());
        Runnable alert = () -> brotherhoodService.alert("a@test.com");

        var results = race("notifications", alert, alert);

        assertEquals(1, successes(results));
        assertEquals(1, count("notifications"));
    }

    @Test
    @DisplayName("Hareket kaydı yazılamazsa transfer tamamen geri alınır")
    void approveTransfer_whenKayitHatasi_tumuGeriAlinir() {
        stock(h, BloodGroup.A_POS, 5, 10);
        Long id = transferService.create("o@test.com", h.getId(), BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, 2).getId();
        // Yalnızca ikinci hareket (giriş) hata verir; o ana kadar stoklar değişmiştir
        jdbc.execute("CREATE OR REPLACE FUNCTION test_hata() RETURNS trigger AS "
                + "'BEGIN RAISE EXCEPTION ''test hatasi''; END' LANGUAGE plpgsql");
        jdbc.execute("CREATE TRIGGER test_hata BEFORE INSERT ON stock_movements "
                + "FOR EACH ROW WHEN (NEW.quantity > 0) EXECUTE FUNCTION test_hata()");
        try {
            assertThrows(Exception.class, () -> transferService.approve("h@test.com", id));
        } finally {
            jdbc.execute("DROP TRIGGER test_hata ON stock_movements");
            jdbc.execute("DROP FUNCTION test_hata()");
        }

        assertEquals(5, units(h));
        assertEquals(0, units(other));
        assertEquals(0, count("stock_movements"));
        assertEquals("PENDING", jdbc.queryForObject("SELECT status FROM blood_transfers", String.class));
    }
}
