package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.BloodRequestCreate;
import org.example.entity.BloodRequest;
import org.example.service.BloodRequestService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/hospital/requests")
public class BloodRequestController {
    private final BloodRequestService service;

    public BloodRequestController(BloodRequestService service) {
        this.service = service;
    }

    @PostMapping
    public BloodRequest create(Authentication auth, @Valid @RequestBody BloodRequestCreate body) {
        return service.create(auth.getName(), body);
    }

    @GetMapping
    public List<BloodRequest> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @PutMapping("/{id}/fulfill")
    public BloodRequest fulfill(Authentication auth, @PathVariable("id") Long id) {
        return service.fulfill(auth.getName(), id);
    }

    @PutMapping("/{id}/cancel")
    public BloodRequest cancel(Authentication auth, @PathVariable("id") Long id) {
        return service.cancel(auth.getName(), id);
    }
}