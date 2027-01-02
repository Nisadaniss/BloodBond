package org.example.entity;

import jakarta.persistence.*;
import org.example.dto.DonorProfileRequest;
import org.example.enums.BloodGroup;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "donor_profiles")
public class DonorProfile {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private String fullName;
    private String phone;
    private LocalDate birthDate;
    @Enumerated(EnumType.STRING)
    private BloodGroup bloodGroup;
    private int weightKg;
    private String city;
    private boolean brotherhoodConsent;
    private LocalDateTime lastBrotherAlertAt;

    protected DonorProfile() {
    }

    public DonorProfile(Long userId) {
        this.userId = userId;
    }

    public void update(DonorProfileRequest r) {
        fullName = r.fullName();
        phone = r.phone();
        birthDate = r.birthDate();
        bloodGroup = r.bloodGroup();
        weightKg = r.weightKg();
        city = r.city();
        brotherhoodConsent = r.brotherhoodConsent();
    }

    public void markBrotherAlert(LocalDateTime time) { lastBrotherAlertAt = time; }

    public LocalDateTime getLastBrotherAlertAt() { return lastBrotherAlertAt; }
    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public LocalDate getBirthDate() { return birthDate; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public int getWeightKg() { return weightKg; }
    public String getCity() { return city; }
    public boolean isBrotherhoodConsent() { return brotherhoodConsent; }

    public Long getUserId() { return userId; }
}