package org.example.service;

import org.example.enums.DonorLevel;
import org.example.support.Excel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class LevelServiceTest {
    private LevelService service;

    @BeforeEach
    void setUp() {
        service = new LevelService(null, null);
    }

    static Stream<Arguments> excelSatirlari() {
        return Excel.satirlar("seviye.xlsx");
    }

    @ParameterizedTest(name = "bağış={0}, seviye={1}")
    @MethodSource("excelSatirlari")
    @DisplayName("Seviye sınırları Excel verisiyle")
    void levelOf_whenExcelSatiri_beklenenSeviye(long count, DonorLevel expected) {
        assertEquals(expected, service.levelOf(count));
    }
}
