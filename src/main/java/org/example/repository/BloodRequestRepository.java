package org.example.repository;

import jakarta.persistence.LockModeType;
import org.example.entity.BloodRequest;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {
    List<BloodRequest> findByHospitalId(Long hospitalId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BloodRequest> findLockedById(Long id);
}