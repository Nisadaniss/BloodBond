package org.example.repository;

import org.example.entity.BloodDonation;
import org.example.enums.DonationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.*;

public interface BloodDonationRepository extends JpaRepository<BloodDonation, Long> {
    List<BloodDonation> findByDonorId(Long donorId);
    boolean existsByDonorIdAndStatus(Long donorId, DonationStatus status);
    boolean existsByHospitalIdAndAppointmentAtAndStatusNotIn(
            Long hospitalId, LocalDateTime appointmentAt, Collection<DonationStatus> statuses);
    Optional<BloodDonation> findFirstByDonorIdAndStatusOrderByAppointmentAtDesc(
            Long donorId, DonationStatus status);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<BloodDonation> findLockedById(Long id);

    long countByDonorIdAndStatus(Long donorId, DonationStatus status);
}