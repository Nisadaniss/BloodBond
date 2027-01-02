package org.example.controller;

import org.example.service.DonationService;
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
class DonationControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock DonationService service;
    @Mock Authentication auth;
    @InjectMocks DonationController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Randevu oluşturulur")
    void create_whenCagrilir_randevuDoner() {
        BloodDonation expected = mock(BloodDonation.class);
        when(service.create(eq(EMAIL), any())).thenReturn(expected);

        assertSame(expected, controller.create(auth, new AppointmentRequest(1L, null, null, true)));
    }

    @Test
    @DisplayName("Randevular listelenir")
    void list_whenCagrilir_listeDoner() {
        List<BloodDonation> expected = List.of(mock(BloodDonation.class));
        when(service.list(EMAIL)).thenReturn(expected);

        assertSame(expected, controller.list(auth));
    }

    @Test
    @DisplayName("Randevu iptali")
    void cancel_whenCagrilir_randevuDoner() {
        BloodDonation expected = mock(BloodDonation.class);
        when(service.cancel(EMAIL, 1L)).thenReturn(expected);

        assertSame(expected, controller.cancel(auth, 1L));
    }
}
