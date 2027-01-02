package org.example.controller;

import org.example.service.HospitalDonationService;
import org.example.enums.BloodGroup;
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
class HospitalControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock HospitalDonationService service;
    @Mock Authentication auth;
    @InjectMocks HospitalController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Onay")
    void approve_whenCagrilir_bagisDoner() {
        BloodDonation expected = mock(BloodDonation.class);
        when(service.approve(EMAIL, 1L, BloodGroup.A_POS)).thenReturn(expected);

        assertSame(expected, controller.approve(auth, 1L, BloodGroup.A_POS));
    }

    @Test
    @DisplayName("Ret")
    void reject_whenCagrilir_bagisDoner() {
        BloodDonation expected = mock(BloodDonation.class);
        when(service.reject(EMAIL, 1L, "x")).thenReturn(expected);

        assertSame(expected, controller.reject(auth, 1L, "x"));
    }

    @Test
    @DisplayName("Stok çıkışı")
    void removeStock_whenCagrilir_stokDoner() {
        BloodStock expected = mock(BloodStock.class);
        when(service.removeStock(EMAIL, 1L, 2, "x")).thenReturn(expected);

        assertSame(expected, controller.removeStock(auth, 1L, 2, "x"));
    }

    @Test
    @DisplayName("Stoklar listelenir")
    void stock_whenCagrilir_listeDoner() {
        List<BloodStock> expected = List.of(mock(BloodStock.class));
        when(service.stock(EMAIL)).thenReturn(expected);

        assertSame(expected, controller.stock(auth));
    }
}
