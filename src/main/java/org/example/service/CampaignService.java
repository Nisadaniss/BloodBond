package org.example.service;

import org.example.dto.CampaignRequest;
import org.example.entity.Campaign;
import org.example.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CampaignService {
    private final CampaignRepository campaigns;
    private final UserRepository users;
    private final HospitalRepository hospitals;
    private final DonorProfileService profiles;

    public CampaignService(CampaignRepository campaigns, UserRepository users,
                           HospitalRepository hospitals, DonorProfileService profiles) {
        this.campaigns = campaigns;
        this.users = users;
        this.hospitals = hospitals;
        this.profiles = profiles;
    }

    public Campaign create(String email, CampaignRequest r) {
        Long userId = users.findByEmail(email).orElseThrow().getId();
        Long hospitalId = hospitals.findByUserId(userId).orElseThrow().getId();
        return campaigns.save(new Campaign(hospitalId, r.title(), r.eventDate(), r.capacity()));
    }

    public List<Campaign> list() {
        return campaigns.findAll();
    }

    @Transactional
    public void join(String email, Long id) {
        Long donorId = profiles.get(email).getId();
        Campaign campaign = campaigns.findLockedById(id)
                .orElseThrow(() -> new IllegalArgumentException("Kampanya bulunamadı"));
        if (campaigns.joined(id, donorId) > 0) {
            throw new IllegalArgumentException("Zaten katıldın");
        }
        if (campaigns.participantCount(id) >= campaign.getCapacity()) {
            throw new IllegalArgumentException("Kontenjan dolu");
        }
        campaigns.join(id, donorId);
    }

    @Transactional
    public void leave(String email, Long id) {
        if (campaigns.leave(id, profiles.get(email).getId()) == 0) {
            throw new IllegalArgumentException("Bu kampanyaya katılmamışsın");
        }
    }
}