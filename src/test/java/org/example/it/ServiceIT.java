package org.example.it;

import org.example.dto.*;
import org.example.entity.*;
import org.example.enums.*;
import org.example.service.*;
import org.example.support.DatabaseTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ServiceIT extends DatabaseTest {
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

    @Test
    @DisplayName("Randevu, onay ve stok akışı")
    void donationFlow_whenOnaylandi_stokVeHareketOlusur() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        DonorProfile d = donor("d@test.com", BloodGroup.A_POS, "Elazığ", false);
        BloodDonation pending = donation(d, h, LocalDate.now().atStartOfDay());

        hospitalService.approve("h@test.com", pending.getId(), BloodGroup.A_POS);

        assertEquals(DonationStatus.APPROVED,
                donations.findById(pending.getId()).orElseThrow().getStatus());
        assertEquals(1, hospitalService.stock("h@test.com").getFirst().getUnits());
        assertEquals(1, count("stock_movements"));
    }

    @Test
    @DisplayName("Son bağıştan 90 gün geçmeden yeni randevu alınamaz")
    void create_whenSonBagisYakin_kayitOlusmaz() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        DonorProfile d = donor("d@test.com", BloodGroup.A_POS, "Elazığ", false);
        approvedDonation(d, h, 10);
        var request = new AppointmentRequest(h.getId(), BloodComponent.ERYTHROCYTE,
                LocalDateTime.now().plusDays(1), true);

        assertThrows(IllegalArgumentException.class,
                () -> donationService.create("d@test.com", request));
        assertEquals(1, count("blood_donations"));
    }

    @Test
    @DisplayName("Elle stok çıkışı kaydedilir")
    void removeStock_whenGecerli_veritabanindaDuser() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        BloodStock s = stock(h, BloodGroup.A_POS, 5, 10);

        hospitalService.removeStock("h@test.com", s.getId(), 2, "Bozulma");

        assertEquals(3, stocks.findById(s.getId()).orElseThrow().getUnits());
        assertEquals(-2, jdbc.queryForObject("SELECT quantity FROM stock_movements", Integer.class));
    }

    @Test
    @DisplayName("Acil talep uygun bağışçıya bildirim ve yanıt akışı")
    void emergencyFlow_whenTalepAcil_bildirimYanitVeKarsilama() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        donor("uygun@test.com", BloodGroup.A_POS, "Elazığ", false);
        donor("baska@test.com", BloodGroup.B_POS, "Elazığ", false);
        stock(h, BloodGroup.A_POS, 2, 10);

        BloodRequest r = requestService.create("h@test.com", new BloodRequestCreate(
                BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, 2, true, "acil"));
        emergencyService.respond("uygun@test.com", r.getId(), true);
        requestService.fulfill("h@test.com", r.getId());

        assertEquals(1, notificationService.list("uygun@test.com").size());
        assertTrue(notificationService.list("baska@test.com").isEmpty());
        assertEquals("uygun", emergencyService.list("h@test.com", r.getId()).getFirst().getFullName());
        assertEquals(0, jdbc.queryForObject("SELECT SUM(units) FROM blood_stocks", Integer.class));
    }

    @Test
    @DisplayName("Transfer onayında stok hedef hastaneye geçer")
    void transferFlow_whenOnaylandi_stokTasinir() {
        Hospital source = hospital("a@test.com", "A", "Elazığ");
        Hospital target = hospital("b@test.com", "B", "Elazığ");
        stock(source, BloodGroup.A_POS, 3, 10);

        BloodTransfer t = transferService.create("b@test.com", source.getId(),
                BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, 2);
        transferService.approve("a@test.com", t.getId());

        assertEquals(1, stocks.findByHospitalId(source.getId()).getFirst().getUnits());
        assertEquals(2, stocks.findByHospitalId(target.getId()).getFirst().getUnits());
        assertEquals(2, count("stock_movements"));
    }

    @Test
    @DisplayName("Yetersiz stokta transfer ve talep hiçbir şeyi değiştirmez")
    void approve_whenStokYetersiz_veriDegismez() {
        Hospital source = hospital("a@test.com", "A", "Elazığ");
        hospital("b@test.com", "B", "Elazığ");
        stock(source, BloodGroup.A_POS, 1, 10);
        BloodTransfer t = transferService.create("b@test.com", source.getId(),
                BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, 5);

        assertThrows(IllegalArgumentException.class,
                () -> transferService.approve("a@test.com", t.getId()));

        assertEquals(1, stocks.findByHospitalId(source.getId()).getFirst().getUnits());
        assertEquals(0, count("stock_movements"));
    }

    @Test
    @DisplayName("Kan kardeşliği: eşleşme, karşılıklı onay, acil bildirim")
    void brotherhoodFlow_whenIkiTarafOnayladi_bildirimGonderilir() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        DonorProfile a = donor("a@test.com", BloodGroup.A_POS, "Elazığ", true);
        DonorProfile b = donor("b@test.com", BloodGroup.B_POS, "Elazığ", true);
        for (DonorProfile d : new DonorProfile[]{a, b}) {
            approvedDonation(d, h, 100);
            approvedDonation(d, h, 200);
        }

        assertEquals(1, brotherhoodService.match("a@test.com"));
        Long id = brotherhoodService.list("a@test.com").getFirst().matchId();
        assertEquals(MatchStatus.PENDING, brotherhoodService.accept("a@test.com", id));
        assertEquals(MatchStatus.ACTIVE, brotherhoodService.accept("b@test.com", id));
        assertEquals(1, brotherhoodService.alert("a@test.com"));
        assertThrows(IllegalArgumentException.class, () -> brotherhoodService.alert("a@test.com"));

        assertTrue(notificationService.list("b@test.com").stream()
                .anyMatch(n -> n.getMessage().contains("acil destek")));
        assertEquals(MatchStatus.ENDED, brotherhoodService.end("b@test.com", id));
    }

    @Test
    @DisplayName("Kampanya kontenjanı veritabanı sayısıyla uygulanır")
    void join_whenKontenjanDoldu_ikinciKatilamaz() {
        hospital("h@test.com", "Fırat", "Elazığ");
        donor("a@test.com", BloodGroup.A_POS, "Elazığ", false);
        donor("b@test.com", BloodGroup.A_POS, "Elazığ", false);
        Campaign c = campaignService.create("h@test.com",
                new CampaignRequest("K", LocalDate.now().plusDays(5), 1));

        campaignService.join("a@test.com", c.getId());

        assertThrows(IllegalArgumentException.class,
                () -> campaignService.join("b@test.com", c.getId()));
        campaignService.leave("a@test.com", c.getId());
        campaignService.join("b@test.com", c.getId());
        assertEquals(1, count("campaign_participants"));
    }

    @Test
    @DisplayName("Personel hesabı veritabanına yetkileriyle yazılır")
    void create_whenPersonel_kullaniciVeYetkiKaydi() {
        hospital("h@test.com", "Fırat", "Elazığ");

        staffService.create("h@test.com", new StaffRequest("p@test.com", PASSWORD, false, true, false));

        assertEquals(Role.STAFF, users.findByEmail("p@test.com").orElseThrow().getRole());
        assertTrue(staffService.list("h@test.com").getFirst().isCanManageStock());
    }

    @Test
    @DisplayName("Rapor yalnızca kendi hastanesinin verisini sayar")
    void report_whenIkiHastane_yalnizcaKendiVerisi() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        Hospital other = hospital("o@test.com", "Diğer", "Elazığ");
        DonorProfile d = donor("d@test.com", BloodGroup.A_POS, "Elazığ", false);
        approvedDonation(d, h, 0);
        approvedDonation(d, other, 0);
        stock(h, BloodGroup.A_POS, 4, 10);
        BloodStock s = stock(h, BloodGroup.B_POS, 2, 10);
        hospitalService.removeStock("h@test.com", s.getId(), 1, "Bozulma");
        requestService.create("h@test.com", new BloodRequestCreate(
                BloodGroup.A_POS, BloodComponent.PLASMA, 1, false, null));

        var rows = reportService.report("h@test.com", LocalDate.now().minusDays(1), LocalDate.now());

        assertTrue(rows.contains(new ReportRow("Bağış", "APPROVED", 1)));
        assertTrue(rows.contains(new ReportRow("Talep", "PENDING", 1)));
        assertTrue(rows.contains(new ReportRow("Stok hareketi", "Çıkış", 1)));
        assertTrue(rows.contains(new ReportRow("Güncel stok", "A_POS ERYTHROCYTE", 4)));
    }
}
