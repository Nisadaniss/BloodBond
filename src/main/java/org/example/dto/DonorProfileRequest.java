package org.example.dto;

import jakarta.validation.constraints.*;
import org.example.enums.BloodGroup;
import java.time.LocalDate;

public record DonorProfileRequest(
        @NotBlank String fullName,
        String phone,
        @NotNull @Past LocalDate birthDate,
        @NotNull BloodGroup bloodGroup,
        @Positive int weightKg,
        @NotBlank String city,
        boolean brotherhoodConsent) {
}