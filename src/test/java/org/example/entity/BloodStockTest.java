package org.example.entity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BloodStockTest {
    private final BloodStock stock = new BloodStock(1L, null, null, null);

    @Test
    void birUniteEklenir() {
        stock.addOne();
        assertEquals(1, stock.getUnits());
    }

    @ParameterizedTest
    @CsvSource({"5, 2, 3", "5, 5, 0", "1, 0, 1"})
    void eklenenVeDusulenHesaplanir(int added, int removed, int expected) {
        stock.add(added);
        stock.remove(removed);
        assertEquals(expected, stock.getUnits());
    }
}