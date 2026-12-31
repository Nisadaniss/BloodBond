package org.example.controller;

import org.example.repository.EmergencyRequestRepository.ResponseView;
import org.example.service.EmergencyResponseService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class EmergencyController {
    private final EmergencyResponseService service;

    public EmergencyController(EmergencyResponseService service) {
        this.service = service;
    }

    @PostMapping("/api/emergencies/{requestId}/respond")
    public String respond(Authentication auth, @PathVariable("requestId") Long requestId,
                          @RequestParam("canCome") boolean canCome) {
        service.respond(auth.getName(), requestId, canCome);
        return "Yanıt kaydedildi";
    }

    @GetMapping("/api/hospital/requests/{requestId}/responses")
    public List<ResponseView> list(Authentication auth,
                                   @PathVariable("requestId") Long requestId) {
        return service.list(auth.getName(), requestId);
    }
}