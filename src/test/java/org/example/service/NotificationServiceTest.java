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
class NotificationServiceTest {

    @Mock NotificationRepository notifications;
    @Mock UserRepository users;
    @Mock DonorProfileRepository donors;
    @Mock BloodDonationRepository donations;
    @Mock EligibilityService eligibility;
    @Mock User user;
    @InjectMocks NotificationService service;

    private DonorProfile donor(BloodGroup group, String city) {
        DonorProfile d = new DonorProfile(5L);
        d.update(new DonorProfileRequest("A", null, LocalDate.of(2000, 1, 1), group, 60, city, false));
        return d;
    }

    private void currentUser() {
        when(users.findByEmail("a@test.com")).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(10L);
    }

    @Test
    @DisplayName("Yalnızca aynı grup ve şehirdeki uygun bağışçıya bildirim gider")
    void notifyDonors_whenKarisikListe_yalnizcaUygunlaraGider() {
        Hospital hospital = mock(Hospital.class);
        when(hospital.getCity()).thenReturn("Elazığ");
        when(hospital.getName()).thenReturn("Fırat");
        when(donors.findAll()).thenReturn(List.of(donor(BloodGroup.A_POS, "Elazığ"),
                donor(BloodGroup.B_POS, "Elazığ"), donor(BloodGroup.A_POS, "Malatya")));

        service.notifyDonors(new BloodRequest(1L, BloodGroup.A_POS, BloodComponent.PLASMA, 1), hospital);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notifications, times(1)).save(captor.capture());
        assertEquals("Acil kan ihtiyacı: Fırat", captor.getValue().getMessage());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Uygunluk kontrolünün sonucu döner")
    void isEligible_whenKontrolSonucu_ayniDoner(boolean passes) {
        if (!passes) {
            doThrow(new IllegalArgumentException("x")).when(eligibility).check(any(), any(), any());
        }
        assertEquals(passes, service.isEligible(donor(BloodGroup.A_POS, "Elazığ")));
    }

    @Test
    @DisplayName("Son bağış tarihi kontrole verilir")
    void isEligible_whenGecmisBagisVar_tarihKontroleGider() {
        LocalDateTime last = LocalDateTime.of(2026, 5, 1, 10, 0);
        when(donations.findFirstByDonorIdAndStatusOrderByAppointmentAtDesc(any(), eq(DonationStatus.APPROVED)))
                .thenReturn(Optional.of(new BloodDonation(1L, 1L, null, last)));

        service.isEligible(donor(BloodGroup.A_POS, "Elazığ"));

        verify(eligibility).check(any(), eq(last.toLocalDate()), eq(LocalDate.now()));
    }

    @Test
    @DisplayName("Kullanıcı kendi bildirimlerini listeler")
    void list_whenKullanici_kendiBildirimleri() {
        currentUser();
        service.list("a@test.com");
        verify(notifications).findByUserId(10L);
    }

    @Test
    @DisplayName("Kendi bildirimi okundu olur")
    void markRead_whenKendiBildirimi_okunduOlur() {
        currentUser();
        when(notifications.findById(1L)).thenReturn(Optional.of(new Notification(10L, "m")));

        assertTrue(service.markRead("a@test.com", 1L).isRead());
    }

    @Test
    @DisplayName("Başkasının bildirimi bulunamaz")
    void markRead_whenBaskasinin_hataFirlatir() {
        currentUser();
        Notification other = new Notification(11L, "m");
        when(notifications.findById(1L)).thenReturn(Optional.of(other));

        assertThrows(IllegalArgumentException.class, () -> service.markRead("a@test.com", 1L));
        assertFalse(other.isRead());
    }
}
