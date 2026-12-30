package org.example.service;

import org.example.dto.DonorProfileRequest;
import org.example.entity.DonorProfile;
import org.example.repository.DonorProfileRepository;
import org.example.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class DonorProfileService {
    private final DonorProfileRepository profiles;
    private final UserRepository users;

    public DonorProfileService(DonorProfileRepository profiles, UserRepository users) {
        this.profiles = profiles;
        this.users = users;
    }

    public DonorProfile save(String email, DonorProfileRequest request) {
        Long userId = userId(email);
        DonorProfile profile = profiles.findByUserId(userId)
                .orElseGet(() -> new DonorProfile(userId));
        profile.update(request);
        return profiles.save(profile);
    }

    public DonorProfile get(String email) {
        return profiles.findByUserId(userId(email))
                .orElseThrow(() -> new IllegalArgumentException("Profil henüz oluşturulmamış"));
    }

    private Long userId(String email) {
        return users.findByEmail(email).orElseThrow().getId();
    }
}