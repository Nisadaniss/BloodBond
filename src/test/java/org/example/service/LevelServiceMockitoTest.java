package org.example.service;

import org.example.dto.*;
import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Tag("mockito")
@ExtendWith(MockitoExtension.class)
class LevelServiceMockitoTest {

    @Mock BloodDonationRepository donations;
    @Mock DonorProfileService profiles;
    @Mock DonorProfile donor;
    @InjectMocks LevelService service;

    @Test
    @DisplayName("Seviye onaylı bağış sayısından hesaplanır")
    void myLevel_whenOnayliBagisVar_seviyeDoner() {
        when(profiles.get("a@test.com")).thenReturn(donor);
        when(donor.getId()).thenReturn(1L);
        when(donations.countByDonorIdAndStatus(1L, DonationStatus.APPROVED)).thenReturn(5L);

        assertEquals(DonorLevel.DUZENLI, service.myLevel("a@test.com"));
    }
}
