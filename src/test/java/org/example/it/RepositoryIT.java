package org.example.it;

import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.example.support.DatabaseTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryIT extends DatabaseTest {
    @Autowired BrotherhoodRepository matches;
    @Autowired CampaignRepository campaigns;
    @Autowired BloodRequestRepository requests;
    @Autowired BloodTransferRepository transfers;
    @Autowired EmergencyRequestRepository emergencies;
    @Autowired NotificationRepository notifications;
    @Autowired TransactionTemplate tx;

    private final LocalDateTime time = LocalDateTime.of(2027, 3, 1, 10, 0);

    @Test
    @DisplayName("Kullanıcı e-postayla bulunur")
    void findByEmail_whenKayitli_bulunur() {
        user("a@test.com", Role.DONOR);

        assertTrue(users.existsByEmail("a@test.com"));
        assertEquals(Role.DONOR, users.findByEmail("a@test.com").orElseThrow().getRole());
        assertTrue(users.findByEmail("yok@test.com").isEmpty());
    }

    @Test
    @DisplayName("E-posta benzersizdir")
    void save_whenAyniEposta_kisitHatasi() {
        user("a@test.com", Role.DONOR);

        assertThrows(DataIntegrityViolationException.class, () -> user("a@test.com", Role.DONOR));
    }

    @Test
    @DisplayName("Hastane hem sahibinden hem personelinden bulunur")
    void findByUserId_whenSahipVeyaPersonel_hastaneBulunur() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        staff("p@test.com", h, true, false, false);

        Long staffUser = users.findByEmail("p@test.com").orElseThrow().getId();

        assertEquals("Fırat", hospitals.findByUserId(h.getUserId()).orElseThrow().getName());
        assertEquals(h.getId(), hospitals.findByUserId(staffUser).orElseThrow().getId());
        assertEquals(1, staffMembers.findByHospitalId(h.getId()).size());
    }

    @Test
    @DisplayName("Randevu sorguları")
    void donationQueries_whenKayitVar_dogruSonuc() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        DonorProfile d = donor("d@test.com", BloodGroup.A_POS, "Elazığ", false);
        approvedDonation(d, h, 200);
        BloodDonation latest = approvedDonation(d, h, 100);
        donation(d, h, time);

        assertEquals(2, donations.countByDonorIdAndStatus(d.getId(), DonationStatus.APPROVED));
        assertEquals(latest.getId(), donations
                .findFirstByDonorIdAndStatusOrderByAppointmentAtDesc(d.getId(), DonationStatus.APPROVED)
                .orElseThrow().getId());
        assertTrue(donations.existsByDonorIdAndStatus(d.getId(), DonationStatus.PENDING));
        assertTrue(donations.existsByHospitalIdAndAppointmentAtAndStatusNotIn(
                h.getId(), time, List.of(DonationStatus.CANCELLED, DonationStatus.REJECTED)));
        assertEquals(3, donations.findByDonorId(d.getId()).size());
    }

    @Test
    @DisplayName("Stok sorgusu süresi geçenleri dışlar ve tarihe göre sıralar")
    void stockQuery_whenSuresiGecmisVar_dislanir() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        stock(h, BloodGroup.A_POS, 1, 20);
        stock(h, BloodGroup.A_POS, 2, 5);
        stock(h, BloodGroup.A_POS, 9, -1);

        List<BloodStock> found = tx.execute(s -> stocks
                .findByHospitalIdAndBloodGroupAndComponentAndExpiresOnAfterOrderByExpiresOn(
                        h.getId(), BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, LocalDate.now()));

        assertEquals(List.of(2, 1), found.stream().map(BloodStock::getUnits).toList());
    }

    @Test
    @DisplayName("Aynı gün, grup ve bileşen için tek stok satırı olur")
    void stockSave_whenAyniSatir_kisitHatasi() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        stock(h, BloodGroup.A_POS, 1, 10);

        assertThrows(DataIntegrityViolationException.class, () -> stock(h, BloodGroup.A_POS, 1, 10));
    }

    @Test
    @DisplayName("Stok veritabanında eksiye düşemez")
    void stockSave_whenEksi_kisitHatasi() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");

        assertThrows(DataIntegrityViolationException.class, () -> stock(h, BloodGroup.A_POS, -1, 10));
    }

    @Test
    @DisplayName("Aktif kardeşlik sayısı iki taraftan da sayılır")
    void countFor_whenAktifEslesme_sayilir() {
        DonorProfile a = donor("a@test.com", BloodGroup.A_POS, "Elazığ", true);
        DonorProfile b = donor("b@test.com", BloodGroup.B_POS, "Elazığ", true);
        BrotherhoodMatch m = new BrotherhoodMatch(a.getId(), b.getId());
        m.approve(a.getId());
        m.approve(b.getId());
        matches.save(m);

        assertEquals(1, matches.countFor(b.getId(), MatchStatus.ACTIVE));
        assertEquals(0, matches.countFor(b.getId(), MatchStatus.PENDING));
        assertTrue(matches.existsByDonor1IdAndDonor2Id(m.getDonor1Id(), m.getDonor2Id()));
        assertEquals(1, matches.findByDonor1IdOrDonor2Id(b.getId(), b.getId()).size());
    }

    @Test
    @DisplayName("Kampanya katılımı eklenir, sayılır ve silinir")
    void participation_whenKatilVeAyril_sayiDegisir() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        DonorProfile d = donor("d@test.com", BloodGroup.A_POS, "Elazığ", false);
        Campaign c = campaigns.save(new Campaign(h.getId(), "K", LocalDate.now().plusDays(3), 5));

        tx.executeWithoutResult(s -> campaigns.join(c.getId(), d.getId()));

        assertEquals(1, campaigns.participantCount(c.getId()));
        assertEquals(1, campaigns.joined(c.getId(), d.getId()));
        Integer deleted = tx.execute(s -> campaigns.leave(c.getId(), d.getId()));
        assertEquals(1, deleted.intValue());
        assertEquals(0, campaigns.participantCount(c.getId()));
    }

    @Test
    @DisplayName("Acil yanıtta telefon yalnızca gelebilecek bağışçı için döner")
    void responses_whenGelemiyorsa_telefonGizli() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        DonorProfile yes = donor("evet@test.com", BloodGroup.A_POS, "Elazığ", false);
        DonorProfile no = donor("hayir@test.com", BloodGroup.A_POS, "Elazığ", false);
        BloodRequest r = requests.save(new BloodRequest(h.getId(), BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, 1));
        EmergencyRequest e = emergencies.save(new EmergencyRequest(r.getId(), "acil"));

        tx.executeWithoutResult(s -> {
            emergencies.addResponse(e.getId(), yes.getId(), true);
            emergencies.addResponse(e.getId(), no.getId(), false);
        });

        var responses = emergencies.responses(e.getId());
        assertEquals(2, responses.size());
        responses.forEach(x -> assertEquals(x.getCanCome() ? "05550000000" : null, x.getPhone()));
        assertEquals(1, emergencies.countResponse(e.getId(), yes.getId()));
        assertTrue(emergencies.findByRequestId(r.getId()).isPresent());
        assertEquals(1, requests.findByHospitalId(h.getId()).size());
    }

    @Test
    @DisplayName("Transferler kaynak veya hedefe göre listelenir")
    void findByFromOrTo_whenTransferVar_ikiTarafGorur() {
        Hospital a = hospital("a@test.com", "A", "Elazığ");
        Hospital b = hospital("b@test.com", "B", "Elazığ");
        transfers.save(new BloodTransfer(a.getId(), b.getId(), BloodGroup.A_POS,
                BloodComponent.PLASMA, 1));

        assertEquals(1, transfers.findByFromHospitalIdOrToHospitalId(a.getId(), a.getId()).size());
        assertEquals(1, transfers.findByFromHospitalIdOrToHospitalId(b.getId(), b.getId()).size());
    }

    @Test
    @DisplayName("Bildirimler kullanıcıya göre listelenir")
    void findByUserId_whenBildirimVar_yalnizcaKendisininki() {
        User a = user("a@test.com", Role.DONOR);
        User b = user("b@test.com", Role.DONOR);
        notifications.save(new Notification(a.getId(), "bir"));

        assertEquals(1, notifications.findByUserId(a.getId()).size());
        assertTrue(notifications.findByUserId(b.getId()).isEmpty());
    }

    @Test
    @DisplayName("Kilitli sorgular ve stok satırı sorgusu")
    void lockedQueries_whenTransaction_kayitBulunur() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        Hospital other = hospital("o@test.com", "Diğer", "Elazığ");
        DonorProfile d = donor("d@test.com", BloodGroup.A_POS, "Elazığ", false);
        Long donationId = donation(d, h, time).getId();
        BloodStock s = stock(h, BloodGroup.A_POS, 1, 10);
        Long requestId = requests.save(new BloodRequest(h.getId(), BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, 1)).getId();
        Long transferId = transfers.save(new BloodTransfer(h.getId(), other.getId(), BloodGroup.A_POS,
                BloodComponent.PLASMA, 1)).getId();
        Long campaignId = campaigns.save(new Campaign(h.getId(), "K", LocalDate.now(), 1)).getId();

        tx.executeWithoutResult(x -> {
            assertTrue(donations.findLockedById(donationId).isPresent());
            assertTrue(donorProfiles.findLockedById(d.getId()).isPresent());
            assertTrue(stocks.findLockedById(s.getId()).isPresent());
            assertTrue(requests.findLockedById(requestId).isPresent());
            assertTrue(transfers.findLockedById(transferId).isPresent());
            assertTrue(campaigns.findLockedById(campaignId).isPresent());
            assertTrue(stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOn(h.getId(),
                    BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, s.getExpiresOn()).isPresent());
        });
    }
}
