package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.AppointmentRequest;
import org.example.entity.BloodDonation;
import org.example.service.DonationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/donations")
public class DonationController {
    private final DonationService service;

    public DonationController(DonationService service) {
        this.service = service;
    }

    @PostMapping
    public BloodDonation create(Authentication auth, @Valid @RequestBody AppointmentRequest request) {
        return service.create(auth.getName(), request);
    }

    @GetMapping
    public List<BloodDonation> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @PutMapping("/{id}/cancel")
    public BloodDonation cancel(Authentication auth, @PathVariable("id") Long id) {
        return service.cancel(auth.getName(), id);
    }
}