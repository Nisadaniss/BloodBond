package org.example.service;

import org.example.dto.BloodRequestCreate;
import org.example.entity.*;
import org.example.enums.RequestStatus;
import org.example.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
public class BloodRequestService {
    private final UserRepository users;
    private final HospitalRepository hospitals;
    private final BloodRequestRepository requests;
    private final EmergencyRequestRepository emergencies;
    private final BloodStockRepository stocks;
    private final StockMovementRepository movements;
    private final NotificationService notifications;

    public BloodRequestService(UserRepository users, HospitalRepository hospitals,
                               BloodRequestRepository requests, EmergencyRequestRepository emergencies,
                               BloodStockRepository stocks, StockMovementRepository movements,
                               NotificationService notifications) {
        this.users = users;
        this.hospitals = hospitals;
        this.requests = requests;
        this.emergencies = emergencies;
        this.stocks = stocks;
        this.movements = movements;
        this.notifications = notifications;
    }

    @Transactional
    public BloodRequest create(String email, BloodRequestCreate r) {
        Hospital hospital = hospital(email);
        BloodRequest request = requests.save(new BloodRequest(
                hospital.getId(), r.bloodGroup(), r.component(), r.units()));
        if (r.emergency()) {
            emergencies.save(new EmergencyRequest(request.getId(), r.description()));
            notifications.notifyDonors(request, hospital);
        }
        return request;
    }

    public List<BloodRequest> list(String email) {
        return requests.findByHospitalId(hospital(email).getId());
    }

    @Transactional
    public BloodRequest fulfill(String email, Long id) {
        BloodRequest request = pending(email, id);
        List<BloodStock> available =
                stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOnAfterOrderByExpiresOn(
                        request.getHospitalId(), request.getBloodGroup(),
                        request.getComponent(), LocalDate.now());
        if (available.stream().mapToInt(BloodStock::getUnits).sum() < request.getUnits()) {
            throw new IllegalArgumentException("Stok yetersiz");
        }
        int remaining = request.getUnits();
        for (BloodStock stock : available) {
            int used = Math.min(stock.getUnits(), remaining);
            if (used > 0) {
                stock.remove(used);
                movements.save(new StockMovement(stock.getId(), -used, "Talep #" + id));
                remaining -= used;
            }
        }
        request.changeStatus(RequestStatus.FULFILLED);
        return request;
    }

    @Transactional
    public BloodRequest cancel(String email, Long id) {
        BloodRequest request = pending(email, id);
        request.changeStatus(RequestStatus.CANCELLED);
        return request;
    }

    private BloodRequest pending(String email, Long id) {
        Long hospitalId = hospital(email).getId();
        BloodRequest request = requests.findLockedById(id)
                .filter(x -> x.getHospitalId().equals(hospitalId))
                .orElseThrow(() -> new IllegalArgumentException("Talep bulunamadı"));
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new IllegalArgumentException("Bu talep zaten kapanmış");
        }
        return request;
    }

    private Hospital hospital(String email) {
        Long userId = users.findByEmail(email).orElseThrow().getId();
        return hospitals.findByUserId(userId).orElseThrow();
    }
}