package org.example.service;

import org.example.entity.*;
import org.example.enums.DonationStatus;
import org.example.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final UserRepository users;
    private final DonorProfileRepository donors;
    private final BloodDonationRepository donations;
    private final EligibilityService eligibility;

    public NotificationService(NotificationRepository notifications, UserRepository users,
                               DonorProfileRepository donors, BloodDonationRepository donations,
                               EligibilityService eligibility) {
        this.notifications = notifications;
        this.users = users;
        this.donors = donors;
        this.donations = donations;
        this.eligibility = eligibility;
    }

    public void notifyDonors(BloodRequest request, Hospital hospital) {
        donors.findAll().stream()
                .filter(d -> d.getBloodGroup() == request.getBloodGroup())
                .filter(d -> d.getCity().equalsIgnoreCase(hospital.getCity()))
                .filter(this::isEligible)
                .forEach(d -> notifications.save(new Notification(d.getUserId(),
                        "Acil kan ihtiyacı: " + hospital.getName())));
    }

    private boolean isEligible(DonorProfile donor) {
        LocalDate last = donations
                .findFirstByDonorIdAndStatusOrderByAppointmentAtDesc(donor.getId(), DonationStatus.APPROVED)
                .map(d -> d.getAppointmentAt().toLocalDate())
                .orElse(null);
        try {
            eligibility.check(donor, last, LocalDate.now());
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public List<Notification> list(String email) {
        return notifications.findByUserId(userId(email));
    }

    @Transactional
    public Notification markRead(String email, Long id) {
        Long userId = userId(email);
        Notification n = notifications.findById(id)
                .filter(x -> x.getUserId().equals(userId))
                .orElseThrow(() -> new IllegalArgumentException("Bildirim bulunamadı"));
        n.markRead();
        return n;
    }

    private Long userId(String email) {
        return users.findByEmail(email).orElseThrow().getId();
    }
}