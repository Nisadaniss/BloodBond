package org.example.controller;

import org.example.service.UserService;
import org.example.entity.User;
import org.example.dto.RegisterRequest;
import org.example.enums.Role;
import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@Tag("mockito")
@ExtendWith(MockitoExtension.class)
class UserControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock UserService service;
    @Mock Authentication auth;
    @InjectMocks UserController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Kayıt mesajında id bulunur")
    void register_whenGecerli_idMesaji() {
        User user = mock(User.class);
        when(user.getId()).thenReturn(7L);
        when(service.register(EMAIL, "123456789", Role.DONOR)).thenReturn(user);

        assertEquals("Kayıt oluşturuldu, id: 7",
                controller.register(new RegisterRequest(EMAIL, "123456789", Role.DONOR)));
    }

    @Test
    @DisplayName("Kimlik ve yetki döner")
    void me_whenGirisli_epostaVeYetki() {
        doReturn(List.of(new SimpleGrantedAuthority("ROLE_DONOR"))).when(auth).getAuthorities();

        assertEquals("a@test.com [ROLE_DONOR]", controller.me(auth));
    }
}
