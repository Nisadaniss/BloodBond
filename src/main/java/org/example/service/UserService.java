package org.example.service;

import org.example.entity.User;
import org.example.enums.Role;
import org.example.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository repository;
    private final PasswordEncoder encoder;

    public UserService(UserRepository repository, PasswordEncoder encoder) {
        this.repository = repository;
        this.encoder = encoder;
    }

    public User register(String email, String password, Role role) {
        if (role != Role.DONOR) {
            throw new IllegalArgumentException("Yalnızca bağışçı kaydı yapılabilir");
        }
        if (repository.existsByEmail(email)) {
            throw new IllegalArgumentException("Bu e-posta zaten kayıtlı");
        }
        return repository.save(new User(email, encoder.encode(password), role));
    }
}