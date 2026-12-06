package com.ekospay.owner;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class OwnerService {
    private final OwnerRepository repository;

    OwnerService(OwnerRepository repository) {
        this.repository = repository;
    }

    OwnerProfile lookup(OwnerLookupRequest request) {
        return repository.findByEmail(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found."));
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
