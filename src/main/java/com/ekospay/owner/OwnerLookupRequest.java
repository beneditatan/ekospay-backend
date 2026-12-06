package com.ekospay.owner;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

record OwnerLookupRequest(@NotBlank @Email String email) {
}
