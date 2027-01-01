package org.example.service;

import org.example.dto.AppointmentRequest;
import org.example.entity.BloodDonation;
import org.example.entity.DonorProfile;
import org.example.enums.BloodComponent;
import org.example.enums.DonationStatus;
import org.example.repository.BloodDonationRepository;
import org.example.repository.HospitalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DonationServiceTest {
    @Mock BloodDonationRepository donations;
    @Mock HospitalRepository hospitals;
    @Mock DonorProfileService profiles;
    @Mock EligibilityService eligibility;
    @Mock DonorProfile donor;
    @InjectMocks DonationService service;

    private final LocalDateTime time = LocalDateTime.of(2027, 2, 1, 10, 0);
    private final AppointmentRequest request =
            new AppointmentRequest(1L, BloodComponent.ERYTHROCYTE, time, true);

    @BeforeEach
    void setUp() {
        when(profiles.get("a@test.com")).thenReturn(donor);
        when(donor.getId()).thenReturn(1L);
        when(hospitals.existsById(1L)).thenReturn(true);
    }

    @Test
    void uygunRandevuBeklemedeKaydedilir() {
        when(donations.save(any())).thenAnswer(i -> i.getArgument(0));

        BloodDonation result = service.create("a@test.com", request);

        assertEquals(DonationStatus.PENDING, result.getStatus());
    }

    @Test
    void bekleyenRandevuVarsaReddedilir() {
        when(donations.existsByDonorIdAndStatus(1L, DonationStatus.PENDING)).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.create("a@test.com", request));
        verify(donations, never()).save(any());
    }

    @Test
    void doluSaatReddedilir() {
        when(donations.existsByHospitalIdAndAppointmentAtAndStatusNotIn(
                eq(1L), eq(time), any())).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.create("a@test.com", request));
        verify(donations, never()).save(any());
    }
}