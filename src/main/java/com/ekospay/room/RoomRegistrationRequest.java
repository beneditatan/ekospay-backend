package com.ekospay.room;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

record RoomRegistrationRequest(
        @NotBlank String roomNumber,
        String floor,
        @NotNull @Positive @Digits(integer = 19, fraction = 0) @Max(Long.MAX_VALUE)
        BigDecimal baseMonthlyRate,
        String description
) {}
