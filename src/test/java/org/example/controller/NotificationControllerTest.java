package org.example.controller;

import org.example.service.NotificationService;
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
class NotificationControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock NotificationService service;
    @Mock Authentication auth;
    @InjectMocks NotificationController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Bildirimler listelenir")
    void list_whenCagrilir_listeDoner() {
        List<Notification> expected = List.of(mock(Notification.class));
        when(service.list(EMAIL)).thenReturn(expected);

        assertSame(expected, controller.list(auth));
    }

    @Test
    @DisplayName("Okundu işaretlenir")
    void read_whenCagrilir_bildirimDoner() {
        Notification expected = mock(Notification.class);
        when(service.markRead(EMAIL, 1L)).thenReturn(expected);

        assertSame(expected, controller.read(auth, 1L));
    }
}
