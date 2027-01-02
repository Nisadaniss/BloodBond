package org.example.config;

import org.example.entity.User;
import org.example.enums.Role;
import org.example.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@Tag("mockito")
@ExtendWith(MockitoExtension.class)
class DataInitializerTest {
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;

    @Test
    @DisplayName("Hastane hesapları yoksa oluşturulur")
    void seedHospital_whenHesapYok_ikiHesap() throws Exception {
        when(encoder.encode(anyString())).thenReturn("ozet");

        new DataInitializer().seedHospital(users, encoder).run();

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users, times(2)).save(saved.capture());
        saved.getAllValues().forEach(u -> assertEquals(Role.HOSPITAL, u.getRole()));
    }

    @Test
    @DisplayName("Hesaplar varsa yeniden oluşturulmaz")
    void seedHospital_whenHesapVar_kayitYok() throws Exception {
        when(users.existsByEmail(anyString())).thenReturn(true);

        new DataInitializer().seedHospital(users, encoder).run();

        verify(users, never()).save(any());
    }
}
