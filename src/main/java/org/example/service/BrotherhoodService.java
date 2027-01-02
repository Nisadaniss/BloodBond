package org.example.service;

import org.example.dto.BrotherView;
import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class BrotherhoodService {
    private final BrotherhoodRepository matches;
    private final DonorProfileRepository donors;
    private final BloodDonationRepository donations;
    private final NotificationRepository notifications;
    private final DonorProfileService profiles;

    public BrotherhoodService(BrotherhoodRepository matches, DonorProfileRepository donors,
                              BloodDonationRepository donations, NotificationRepository notifications,
                              DonorProfileService profiles) {
        this.matches = matches;
        this.donors = donors;
        this.donations = donations;
        this.notifications = notifications;
        this.profiles = profiles;
    }

    @Transactional
    public int match(String email) {
        return matchFor(profiles.get(email));
    }

    @Transactional
    public int matchFor(DonorProfile me) {
        if (!eligible(me)) return 0;
        int created = 0;
        for (DonorProfile other : donors.findAll()) {
            if (other.getId().equals(me.getId())
                    || !other.getCity().equalsIgnoreCase(me.getCity())
                    || !eligible(other)
                    || matches.existsByDonor1IdAndDonor2Id(
                    Math.min(me.getId(), other.getId()),
                    Math.max(me.getId(), other.getId()))) {
                continue;
            }
            matches.save(new BrotherhoodMatch(me.getId(), other.getId()));
            notify(me, "Yeni kan kardeşliği teklifin var");
            notify(other, "Yeni kan kardeşliği teklifin var");
            created++;
        }
        return created;
    }

    private boolean eligible(DonorProfile d) {
        return d.isBrotherhoodConsent()
                && donations.countByDonorIdAndStatus(d.getId(), DonationStatus.APPROVED) >= 2
                && matches.countFor(d.getId(), MatchStatus.ACTIVE) < 5;
    }

    public List<BrotherView> list(String email) {
        Long me = profiles.get(email).getId();
        return matches.findByDonor1IdOrDonor2Id(me, me).stream()
                .filter(m -> m.getStatus() == MatchStatus.PENDING
                        || m.getStatus() == MatchStatus.ACTIVE)
                .map(m -> {
                    DonorProfile p = donors.findById(m.partnerOf(me)).orElseThrow();
                    return new BrotherView(m.getId(), m.getStatus(), p.getFullName(),
                            p.getCity(), p.getBloodGroup(), m.approvedBy(me));
                })
                .toList();
    }

    @Transactional
    public MatchStatus accept(String email, Long id) {
        Long me = profiles.get(email).getId();
        BrotherhoodMatch m = find(me, id, MatchStatus.PENDING);
        DonorProfile first = donors.findLockedById(m.getDonor1Id()).orElseThrow();
        DonorProfile second = donors.findLockedById(m.getDonor2Id()).orElseThrow();
        if (!eligible(first) || !eligible(second)
                || !first.getCity().equalsIgnoreCase(second.getCity())) {
            throw new IllegalArgumentException("Kardeşlik şartları sağlanmıyor");
        }
        m.approve(me);
        return m.getStatus();
    }

    @Transactional
    public MatchStatus reject(String email, Long id) {
        BrotherhoodMatch m = find(profiles.get(email).getId(), id, MatchStatus.PENDING);
        m.changeStatus(MatchStatus.REJECTED);
        return m.getStatus();
    }

    @Transactional
    public MatchStatus end(String email, Long id) {
        BrotherhoodMatch m = find(profiles.get(email).getId(), id, MatchStatus.ACTIVE);
        m.changeStatus(MatchStatus.ENDED);
        return m.getStatus();
    }

    @Transactional
    public int alert(String email) {
        DonorProfile me = donors.findLockedById(profiles.get(email).getId()).orElseThrow();
        // Kilit beklenirken başka bir istek bildirim göndermiş olabilir
        donors.refresh(me);
        List<BrotherhoodMatch> active = matches.findByDonor1IdOrDonor2Id(me.getId(), me.getId())
                .stream()
                .filter(m -> m.getStatus() == MatchStatus.ACTIVE)
                .toList();
        if (active.isEmpty()) {
            throw new IllegalArgumentException("Aktif kan kardeşin yok");
        }
        LocalDateTime now = LocalDateTime.now();
        if (me.getLastBrotherAlertAt() != null
                && me.getLastBrotherAlertAt().isAfter(now.minusHours(24))) {
            throw new IllegalArgumentException("24 saatte yalnızca bir bildirim gönderebilirsin");
        }
        for (BrotherhoodMatch m : active) {
            DonorProfile brother = donors.findById(m.partnerOf(me.getId())).orElseThrow();
            notify(brother, "Kan kardeşin " + me.getFullName() + " acil destek istiyor");
        }
        me.markBrotherAlert(now);
        return active.size();
    }

    private BrotherhoodMatch find(Long me, Long id, MatchStatus expected) {
        BrotherhoodMatch m = matches.findById(id)
                .filter(x -> x.includes(me))
                .orElseThrow(() -> new IllegalArgumentException("Eşleşme bulunamadı"));
        if (m.getStatus() != expected) {
            throw new IllegalArgumentException("Bu işlem şu an yapılamaz");
        }
        return m;
    }

    private void notify(DonorProfile d, String message) {
        notifications.save(new Notification(d.getUserId(), message));
    }
}