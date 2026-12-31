package org.example.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CampaignRequest(
        @NotBlank @Size(max = 150) String title,
        @NotNull @Future LocalDate eventDate,
        @Positive int capacity) {
}