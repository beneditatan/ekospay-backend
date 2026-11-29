package com.ekospay.owner;

import java.util.UUID;

public record OwnerProfile(UUID id, String firstName, String lastName, String email, String phoneNumber) {
}
