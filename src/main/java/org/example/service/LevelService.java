package org.example.service;

import org.example.enums.DonationStatus;
import org.example.enums.DonorLevel;
import org.example.repository.BloodDonationRepository;
import org.springframework.stereotype.Service;

@Service
public class LevelService {
    private final BloodDonationRepository donations;
    private final DonorProfileService profiles;

    public LevelService(BloodDonationRepository donations, DonorProfileService profiles) {
        this.donations = donations;
        this.profiles = profiles;
    }

    public DonorLevel levelOf(long count) {
        if (count >= 10) return DonorLevel.KAHRAMAN;
        if (count >= 5) return DonorLevel.DUZENLI;
        if (count >= 1) return DonorLevel.BASLANGIC;
        return DonorLevel.YOK;
    }

    public DonorLevel myLevel(String email) {
        Long donorId = profiles.get(email).getId();
        return levelOf(donations.countByDonorIdAndStatus(donorId, DonationStatus.APPROVED));
    }
}