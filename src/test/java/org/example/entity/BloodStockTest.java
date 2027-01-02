package org.example.entity;

import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class BloodStockTest {

    private BloodStock stock;

    @BeforeEach
    void setUp() {
        stock = new BloodStock(7L, null, null, null);
    }

    @Test
    @DisplayName("Bir ünite eklenir")
    void addOne_whenBosStok_birUniteOlur() {
        stock.addOne();
        assertEquals(1, stock.getUnits());
        assertEquals(7L, stock.getHospitalId());
    }

    @ParameterizedTest
    @CsvSource({"5, 2, 3", "5, 5, 0", "1, 0, 1"})
    @DisplayName("Ekleme ve çıkarma hesaplanır")
    void remove_whenStokVar_kalanHesaplanir(int added, int removed, int expected) {
        stock.add(added);
        stock.remove(removed);
        assertEquals(expected, stock.getUnits());
    }
}
