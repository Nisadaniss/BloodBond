package org.example.controller;

import org.example.entity.Notification;
import org.example.service.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {
    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping
    public List<Notification> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @PutMapping("/{id}/read")
    public Notification read(Authentication auth, @PathVariable("id") Long id) {
        return service.markRead(auth.getName(), id);
    }
}