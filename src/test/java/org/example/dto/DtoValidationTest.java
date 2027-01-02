package org.example.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.example.enums.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("unit")
class DtoValidationTest {
    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void open() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void close() {
        factory.close();
    }

    private static final LocalDate PAST = LocalDate.of(2000, 1, 1);
    private static final LocalDate FUTURE = LocalDate.of(2999, 1, 1);
    private static final LocalDateTime FUTURE_TIME = FUTURE.atTime(10, 0);

    static Stream<Arguments> ornekler() {
        String uzun = "x".repeat(256);
        return Stream.of(
                Arguments.of(new RegisterRequest("a@test.com", "123456789", Role.DONOR), ""),
                Arguments.of(new RegisterRequest("bozuk", "123456789", Role.DONOR), "email"),
                Arguments.of(new RegisterRequest("", "123456789", Role.DONOR), "email"),
                Arguments.of(new RegisterRequest("a@test.com", "12345678", Role.DONOR), "password"),
                Arguments.of(new RegisterRequest("a@test.com", "123456789", null), "role"),
                Arguments.of(new DonorProfileRequest("Ada", null, PAST, BloodGroup.A_POS, 60, "Elazığ", false), ""),
                Arguments.of(new DonorProfileRequest(" ", null, FUTURE, null, 0, "", false),
                        "birthDate,bloodGroup,city,fullName,weightKg"),
                Arguments.of(new AppointmentRequest(1L, BloodComponent.PLASMA, FUTURE_TIME, true), ""),
                Arguments.of(new AppointmentRequest(null, null, PAST.atStartOfDay(), false),
                        "appointmentAt,component,healthConfirmed,hospitalId"),
                Arguments.of(new BloodRequestCreate(BloodGroup.A_POS, BloodComponent.PLASMA, 1, false, null), ""),
                Arguments.of(new BloodRequestCreate(null, null, 0, true, uzun),
                        "bloodGroup,component,description,units"),
                Arguments.of(new CampaignRequest("K", FUTURE, 1), ""),
                Arguments.of(new CampaignRequest(" ", PAST, 0), "capacity,eventDate,title"),
                Arguments.of(new StaffRequest("p@test.com", "123456789", true, false, false), ""),
                Arguments.of(new StaffRequest("bozuk", "kisa", false, false, false), "email,password"));
    }

    @ParameterizedTest(name = "{index} => hatalı alanlar: [{1}]")
    @MethodSource("ornekler")
    @DisplayName("İstek nesnelerinin doğrulama kuralları")
    void validate_whenIstekVerildi_hataliAlanlarBulunur(Object request, String fields) {
        String actual = validator.validate(request).stream()
                .map(v -> v.getPropertyPath().toString())
                .distinct().sorted().collect(Collectors.joining(","));

        assertEquals(fields, actual);
    }

    @org.junit.jupiter.api.Test
    @org.junit.jupiter.api.DisplayName("Veritabanı sınırını aşan metinler reddedilir")
    void validate_whenMetinCokUzun_ihlalVerir() {
        try (var factory = jakarta.validation.Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            var profile = new DonorProfileRequest("a".repeat(101), "1".repeat(21),
                    java.time.LocalDate.of(1995, 1, 1), org.example.enums.BloodGroup.A_POS, 70,
                    "a".repeat(51), false);
            String email = "a".repeat(60) + "@" + ("b".repeat(60) + ".").repeat(4) + "com";

            org.junit.jupiter.api.Assertions.assertEquals(3, validator.validate(profile).size());
            org.junit.jupiter.api.Assertions.assertFalse(validator.validate(
                    new RegisterRequest(email, "123456789", org.example.enums.Role.DONOR)).isEmpty());
            org.junit.jupiter.api.Assertions.assertFalse(validator.validate(
                    new StaffRequest(email, "123456789", true, false, false)).isEmpty());
        }
    }
}
