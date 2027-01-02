package org.example.it;

import org.example.dto.*;
import org.example.entity.*;
import org.example.enums.*;
import org.example.service.*;
import org.example.support.DatabaseTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** İş kurallarının hata durumları gerçek veritabanıyla: hata mesajı ve verinin değişmediği. */
class ServiceRulesIT extends DatabaseTest {
    @Autowired UserService userService;
    @Autowired DonationService donationService;
    @Autowired HospitalDonationService hospitalService;
    @Autowired BloodRequestService requestService;
    @Autowired EmergencyResponseService emergencyService;
    @Autowired TransferService transferService;
    @Autowired BrotherhoodService brotherhoodService;
    @Autowired CampaignService campaignService;
    @Autowired NotificationService notificationService;
    @Autowired ReportService reportService;
    @Autowired StaffService staffService;
    @Autowired DonorProfileService profileService;
    @Autowired LevelService levelService;

    private Hospital h;
    private Hospital other;
    private DonorProfile donor;
    private final LocalDateTime slot = LocalDate.now().plusDays(3).atTime(10, 0);

    @BeforeEach
    void data() {
        h = hospital("h@test.com", "Fırat", "Elazığ");
        other = hospital("o@test.com", "Diğer", "Elazığ");
        donor = donor("d@test.com", BloodGroup.A_POS, "Elazığ", false);
    }

    private void fails(String message, Executable action) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, action).getMessage());
    }

    private AppointmentRequest appointment(Long hospitalId) {
        return new AppointmentRequest(hospitalId, BloodComponent.ERYTHROCYTE, slot, true);
    }

    private BloodRequest request(boolean emergency) {
        return requestService.create("h@test.com", new BloodRequestCreate(
                BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, 1, emergency, "x"));
    }

    @Test
    @DisplayName("Kayıt: bağışçı dışı rol ve tekrar eden e-posta")
    void register_whenKuralIhlali_kayitOlusmaz() {
        long before = count("users");

        fails("Yalnızca bağışçı kaydı yapılabilir",
                () -> userService.register("x@test.com", PASSWORD, Role.HOSPITAL));
        fails("Bu e-posta zaten kayıtlı",
                () -> userService.register("d@test.com", PASSWORD, Role.DONOR));

        assertEquals(before, count("users"));
    }

    @Test
    @DisplayName("Profili olmayan kullanıcı")
    void profile_whenYok_hata() {
        user("bos@test.com", Role.DONOR);

        fails("Profil henüz oluşturulmamış", () -> profileService.get("bos@test.com"));
    }

    @ParameterizedTest(name = "{1}")
    @CsvSource({
            "UPDATE donor_profiles SET weight_kg = 49, Kilo en az 50 olmalı",
            "UPDATE donor_profiles SET birth_date = CURRENT_DATE, Yaş 18-65 arasında olmalı",
            "UPDATE donor_profiles SET birth_date = DATE '1940-01-01', Yaş 18-65 arasında olmalı"
    })
    @DisplayName("Randevu: uygunluk şartları")
    void create_whenUygunDegil_randevuOlusmaz(String update, String message) {
        jdbc.update(update);

        fails(message, () -> donationService.create("d@test.com", appointment(h.getId())));

        assertEquals(0, count("blood_donations"));
    }

    @Test
    @DisplayName("Randevu: hastane yok, bekleyen randevu, dolu saat")
    void create_whenKuralIhlali_randevuOlusmaz() {
        fails("Hastane bulunamadı", () -> donationService.create("d@test.com", appointment(-1L)));
        donation(donor("b@test.com", BloodGroup.A_POS, "Elazığ", false), h, slot);
        fails("Bu saat dolu", () -> donationService.create("d@test.com", appointment(h.getId())));
        donation(donor, other, slot.plusDays(1));
        fails("Bekleyen bir randevun var",
                () -> donationService.create("d@test.com", appointment(h.getId())));

        assertEquals(2, count("blood_donations"));
    }

    @Test
    @DisplayName("İptal: başkasının veya işlenmiş randevu")
    void cancel_whenYetkisizVeyaKapali_hata() {
        donor("b@test.com", BloodGroup.A_POS, "Elazığ", false);
        Long pending = donation(donor, h, slot).getId();
        Long approved = approvedDonation(donor, h, 100).getId();

        fails("Randevu bulunamadı", () -> donationService.cancel("b@test.com", pending));
        fails("Yalnızca bekleyen randevu iptal edilebilir",
                () -> donationService.cancel("d@test.com", approved));
    }

    @Test
    @DisplayName("Onay ve ret: yanlış grup, boş gerekçe, başka hastane, işlenmiş kayıt")
    void approveReject_whenKuralIhlali_veriDegismez() {
        Long id = donation(donor, h, LocalDate.now().atStartOfDay()).getId();

        fails("Test edilen kan grubu profille uyuşmuyor",
                () -> hospitalService.approve("h@test.com", id, BloodGroup.B_POS));
        fails("Ret gerekçesi zorunlu", () -> hospitalService.reject("h@test.com", id, " "));
        fails("Ret gerekçesi zorunlu", () -> hospitalService.reject("h@test.com", id, null));
        fails("Randevu bulunamadı",
                () -> hospitalService.approve("o@test.com", id, BloodGroup.A_POS));
        assertEquals(0, count("blood_stocks"));

        hospitalService.reject("h@test.com", id, "Tansiyon");
        fails("Bu randevu zaten işlenmiş",
                () -> hospitalService.approve("h@test.com", id, BloodGroup.A_POS));
        assertEquals("Tansiyon", donations.findById(id).orElseThrow().getRejectReason());
    }

    @ParameterizedTest(name = "{0}: {1} gün")
    @CsvSource({"ERYTHROCYTE, 35", "PLATELET, 5", "PLASMA, 365"})
    @DisplayName("Onaylanan bileşenin raf ömrü")
    void approve_whenBilesen_sonKullanmaTarihi(BloodComponent component, int days) {
        Long id = donations.save(new BloodDonation(donor.getId(), h.getId(), component,
                LocalDate.now().atStartOfDay())).getId();

        hospitalService.approve("h@test.com", id, BloodGroup.A_POS);

        assertEquals(LocalDate.now().plusDays(days), stocks.findAll().getFirst().getExpiresOn());
    }

    @Test
    @DisplayName("Stok çıkışı: tüm geçersiz girişler")
    void removeStock_whenGecersiz_veriDegismez() {
        Long id = stock(h, BloodGroup.A_POS, 2, 10).getId();

        fails("Çıkış gerekçesi zorunlu", () -> hospitalService.removeStock("h@test.com", id, 1, null));
        fails("Çıkış gerekçesi zorunlu", () -> hospitalService.removeStock("h@test.com", id, 1, " "));
        fails("Gerekçe en fazla 255 karakter olabilir",
                () -> hospitalService.removeStock("h@test.com", id, 1, "a".repeat(256)));
        fails("Miktar sıfırdan büyük olmalı",
                () -> hospitalService.removeStock("h@test.com", id, 0, "x"));
        fails("Stok bulunamadı", () -> hospitalService.removeStock("o@test.com", id, 1, "x"));
        fails("Stok yetersiz", () -> hospitalService.removeStock("h@test.com", id, 3, "x"));

        assertEquals(2, stocks.findById(id).orElseThrow().getUnits());
        assertEquals(0, count("stock_movements"));
    }

    @Test
    @DisplayName("Talep: kapanmış ve başka hastanenin talebi")
    void request_whenKapaliVeyaBaska_hata() {
        Long id = request(false).getId();

        fails("Talep bulunamadı", () -> requestService.cancel("o@test.com", id));
        requestService.cancel("h@test.com", id);
        fails("Bu talep zaten kapanmış", () -> requestService.fulfill("h@test.com", id));
    }

    @Test
    @DisplayName("Talep süresi geçmiş stokla karşılanmaz")
    void fulfill_whenStokSuresiGecmis_karsilanmaz() {
        stock(h, BloodGroup.A_POS, 5, -1);
        Long id = request(false).getId();

        fails("Stok yetersiz", () -> requestService.fulfill("h@test.com", id));
    }

    @Test
    @DisplayName("Talep birden fazla stok satırından, önce tarihi yakın olandan karşılanır")
    void fulfill_whenIkiStok_yakinTarihliOnce() {
        BloodStock near = stock(h, BloodGroup.A_POS, 1, 3);
        BloodStock far = stock(h, BloodGroup.A_POS, 2, 20);
        Long id = requestService.create("h@test.com", new BloodRequestCreate(
                BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, 2, false, null)).getId();

        requestService.fulfill("h@test.com", id);

        assertEquals(0, stocks.findById(near.getId()).orElseThrow().getUnits());
        assertEquals(1, stocks.findById(far.getId()).orElseThrow().getUnits());
    }

    @Test
    @DisplayName("Acil yanıt: uygun olmayan, olmayan, tekrar eden ve kapanmış talep")
    void respond_whenKuralIhlali_yanitKaydedilmez() {
        donor("b@test.com", BloodGroup.B_POS, "Elazığ", false);
        donor("m@test.com", BloodGroup.A_POS, "Malatya", false);
        Long normal = request(false).getId();
        Long id = request(true).getId();

        fails("Acil talep bulunamadı", () -> emergencyService.respond("d@test.com", normal, true));
        fails("Bu talep için uygun değilsin", () -> emergencyService.respond("b@test.com", id, true));
        fails("Bu talep için uygun değilsin", () -> emergencyService.respond("m@test.com", id, false));
        jdbc.update("UPDATE donor_profiles SET weight_kg = 45 WHERE id = ?", donor.getId());
        fails("Bu talep için uygun değilsin", () -> emergencyService.respond("d@test.com", id, true));
        assertEquals(0, count("emergency_responses"));

        emergencyService.respond("d@test.com", id, false);
        fails("Bu talebe zaten yanıt verdin",
                () -> emergencyService.respond("d@test.com", id, false));
        requestService.cancel("h@test.com", id);
        fails("Talep kapanmış", () -> emergencyService.respond("d@test.com", id, false));
        fails("Talep bulunamadı", () -> emergencyService.list("o@test.com", id));
        fails("Acil talep bulunamadı", () -> emergencyService.list("h@test.com", normal));
    }

    @Test
    @DisplayName("Transfer: geçersiz istek, yanlış hastane, işlenmiş kayıt")
    void transfer_whenKuralIhlali_hata() {
        BloodGroup g = BloodGroup.A_POS;
        BloodComponent c = BloodComponent.ERYTHROCYTE;
        fails("Geçersiz transfer talebi",
                () -> transferService.create("h@test.com", h.getId(), g, c, 1));
        fails("Geçersiz transfer talebi",
                () -> transferService.create("h@test.com", -1L, g, c, 1));
        fails("Geçersiz transfer talebi",
                () -> transferService.create("h@test.com", other.getId(), g, c, 0));

        Long id = transferService.create("h@test.com", other.getId(), g, c, 1).getId();
        fails("Transfer bulunamadı", () -> transferService.approve("h@test.com", id));
        transferService.reject("o@test.com", id);
        fails("Bu transfer zaten işlenmiş", () -> transferService.approve("o@test.com", id));
        assertEquals(1, transferService.list("h@test.com").size());
    }

    @Test
    @DisplayName("Kardeşlik: şartı sağlamayan eşleşmez, teklif reddedilir")
    void brotherhood_whenSartlar_eslesmeVeRet() {
        assertEquals(0, brotherhoodService.match("d@test.com"));
        DonorProfile a = donor("a@test.com", BloodGroup.A_POS, "Elazığ", true);
        DonorProfile b = donor("b@test.com", BloodGroup.A_POS, "Elazığ", true);
        for (DonorProfile p : new DonorProfile[]{a, b}) {
            approvedDonation(p, h, 100);
            approvedDonation(p, h, 200);
        }
        assertEquals(1, brotherhoodService.match("a@test.com"));
        assertEquals(0, brotherhoodService.match("a@test.com"));
        Long id = brotherhoodService.list("a@test.com").getFirst().matchId();

        fails("Eşleşme bulunamadı", () -> brotherhoodService.accept("d@test.com", id));
        fails("Bu işlem şu an yapılamaz", () -> brotherhoodService.end("a@test.com", id));
        fails("Aktif kan kardeşin yok", () -> brotherhoodService.alert("a@test.com"));
        jdbc.update("UPDATE donor_profiles SET city = 'Malatya' WHERE id = ?", b.getId());
        fails("Kardeşlik şartları sağlanmıyor", () -> brotherhoodService.accept("a@test.com", id));
        jdbc.update("UPDATE donor_profiles SET city = 'Elazığ', brotherhood_consent = FALSE WHERE id = ?",
                b.getId());
        fails("Kardeşlik şartları sağlanmıyor", () -> brotherhoodService.accept("a@test.com", id));

        assertEquals(MatchStatus.REJECTED, brotherhoodService.reject("a@test.com", id));
        assertTrue(brotherhoodService.list("a@test.com").isEmpty());
    }

    @Test
    @DisplayName("Kardeş bildirimi 24 saat geçince yeniden gönderilir")
    void alert_when24SaatGecti_yenidenGonderilir() {
        DonorProfile b = donor("b@test.com", BloodGroup.A_POS, "Elazığ", true);
        jdbc.update("INSERT INTO brotherhood_matches (donor1_id, donor2_id, status) VALUES (?, ?, 'ACTIVE')",
                donor.getId(), b.getId());
        brotherhoodService.alert("d@test.com");

        jdbc.update("UPDATE donor_profiles SET last_brother_alert_at = ? WHERE id = ?",
                LocalDateTime.now().minusHours(25), donor.getId());

        assertEquals(1, brotherhoodService.alert("d@test.com"));
    }

    @Test
    @DisplayName("Kampanya: yok, tekrar katılma, katılmadan ayrılma")
    void campaign_whenKuralIhlali_hata() {
        Long id = campaignService.create("h@test.com",
                new CampaignRequest("K", LocalDate.now().plusDays(3), 5)).getId();

        fails("Kampanya bulunamadı", () -> campaignService.join("d@test.com", -1L));
        fails("Bu kampanyaya katılmamışsın", () -> campaignService.leave("d@test.com", id));
        campaignService.join("d@test.com", id);
        fails("Zaten katıldın", () -> campaignService.join("d@test.com", id));
        assertEquals(1, campaignService.list().size());
        assertEquals(1, count("campaign_participants"));
    }

    @Test
    @DisplayName("Bildirim okunur; başkasınınki okunamaz")
    void markRead_whenSahibiDegil_hata() {
        donor("b@test.com", BloodGroup.B_POS, "Elazığ", false);
        request(true);
        Long id = notificationService.list("d@test.com").getFirst().getId();

        fails("Bildirim bulunamadı", () -> notificationService.markRead("b@test.com", id));
        assertTrue(notificationService.markRead("d@test.com", id).isRead());
    }

    @Test
    @DisplayName("Personel: tekrar e-posta, güncelleme ve başka hastane")
    void staff_whenKuralIhlali_hata() {
        var body = new StaffRequest("p@test.com", PASSWORD, true, false, false);
        Long id = staffService.create("h@test.com", body).getId();

        fails("Bu e-posta zaten kayıtlı", () -> staffService.create("h@test.com", body));
        fails("Personel bulunamadı",
                () -> staffService.update("o@test.com", id, false, false, false));
        staffService.update("h@test.com", id, false, true, true);

        var saved = staffMembers.findById(id).orElseThrow();
        assertFalse(saved.isCanVerify());
        assertTrue(saved.isCanManageStock() && saved.isCanTransfer());
    }

    @ParameterizedTest(name = "{0} bağış -> {1}")
    @CsvSource({"0, YOK", "1, BASLANGIC", "5, DUZENLI", "10, KAHRAMAN"})
    @DisplayName("Seviye veritabanındaki onaylı bağıştan hesaplanır")
    void level_whenOnayliBagis_seviye(int donationsCount, DonorLevel level) {
        for (int i = 1; i <= donationsCount; i++) approvedDonation(donor, h, i * 100);

        assertEquals(level, levelService.myLevel("d@test.com"));
    }

    @Test
    @DisplayName("Rapor: ters tarih ve dolu CSV")
    void report_whenTersVeyaDolu() {
        stock(h, BloodGroup.A_POS, 3, 10);
        LocalDate today = LocalDate.now();

        fails("Başlangıç tarihi bitişten sonra olamaz",
                () -> reportService.report("h@test.com", today, today.minusDays(1)));
        String csv = reportService.csv("h@test.com", today, today);

        assertTrue(csv.contains("Güncel stok;A_POS ERYTHROCYTE;3"), csv);
    }
}
