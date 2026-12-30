package org.example.dto;

import jakarta.validation.constraints.*;
import org.example.enums.BloodComponent;
import java.time.LocalDateTime;

public record AppointmentRequest(
        @NotNull Long hospitalId,
        @NotNull BloodComponent component,
        @NotNull @Future LocalDateTime appointmentAt,
        @AssertTrue boolean healthConfirmed) {
}