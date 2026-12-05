package com.ekospay.room;

import java.util.UUID;

public class PropertyNotFoundException extends RuntimeException {
    PropertyNotFoundException(UUID propertyId) {
        super("Property " + propertyId + " was not found.");
    }
}
