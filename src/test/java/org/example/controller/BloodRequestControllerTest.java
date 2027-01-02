package org.example.controller;

import org.example.service.BloodRequestService;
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
class BloodRequestControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock BloodRequestService service;
    @Mock Authentication auth;
    @InjectMocks BloodRequestController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Talep oluşturma servise iletilir")
    void create_whenCagrilir_servisSonucuDoner() {
        BloodRequest expected = mock(BloodRequest.class);
        when(service.create(eq(EMAIL), any())).thenReturn(expected);

        assertSame(expected, controller.create(auth, body()));
    }

    @Test
    @DisplayName("Talepler listelenir")
    void list_whenCagrilir_listeDoner() {
        List<BloodRequest> expected = List.of(mock(BloodRequest.class));
        when(service.list(EMAIL)).thenReturn(expected);

        assertSame(expected, controller.list(auth));
    }

    @Test
    @DisplayName("Karşılama servise iletilir")
    void fulfill_whenCagrilir_servisSonucuDoner() {
        BloodRequest expected = mock(BloodRequest.class);
        when(service.fulfill(EMAIL, 1L)).thenReturn(expected);

        assertSame(expected, controller.fulfill(auth, 1L));
    }

    @Test
    @DisplayName("İptal servise iletilir")
    void cancel_whenCagrilir_servisSonucuDoner() {
        BloodRequest expected = mock(BloodRequest.class);
        when(service.cancel(EMAIL, 1L)).thenReturn(expected);

        assertSame(expected, controller.cancel(auth, 1L));
    }

    private BloodRequestCreate body() {
        return new BloodRequestCreate(null, null, 1, false, null);
    }
}
