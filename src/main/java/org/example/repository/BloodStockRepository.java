package org.example.repository;

import org.example.entity.BloodStock;
import org.example.enums.BloodComponent;
import org.example.enums.BloodGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.*;

public interface BloodStockRepository extends JpaRepository<BloodStock, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<BloodStock> findByHospitalIdAndBloodGroupAndComponentAndExpiresOn(
            Long hospitalId, BloodGroup bloodGroup, BloodComponent component, LocalDate expiresOn);
    List<BloodStock> findByHospitalId(Long hospitalId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<BloodStock> findLockedById(Long id);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    List<BloodStock> findByHospitalIdAndBloodGroupAndComponentAndExpiresOnAfterOrderByExpiresOn(
            Long hospitalId, BloodGroup bloodGroup, BloodComponent component, LocalDate date);
}