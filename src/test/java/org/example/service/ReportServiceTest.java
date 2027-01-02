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
class ReportServiceTest {

    @Mock UserRepository users;
    @Mock HospitalRepository hospitals;
    @Mock User user;
    @Mock Hospital hospital;

    @Mock org.springframework.jdbc.core.JdbcTemplate jdbc;
    @InjectMocks ReportService service;

    private final LocalDate day = LocalDate.of(2027, 1, 1);

    @BeforeEach
    void setUp() {
        lenient().when(users.findByEmail("h@test.com")).thenReturn(Optional.of(user));
        lenient().when(user.getId()).thenReturn(10L);
        lenient().when(hospitals.findByUserId(10L)).thenReturn(Optional.of(hospital));
        lenient().when(hospital.getId()).thenReturn(1L);
    }

    @Test
    @DisplayName("Başlangıç bitişten sonraysa hata")
    void report_whenTarihlerTers_hataFirlatir() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> service.report("h@test.com", day.plusDays(1), day));

        assertEquals("Başlangıç tarihi bitişten sonra olamaz", e.getMessage());
        verifyNoInteractions(jdbc);
    }

    @Test
    @DisplayName("CSV başlık ve satır içerir")
    @SuppressWarnings("unchecked")
    void csv_whenSatirVar_noktaliVirgulleYazilir() {
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), any(Object[].class)))
                .thenReturn(List.of(new ReportRow("Bağış", "APPROVED", 2)))
                .thenReturn(List.of());

        String csv = service.csv("h@test.com", day, day);

        assertEquals("\uFEFFKategori;Ayrıntı;Değer\nBağış;APPROVED;2\n", csv);
    }

    @Test
    @DisplayName("Sorgu satırı kategoriyle birlikte rapor satırına çevrilir")
    @SuppressWarnings("unchecked")
    void report_whenSorguSatirDoner_raporSatiriOlur() throws java.sql.SQLException {
        var rs = org.mockito.Mockito.mock(java.sql.ResultSet.class);
        when(rs.getString(1)).thenReturn("APPROVED");
        when(rs.getLong(2)).thenReturn(2L);
        when(jdbc.query(anyString(), any(org.springframework.jdbc.core.RowMapper.class), any(Object[].class)))
                .thenAnswer(call -> List.of(((org.springframework.jdbc.core.RowMapper<ReportRow>)
                        call.getArgument(1)).mapRow(rs, 0)));

        var rows = service.report("h@test.com", day, day);

        assertEquals(new ReportRow("Bağış", "APPROVED", 2), rows.getFirst());
        assertEquals(4, rows.size());
    }
}
