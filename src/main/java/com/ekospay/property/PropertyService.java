package com.ekospay.property;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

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

    List<RegisteredProperty> listByOwner(UUID ownerId) {
        var properties = repository.findByOwnerId(ownerId);
        if (properties.isEmpty() && !repository.ownerExists(ownerId)) {
            throw new OwnerNotFoundException(ownerId);
        }
        return properties;
    }

    RegisteredProperty get(UUID propertyId) {
        return repository.findById(propertyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Property not found."));
    }
}
