package org.example.controller;

import org.example.service.StaffService;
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
class StaffControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock StaffService service;
    @Mock Authentication auth;
    @InjectMocks StaffController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Personel eklenir")
    void create_whenCagrilir_personelDoner() {
        HospitalStaff expected = mock(HospitalStaff.class);
        when(service.create(eq(EMAIL), any())).thenReturn(expected);

        assertSame(expected, controller.create(auth, new StaffRequest("p@test.com", "123456789", true, false, false)));
    }

    @Test
    @DisplayName("Personel listelenir")
    void list_whenCagrilir_listeDoner() {
        List<HospitalStaff> expected = List.of(mock(HospitalStaff.class));
        when(service.list(EMAIL)).thenReturn(expected);

        assertSame(expected, controller.list(auth));
    }

    @Test
    @DisplayName("Yetkiler güncellenir")
    void update_whenCagrilir_personelDoner() {
        HospitalStaff expected = mock(HospitalStaff.class);
        when(service.update(EMAIL, 1L, true, false, true)).thenReturn(expected);

        assertSame(expected, controller.update(auth, 1L, true, false, true));
    }
}
