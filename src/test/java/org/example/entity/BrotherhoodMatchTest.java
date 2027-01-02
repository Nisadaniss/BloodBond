package org.example.entity;

import org.example.enums.MatchStatus;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class BrotherhoodMatchTest {
    private BrotherhoodMatch match;

    @BeforeEach
    void setUp() {
        match = new BrotherhoodMatch(3L, 7L);
    }

    @ParameterizedTest
    @CsvSource({"3, 7", "7, 3"})
    @DisplayName("Küçük id her zaman birinci taraftır")
    void olustur_whenSiraKarisik_kucukIdBirinciOlur(long a, long b) {
        BrotherhoodMatch m = new BrotherhoodMatch(a, b);
        assertEquals(3L, m.getDonor1Id());
        assertEquals(7L, m.getDonor2Id());
    }

    @ParameterizedTest
    @ValueSource(longs = {3, 7})
    @DisplayName("Tek onay yetmez")
    void approve_whenTekTaraf_beklemedeKalir(long donor) {
        match.approve(donor);
        assertTrue(match.approvedBy(donor));
        assertFalse(match.approvedBy(match.partnerOf(donor)));
        assertEquals(MatchStatus.PENDING, match.getStatus());
    }

    @Test
    @DisplayName("İki onayla kardeşlik aktif olur")
    void approve_whenIkiTaraf_aktifOlur() {
        match.approve(3L);
        match.approve(7L);
        assertEquals(MatchStatus.ACTIVE, match.getStatus());
    }

    @ParameterizedTest
    @CsvSource({"3, 7", "7, 3"})
    @DisplayName("Karşı taraf bulunur")
    void partnerOf_whenTaraf_digeriDoner(long me, long partner) {
        assertEquals(partner, match.partnerOf(me));
    }

    @ParameterizedTest
    @CsvSource({"3, true", "7, true", "9, false"})
    @DisplayName("Eşleşmeye dahil olma")
    void includes_whenIdVerildi_dogruSonuc(long donor, boolean expected) {
        assertEquals(expected, match.includes(donor));
    }
}
