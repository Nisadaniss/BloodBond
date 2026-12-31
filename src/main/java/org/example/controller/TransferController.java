package org.example.controller;

import org.example.entity.BloodTransfer;
import org.example.enums.*;
import org.example.service.TransferService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/hospital/transfers")
public class TransferController {
    private final TransferService service;

    public TransferController(TransferService service) {
        this.service = service;
    }

    @PostMapping
    public BloodTransfer create(Authentication auth,
                                @RequestParam("fromHospitalId") Long fromId,
                                @RequestParam("bloodGroup") BloodGroup group,
                                @RequestParam("component") BloodComponent component,
                                @RequestParam("units") int units) {
        return service.create(auth.getName(), fromId, group, component, units);
    }

    @GetMapping
    public List<BloodTransfer> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @PutMapping("/{id}/approve")
    public BloodTransfer approve(Authentication auth, @PathVariable("id") Long id) {
        return service.approve(auth.getName(), id);
    }

    @PutMapping("/{id}/reject")
    public BloodTransfer reject(Authentication auth, @PathVariable("id") Long id) {
        return service.reject(auth.getName(), id);
    }
}