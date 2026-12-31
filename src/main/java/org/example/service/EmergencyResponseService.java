package org.example.service;

import org.example.entity.*;
import org.example.enums.RequestStatus;
import org.example.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class EmergencyResponseService {
    private final EmergencyRequestRepository emergencies;
    private final BloodRequestRepository requests;
    private final HospitalRepository hospitals;
    private final UserRepository users;
    private final DonorProfileService profiles;
    private final NotificationService notifications;

    public EmergencyResponseService(EmergencyRequestRepository emergencies,
                                    BloodRequestRepository requests, HospitalRepository hospitals,
                                    UserRepository users, DonorProfileService profiles,
                                    NotificationService notifications) {
        this.emergencies = emergencies;
        this.requests = requests;
        this.hospitals = hospitals;
        this.users = users;
        this.profiles = profiles;
        this.notifications = notifications;
    }

    @Transactional
    public void respond(String email, Long requestId, boolean canCome) {
        DonorProfile donor = profiles.get(email);
        EmergencyRequest emergency = emergencies.findByRequestId(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Acil talep bulunamadı"));
        BloodRequest request = requests.findById(requestId).orElseThrow();
        Hospital hospital = hospitals.findById(request.getHospitalId()).orElseThrow();

        if (request.getStatus() != RequestStatus.PENDING) {
            throw new IllegalArgumentException("Talep kapanmış");
        }
        if (donor.getBloodGroup() != request.getBloodGroup()
                || !donor.getCity().equalsIgnoreCase(hospital.getCity())
                || (canCome && !notifications.isEligible(donor))) {
            throw new IllegalArgumentException("Bu talep için uygun değilsin");
        }
        if (emergencies.countResponse(emergency.getId(), donor.getId()) > 0) {
            throw new IllegalArgumentException("Bu talebe zaten yanıt verdin");
        }
        emergencies.addResponse(emergency.getId(), donor.getId(), canCome);
    }

    public List<EmergencyRequestRepository.ResponseView> list(String email, Long requestId) {
        Long userId = users.findByEmail(email).orElseThrow().getId();
        Long hospitalId = hospitals.findByUserId(userId).orElseThrow().getId();
        requests.findById(requestId)
                .filter(r -> r.getHospitalId().equals(hospitalId))
                .orElseThrow(() -> new IllegalArgumentException("Talep bulunamadı"));
        EmergencyRequest emergency = emergencies.findByRequestId(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Acil talep bulunamadı"));
        return emergencies.responses(emergency.getId());
    }
}