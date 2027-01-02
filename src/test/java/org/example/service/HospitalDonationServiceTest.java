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
class HospitalDonationServiceTest {

    @Mock UserRepository users;
    @Mock HospitalRepository hospitals;
    @Mock User user;
    @Mock Hospital hospital;

    @Mock BloodDonationRepository donations;
    @Mock DonorProfileRepository donors;
    @Mock BloodStockRepository stocks;
    @Mock StockMovementRepository movements;
    @Mock BrotherhoodService brotherhood;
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

    private void assertError(String message, org.junit.jupiter.api.function.Executable action) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, action).getMessage());
    }

    private BloodDonation donation(Long hospitalId, BloodComponent component, LocalDateTime time) {
        BloodDonation d = new BloodDonation(5L, hospitalId, component, time);
        when(donations.findLockedById(1L)).thenReturn(Optional.of(d));
        return d;
    }

    private BloodDonation donation(Long hospitalId, BloodComponent component) {
        return donation(hospitalId, component, LocalDate.now().atStartOfDay());
    }

    private BloodStock lockedStock(long hospitalId, int units) {
        BloodStock s = new BloodStock(hospitalId, BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, LocalDate.now().plusDays(10));
        s.add(units);
        when(stocks.findLockedById(3L)).thenReturn(Optional.of(s));
        return s;
    }

    @ParameterizedTest
    @CsvSource({"ERYTHROCYTE, 35", "PLATELET, 5", "PLASMA, 365"})
    @DisplayName("Onayda stok raf ömrüyle artar")
    void approve_whenUygun_stokRafOmruyleArtar(BloodComponent component, int days) {
        BloodDonation d = donation(1L, component);

        service.approve("h@test.com", 1L, BloodGroup.A_POS);

        assertEquals(DonationStatus.APPROVED, d.getStatus());
        verify(stocks).save(argThat(s -> s.getUnits() == 1
                && s.getExpiresOn().equals(LocalDate.now().plusDays(days))));
        verify(movements).save(any());
        verify(brotherhood).matchFor(donor);
    }

    @Test
    @DisplayName("Aynı gün ve türde stok varsa üzerine eklenir")
    void approve_whenStokVar_uzerineEklenir() {
        donation(1L, BloodComponent.ERYTHROCYTE);
        BloodStock stock = new BloodStock(1L, BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, LocalDate.now().plusDays(35));
        stock.add(2);
        when(stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOn(any(), any(), any(), any()))
                .thenReturn(Optional.of(stock));

        service.approve("h@test.com", 1L, BloodGroup.A_POS);

        assertEquals(3, stock.getUnits());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 30})
    @DisplayName("Randevu gününden önce onaylanamaz")
    void approve_whenRandevuGunuGelmedi_hataFirlatir(int daysLater) {
        BloodDonation d = donation(1L, BloodComponent.ERYTHROCYTE,
                LocalDate.now().plusDays(daysLater).atStartOfDay());

        assertError("Bağış randevu gününden önce onaylanamaz",
                () -> service.approve("h@test.com", 1L, BloodGroup.A_POS));
        assertEquals(DonationStatus.PENDING, d.getStatus());
        verify(stocks, never()).save(any());
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    @DisplayName("Randevu günü ve sonrasında onaylanır")
    void approve_whenRandevuGunuGeldi_onaylanir(int daysAgo) {
        BloodDonation d = donation(1L, BloodComponent.ERYTHROCYTE,
                LocalDate.now().minusDays(daysAgo).atTime(23, 59));

        service.approve("h@test.com", 1L, BloodGroup.A_POS);

        assertEquals(DonationStatus.APPROVED, d.getStatus());
    }

    @ParameterizedTest
    @EnumSource(value = BloodGroup.class, names = "A_POS", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("Kan grubu uyuşmazsa stok oluşmaz")
    void approve_whenKanGrubuUyusmuyor_hataFirlatir(BloodGroup tested) {
        donation(1L, BloodComponent.ERYTHROCYTE);

        assertError("Test edilen kan grubu profille uyuşmuyor",
                () -> service.approve("h@test.com", 1L, tested));
        verify(stocks, never()).save(any());
    }

    @ParameterizedTest
    @EnumSource(value = DonationStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    @DisplayName("İşlenmiş randevu tekrar onaylanamaz")
    void approve_whenIslenmis_hataFirlatir(DonationStatus status) {
        BloodDonation d = donation(1L, BloodComponent.ERYTHROCYTE);
        if (status == DonationStatus.APPROVED) d.approve();
        if (status == DonationStatus.REJECTED) d.reject("neden");
        if (status == DonationStatus.CANCELLED) d.cancel();

        assertError("Bu randevu zaten işlenmiş",
                () -> service.approve("h@test.com", 1L, BloodGroup.A_POS));
        verify(stocks, never()).save(any());
    }

    @Test
    @DisplayName("Başka hastanenin randevusu bulunamaz")
    void approve_whenBaskaHastane_hataFirlatir() {
        donation(2L, BloodComponent.ERYTHROCYTE);

        assertError("Randevu bulunamadı",
                () -> service.approve("h@test.com", 1L, BloodGroup.A_POS));
        verify(stocks, never()).save(any());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    @DisplayName("Gerekçesiz ret yapılamaz")
    void reject_whenGerekceBos_hataFirlatir(String reason) {
        assertError("Ret gerekçesi zorunlu", () -> service.reject("h@test.com", 1L, reason));
        verifyNoInteractions(donations);
    }

    @Test
    @DisplayName("Ret, randevu gününden önce de yapılabilir")
    void reject_whenGerekceVar_reddedilir() {
        BloodDonation d = donation(1L, BloodComponent.ERYTHROCYTE,
                LocalDate.now().plusDays(5).atStartOfDay());

        service.reject("h@test.com", 1L, "Düşük hemoglobin");

        assertEquals(DonationStatus.REJECTED, d.getStatus());
        assertEquals("Düşük hemoglobin", d.getRejectReason());
        verify(stocks, never()).save(any());
    }

    @Test
    @DisplayName("Hastane kendi stoğunu görür")
    void stock_whenHastane_kendiStogu() {
        service.stock("h@test.com");
        verify(stocks).findByHospitalId(1L);
    }

    @ParameterizedTest
    @CsvSource({"1, 4", "5, 0"})
    @DisplayName("Elle stok çıkışı düşer ve hareket yazılır")
    void removeStock_whenYeterli_dusulurVeHareketYazilir(int units, int left) {
        BloodStock s = lockedStock(1L, 5);

        service.removeStock("h@test.com", 3L, units, "  İmha  ");

        assertEquals(left, s.getUnits());
        ArgumentCaptor<StockMovement> captor = ArgumentCaptor.forClass(StockMovement.class);
        verify(movements).save(captor.capture());
        assertEquals("İmha", org.springframework.test.util.ReflectionTestUtils
                .getField(captor.getValue(), "reason"));
        assertEquals(-units, org.springframework.test.util.ReflectionTestUtils
                .getField(captor.getValue(), "quantity"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    @DisplayName("Gerekçesiz stok çıkışı olmaz")
    void removeStock_whenGerekceBos_hataFirlatir(String reason) {
        assertError("Çıkış gerekçesi zorunlu",
                () -> service.removeStock("h@test.com", 3L, 1, reason));
        verifyNoInteractions(stocks, movements);
    }

    @Test
    @DisplayName("Çok uzun gerekçe reddedilir")
    void removeStock_whenGerekceUzun_hataFirlatir() {
        assertError("Gerekçe en fazla 255 karakter olabilir",
                () -> service.removeStock("h@test.com", 3L, 1, "x".repeat(256)));
        verifyNoInteractions(stocks, movements);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    @DisplayName("Miktar pozitif olmalı")
    void removeStock_whenMiktarGecersiz_hataFirlatir(int units) {
        assertError("Miktar sıfırdan büyük olmalı",
                () -> service.removeStock("h@test.com", 3L, units, "İmha"));
        verifyNoInteractions(stocks, movements);
    }

    @Test
    @DisplayName("Mevcuttan fazla çıkış yapılamaz")
    void removeStock_whenStokYetersiz_hataFirlatir() {
        BloodStock s = lockedStock(1L, 2);

        assertError("Stok yetersiz", () -> service.removeStock("h@test.com", 3L, 3, "İmha"));
        assertEquals(2, s.getUnits());
        verifyNoInteractions(movements);
    }

    @Test
    @DisplayName("Başka hastanenin stoğundan çıkış yapılamaz")
    void removeStock_whenBaskaHastane_hataFirlatir() {
        BloodStock s = lockedStock(2L, 2);

        assertError("Stok bulunamadı", () -> service.removeStock("h@test.com", 3L, 1, "İmha"));
        assertEquals(2, s.getUnits());
        verifyNoInteractions(movements);
    }

    @org.junit.jupiter.api.Test
    @org.junit.jupiter.api.DisplayName("255 karakteri aşan ret gerekçesi kabul edilmez")
    void reject_whenGerekceCokUzun_hataFirlatir() {
        IllegalArgumentException e = org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> service.reject("h@test.com", 1L, "a".repeat(256)));

        org.junit.jupiter.api.Assertions.assertEquals("Gerekçe en fazla 255 karakter olabilir",
                e.getMessage());
    }
}
