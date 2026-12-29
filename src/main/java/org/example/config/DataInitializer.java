package org.example.config;

import org.example.entity.User;
import org.example.enums.Role;
import org.example.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner seedHospital(UserRepository repository, PasswordEncoder encoder) {
        return args -> {
            if (!repository.existsByEmail("hastane@test.com")) {
                repository.save(new User("hastane@test.com",
                        encoder.encode("Hastane123!"), Role.HOSPITAL));
            }
        };
    }
}