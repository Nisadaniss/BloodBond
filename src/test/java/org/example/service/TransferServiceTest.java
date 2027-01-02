package org.example.service;

import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Tag("mockito")
@ExtendWith(MockitoExtension.class)
class TransferServiceTest {
    @Mock UserRepository users;
    @Mock HospitalRepository hospitals;
    @Mock BloodTransferRepository transfers;
    @Mock BloodStockRepository stocks;
    @Mock StockMovementRepository movements;
    @Mock User user;
    @Mock Hospital hospital;
    @InjectMocks TransferService service;

    @BeforeEach
    void setUp() {
        when(users.findByEmail("h@test.com")).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(10L);
        when(hospitals.findByUserId(10L)).thenReturn(Optional.of(hospital));
        when(hospital.getId()).thenReturn(1L);
    }

    private BloodTransfer transfer(long from, int units) {
        BloodTransfer t = new BloodTransfer(from, 2L, BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, units);
        when(transfers.findLockedById(1L)).thenReturn(Optional.of(t));
        return t;
    }

    private BloodStock stock(long hospitalId, int units) {
        BloodStock s = new BloodStock(hospitalId, BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, LocalDate.now().plusDays(10));
        s.add(units);
        return s;
    }

    private void source(BloodStock... list) {
        when(stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOnAfterOrderByExpiresOn(
                any(), any(), any(), any())).thenReturn(List.of(list));
    }

    @DisplayName("Geçersiz transfer talebi kaydedilmez")
    @ParameterizedTest
    @CsvSource({"1, true, 1", "2, false, 1", "2, true, 0", "2, true, -1"})
    void create_whenGecersiz_kaydedilmez(long from, boolean exists, int units) {
        lenient().when(hospitals.existsById(from)).thenReturn(exists);

        assertEquals("Geçersiz transfer talebi", assertThrows(IllegalArgumentException.class, () -> service.create("h@test.com",
                from, BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, units)).getMessage());
        verify(transfers, never()).save(any());
    }

    @DisplayName("Geçerli talep kaydedilir")
    @Test
    void create_whenGecerli_kaydedilir() {
        when(hospitals.existsById(2L)).thenReturn(true);

        service.create("h@test.com", 2L, BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, 1);

        verify(transfers).save(any());
    }

    @DisplayName("Gelen ve giden transferler listelenir")
    @Test
    void list_whenHastane_ikiYonDeListelenir() {
        service.list("h@test.com");

        verify(transfers).findByFromHospitalIdOrToHospitalId(1L, 1L);
    }

    @DisplayName("Onayda kaynak azalır, hedef artar")
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void approve_whenStokYeterli_kaynakAzalirHedefArtar(boolean targetExists) {
        BloodTransfer t = transfer(1L, 2);
        BloodStock empty = stock(1L, 0);
        BloodStock from = stock(1L, 3);
        BloodStock to = stock(2L, targetExists ? 4 : 0);
        source(empty, from);
        when(stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOn(
                any(), any(), any(), any()))
                .thenReturn(targetExists ? Optional.of(to) : Optional.empty());
        when(stocks.save(any())).thenAnswer(i -> i.getArgument(0));

        service.approve("h@test.com", 1L);

        assertEquals(1, from.getUnits());
        assertEquals(TransferStatus.APPROVED, t.getStatus());
        verify(stocks).save(argThat(s -> s.getUnits() == (targetExists ? 6 : 2)));
        verify(movements, times(2)).save(any());
    }

    @DisplayName("Yetersiz stokta kayıt değişmez")
    @Test
    void approve_whenStokYetersiz_degismez() {
        transfer(1L, 5);
        source(stock(1L, 2));

        assertEquals("Stok yetersiz", assertThrows(IllegalArgumentException.class,
                () -> service.approve("h@test.com", 1L)).getMessage());
        verify(stocks, never()).save(any());
        verifyNoInteractions(movements);
    }

    @DisplayName("Transfer reddedilir")
    @Test
    void reject_whenBekliyor_reddedilir() {
        BloodTransfer t = transfer(1L, 1);

        service.reject("h@test.com", 1L);

        assertEquals(TransferStatus.REJECTED, t.getStatus());
    }

    @DisplayName("İşlenmiş transfer değiştirilemez")
    @ParameterizedTest
    @EnumSource(value = TransferStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    void reject_whenIslenmis_hataFirlatir(TransferStatus status) {
        transfer(1L, 1).changeStatus(status);

        assertEquals("Bu transfer zaten işlenmiş", assertThrows(IllegalArgumentException.class,
                () -> service.reject("h@test.com", 1L)).getMessage());
    }

    @DisplayName("Kaynak olmayan hastane onaylayamaz")
    @Test
    void approve_whenKaynakDegil_hataFirlatir() {
        transfer(3L, 1);

        assertEquals("Transfer bulunamadı", assertThrows(IllegalArgumentException.class,
                () -> service.approve("h@test.com", 1L)).getMessage());
    }
}