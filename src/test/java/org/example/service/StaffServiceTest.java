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
class StaffServiceTest {

    @Mock UserRepository users;
    @Mock HospitalRepository hospitals;
    @Mock User user;
    @Mock Hospital hospital;

    @Mock HospitalStaffRepository staff;
    @Mock org.springframework.security.crypto.password.PasswordEncoder encoder;
    @InjectMocks StaffService service;

    private final StaffRequest request =
            new StaffRequest("p@test.com", "Personel123!", true, false, true);

    @BeforeEach
    void setUp() {
        lenient().when(users.findByEmail("h@test.com")).thenReturn(Optional.of(user));
        lenient().when(user.getId()).thenReturn(10L);
        lenient().when(hospitals.findByUserId(10L)).thenReturn(Optional.of(hospital));
        lenient().when(hospital.getId()).thenReturn(1L);
    }

    private void assertError(String message, org.junit.jupiter.api.function.Executable action) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, action).getMessage());
    }

    private HospitalStaff member(long hospitalId) {
        HospitalStaff s = new HospitalStaff(20L, hospitalId);
        when(staff.findById(4L)).thenReturn(Optional.of(s));
        return s;
    }

    @Test
    @DisplayName("Personel hesabı ve yetkileri oluşturulur")
    void create_whenYeniEposta_personelOlusturulur() {
        when(users.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(staff.save(any())).thenAnswer(i -> i.getArgument(0));
        when(encoder.encode("Personel123!")).thenReturn("ozet");

        HospitalStaff s = service.create("h@test.com", request);

        assertTrue(s.isCanVerify());
        assertFalse(s.isCanManageStock());
        assertTrue(s.isCanTransfer());
        assertEquals(1L, s.getHospitalId());
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(users).save(captor.capture());
        assertEquals(Role.STAFF, captor.getValue().getRole());
        assertEquals("ozet", captor.getValue().getPasswordHash());
    }

    @Test
    @DisplayName("Kayıtlı e-postayla personel eklenemez")
    void create_whenEpostaKayitli_hataFirlatir() {
        when(users.existsByEmail("p@test.com")).thenReturn(true);

        assertError("Bu e-posta zaten kayıtlı", () -> service.create("h@test.com", request));
        verify(users, never()).save(any());
        verify(staff, never()).save(any());
    }

    @Test
    @DisplayName("Hastane kendi personelini listeler")
    void list_whenHastane_kendiPersoneli() {
        service.list("h@test.com");
        verify(staff).findByHospitalId(1L);
    }

    @Test
    @DisplayName("Yetkiler güncellenir")
    void update_whenKendiPersoneli_yetkilerDegisir() {
        HospitalStaff s = member(1L);

        service.update("h@test.com", 4L, false, true, false);

        assertTrue(s.isCanManageStock());
        assertFalse(s.isCanVerify());
    }

    @Test
    @DisplayName("Başka hastanenin personeli güncellenemez")
    void update_whenBaskaHastane_hataFirlatir() {
        HospitalStaff s = member(2L);

        assertError("Personel bulunamadı",
                () -> service.update("h@test.com", 4L, true, true, true));
        assertFalse(s.isCanVerify());
    }
}
