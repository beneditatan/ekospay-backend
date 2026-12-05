package com.ekospay.room;

import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class RoomRegistrationService {
    private final RoomRepository repository;

    RoomRegistrationService(RoomRepository repository) {
        this.repository = repository;
    }

    RegisteredRoom register(UUID propertyId, RoomRegistrationRequest request) {
        return repository.insert(UUID.randomUUID(), propertyId, request).orElseThrow(() -> {
            if (!repository.propertyExists(propertyId)) {
                return new PropertyNotFoundException(propertyId);
            }
            return new RoomNumberAlreadyExistsException();
        });
    }
}
