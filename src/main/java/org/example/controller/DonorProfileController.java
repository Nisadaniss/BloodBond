package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.DonorProfileRequest;
import org.example.entity.DonorProfile;
import org.example.service.DonorProfileService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/donors/me")
public class DonorProfileController {
    private final DonorProfileService service;

    public DonorProfileController(DonorProfileService service) {
        this.service = service;
    }

    @GetMapping
    public DonorProfile get(Authentication auth) {
        return service.get(auth.getName());
    }

    @PutMapping
    public DonorProfile save(Authentication auth, @Valid @RequestBody DonorProfileRequest request) {
        return service.save(auth.getName(), request);
    }
}