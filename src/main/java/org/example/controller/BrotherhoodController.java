package org.example.controller;

import org.example.dto.BrotherView;
import org.example.enums.MatchStatus;
import org.example.service.BrotherhoodService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/brotherhood")
public class BrotherhoodController {
    private final BrotherhoodService service;

    public BrotherhoodController(BrotherhoodService service) {
        this.service = service;
    }

    @PostMapping("/match")
    public String match(Authentication auth) {
        return "Yeni teklif sayısı: " + service.match(auth.getName());
    }

    @PostMapping("/alert")
    public String alert(Authentication auth) {
        return "Bildirim gönderilen kan kardeşi sayısı: " + service.alert(auth.getName());
    }

    @GetMapping
    public List<BrotherView> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @PutMapping("/{id}/accept")
    public MatchStatus accept(Authentication auth, @PathVariable("id") Long id) {
        return service.accept(auth.getName(), id);
    }

    @PutMapping("/{id}/reject")
    public MatchStatus reject(Authentication auth, @PathVariable("id") Long id) {
        return service.reject(auth.getName(), id);
    }

    @PutMapping("/{id}/end")
    public MatchStatus end(Authentication auth, @PathVariable("id") Long id) {
        return service.end(auth.getName(), id);
    }
}