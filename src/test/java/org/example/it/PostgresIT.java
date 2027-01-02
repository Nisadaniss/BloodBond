package org.example.it;

import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.BrotherhoodRepository;
import org.example.service.HospitalDonationService;
import org.example.support.DatabaseTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDateTime;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

/** H2'de karşılığı olmayan koşullu indeksler ve satır kilitleri. */
@Tag("postgres")
class PostgresIT extends DatabaseTest {
    @Autowired BrotherhoodRepository matches;
    @Autowired HospitalDonationService hospitalService;

    private final LocalDateTime time = LocalDateTime.of(2027, 3, 1, 10, 0);

    @Test
    @DisplayName("Dolu saate ikinci randevu veritabanında engellenir")
    void uqSlot_whenAyniSaat_kisitHatasi() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        DonorProfile a = donor("a@test.com", BloodGroup.A_POS, "Elazığ", false);
        DonorProfile b = donor("b@test.com", BloodGroup.A_POS, "Elazığ", false);
        donation(a, h, time);

        assertThrows(DataIntegrityViolationException.class, () -> donation(b, h, time));
    }

    @Test
    @DisplayName("İptal edilen saat yeniden alınabilir")
    void uqSlot_whenIptalEdilmis_saatBosalir() {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        DonorProfile a = donor("a@test.com", BloodGroup.A_POS, "Elazığ", false);
        BloodDonation first = donation(a, h, time);
        first.cancel();
        donations.save(first);

        assertDoesNotThrow(() -> donation(a, h, time));
    }

    @Test
    @DisplayName("Aynı çiftin iki açık eşleşmesi olamaz")
    void uqMatch_whenIkinciAcikEslesme_kisitHatasi() {
        DonorProfile a = donor("a@test.com", BloodGroup.A_POS, "Elazığ", true);
        DonorProfile b = donor("b@test.com", BloodGroup.A_POS, "Elazığ", true);
        matches.save(new BrotherhoodMatch(a.getId(), b.getId()));

        assertThrows(DataIntegrityViolationException.class,
                () -> matches.save(new BrotherhoodMatch(b.getId(), a.getId())));
    }

    @Test
    @DisplayName("Aynı anda iki stok çıkışında stok iki kez harcanmaz")
    void removeStock_whenEsZamanli_yalnizcaBiriBasarir() throws Exception {
        Hospital h = hospital("h@test.com", "Fırat", "Elazığ");
        BloodStock s = stock(h, BloodGroup.A_POS, 1, 10);
        CyclicBarrier start = new CyclicBarrier(2);
        Callable<Boolean> task = () -> {
            start.await();
            try {
                hospitalService.removeStock("h@test.com", s.getId(), 1, "eşzamanlı");
                return true;
            } catch (IllegalArgumentException e) {
                return false;
            }
        };

        try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
            var results = pool.invokeAll(java.util.List.of(task, task));
            int success = 0;
            for (var r : results) success += r.get() ? 1 : 0;
            assertEquals(1, success);
        }
        assertEquals(0, stocks.findById(s.getId()).orElseThrow().getUnits());
        assertEquals(1, count("stock_movements"));
    }
}
