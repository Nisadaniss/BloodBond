package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.StaffRequest;
import org.example.entity.HospitalStaff;
import org.example.service.StaffService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/hospital/staff")
public class StaffController {
    private final StaffService service;

    public StaffController(StaffService service) {
        this.service = service;
    }

    @PostMapping
    public HospitalStaff create(Authentication auth, @Valid @RequestBody StaffRequest body) {
        return service.create(auth.getName(), body);
    }

    @GetMapping
    public List<HospitalStaff> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @PutMapping("/{id}")
    public HospitalStaff update(Authentication auth, @PathVariable("id") Long id,
                                @RequestParam("canVerify") boolean verify,
                                @RequestParam("canManageStock") boolean stock,
                                @RequestParam("canTransfer") boolean transfer) {
        return service.update(auth.getName(), id, verify, stock, transfer);
    }
}