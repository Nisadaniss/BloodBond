package org.example.service;

import org.example.dto.CampaignRequest;
import org.example.entity.*;
import org.example.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CampaignServiceTest {
    @Mock CampaignRepository campaigns;
    @Mock UserRepository users;
    @Mock HospitalRepository hospitals;
    @Mock DonorProfileService profiles;
    @Mock DonorProfile donor;
    @Mock User user;
    @Mock Hospital hospital;
    @InjectMocks CampaignService service;

    private void donorExists() {
        when(profiles.get("d@test.com")).thenReturn(donor);
        when(donor.getId()).thenReturn(5L);
    }

    private void campaign(int capacity) {
        when(campaigns.findLockedById(1L)).thenReturn(Optional.of(
                new Campaign(1L, "K", LocalDate.now().plusDays(1), capacity)));
    }

    @Test
    void kampanyaKaydedilir() {
        when(users.findByEmail("h@test.com")).thenReturn(Optional.of(user));
        when(hospitals.findByUserId(any())).thenReturn(Optional.of(hospital));

        service.create("h@test.com",
                new CampaignRequest("K", LocalDate.now().plusDays(1), 10));

        verify(campaigns).save(any());
    }

    @Test
    void kampanyalarListelenir() {
        service.list();

        verify(campaigns).findAll();
    }

    @ParameterizedTest
    @CsvSource({"0, true", "1, true", "2, false", "3, false"})
    void kontenjanSiniri(long current, boolean accepted) {
        donorExists();
        campaign(2);
        when(campaigns.participantCount(1L)).thenReturn(current);

        if (accepted) {
            service.join("d@test.com", 1L);
        } else {
            assertThrows(IllegalArgumentException.class,
                    () -> service.join("d@test.com", 1L));
        }
        verify(campaigns, times(accepted ? 1 : 0)).join(1L, 5L);
    }

    @Test
    void ayniKampanyayaIkinciKezKatilamaz() {
        donorExists();
        campaign(2);
        when(campaigns.joined(1L, 5L)).thenReturn(1L);

        assertThrows(IllegalArgumentException.class,
                () -> service.join("d@test.com", 1L));
        verify(campaigns, never()).join(any(), any());
    }

    @Test
    void olmayanKampanyayaKatilamaz() {
        donorExists();

        assertThrows(IllegalArgumentException.class,
                () -> service.join("d@test.com", 1L));
    }

    @ParameterizedTest
    @CsvSource({"1, true", "0, false"})
    void ayrilmaYalnizcaKatilanIcin(int deleted, boolean accepted) {
        donorExists();
        when(campaigns.leave(1L, 5L)).thenReturn(deleted);

        if (accepted) {
            assertDoesNotThrow(() -> service.leave("d@test.com", 1L));
        } else {
            assertThrows(IllegalArgumentException.class,
                    () -> service.leave("d@test.com", 1L));
        }
    }
}