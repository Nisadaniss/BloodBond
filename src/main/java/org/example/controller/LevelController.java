package org.example.controller;

import org.example.enums.DonorLevel;
import org.example.service.LevelService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
public class LevelController {
    private final LevelService service;

    public LevelController(LevelService service) {
        this.service = service;
    }

    @GetMapping("/api/donors/me/level")
    public DonorLevel level(Authentication auth) {
        return service.myLevel(auth.getName());
    }
}