package org.example.dto;

import jakarta.validation.constraints.*;
import org.example.enums.Role;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 9) String password,
        @NotNull Role role) {
}