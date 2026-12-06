package com.ekospay.property;

import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class PropertyService {
    private final PropertyRepository repository;

    PropertyService(PropertyRepository repository) {
        this.repository = repository;
    }

    RegisteredProperty register(UUID ownerId, PropertyRegistrationRequest request) {
        return repository.insert(UUID.randomUUID(), ownerId, request)
                .orElseThrow(() -> new OwnerNotFoundException(ownerId));
    }
}
