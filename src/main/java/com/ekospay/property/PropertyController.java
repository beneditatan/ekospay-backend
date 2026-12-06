package com.ekospay.property;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/properties")
class PropertyController {
    private final PropertyService service;
    private final boolean readsAvailable;

    PropertyController(PropertyService service, Environment environment) {
        this.service = service;
        this.readsAvailable = environment.acceptsProfiles(Profiles.of("(dev | test) & !prod & !production"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RegisteredProperty register(@RequestParam UUID ownerId, @Valid @RequestBody PropertyRegistrationRequest request) {
        return service.register(ownerId, request);
    }

    @GetMapping
    List<RegisteredProperty> list(@RequestParam UUID ownerId) {
        requireReadProfile();
        return service.listByOwner(ownerId);
    }

    @GetMapping("/{propertyId}")
    RegisteredProperty get(@PathVariable UUID propertyId) {
        requireReadProfile();
        return service.get(propertyId);
    }

    private void requireReadProfile() {
        if (!readsAvailable) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
