package org.example.service;

import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
public class TransferService {
    private final UserRepository users;
    private final HospitalRepository hospitals;
    private final BloodTransferRepository transfers;
    private final BloodStockRepository stocks;
    private final StockMovementRepository movements;

    public TransferService(UserRepository users, HospitalRepository hospitals,
                           BloodTransferRepository transfers, BloodStockRepository stocks,
                           StockMovementRepository movements) {
        this.users = users;
        this.hospitals = hospitals;
        this.transfers = transfers;
        this.stocks = stocks;
        this.movements = movements;
    }

    public BloodTransfer create(String email, Long fromId, BloodGroup group,
                                BloodComponent component, int units) {
        Long myId = hospitalId(email);
        if (myId.equals(fromId) || !hospitals.existsById(fromId) || units <= 0) {
            throw new IllegalArgumentException("Geçersiz transfer talebi");
        }
        return transfers.save(new BloodTransfer(fromId, myId, group, component, units));
    }

    public List<BloodTransfer> list(String email) {
        Long id = hospitalId(email);
        return transfers.findByFromHospitalIdOrToHospitalId(id, id);
    }

    @Transactional
    public BloodTransfer approve(String email, Long id) {
        BloodTransfer t = pending(email, id);
        // Kilitler hep aynı sırayla alınır; karşılıklı transferler birbirini bekleyip kilitlenmez
        hospitals.findLockedById(Math.min(t.getFromHospitalId(), t.getToHospitalId()));
        hospitals.findLockedById(Math.max(t.getFromHospitalId(), t.getToHospitalId()));
        List<BloodStock> available =
                stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOnAfterOrderByExpiresOn(
                        t.getFromHospitalId(), t.getBloodGroup(), t.getComponent(), LocalDate.now());
        if (available.stream().mapToInt(BloodStock::getUnits).sum() < t.getUnits()) {
            throw new IllegalArgumentException("Stok yetersiz");
        }
        int remaining = t.getUnits();
        for (BloodStock source : available) {
            int used = Math.min(source.getUnits(), remaining);
            if (used == 0) continue;
            BloodStock target = stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOn(
                            t.getToHospitalId(), t.getBloodGroup(),
                            t.getComponent(), source.getExpiresOn())
                    .orElseGet(() -> new BloodStock(t.getToHospitalId(), t.getBloodGroup(),
                            t.getComponent(), source.getExpiresOn()));
            source.remove(used);
            target.add(used);
            target = stocks.save(target);
            movements.save(new StockMovement(source.getId(), -used, "Transfer #" + id));
            movements.save(new StockMovement(target.getId(), used, "Transfer #" + id));
            remaining -= used;
        }
        t.changeStatus(TransferStatus.APPROVED);
        return t;
    }

    @Transactional
    public BloodTransfer reject(String email, Long id) {
        BloodTransfer t = pending(email, id);
        t.changeStatus(TransferStatus.REJECTED);
        return t;
    }

    private BloodTransfer pending(String email, Long id) {
        Long myId = hospitalId(email);
        BloodTransfer t = transfers.findLockedById(id)
                .filter(x -> x.getFromHospitalId().equals(myId))
                .orElseThrow(() -> new IllegalArgumentException("Transfer bulunamadı"));
        if (t.getStatus() != TransferStatus.PENDING) {
            throw new IllegalArgumentException("Bu transfer zaten işlenmiş");
        }
        return t;
    }

    private Long hospitalId(String email) {
        Long userId = users.findByEmail(email).orElseThrow().getId();
        return hospitals.findByUserId(userId).orElseThrow().getId();
    }
}