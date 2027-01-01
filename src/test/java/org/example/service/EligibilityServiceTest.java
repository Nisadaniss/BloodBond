package org.example.service;

import org.example.dto.DonorProfileRequest;
import org.example.entity.DonorProfile;
import org.example.enums.BloodGroup;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class EligibilityServiceTest {
    private final EligibilityService service = new EligibilityService();
    private final LocalDate today = LocalDate.of(2027, 1, 1);

    private DonorProfile donor(LocalDate birthDate, int weight) {
        DonorProfile d = new DonorProfile(1L);
        d.update(new DonorProfileRequest("Test", null, birthDate,
                BloodGroup.A_POS, weight, "Elazığ", false));
        return d;
    }

    private void check(DonorProfile donor, LocalDate last, boolean eligible) {
        if (eligible) {
            assertDoesNotThrow(() -> service.check(donor, last, today));
        } else {
            assertThrows(IllegalArgumentException.class,
                    () -> service.check(donor, last, today));
        }
    }

    @ParameterizedTest
    @CsvSource({"2009-01-02, false", "2009-01-01, true",
            "1961-01-02, true", "1961-01-01, false"})
    void yasSiniri(LocalDate birthDate, boolean eligible) {
        check(donor(birthDate, 60), null, eligible);
    }

    @ParameterizedTest
    @CsvSource({"49, false", "50, true", "51, true"})
    void kiloSiniri(int weight, boolean eligible) {
        check(donor(LocalDate.of(2000, 1, 1), weight), null, eligible);
    }

    @ParameterizedTest
    @CsvSource({"89, false", "90, true", "91, true"})
    void bagisAraligi(int days, boolean eligible) {
        check(donor(LocalDate.of(2000, 1, 1), 60), today.minusDays(days), eligible);
    }
}