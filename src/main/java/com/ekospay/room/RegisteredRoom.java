package com.ekospay.room;

import java.util.UUID;

record RegisteredRoom(UUID id, UUID propertyId, String roomNumber, String floor,
                      long baseMonthlyRate, String description, RoomStatus status) {}
