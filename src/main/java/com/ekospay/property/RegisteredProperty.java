package com.ekospay.property;

import java.util.UUID;

record RegisteredProperty(UUID id, UUID ownerId, String name, String address, String province,
                          String city, String postalCode, String phoneNumber, String propertyType,
                          String timeZone, String currency) {}
