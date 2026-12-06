package com.ekospay.room;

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
@RequestMapping("/api/v1/rooms")
class RoomController {
    private final RoomService service;
    private final RoomRegistrationValidator validator;
    private final boolean readsAvailable;

    RoomController(RoomService service, RoomRegistrationValidator validator, Environment environment) {
        this.service = service;
        this.validator = validator;
        this.readsAvailable = environment.acceptsProfiles(Profiles.of("(dev | test) & !prod & !production"));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RoomRegistrationResponse register(@RequestParam UUID propertyId, @RequestBody RoomRegistrationPayload payload) {
        return new RoomRegistrationResponse(service.registerAll(propertyId, validator.validate(payload)));
    }

    @GetMapping
    List<RegisteredRoom> list(@RequestParam UUID propertyId) {
        requireReadProfile();
        return service.listByProperty(propertyId);
    }

    @GetMapping("/{roomId}")
    RegisteredRoom get(@PathVariable UUID roomId) {
        requireReadProfile();
        return service.get(roomId);
    }

    private void requireReadProfile() {
        if (!readsAvailable) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }
}
