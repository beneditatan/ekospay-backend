package com.ekospay.property;

import java.util.UUID;

public class OwnerNotFoundException extends RuntimeException {
    OwnerNotFoundException(UUID ownerId) {
        super("Owner " + ownerId + " was not found.");
    }
}
