package org.example.entity;

import org.example.enums.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** EntityTest'in okumadığı alanlar. Kimlikler kaydedilmeden önce boştur. */
@Tag("unit")
class EntityGetterTest {
    private final LocalDate day = LocalDate.of(2027, 1, 2);

    @Test
    @DisplayName("Bağış, talep ve stok alanları")
    void getters_whenBagisTalepStok_degerlerDoner() {
        LocalDateTime time = day.atTime(9, 0);
        BloodDonation donation = new BloodDonation(1L, 2L, BloodComponent.PLASMA, time);
        BloodRequest request = new BloodRequest(2L, BloodGroup.B_NEG, BloodComponent.PLATELET, 3);
        BloodStock stock = new BloodStock(2L, BloodGroup.O_POS, BloodComponent.PLASMA, day);
        stock.addOne();

        assertNull(donation.getId());
        assertEquals(1L, donation.getDonorId());
        assertEquals(2L, donation.getHospitalId());
        assertEquals(BloodComponent.PLASMA, donation.getComponent());
        assertEquals(time, donation.getAppointmentAt());
        assertNull(donation.getRejectReason());
        assertNull(request.getId());
        assertEquals(2L, request.getHospitalId());
        assertEquals(BloodGroup.B_NEG, request.getBloodGroup());
        assertEquals(BloodComponent.PLATELET, request.getComponent());
        assertEquals(3, request.getUnits());
        assertNull(stock.getId());
        assertEquals(2L, stock.getHospitalId());
        assertEquals(BloodGroup.O_POS, stock.getBloodGroup());
        assertEquals(BloodComponent.PLASMA, stock.getComponent());
        assertEquals(1, stock.getUnits());
        assertEquals(day, stock.getExpiresOn());
    }

    @Test
    @DisplayName("Transfer, eşleşme, kampanya ve profil alanları")
    void getters_whenDigerKayitlar_degerlerDoner() {
        BloodTransfer transfer = new BloodTransfer(1L, 2L, BloodGroup.A_POS, BloodComponent.PLASMA, 4);
        BrotherhoodMatch match = new BrotherhoodMatch(5L, 3L);
        Campaign campaign = new Campaign(2L, "K", day, 10);
        DonorProfile donor = new DonorProfile(8L);

        assertNull(transfer.getId());
        assertEquals(1L, transfer.getFromHospitalId());
        assertEquals(2L, transfer.getToHospitalId());
        assertEquals(BloodGroup.A_POS, transfer.getBloodGroup());
        assertEquals(BloodComponent.PLASMA, transfer.getComponent());
        assertEquals(4, transfer.getUnits());
        assertNull(match.getId());
        assertEquals(3L, match.getDonor1Id());
        assertEquals(5L, match.getDonor2Id());
        assertNull(campaign.getId());
        assertEquals(2L, campaign.getHospitalId());
        assertEquals("K", campaign.getTitle());
        assertEquals(day, campaign.getEventDate());
        assertEquals(10, campaign.getCapacity());
        assertNull(donor.getId());
        assertEquals(8L, donor.getUserId());
        assertNull(donor.getLastBrotherAlertAt());
    }

    @Test
    @DisplayName("Kullanıcı, hastane, personel ve bildirim alanları")
    void getters_whenKullaniciKayitlari_degerlerDoner() {
        User user = new User("a@test.com", "ozet", Role.STAFF);
        Hospital hospital = new Hospital();
        HospitalStaff staff = new HospitalStaff(1L, 2L);
        Notification notification = new Notification(1L, "m");
        EmergencyRequest emergency = new EmergencyRequest(1L, "acil");
        StockMovement movement = new StockMovement(1L, 1, "giriş");

        assertNull(user.getId());
        assertEquals("a@test.com", user.getEmail());
        assertEquals("ozet", user.getPasswordHash());
        assertEquals(Role.STAFF, user.getRole());
        assertNull(hospital.getId());
        assertNull(hospital.getUserId());
        assertNull(hospital.getName());
        assertNull(hospital.getCity());
        assertNull(staff.getId());
        assertEquals(2L, staff.getHospitalId());
        assertNull(notification.getId());
        assertEquals(1L, notification.getUserId());
        assertEquals("m", notification.getMessage());
        assertNull(emergency.getId());
        assertNotNull(movement);
    }

    @Test
    @DisplayName("JPA'nın kullandığı parametresiz yapıcılar nesne oluşturur")
    void constructor_whenParametresiz_nesneOlusur() {
        assertNotNull(new User());
        assertNotNull(new BloodDonation());
        assertNotNull(new BloodRequest());
        assertNotNull(new BloodStock());
        assertNotNull(new BloodTransfer());
        assertNotNull(new BrotherhoodMatch());
        assertNotNull(new Campaign());
        assertNotNull(new DonorProfile());
        assertNotNull(new EmergencyRequest());
        assertNotNull(new HospitalStaff());
        assertNotNull(new Notification());
        assertNotNull(new StockMovement());
    }
}
