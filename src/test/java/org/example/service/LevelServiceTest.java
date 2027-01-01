package org.example.service;

import org.example.enums.DonorLevel;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LevelServiceTest {
    private final LevelService service = new LevelService(null, null);

    @ParameterizedTest
    @CsvSource({"0, YOK", "1, BASLANGIC", "4, BASLANGIC", "5, DUZENLI",
            "9, DUZENLI", "10, KAHRAMAN", "25, KAHRAMAN"})
    void seviyeHesaplanir(long count, DonorLevel expected) {
        assertEquals(expected, service.levelOf(count));
    }
}