package com.ekospay.property;

import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class PropertyRegistrationService {
    private final PropertyRepository repository;

    PropertyRegistrationService(PropertyRepository repository) {
        this.repository = repository;
    }

    RegisteredProperty register(UUID ownerId, PropertyRegistrationRequest request) {
        return repository.insert(UUID.randomUUID(), ownerId, request)
                .orElseThrow(() -> new OwnerNotFoundException(ownerId));
    }
}
