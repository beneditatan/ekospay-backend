package com.ekospay.owner;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record OwnerRegistrationRequest(
        @NotBlank String firstName,
        String lastName,
        @NotBlank @Email String email,
        @NotBlank @Pattern(regexp = "\\+[1-9][0-9]{1,14}",
                message = "must use international format, for example +628123456789")
        String phoneNumber
) {
}
