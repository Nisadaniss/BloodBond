package org.example.repository;

import jakarta.persistence.LockModeType;
import org.example.entity.BloodTransfer;
import org.springframework.data.jpa.repository.*;
import java.util.*;

public interface BloodTransferRepository extends JpaRepository<BloodTransfer, Long> {
    List<BloodTransfer> findByFromHospitalIdOrToHospitalId(Long from, Long to);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<BloodTransfer> findLockedById(Long id);
}