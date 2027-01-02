package org.example.controller;

import org.example.entity.BloodDonation;
import org.example.entity.BloodStock;
import org.example.enums.BloodGroup;
import org.example.service.HospitalDonationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/hospital")
public class HospitalController {
    private final HospitalDonationService service;

    public HospitalController(HospitalDonationService service) {
        this.service = service;
    }

    @PutMapping("/donations/{id}/approve")
    public BloodDonation approve(Authentication auth, @PathVariable("id") Long id,
                                 @RequestParam("bloodGroup") BloodGroup bloodGroup) {
        return service.approve(auth.getName(), id, bloodGroup);
    }

    @PutMapping("/donations/{id}/reject")
    public BloodDonation reject(Authentication auth, @PathVariable("id") Long id,
                                @RequestParam("reason") String reason) {
        return service.reject(auth.getName(), id, reason);
    }

    @PostMapping("/stock/{id}/remove")
    public BloodStock removeStock(Authentication auth, @PathVariable("id") Long id,
                                  @RequestParam("units") int units,
                                  @RequestParam("reason") String reason) {
        return service.removeStock(auth.getName(), id, units, reason);
    }

    @GetMapping("/stock")
    public List<BloodStock> stock(Authentication auth) {
        return service.stock(auth.getName());
    }
}