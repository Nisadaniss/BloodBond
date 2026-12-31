package org.example.repository;

import org.example.entity.HospitalStaff;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;

public interface HospitalStaffRepository extends JpaRepository<HospitalStaff, Long> {
    Optional<HospitalStaff> findByUserId(Long userId);
    List<HospitalStaff> findByHospitalId(Long hospitalId);
}