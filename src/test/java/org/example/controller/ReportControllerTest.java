package org.example.controller;

import org.example.service.ReportService;
import org.example.entity.*;
import org.example.dto.*;
import java.util.List;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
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
class ReportControllerTest {
    private static final String EMAIL = "a@test.com";
    @Mock ReportService service;
    @Mock Authentication auth;
    @InjectMocks ReportController controller;

    @BeforeEach
    void setUp() {
        lenient().when(auth.getName()).thenReturn(EMAIL);
    }

    @Test
    @DisplayName("Rapor satırları döner")
    void report_whenCagrilir_satirlarDoner() {
        List<ReportRow> expected = List.of();
        LocalDate day = LocalDate.of(2027, 1, 1);
        when(service.report(EMAIL, day, day)).thenReturn(expected);

        assertSame(expected, controller.report(auth, day, day));
    }

    @Test
    @DisplayName("CSV dosya olarak döner")
    void csv_whenCagrilir_dosyaBasliklari() {
        LocalDate day = LocalDate.of(2027, 1, 1);
        when(service.csv(EMAIL, day, day)).thenReturn("Değer");

        var response = controller.csv(auth, day, day);

        assertArrayEquals("Değer".getBytes(StandardCharsets.UTF_8), response.getBody());
        assertEquals("text/csv; charset=UTF-8", response.getHeaders().getFirst("Content-Type"));
        assertEquals("attachment; filename=rapor.csv",
                response.getHeaders().getFirst("Content-Disposition"));
    }
}
