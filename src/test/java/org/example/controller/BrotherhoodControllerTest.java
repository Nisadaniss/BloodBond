package org.example.controller;

import org.example.service.BrotherhoodService;
import org.example.enums.MatchStatus;
import org.example.entity.*;
import org.example.dto.*;
import java.util.List;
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
class BrotherhoodControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock BrotherhoodService service;
    @Mock Authentication auth;
    @InjectMocks BrotherhoodController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Eşleşme sayısı mesajda döner")
    void match_whenCagrilir_sayiMesaji() {
        when(service.match(EMAIL)).thenReturn(2);

        assertEquals("Yeni teklif sayısı: 2", controller.match(auth));
    }

    @Test
    @DisplayName("Bildirim sayısı mesajda döner")
    void alert_whenCagrilir_sayiMesaji() {
        when(service.alert(EMAIL)).thenReturn(1);

        assertEquals("Bildirim gönderilen kan kardeşi sayısı: 1", controller.alert(auth));
    }

    @Test
    @DisplayName("Kardeşler listelenir")
    void list_whenCagrilir_listeDoner() {
        List<BrotherView> expected = List.of();
        when(service.list(EMAIL)).thenReturn(expected);

        assertSame(expected, controller.list(auth));
    }

    @Test
    @DisplayName("Kabul servise iletilir")
    void accept_whenCagrilir_durumDoner() {
        when(service.accept(EMAIL, 1L)).thenReturn(MatchStatus.ACTIVE);

        assertEquals(MatchStatus.ACTIVE, controller.accept(auth, 1L));
    }

    @Test
    @DisplayName("Ret servise iletilir")
    void reject_whenCagrilir_durumDoner() {
        when(service.reject(EMAIL, 1L)).thenReturn(MatchStatus.REJECTED);

        assertEquals(MatchStatus.REJECTED, controller.reject(auth, 1L));
    }

    @Test
    @DisplayName("Sonlandırma servise iletilir")
    void end_whenCagrilir_durumDoner() {
        when(service.end(EMAIL, 1L)).thenReturn(MatchStatus.ENDED);

        assertEquals(MatchStatus.ENDED, controller.end(auth, 1L));
    }
}
