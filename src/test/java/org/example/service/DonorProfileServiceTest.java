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
class DonorProfileServiceTest {

    @Mock DonorProfileRepository profiles;
    @Mock UserRepository users;
    @Mock User user;
    @InjectMocks DonorProfileService service;

    private final DonorProfileRequest request = new DonorProfileRequest(
            "Ada", null, LocalDate.of(2000, 1, 1), BloodGroup.A_POS, 60, "Elazığ", true);

    @BeforeEach
    void setUp() {
        when(users.findByEmail("a@test.com")).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(10L);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("Profil yoksa oluşturulur, varsa güncellenir")
    void save_whenProfilVarYaDaYok_kaydedilir(boolean exists) {
        DonorProfile existing = new DonorProfile(10L);
        when(profiles.findByUserId(10L)).thenReturn(exists ? Optional.of(existing) : Optional.empty());
        when(profiles.save(any())).thenAnswer(i -> i.getArgument(0));

        DonorProfile saved = service.save("a@test.com", request);

        assertEquals(exists, saved == existing);
        assertEquals("Ada", saved.getFullName());
        assertEquals(10L, saved.getUserId());
    }

    @Test
    @DisplayName("Kayıtlı profil döner")
    void get_whenProfilVar_profilDoner() {
        DonorProfile profile = new DonorProfile(10L);
        when(profiles.findByUserId(10L)).thenReturn(Optional.of(profile));

        assertSame(profile, service.get("a@test.com"));
    }

    @Test
    @DisplayName("Profil yoksa anlaşılır hata")
    void get_whenProfilYok_hataFirlatir() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.get("a@test.com"));
        assertEquals("Profil henüz oluşturulmamış", e.getMessage());
    }
}
