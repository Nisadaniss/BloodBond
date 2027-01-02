package org.example.controller;

import org.example.service.CampaignService;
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
class CampaignControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock CampaignService service;
    @Mock Authentication auth;
    @InjectMocks CampaignController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Kampanya oluşturulur")
    void create_whenCagrilir_kampanyaDoner() {
        Campaign expected = mock(Campaign.class);
        when(service.create(eq(EMAIL), any())).thenReturn(expected);

        assertSame(expected, controller.create(auth, new CampaignRequest("K", null, 1)));
    }

    @Test
    @DisplayName("Kampanyalar listelenir")
    void list_whenCagrilir_listeDoner() {
        List<Campaign> expected = List.of(mock(Campaign.class));
        when(service.list()).thenReturn(expected);

        assertSame(expected, controller.list());
    }

    @Test
    @DisplayName("Katılım")
    void join_whenCagrilir_mesajDoner() {
        assertEquals("Kampanyaya katıldın", controller.join(auth, 1L));
        verify(service).join(EMAIL, 1L);
    }

    @Test
    @DisplayName("Ayrılma")
    void leave_whenCagrilir_mesajDoner() {
        assertEquals("Kampanyadan ayrıldın", controller.leave(auth, 1L));
        verify(service).leave(EMAIL, 1L);
    }
}
