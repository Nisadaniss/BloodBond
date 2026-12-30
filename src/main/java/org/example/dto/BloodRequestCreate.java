package org.example.dto;

import jakarta.validation.constraints.*;
import org.example.enums.*;

public record BloodRequestCreate(
        @NotNull BloodGroup bloodGroup,
        @NotNull BloodComponent component,
        @Positive int units,
        boolean emergency,
        @Size(max = 255) String description) {
}