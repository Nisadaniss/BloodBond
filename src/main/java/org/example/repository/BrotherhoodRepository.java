package org.example.repository;

import org.example.entity.BrotherhoodMatch;
import org.example.enums.MatchStatus;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface BrotherhoodRepository extends JpaRepository<BrotherhoodMatch, Long> {
    boolean existsByDonor1IdAndDonor2Id(Long donor1Id, Long donor2Id);
    List<BrotherhoodMatch> findByDonor1IdOrDonor2Id(Long donor1Id, Long donor2Id);

    @Query("select count(m) from BrotherhoodMatch m "
            + "where m.status = :status and (m.donor1Id = :donor or m.donor2Id = :donor)")
    long countFor(@Param("donor") Long donorId, @Param("status") MatchStatus status);
}