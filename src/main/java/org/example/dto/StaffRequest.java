package org.example.dto;

import jakarta.validation.constraints.*;

public record StaffRequest(
        @NotBlank @Email String email,
        @NotBlank @Size(min = 9) String password,
        boolean canVerify,
        boolean canManageStock,
        boolean canTransfer) {
}