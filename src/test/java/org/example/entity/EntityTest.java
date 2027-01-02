package org.example.entity;

import org.example.dto.DonorProfileRequest;
import org.example.enums.*;
import org.junit.jupiter.api.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class EntityTest {

    @Test
    @DisplayName("Kullanıcı alanları")
    void user_whenOlusturuldu_alanlarDoner() {
        User u = new User("a@test.com", "hash", Role.DONOR);
        assertEquals("a@test.com", u.getEmail());
        assertEquals("hash", u.getPasswordHash());
        assertEquals(Role.DONOR, u.getRole());
        assertNull(u.getId());
    }

    @Test
    @DisplayName("Bağışçı profili güncellenir")
    void donorProfile_whenGuncellendi_tumAlanlarDegisir() {
        DonorProfile d = new DonorProfile(4L);
        LocalDate birth = LocalDate.of(2000, 1, 1);
        LocalDateTime alert = LocalDateTime.of(2027, 1, 1, 12, 0);

        d.update(new DonorProfileRequest("Ada", "555", birth, BloodGroup.O_NEG, 60, "Elazığ", true));
        d.markBrotherAlert(alert);

        assertEquals(4L, d.getUserId());
        assertEquals("Ada", d.getFullName());
        assertEquals("555", d.getPhone());
        assertEquals(birth, d.getBirthDate());
        assertEquals(BloodGroup.O_NEG, d.getBloodGroup());
        assertEquals(60, d.getWeightKg());
        assertEquals("Elazığ", d.getCity());
        assertTrue(d.isBrotherhoodConsent());
        assertEquals(alert, d.getLastBrotherAlertAt());
        assertNull(d.getId());
    }

    @Test
    @DisplayName("Kan talebi beklemede başlar")
    void bloodRequest_whenDurumDegisti_yeniDurumDoner() {
        BloodRequest r = new BloodRequest(1L, BloodGroup.A_POS, BloodComponent.PLATELET, 3);
        assertEquals(RequestStatus.PENDING, r.getStatus());
        assertEquals(1L, r.getHospitalId());
        assertEquals(BloodGroup.A_POS, r.getBloodGroup());
        assertEquals(BloodComponent.PLATELET, r.getComponent());
        assertEquals(3, r.getUnits());

        r.changeStatus(RequestStatus.FULFILLED);

        assertEquals(RequestStatus.FULFILLED, r.getStatus());
        assertNull(r.getId());
    }

    @Test
    @DisplayName("Transfer beklemede başlar")
    void bloodTransfer_whenOlusturuldu_alanlarDoner() {
        BloodTransfer t = new BloodTransfer(1L, 2L, BloodGroup.B_NEG, BloodComponent.PLASMA, 4);
        assertEquals(TransferStatus.PENDING, t.getStatus());
        assertEquals(1L, t.getFromHospitalId());
        assertEquals(2L, t.getToHospitalId());
        assertEquals(BloodGroup.B_NEG, t.getBloodGroup());
        assertEquals(BloodComponent.PLASMA, t.getComponent());
        assertEquals(4, t.getUnits());
        assertNull(t.getId());
    }

    @Test
    @DisplayName("Kampanya alanları")
    void campaign_whenOlusturuldu_alanlarDoner() {
        LocalDate date = LocalDate.of(2027, 5, 1);
        Campaign c = new Campaign(1L, "Bahar", date, 20);
        assertEquals(1L, c.getHospitalId());
        assertEquals("Bahar", c.getTitle());
        assertEquals(date, c.getEventDate());
        assertEquals(20, c.getCapacity());
        assertNull(c.getId());
    }

    @Test
    @DisplayName("Personel yetkileri atanır")
    void hospitalStaff_whenYetkiVerildi_yetkilerDoner() {
        HospitalStaff s = new HospitalStaff(5L, 1L);
        assertFalse(s.isCanVerify());

        s.setPermissions(true, false, true);

        assertTrue(s.isCanVerify());
        assertFalse(s.isCanManageStock());
        assertTrue(s.isCanTransfer());
        assertEquals(5L, s.getUserId());
        assertEquals(1L, s.getHospitalId());
        assertNull(s.getId());
    }

    @Test
    @DisplayName("Bildirim okundu işaretlenir")
    void notification_whenOkundu_okunduOlur() {
        Notification n = new Notification(2L, "mesaj");
        assertFalse(n.isRead());

        n.markRead();

        assertTrue(n.isRead());
        assertEquals(2L, n.getUserId());
        assertEquals("mesaj", n.getMessage());
        assertNull(n.getId());
    }

    @Test
    @DisplayName("Diğer kayıtlar kimliksiz oluşturulur")
    void digerKayitlar_whenOlusturuldu_idBos() {
        assertNull(new EmergencyRequest(1L, "acil").getId());
        assertNull(new Hospital().getId());
        assertNull(new Hospital().getName());
        assertNotNull(new StockMovement(1L, -1, "gerekçe"));
    }
}
