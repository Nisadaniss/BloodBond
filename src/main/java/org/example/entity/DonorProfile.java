package org.example.entity;

import jakarta.persistence.*;
import org.example.dto.DonorProfileRequest;
import org.example.enums.BloodGroup;
import java.time.LocalDate;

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