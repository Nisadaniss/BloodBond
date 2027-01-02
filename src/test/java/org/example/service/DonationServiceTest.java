package org.example.service;

import org.example.dto.*;
import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Tag("mockito")
@ExtendWith(MockitoExtension.class)
class DonationServiceTest {

    @Mock BloodDonationRepository donations;
    @Mock HospitalRepository hospitals;
    @Mock DonorProfileService profiles;
    @Mock EligibilityService eligibility;
    @Mock DonorProfile donor;
    @Mock DonorProfileRepository donors;
    @InjectMocks DonationService service;

    private final LocalDateTime time = LocalDateTime.of(2027, 2, 1, 10, 0);
    private final AppointmentRequest request =
            new AppointmentRequest(1L, BloodComponent.ERYTHROCYTE, time, true);

    @BeforeEach
    void setUp() {
        when(profiles.get("a@test.com")).thenReturn(donor);
        lenient().when(donor.getId()).thenReturn(1L);
        lenient().when(hospitals.existsById(1L)).thenReturn(true);
    }

    private void assertError(String message, org.junit.jupiter.api.function.Executable action) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, action).getMessage());
    }

    private BloodDonation existing(Long donorId) {
        BloodDonation d = new BloodDonation(donorId, 1L, BloodComponent.ERYTHROCYTE, time);
        when(donations.findById(9L)).thenReturn(Optional.of(d));
        return d;
    }

    @Test
    @DisplayName("Uygun randevu beklemede kaydedilir")
    void create_whenUygun_beklemedeKaydedilir() {
        when(donations.save(any())).thenAnswer(i -> i.getArgument(0));

        BloodDonation result = service.create("a@test.com", request);

        assertEquals(DonationStatus.PENDING, result.getStatus());
        verify(eligibility).check(donor, null, time.toLocalDate());
        verify(hospitals).findLockedById(1L);
        verify(donors).findLockedById(1L);
    }

    @Test
    @DisplayName("Son onaylı bağışın tarihi uygunluk kontrolüne gider")
    void create_whenGecmisBagisVar_tarihiKontroleGider() {
        when(donations.findFirstByDonorIdAndStatusOrderByAppointmentAtDesc(1L, DonationStatus.APPROVED))
                .thenReturn(Optional.of(new BloodDonation(1L, 1L, null, time.minusDays(100))));

        service.create("a@test.com", request);

        verify(eligibility).check(donor, time.minusDays(100).toLocalDate(), time.toLocalDate());
    }

    @Test
    @DisplayName("Uygun değilse kayıt yapılmaz")
    void create_whenUygunDegil_kaydedilmez() {
        doThrow(new IllegalArgumentException("Kilo en az 50 olmalı"))
                .when(eligibility).check(any(), any(), any());

        assertError("Kilo en az 50 olmalı", () -> service.create("a@test.com", request));
        verify(donations, never()).save(any());
    }

    @Test
    @DisplayName("Olmayan hastaneye randevu alınamaz")
    void create_whenHastaneYok_hataFirlatir() {
        when(hospitals.existsById(1L)).thenReturn(false);

        assertError("Hastane bulunamadı", () -> service.create("a@test.com", request));
        verify(donations, never()).save(any());
    }

    @Test
    @DisplayName("Bekleyen randevu varken yenisi alınamaz")
    void create_whenBekleyenVar_hataFirlatir() {
        when(donations.existsByDonorIdAndStatus(1L, DonationStatus.PENDING)).thenReturn(true);

        assertError("Bekleyen bir randevun var", () -> service.create("a@test.com", request));
        verify(donations, never()).save(any());
    }

    @Test
    @DisplayName("Dolu saate randevu alınamaz")
    void create_whenSaatDolu_hataFirlatir() {
        when(donations.existsByHospitalIdAndAppointmentAtAndStatusNotIn(eq(1L), eq(time), any()))
                .thenReturn(true);

        assertError("Bu saat dolu", () -> service.create("a@test.com", request));
        verify(donations, never()).save(any());
    }

    @Test
    @DisplayName("Bağışçı kendi randevularını listeler")
    void list_whenBagisci_kendiRandevulari() {
        service.list("a@test.com");
        verify(donations).findByDonorId(1L);
    }

    @Test
    @DisplayName("Bekleyen randevu iptal edilir")
    void cancel_whenBekliyor_iptalEdilir() {
        BloodDonation d = existing(1L);

        service.cancel("a@test.com", 9L);

        assertEquals(DonationStatus.CANCELLED, d.getStatus());
        verify(donations).save(d);
    }

    @Test
    @DisplayName("Başkasının randevusu bulunamaz")
    void cancel_whenBaskasinin_hataFirlatir() {
        existing(2L);

        assertError("Randevu bulunamadı", () -> service.cancel("a@test.com", 9L));
        verify(donations, never()).save(any());
    }

    @Test
    @DisplayName("Onaylanmış randevu iptal edilemez")
    void cancel_whenOnaylanmis_hataFirlatir() {
        existing(1L).approve();

        assertError("Yalnızca bekleyen randevu iptal edilebilir",
                () -> service.cancel("a@test.com", 9L));
        verify(donations, never()).save(any());
    }
}
