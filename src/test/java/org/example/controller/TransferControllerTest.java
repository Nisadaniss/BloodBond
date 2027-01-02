package org.example.controller;

import org.example.service.TransferService;
import org.example.enums.*;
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
class TransferControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock TransferService service;
    @Mock Authentication auth;
    @InjectMocks TransferController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Transfer istenir")
    void create_whenCagrilir_transferDoner() {
        BloodTransfer expected = mock(BloodTransfer.class);
        when(service.create(EMAIL, 2L, BloodGroup.A_POS, BloodComponent.PLASMA, 1)).thenReturn(expected);

        assertSame(expected, controller.create(auth, 2L, BloodGroup.A_POS, BloodComponent.PLASMA, 1));
    }

    @Test
    @DisplayName("Transferler listelenir")
    void list_whenCagrilir_listeDoner() {
        List<BloodTransfer> expected = List.of(mock(BloodTransfer.class));
        when(service.list(EMAIL)).thenReturn(expected);

        assertSame(expected, controller.list(auth));
    }

    @Test
    @DisplayName("Onay")
    void approve_whenCagrilir_transferDoner() {
        BloodTransfer expected = mock(BloodTransfer.class);
        when(service.approve(EMAIL, 1L)).thenReturn(expected);

        assertSame(expected, controller.approve(auth, 1L));
    }

    @Test
    @DisplayName("Ret")
    void reject_whenCagrilir_transferDoner() {
        BloodTransfer expected = mock(BloodTransfer.class);
        when(service.reject(EMAIL, 1L)).thenReturn(expected);

        assertSame(expected, controller.reject(auth, 1L));
    }
}
