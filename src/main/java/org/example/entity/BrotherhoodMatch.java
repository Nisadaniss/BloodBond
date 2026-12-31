package org.example.entity;

import jakarta.persistence.*;
import org.example.enums.MatchStatus;

@Entity
@Table(name = "brotherhood_matches")
public class BrotherhoodMatch {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "donor1_id")
    private Long donor1Id;
    @Column(name = "donor2_id")
    private Long donor2Id;
    @Column(name = "donor1_approved")
    private boolean donor1Approved;
    @Column(name = "donor2_approved")
    private boolean donor2Approved;
    @Enumerated(EnumType.STRING)
    private MatchStatus status;

    protected BrotherhoodMatch() {
    }

    public BrotherhoodMatch(Long first, Long second) {
        donor1Id = Math.min(first, second);
        donor2Id = Math.max(first, second);
        status = MatchStatus.PENDING;
    }

    public void approve(Long donorId) {
        if (donorId.equals(donor1Id)) donor1Approved = true;
        else donor2Approved = true;
        if (donor1Approved && donor2Approved) status = MatchStatus.ACTIVE;
    }

    public void changeStatus(MatchStatus status) { this.status = status; }

    public boolean includes(Long donorId) {
        return donorId.equals(donor1Id) || donorId.equals(donor2Id);
    }

    public Long partnerOf(Long donorId) {
        return donorId.equals(donor1Id) ? donor2Id : donor1Id;
    }

    public boolean approvedBy(Long donorId) {
        return donorId.equals(donor1Id) ? donor1Approved : donor2Approved;
    }

    public Long getId() { return id; }
    public Long getDonor1Id() { return donor1Id; }
    public Long getDonor2Id() { return donor2Id; }
    public MatchStatus getStatus() { return status; }
}