package org.example.service;

import org.example.dto.DonorProfileRequest;
import org.example.entity.DonorProfile;
import org.example.enums.BloodGroup;
import org.example.support.Excel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import java.time.LocalDate;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@Tag("unit")
class EligibilityServiceTest {
    private final LocalDate today = LocalDate.of(2027, 1, 1);
    private EligibilityService service;

    @BeforeEach
    void setUp() {
        service = new EligibilityService();
    }

    private DonorProfile donor(LocalDate birthDate, int weight) {
        DonorProfile d = new DonorProfile(1L);
        d.update(new DonorProfileRequest("Test", null, birthDate,
                BloodGroup.A_POS, weight, "Elazığ", false));
        return d;
    }

    @ParameterizedTest
    @CsvSource({"2009-01-02, Yaş 18-65 arasında olmalı", "2009-01-01,", "1961-01-02,",
            "1961-01-01, Yaş 18-65 arasında olmalı"})
    @DisplayName("Yaş sınırları")
    void check_whenYasSinirda_sinirGunuDogruDegerlendirilir(LocalDate birthDate, String error) {
        assertResult(donor(birthDate, 60), null, error);
    }

    @ParameterizedTest
    @CsvSource({"49, Kilo en az 50 olmalı", "50,", "51,"})
    @DisplayName("Kilo sınırı")
    void check_whenKiloSinirda_sonucDogru(int weight, String error) {
        assertResult(donor(LocalDate.of(2000, 1, 1), weight), null, error);
    }

    static Stream<Arguments> bagisAraliklari() {
        return Stream.of(
                Arguments.of(89, "Son bağıştan en az 90 gün geçmeli"),
                Arguments.of(90, null),
                Arguments.of(91, null));
    }

    @ParameterizedTest
    @MethodSource("bagisAraliklari")
    @DisplayName("İki bağış arası en az 90 gün")
    void check_whenSonBagisYakin_araligaGoreKarar(int days, String error) {
        assertResult(donor(LocalDate.of(2000, 1, 1), 60), today.minusDays(days), error);
    }

    static Stream<Arguments> excelSatirlari() {
        return Excel.satirlar("uygunluk.xlsx");
    }

    @ParameterizedTest(name = "yaş={0}, kilo={1}, gün={2}, uygun={3}")
    @MethodSource("excelSatirlari")
    @DisplayName("Uygunluk kuralları Excel verisiyle")
    void check_whenExcelSatiri_beklenenSonuc(int age, int weight, Integer days, String eligible) {
        DonorProfile d = donor(today.minusYears(age), weight);
        LocalDate last = days == null ? null : today.minusDays(days);

        if (eligible.equals("EVET")) {
            assertDoesNotThrow(() -> service.check(d, last, today));
        } else {
            assertThrows(IllegalArgumentException.class, () -> service.check(d, last, today));
        }
    }

    private void assertResult(DonorProfile d, LocalDate last, String error) {
        if (error == null) {
            assertDoesNotThrow(() -> service.check(d, last, today));
        } else {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> service.check(d, last, today));
            assertEquals(error, e.getMessage());
        }
    }
}
