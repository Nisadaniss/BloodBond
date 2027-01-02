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
class EmergencyResponseServiceTest {

    @Mock UserRepository users;
    @Mock HospitalRepository hospitals;
    @Mock User user;
    @Mock Hospital hospital;

    @Mock EmergencyRequestRepository emergencies;
    @Mock BloodRequestRepository requests;
    @Mock DonorProfileService profiles;
    @Mock NotificationService notifications;
    @Mock DonorProfile donor;
    @Mock EmergencyRequest emergency;
    @InjectMocks EmergencyResponseService service;

    private BloodRequest request;

    @BeforeEach
    void setUp() {
        lenient().when(users.findByEmail("h@test.com")).thenReturn(Optional.of(user));
        lenient().when(user.getId()).thenReturn(10L);
        lenient().when(hospitals.findByUserId(10L)).thenReturn(Optional.of(hospital));
        lenient().when(hospital.getId()).thenReturn(1L);
        request = new BloodRequest(1L, BloodGroup.A_POS, BloodComponent.PLASMA, 1);
        lenient().when(profiles.get("d@test.com")).thenReturn(donor);
        lenient().when(donor.getId()).thenReturn(5L);
        lenient().when(donor.getBloodGroup()).thenReturn(BloodGroup.A_POS);
        lenient().when(donor.getCity()).thenReturn("Elazığ");
        lenient().when(hospital.getCity()).thenReturn("elazığ");
        lenient().when(emergency.getId()).thenReturn(7L);
        lenient().when(emergencies.findByRequestId(3L)).thenReturn(Optional.of(emergency));
        lenient().when(requests.findById(3L)).thenReturn(Optional.of(request));
        lenient().when(hospitals.findById(1L)).thenReturn(Optional.of(hospital));
        lenient().when(notifications.isEligible(donor)).thenReturn(true);
    }

    private void assertError(String message, org.junit.jupiter.api.function.Executable action) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, action).getMessage());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Uygun bağışçının yanıtı kaydedilir")
    void respond_whenUygun_yanitKaydedilir(boolean canCome) {
        service.respond("d@test.com", 3L, canCome);

        verify(emergencies).addResponse(7L, 5L, canCome);
    }

    @Test
    @DisplayName("Sağlık açısından uygun olmayan 'gelemiyorum' diyebilir")
    void respond_whenUygunDegilVeGelemiyor_kaydedilir() {
        lenient().when(notifications.isEligible(donor)).thenReturn(false);

        service.respond("d@test.com", 3L, false);

        verify(emergencies).addResponse(7L, 5L, false);
    }

    @ParameterizedTest
    @CsvSource({"B_POS, Elazığ, true", "A_POS, Malatya, true", "A_POS, Elazığ, false"})
    @DisplayName("Grup, şehir veya uygunluk tutmazsa reddedilir")
    void respond_whenUygunDegil_hataFirlatir(BloodGroup group, String city, boolean eligible) {
        lenient().when(donor.getBloodGroup()).thenReturn(group);
        lenient().when(donor.getCity()).thenReturn(city);
        lenient().when(notifications.isEligible(donor)).thenReturn(eligible);

        assertError("Bu talep için uygun değilsin", () -> service.respond("d@test.com", 3L, true));
        verify(emergencies, never()).addResponse(any(), any(), anyBoolean());
    }

    @Test
    @DisplayName("Kapanmış talebe yanıt verilemez")
    void respond_whenTalepKapali_hataFirlatir() {
        request.changeStatus(RequestStatus.CANCELLED);

        assertError("Talep kapanmış", () -> service.respond("d@test.com", 3L, true));
    }

    @Test
    @DisplayName("İkinci yanıt kabul edilmez")
    void respond_whenZatenYanitladi_hataFirlatir() {
        when(emergencies.countResponse(7L, 5L)).thenReturn(1L);

        assertError("Bu talebe zaten yanıt verdin", () -> service.respond("d@test.com", 3L, true));
        verify(emergencies, never()).addResponse(any(), any(), anyBoolean());
    }

    @Test
    @DisplayName("Acil olmayan talebe yanıt verilemez")
    void respond_whenAcilTalepYok_hataFirlatir() {
        assertError("Acil talep bulunamadı", () -> service.respond("d@test.com", 99L, true));
    }

    @Test
    @DisplayName("Hastane kendi talebinin yanıtlarını görür")
    void list_whenKendiTalebi_yanitlarDoner() {
        service.list("h@test.com", 3L);

        verify(emergencies).responses(7L);
    }

    @Test
    @DisplayName("Başka hastanenin yanıtları görülemez")
    void list_whenBaskaHastane_hataFirlatir() {
        when(hospital.getId()).thenReturn(2L);

        assertError("Talep bulunamadı", () -> service.list("h@test.com", 3L));
        verify(emergencies, never()).responses(any());
    }

    @Test
    @DisplayName("Acil kaydı olmayan talepte yanıt listesi yok")
    void list_whenAcilDegil_hataFirlatir() {
        when(emergencies.findByRequestId(3L)).thenReturn(Optional.empty());

        assertError("Acil talep bulunamadı", () -> service.list("h@test.com", 3L));
    }
}
