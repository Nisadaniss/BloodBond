package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.CampaignRequest;
import org.example.entity.Campaign;
import org.example.service.CampaignService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class CampaignController {
    private final CampaignService service;

    public CampaignController(CampaignService service) {
        this.service = service;
    }

    @PostMapping("/api/hospital/campaigns")
    public Campaign create(Authentication auth, @Valid @RequestBody CampaignRequest body) {
        return service.create(auth.getName(), body);
    }

    @GetMapping("/api/campaigns")
    public List<Campaign> list() {
        return service.list();
    }

    @PostMapping("/api/campaigns/{id}/participation")
    public String join(Authentication auth, @PathVariable("id") Long id) {
        service.join(auth.getName(), id);
        return "Kampanyaya katıldın";
    }

    @DeleteMapping("/api/campaigns/{id}/participation")
    public String leave(Authentication auth, @PathVariable("id") Long id) {
        service.leave(auth.getName(), id);
        return "Kampanyadan ayrıldın";
    }
}