package org.example.controller;

import org.example.service.DonorProfileService;
import org.example.entity.*;
import org.example.dto.*;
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
class DonorProfileControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock DonorProfileService service;
    @Mock Authentication auth;
    @InjectMocks DonorProfileController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Profil getirilir")
    void get_whenCagrilir_profilDoner() {
        DonorProfile expected = mock(DonorProfile.class);
        when(service.get(EMAIL)).thenReturn(expected);

        assertSame(expected, controller.get(auth));
    }

    @Test
    @DisplayName("Profil kaydedilir")
    void save_whenCagrilir_profilDoner() {
        DonorProfile expected = mock(DonorProfile.class);
        when(service.save(eq(EMAIL), any())).thenReturn(expected);

        assertSame(expected, controller.save(auth, new DonorProfileRequest("A", null, null, null, 70, "E", false)));
    }
}
