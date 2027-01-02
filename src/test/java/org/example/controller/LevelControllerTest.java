package org.example.controller;

import org.example.service.LevelService;
import org.example.enums.DonorLevel;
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
class LevelControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock LevelService service;
    @Mock Authentication auth;
    @InjectMocks LevelController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Seviye döner")
    void level_whenCagrilir_seviyeDoner() {
        when(service.myLevel(EMAIL)).thenReturn(DonorLevel.DUZENLI);

        assertEquals(DonorLevel.DUZENLI, controller.level(auth));
    }
}
