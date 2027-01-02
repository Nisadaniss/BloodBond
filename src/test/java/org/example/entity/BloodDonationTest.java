package org.example.entity;

import org.example.enums.BloodComponent;
import org.example.enums.DonationStatus;
import org.junit.jupiter.api.*;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class BloodDonationTest {

    private final LocalDateTime time = LocalDateTime.of(2027, 2, 1, 10, 0);
    private BloodDonation donation;

    @BeforeEach
    void setUp() {
        donation = new BloodDonation(1L, 2L, BloodComponent.PLASMA, time);
    }

    @Test
    @DisplayName("Yeni randevu bekliyor durumundadır")
    void yeniRandevu_whenOlusturuldu_bekler() {
        assertEquals(DonationStatus.PENDING, donation.getStatus());
        assertEquals(1L, donation.getDonorId());
        assertEquals(2L, donation.getHospitalId());
        assertEquals(BloodComponent.PLASMA, donation.getComponent());
        assertEquals(time, donation.getAppointmentAt());
        assertNull(donation.getId());
    }

    @Test
    @DisplayName("Onaylanan randevu APPROVED olur")
    void approve_whenCagrildi_onaylanir() {
        donation.approve();
        assertEquals(DonationStatus.APPROVED, donation.getStatus());
    }

    @Test
    @DisplayName("Ret gerekçesi saklanır")
    void reject_whenGerekceVerildi_gerekceSaklanir() {
        donation.reject("neden");
        assertEquals(DonationStatus.REJECTED, donation.getStatus());
        assertEquals("neden", donation.getRejectReason());
    }

    @Test
    @DisplayName("İptal edilen randevu CANCELLED olur")
    void cancel_whenCagrildi_iptalOlur() {
        donation.cancel();
        assertEquals(DonationStatus.CANCELLED, donation.getStatus());
    }
}
