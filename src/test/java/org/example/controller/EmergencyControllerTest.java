package org.example.controller;

import org.example.service.EmergencyResponseService;
import org.example.repository.EmergencyRequestRepository.ResponseView;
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
class EmergencyControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock EmergencyResponseService service;
    @Mock Authentication auth;
    @InjectMocks EmergencyController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Yanıt kaydedilir")
    void respond_whenCagrilir_mesajDoner() {
        assertEquals("Yanıt kaydedildi", controller.respond(auth, 3L, true));
        verify(service).respond(EMAIL, 3L, true);
    }

    @Test
    @DisplayName("Yanıtlar listelenir")
    void list_whenCagrilir_listeDoner() {
        List<ResponseView> expected = List.of(mock(ResponseView.class));
        when(service.list(EMAIL, 3L)).thenReturn(expected);

        assertSame(expected, controller.list(auth, 3L));
    }
}
