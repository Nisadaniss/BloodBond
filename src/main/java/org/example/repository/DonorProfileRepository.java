package org.example.repository;

import org.example.entity.DonorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, Long>, Refreshable<DonorProfile> {

    Optional<DonorProfile> findByUserId(Long userId);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<DonorProfile> findLockedById(Long id);
}