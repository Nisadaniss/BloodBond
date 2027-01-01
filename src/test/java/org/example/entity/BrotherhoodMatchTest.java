package org.example.entity;

import org.example.enums.MatchStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import static org.junit.jupiter.api.Assertions.*;

class BrotherhoodMatchTest {

    @ParameterizedTest
    @CsvSource({"3, 7", "7, 3"})
    void kucukIdHerZamanBirinciOlur(long a, long b) {
        BrotherhoodMatch m = new BrotherhoodMatch(a, b);
        assertEquals(3L, m.getDonor1Id());
        assertEquals(7L, m.getDonor2Id());
    }

    @ParameterizedTest
    @ValueSource(longs = {3, 7})
    void tekOnayYetmez(long donor) {
        BrotherhoodMatch m = new BrotherhoodMatch(3L, 7L);
        m.approve(donor);
        assertTrue(m.approvedBy(donor));
        assertEquals(MatchStatus.PENDING, m.getStatus());
    }

    @Test
    void ikiOnaylaAktifOlur() {
        BrotherhoodMatch m = new BrotherhoodMatch(3L, 7L);
        m.approve(3L);
        m.approve(7L);
        assertEquals(MatchStatus.ACTIVE, m.getStatus());
    }

    @ParameterizedTest
    @CsvSource({"3, 7", "7, 3"})
    void karsiTarafBulunur(long me, long partner) {
        assertEquals(partner, new BrotherhoodMatch(3L, 7L).partnerOf(me));
    }

    @ParameterizedTest
    @CsvSource({"3, true", "7, true", "9, false"})
    void eslesmeyeDahilMi(long donor, boolean expected) {
        assertEquals(expected, new BrotherhoodMatch(3L, 7L).includes(donor));
    }
}