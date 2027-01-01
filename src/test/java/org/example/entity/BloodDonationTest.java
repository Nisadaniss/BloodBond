package org.example.entity;

import org.example.enums.DonationStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BloodDonationTest {
    private final BloodDonation d = new BloodDonation(1L, 1L, null, null);

    @Test
    void yeniRandevuBekler() {
        assertEquals(DonationStatus.PENDING, d.getStatus());
    }

    @Test
    void onaylanir() {
        d.approve();
        assertEquals(DonationStatus.APPROVED, d.getStatus());
    }

    @Test
    void gerekceyleReddedilir() {
        d.reject("neden");
        assertEquals(DonationStatus.REJECTED, d.getStatus());
        assertEquals("neden", d.getRejectReason());
    }

    @Test
    void iptalEdilir() {
        d.cancel();
        assertEquals(DonationStatus.CANCELLED, d.getStatus());
    }
}