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
class CustomUserDetailsServiceTest {

    @Mock UserRepository users;
    @Mock HospitalStaffRepository staff;
    @InjectMocks CustomUserDetailsService service;

    private void user(Role role) {
        when(users.findByEmail("a@test.com"))
                .thenReturn(Optional.of(new User("a@test.com", "ozet", role)));
    }

    private Set<String> authorities() {
        return service.loadUserByUsername("a@test.com").getAuthorities().stream()
                .map(a -> a.getAuthority()).collect(java.util.stream.Collectors.toSet());
    }

    @Test
    @DisplayName("Bağışçı yalnızca rolünü alır")
    void loadUser_whenBagisci_yalnizcaRol() {
        user(Role.DONOR);
        assertEquals(Set.of("ROLE_DONOR"), authorities());
    }

    @Test
    @DisplayName("Hastane tüm yetkileri alır")
    void loadUser_whenHastane_tumYetkiler() {
        user(Role.HOSPITAL);
        assertEquals(Set.of("ROLE_HOSPITAL", "VERIFY", "STOCK", "TRANSFER"), authorities());
    }

    @ParameterizedTest
    @CsvSource({"true, false, false, VERIFY", "false, true, false, STOCK", "false, false, true, TRANSFER"})
    @DisplayName("Personel yalnızca verilen yetkiyi alır")
    void loadUser_whenPersonel_verilenYetki(boolean verify, boolean stock, boolean transfer, String expected) {
        user(Role.STAFF);
        HospitalStaff member = new HospitalStaff(1L, 1L);
        member.setPermissions(verify, stock, transfer);
        when(staff.findByUserId(any())).thenReturn(Optional.of(member));

        assertEquals(Set.of("ROLE_STAFF", expected), authorities());
    }

    @Test
    @DisplayName("Personel kaydı yoksa yetki verilmez")
    void loadUser_whenPersonelKaydiYok_yalnizcaRol() {
        user(Role.STAFF);
        assertEquals(Set.of("ROLE_STAFF"), authorities());
    }

    @Test
    @DisplayName("Olmayan kullanıcı reddedilir")
    void loadUser_whenKullaniciYok_hataFirlatir() {
        assertThrows(org.springframework.security.core.userdetails.UsernameNotFoundException.class,
                () -> service.loadUserByUsername("yok@test.com"));
    }
}
