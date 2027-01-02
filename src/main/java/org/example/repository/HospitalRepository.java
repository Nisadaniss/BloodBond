package org.example.repository;

import org.example.entity.Hospital;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface HospitalRepository extends JpaRepository<Hospital, Long> {
    @Query(value = "SELECT * FROM hospitals WHERE user_id = :u OR id IN "
            + "(SELECT hospital_id FROM hospital_staff WHERE user_id = :u)",
            nativeQuery = true)
    Optional<Hospital> findByUserId(@Param("u") Long userId);

    // Aynı hastanenin randevu ve stok girişlerini sıraya sokar
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<Hospital> findLockedById(Long id);
}