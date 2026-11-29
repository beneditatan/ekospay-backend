package com.ekospay.owner;

import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class OwnerRegistrationService {
    private final OwnerRepository repository;

    OwnerRegistrationService(OwnerRepository repository) {
        this.repository = repository;
    }

    OwnerProfile register(OwnerRegistrationRequest request) {
        String lastName = request.lastName();
        OwnerProfile owner = new OwnerProfile(
                UUID.randomUUID(),
                request.firstName().strip(),
                lastName == null || lastName.isBlank() ? null : lastName.strip(),
                request.email(),
                request.phoneNumber()
        );
        if (!repository.insert(owner)) {
            throw new OwnerEmailAlreadyExistsException();
        }
        return owner;
    }
}
