package com.ekospay.property;

import jakarta.validation.constraints.NotBlank;

record PropertyRegistrationRequest(
        @NotBlank String name,
        @NotBlank String address,
        @NotBlank String province,
        @NotBlank String city,
        @NotBlank String postalCode,
        String phoneNumber
) {}
