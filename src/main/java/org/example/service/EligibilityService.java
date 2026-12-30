package org.example.service;

import org.example.entity.DonorProfile;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.Period;
import java.time.temporal.ChronoUnit;

@Service
public class EligibilityService {
    public void check(DonorProfile donor, LocalDate lastDonation, LocalDate date) {
        int age = Period.between(donor.getBirthDate(), date).getYears();
        if (age < 18 || age > 65) {
            throw new IllegalArgumentException("Yaş 18-65 arasında olmalı");
        }
        if (donor.getWeightKg() < 50) {
            throw new IllegalArgumentException("Kilo en az 50 olmalı");
        }
        if (lastDonation != null && ChronoUnit.DAYS.between(lastDonation, date) < 90) {
            throw new IllegalArgumentException("Son bağıştan en az 90 gün geçmeli");
        }
    }
}