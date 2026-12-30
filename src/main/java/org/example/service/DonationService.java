package org.example.service;

import org.example.dto.AppointmentRequest;
import org.example.entity.BloodDonation;
import org.example.entity.DonorProfile;
import org.example.enums.DonationStatus;
import org.example.repository.BloodDonationRepository;
import org.example.repository.HospitalRepository;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;

@Service
public class DonationService {
    private final BloodDonationRepository donations;
    private final HospitalRepository hospitals;
    private final DonorProfileService profiles;
    private final EligibilityService eligibility;

    public DonationService(BloodDonationRepository donations, HospitalRepository hospitals,
                           DonorProfileService profiles, EligibilityService eligibility) {
        this.donations = donations;
        this.hospitals = hospitals;
        this.profiles = profiles;
        this.eligibility = eligibility;
    }

    public BloodDonation create(String email, AppointmentRequest r) {
        DonorProfile donor = profiles.get(email);
        if (!hospitals.existsById(r.hospitalId())) {
            throw new IllegalArgumentException("Hastane bulunamadı");
        }
        if (donations.existsByDonorIdAndStatus(donor.getId(), DonationStatus.PENDING)) {
            throw new IllegalArgumentException("Bekleyen bir randevun var");
        }
        LocalDate last = donations
                .findFirstByDonorIdAndStatusOrderByAppointmentAtDesc(donor.getId(), DonationStatus.APPROVED)
                .map(d -> d.getAppointmentAt().toLocalDate())
                .orElse(null);
        eligibility.check(donor, last, r.appointmentAt().toLocalDate());

        if (donations.existsByHospitalIdAndAppointmentAtAndStatusNotIn(
                r.hospitalId(), r.appointmentAt(),
                List.of(DonationStatus.CANCELLED, DonationStatus.REJECTED))) {
            throw new IllegalArgumentException("Bu saat dolu");
        }
        return donations.save(new BloodDonation(
                donor.getId(), r.hospitalId(), r.component(), r.appointmentAt()));
    }

    public List<BloodDonation> list(String email) {
        return donations.findByDonorId(profiles.get(email).getId());
    }

    public BloodDonation cancel(String email, Long id) {
        Long donorId = profiles.get(email).getId();
        BloodDonation donation = donations.findById(id)
                .filter(d -> d.getDonorId().equals(donorId))
                .orElseThrow(() -> new IllegalArgumentException("Randevu bulunamadı"));
        if (donation.getStatus() != DonationStatus.PENDING) {
            throw new IllegalArgumentException("Yalnızca bekleyen randevu iptal edilebilir");
        }
        donation.cancel();
        return donations.save(donation);
    }
}