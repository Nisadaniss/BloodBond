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
class UserServiceTest {

    @Mock UserRepository repository;
    @Mock org.springframework.security.crypto.password.PasswordEncoder encoder;
    @InjectMocks UserService service;

    private void assertError(String message, org.junit.jupiter.api.function.Executable action) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, action).getMessage());
    }

    @Test
    @DisplayName("Bağışçı şifresi özetlenerek kaydedilir")
    void register_whenBagisci_sifreOzetlenirVeKaydedilir() {
        when(encoder.encode("Sifre123!")).thenReturn("ozet");
        when(repository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        service.register("a@test.com", "Sifre123!", Role.DONOR);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());
        assertEquals("ozet", captor.getValue().getPasswordHash());
        assertEquals("a@test.com", captor.getValue().getEmail());
    }

    @ParameterizedTest
    @EnumSource(value = Role.class, names = "DONOR", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Hastane ve personel dışarıdan kayıt olamaz")
    void register_whenBagisciDegil_hataFirlatir(Role role) {
        assertError("Yalnızca bağışçı kaydı yapılabilir",
                () -> service.register("a@test.com", "Sifre123!", role));
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Aynı e-posta ikinci kez kaydedilmez")
    void register_whenEpostaKayitli_hataFirlatir() {
        when(repository.existsByEmail("a@test.com")).thenReturn(true);

        assertError("Bu e-posta zaten kayıtlı",
                () -> service.register("a@test.com", "Sifre123!", Role.DONOR));
        verify(repository, never()).save(any());
    }
}
