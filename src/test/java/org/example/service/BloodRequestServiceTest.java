package org.example.service;

import org.example.dto.BloodRequestCreate;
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
class BloodRequestServiceTest {

    @Mock UserRepository users;
    @Mock HospitalRepository hospitals;
    @Mock BloodRequestRepository requests;
    @Mock EmergencyRequestRepository emergencies;
    @Mock BloodStockRepository stocks;
    @Mock StockMovementRepository movements;
    @Mock NotificationService notifications;
    @Mock User user;
    @Mock Hospital hospital;
    @InjectMocks BloodRequestService service;

    @BeforeEach
    void setUp() {
        when(users.findByEmail("h@test.com")).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(10L);
        when(hospitals.findByUserId(10L)).thenReturn(Optional.of(hospital));
        lenient().when(hospital.getId()).thenReturn(1L);
    }

    private BloodRequest request(Long hospitalId, int units) {
        BloodRequest r = new BloodRequest(hospitalId, BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, units);
        when(requests.findLockedById(1L)).thenReturn(Optional.of(r));
        return r;
    }

    private BloodStock stock(int units) {
        BloodStock s = new BloodStock(1L, BloodGroup.A_POS,
                BloodComponent.ERYTHROCYTE, LocalDate.now().plusDays(10));
        s.add(units);
        return s;
    }

    private void available(BloodStock... list) {
        when(stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOnAfterOrderByExpiresOn(
                any(), any(), any(), any())).thenReturn(List.of(list));
    }

    @DisplayName("Bildirim yalnızca acil talepte gider")
    @ParameterizedTest
    @CsvSource({"true, 1", "false, 0"})
    void create_whenAcilDegilse_bildirimGitmez(boolean emergency, int calls) {
        when(requests.save(any())).thenAnswer(i -> i.getArgument(0));

        service.create("h@test.com", new BloodRequestCreate(
                BloodGroup.A_POS, BloodComponent.ERYTHROCYTE, 1, emergency, "x"));

        verify(emergencies, times(calls)).save(any());
        verify(notifications, times(calls)).notifyDonors(any(), eq(hospital));
    }

    @DisplayName("Hastane kendi taleplerini listeler")
    @Test
    void list_whenHastane_kendiTalepleri() {
        service.list("h@test.com");

        verify(requests).findByHospitalId(1L);
    }

    @DisplayName("Stok son kullanma sırasına göre düşülür")
    @Test
    void fulfill_whenStokYeterli_sirayaGoreDusulur() {
        BloodRequest r = request(1L, 3);
        BloodStock first = stock(2);
        BloodStock second = stock(5);
        available(first, second);

        service.fulfill("h@test.com", 1L);

        assertEquals(0, first.getUnits());
        assertEquals(4, second.getUnits());
        assertEquals(RequestStatus.FULFILLED, r.getStatus());
        verify(movements, times(2)).save(any());
    }

    @DisplayName("Boş stok kaydı atlanır")
    @Test
    void fulfill_whenBosStokVar_atlanir() {
        request(1L, 1);
        available(stock(0), stock(1));

        service.fulfill("h@test.com", 1L);

        verify(movements, times(1)).save(any());
    }

    @DisplayName("Yetersiz stokta hiçbir şey değişmez")
    @Test
    void fulfill_whenStokYetersiz_hicbirSeyDegismez() {
        BloodRequest r = request(1L, 3);
        BloodStock only = stock(2);
        available(only);

        assertEquals("Stok yetersiz", assertThrows(IllegalArgumentException.class,
                () -> service.fulfill("h@test.com", 1L)).getMessage());
        assertEquals(2, only.getUnits());
        assertEquals(RequestStatus.PENDING, r.getStatus());
        verifyNoInteractions(movements);
    }

    @DisplayName("Bekleyen talep iptal edilir")
    @Test
    void cancel_whenBekliyor_iptalEdilir() {
        BloodRequest r = request(1L, 1);

        service.cancel("h@test.com", 1L);

        assertEquals(RequestStatus.CANCELLED, r.getStatus());
    }

    @DisplayName("Kapanmış talep değiştirilemez")
    @ParameterizedTest
    @EnumSource(value = RequestStatus.class, names = "PENDING", mode = EnumSource.Mode.EXCLUDE)
    void cancel_whenKapanmis_hataFirlatir(RequestStatus status) {
        request(1L, 1).changeStatus(status);

        assertEquals("Bu talep zaten kapanmış", assertThrows(IllegalArgumentException.class,
                () -> service.cancel("h@test.com", 1L)).getMessage());
    }

    @DisplayName("Başka hastanenin talebi bulunamaz")
    @Test
    void cancel_whenBaskaHastane_hataFirlatir() {
        request(2L, 1);

        assertEquals("Talep bulunamadı", assertThrows(IllegalArgumentException.class,
                () -> service.cancel("h@test.com", 1L)).getMessage());
    }

    @DisplayName("Olmayan talep bulunamaz")
    @Test
    void fulfill_whenTalepYok_hataFirlatir() {
        assertEquals("Talep bulunamadı", assertThrows(IllegalArgumentException.class,
                () -> service.fulfill("h@test.com", 99L)).getMessage());
    }
}