package org.example.repository;

import jakarta.persistence.LockModeType;
import org.example.entity.Campaign;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Campaign> findLockedById(Long id);

    @Query(value = "SELECT COUNT(*) FROM campaign_participants WHERE campaign_id = :c",
            nativeQuery = true)
    long participantCount(@Param("c") Long campaignId);

    @Query(value = "SELECT COUNT(*) FROM campaign_participants "
            + "WHERE campaign_id = :c AND donor_id = :d", nativeQuery = true)
    long joined(@Param("c") Long campaignId, @Param("d") Long donorId);

    @Modifying
    @Query(value = "INSERT INTO campaign_participants (campaign_id, donor_id) VALUES (:c, :d)",
            nativeQuery = true)
    void join(@Param("c") Long campaignId, @Param("d") Long donorId);

    @Modifying
    @Query(value = "DELETE FROM campaign_participants WHERE campaign_id = :c AND donor_id = :d",
            nativeQuery = true)
    int leave(@Param("c") Long campaignId, @Param("d") Long donorId);
}