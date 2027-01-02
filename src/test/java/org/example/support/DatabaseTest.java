package org.example.support;

import org.example.dto.DonorProfileRequest;
import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Gerçek veritabanı (H2 veya bloodbond_test) ile çalışan testlerin ortak temeli. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles(resolver = DbProfile.class)
public abstract class DatabaseTest {
    public static final String PASSWORD = "Test12345!";

    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected PasswordEncoder encoder;
    @Autowired protected UserRepository users;
    @Autowired protected DonorProfileRepository donorProfiles;
    @Autowired protected HospitalRepository hospitals;
    @Autowired protected HospitalStaffRepository staffMembers;
    @Autowired protected BloodDonationRepository donations;
    @Autowired protected BloodStockRepository stocks;

    @BeforeEach
    void cleanDatabase() throws SQLException {
        // Güvenlik: veri silinmeden önce test veritabanında olduğumuz doğrulanır
        try (Connection c = jdbc.getDataSource().getConnection()) {
            String url = c.getMetaData().getURL();
            if (!url.startsWith("jdbc:h2:mem:") && !url.matches("jdbc:postgresql://[^/]+/bloodbond_test(\\?.*)?")) {
                throw new IllegalStateException("Test veritabanı değil, durduruldu: " + url);
            }
        }
        for (String table : new String[]{"audit_logs", "notifications", "campaign_participants",
                "campaigns", "brotherhood_matches", "blood_transfers", "emergency_responses",
                "emergency_requests", "blood_requests", "stock_movements", "blood_stocks",
                "blood_donations", "hospital_staff", "hospitals", "donor_profiles", "users"}) {
            jdbc.update("DELETE FROM " + table);
        }
    }

    protected User user(String email, Role role) {
        return users.save(new User(email, encoder.encode(PASSWORD), role));
    }

    protected Hospital hospital(String email, String name, String city) {
        User u = user(email, Role.HOSPITAL);
        jdbc.update("INSERT INTO hospitals (user_id, name, city) VALUES (?, ?, ?)", u.getId(), name, city);
        return hospitals.findByUserId(u.getId()).orElseThrow();
    }

    protected DonorProfile donor(String email, BloodGroup group, String city, boolean consent) {
        User u = user(email, Role.DONOR);
        DonorProfile d = new DonorProfile(u.getId());
        d.update(new DonorProfileRequest(email.split("@")[0], "05550000000",
                LocalDate.now().minusYears(30), group, 70, city, consent));
        return donorProfiles.save(d);
    }

    protected void staff(String email, Hospital hospital, boolean verify, boolean stock, boolean transfer) {
        HospitalStaff s = new HospitalStaff(user(email, Role.STAFF).getId(), hospital.getId());
        s.setPermissions(verify, stock, transfer);
        staffMembers.save(s);
    }

    protected BloodDonation donation(DonorProfile donor, Hospital hospital, LocalDateTime at) {
        return donations.save(new BloodDonation(
                donor.getId(), hospital.getId(), BloodComponent.ERYTHROCYTE, at));
    }

    protected BloodDonation approvedDonation(DonorProfile donor, Hospital hospital, int daysAgo) {
        BloodDonation d = new BloodDonation(donor.getId(), hospital.getId(), BloodComponent.ERYTHROCYTE,
                // Dolu saat kısıtı (uq_slot) için her bağışçıya ayrı dakika
                LocalDate.now().minusDays(daysAgo).atTime(10, 0).plusMinutes(donor.getId() % 600));
        d.approve();
        return donations.save(d);
    }

    protected BloodStock stock(Hospital hospital, BloodGroup group, int units, int expiresInDays) {
        BloodStock s = new BloodStock(hospital.getId(), group, BloodComponent.ERYTHROCYTE,
                LocalDate.now().plusDays(expiresInDays));
        s.add(units);
        return stocks.save(s);
    }

    protected long count(String table) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
    }
}
