package org.example.service;

import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HospitalDonationServiceTest {
    @Mock UserRepository users;
    @Mock HospitalRepository hospitals;
    @Mock BloodDonationRepository donations;
    @Mock DonorProfileRepository donors;
    @Mock BloodStockRepository stocks;
    @Mock StockMovementRepository movements;
    @Mock BrotherhoodService brotherhood;
    @Mock User user;
    @Mock Hospital hospital;
    @Mock DonorProfile donor;
    @InjectMocks HospitalDonationService service;

    @BeforeEach
    void setUp() {
        lenient().when(users.findByEmail("h@test.com")).thenReturn(Optional.of(user));
        lenient().when(user.getId()).thenReturn(10L);
        lenient().when(hospitals.findByUserId(10L)).thenReturn(Optional.of(hospital));
        lenient().when(hospital.getId()).thenReturn(1L);
        lenient().when(donors.findById(5L)).thenReturn(Optional.of(donor));
        lenient().when(donor.getBloodGroup()).thenReturn(BloodGroup.A_POS);
        lenient().when(stocks.save(any())).thenAnswer(i -> i.getArgument(0));
    }

    private BloodDonation donation(Long hospitalId, BloodComponent component) {
        BloodDonation d = new BloodDonation(5L, hospitalId, component, LocalDateTime.now());
        when(donations.findLockedById(1L)).thenReturn(Optional.of(d));
        return d;
    }

    @ParameterizedTest
    @CsvSource({"ERYTHROCYTE, 35", "PLATELET, 5", "PLASMA, 365"})
    void onaydaStokRafOmruyleArtar(BloodComponent component, int days) {
        BloodDonation d = donation(1L, component);

        service.approve("h@test.com", 1L, BloodGroup.A_POS);

        assertEquals(DonationStatus.APPROVED, d.getStatus());
        verify(stocks).save(argThat(s -> s.getUnits() == 1
                && s.getExpiresOn().equals(LocalDate.now().plusDays(days))));
        verify(movements).save(any());
        verify(brotherhood).matchFor(donor);
    }

    @Test
    void mevcutStokUzerineEklenir() {
        donation(1L, BloodComponent.ERYTHROCYTE);
        BloodStock stock = new BloodStock(1L, BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, LocalDate.now().plusDays(35));
        stock.add(2);
        when(stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOn(
                any(), any(), any(), any())).thenReturn(Optional.of(stock));

        service.approve("h@test.com", 1L, BloodGroup.A_POS);

        assertEquals(3, stock.getUnits());
    }

    @ParameterizedTest
    @EnumSource(value = BloodGroup.class, names = "A_POS", mode = EnumSource.Mode.EXCLUDE)
    void uyusmayanKanGrubuReddedilir(BloodGroup tested) {
        donation(1L, BloodComponent.ERYTHROCYTE);

        assertThrows(IllegalArgumentException.class,
                () -> service.approve("h@test.com", 1L, tested));
        verify(stocks, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = DonationStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    void islenmisRandevuTekrarOnaylanamaz(DonationStatus status) {
        BloodDonation d = donation(1L, BloodComponent.ERYTHROCYTE);
        if (status == DonationStatus.APPROVED) d.approve();
        if (status == DonationStatus.REJECTED) d.reject("neden");
        if (status == DonationStatus.CANCELLED) d.cancel();

        assertThrows(IllegalArgumentException.class,
                () -> service.approve("h@test.com", 1L, BloodGroup.A_POS));
        verify(stocks, never()).save(any());
    }

    @Test
    void baskaHastaneninRandevusuOnaylanamaz() {
        donation(2L, BloodComponent.ERYTHROCYTE);

        assertThrows(IllegalArgumentException.class,
                () -> service.approve("h@test.com", 1L, BloodGroup.A_POS));
        verify(stocks, never()).save(any());
    }

    @Test
    void olmayanRandevuOnaylanamaz() {
        assertThrows(IllegalArgumentException.class,
                () -> service.approve("h@test.com", 99L, BloodGroup.A_POS));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void gerekcesizRetYapilamaz(String reason) {
        assertThrows(IllegalArgumentException.class,
                () -> service.reject("h@test.com", 1L, reason));
        verifyNoInteractions(donations);
    }

    @Test
    void retDurumVeGerekceyiKaydeder() {
        BloodDonation d = donation(1L, BloodComponent.ERYTHROCYTE);

        service.reject("h@test.com", 1L, "Düşük hemoglobin");

        assertEquals(DonationStatus.REJECTED, d.getStatus());
        assertEquals("Düşük hemoglobin", d.getRejectReason());
        verify(stocks, never()).save(any());
    }
}