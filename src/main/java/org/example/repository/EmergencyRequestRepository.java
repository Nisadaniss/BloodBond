package org.example.repository;

import org.example.entity.EmergencyRequest;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;

public interface EmergencyRequestRepository extends JpaRepository<EmergencyRequest, Long> {
    Optional<EmergencyRequest> findByRequestId(Long requestId);

    @Query(value = "SELECT COUNT(*) FROM emergency_responses "
            + "WHERE emergency_id = :e AND donor_id = :d", nativeQuery = true)
    long countResponse(@Param("e") Long emergencyId, @Param("d") Long donorId);

    @Modifying
    @Query(value = "INSERT INTO emergency_responses (emergency_id, donor_id, can_come) "
            + "VALUES (:e, :d, :c)", nativeQuery = true)
    void addResponse(@Param("e") Long emergencyId, @Param("d") Long donorId,
                     @Param("c") boolean canCome);

    @Query(value = "SELECT p.full_name AS \"fullName\", r.can_come AS \"canCome\", "
            + "CASE WHEN r.can_come THEN p.phone END AS \"phone\" "
            + "FROM emergency_responses r JOIN donor_profiles p ON p.id = r.donor_id "
            + "WHERE r.emergency_id = :e", nativeQuery = true)
    List<ResponseView> responses(@Param("e") Long emergencyId);

    interface ResponseView {
        String getFullName();
        boolean getCanCome();
        String getPhone();
    }
}