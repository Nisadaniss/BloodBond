package org.example.service;

import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
public class HospitalDonationService {
    private final UserRepository users;
    private final HospitalRepository hospitals;
    private final BloodDonationRepository donations;
    private final DonorProfileRepository donors;
    private final BloodStockRepository stocks;
    private final StockMovementRepository movements;
    BrotherhoodService brotherhood;

    public HospitalDonationService(UserRepository users, HospitalRepository hospitals,
                                   BloodDonationRepository donations, DonorProfileRepository donors,
                                   BloodStockRepository stocks, StockMovementRepository movements, BrotherhoodService brotherhood) {
        this.users = users;
        this.hospitals = hospitals;
        this.donations = donations;
        this.donors = donors;
        this.stocks = stocks;
        this.movements = movements;
        this.brotherhood = brotherhood;
    }

    @Transactional
    public BloodDonation approve(String email, Long id, BloodGroup testedGroup) {
        BloodDonation donation = pending(email, id);
        if (donation.getAppointmentAt().toLocalDate().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Bağış randevu gününden önce onaylanamaz");
        }
        DonorProfile donor = donors.findById(donation.getDonorId()).orElseThrow();
        if (donor.getBloodGroup() != testedGroup) {
            throw new IllegalArgumentException("Test edilen kan grubu profille uyuşmuyor");
        }
        donation.approve();
        hospitals.findLockedById(donation.getHospitalId());

        LocalDate expires = LocalDate.now().plusDays(shelfLife(donation.getComponent()));
        BloodStock stock = stocks.findByHospitalIdAndBloodGroupAndComponentAndExpiresOn(
                        donation.getHospitalId(), testedGroup, donation.getComponent(), expires)
                .orElseGet(() -> new BloodStock(
                        donation.getHospitalId(), testedGroup, donation.getComponent(), expires));
        stock.addOne();
        stock = stocks.save(stock);
        movements.save(new StockMovement(stock.getId(), 1, "Bağış #" + id));

        brotherhood.matchFor(donor);

        return donation;
    }

    @Transactional
    public BloodDonation reject(String email, Long id, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Ret gerekçesi zorunlu");
        }
        if (reason.length() > 255) {
            throw new IllegalArgumentException("Gerekçe en fazla 255 karakter olabilir");
        }
        BloodDonation donation = pending(email, id);
        donation.reject(reason);
        return donation;
    }

    public List<BloodStock> stock(String email) {
        return stocks.findByHospitalId(hospitalId(email));
    }

    @Transactional
    public BloodStock removeStock(String email, Long stockId, int units, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Çıkış gerekçesi zorunlu");
        }
        if (reason.length() > 255) {
            throw new IllegalArgumentException("Gerekçe en fazla 255 karakter olabilir");
        }
        if (units <= 0) {
            throw new IllegalArgumentException("Miktar sıfırdan büyük olmalı");
        }
        Long hospitalId = hospitalId(email);
        BloodStock stock = stocks.findLockedById(stockId)
                .filter(s -> s.getHospitalId().equals(hospitalId))
                .orElseThrow(() -> new IllegalArgumentException("Stok bulunamadı"));
        if (units > stock.getUnits()) {
            throw new IllegalArgumentException("Stok yetersiz");
        }
        stock.remove(units);
        movements.save(new StockMovement(stock.getId(), -units, reason.trim()));
        return stock;
    }

    private BloodDonation pending(String email, Long id) {
        Long hospitalId = hospitalId(email);
        BloodDonation donation = donations.findLockedById(id)
                .filter(d -> d.getHospitalId().equals(hospitalId))
                .orElseThrow(() -> new IllegalArgumentException("Randevu bulunamadı"));
        if (donation.getStatus() != DonationStatus.PENDING) {
            throw new IllegalArgumentException("Bu randevu zaten işlenmiş");
        }
        return donation;
    }

    private Long hospitalId(String email) {
        Long userId = users.findByEmail(email).orElseThrow().getId();
        return hospitals.findByUserId(userId).orElseThrow().getId();
    }

    private int shelfLife(BloodComponent component) {
        return switch (component) {
            case ERYTHROCYTE -> 35;
            case PLATELET -> 5;
            case PLASMA -> 365;
        };
    }
}