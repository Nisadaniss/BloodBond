package org.example.dto;

import jakarta.validation.constraints.*;
import org.example.enums.BloodGroup;
import java.time.LocalDate;

public record DonorProfileRequest(
        @NotBlank @Size(max = 100) String fullName,
        @Size(max = 20) String phone,
        @NotNull @Past LocalDate birthDate,
        @NotNull BloodGroup bloodGroup,
        @Positive int weightKg,
        @NotBlank @Size(max = 50) String city,
        boolean brotherhoodConsent) {
}