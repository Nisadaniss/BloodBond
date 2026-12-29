package org.example.controller;

import jakarta.validation.Valid;
import org.example.dto.RegisterRequest;
import org.example.entity.User;
import org.example.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) {
        this.service = service;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public String register(@Valid @RequestBody RegisterRequest request) {
        User user = service.register(request.email(), request.password(), request.role());
        return "Kayıt oluşturuldu, id: " + user.getId();
    }

    @GetMapping("/me")
    public String me(Authentication auth) {
        return auth.getName() + " " + auth.getAuthorities();
    }
}