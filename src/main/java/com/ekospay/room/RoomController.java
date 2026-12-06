package com.ekospay.room;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/properties/{propertyId}/rooms")
class RoomController {
    private final RoomRegistrationService service;
    private final RoomRegistrationValidator validator;

    RoomController(RoomRegistrationService service, RoomRegistrationValidator validator) {
        this.service = service;
        this.validator = validator;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RoomRegistrationResponse register(@PathVariable UUID propertyId, @RequestBody RoomRegistrationPayload payload) {
        return new RoomRegistrationResponse(service.registerAll(propertyId, validator.validate(payload)));
    }
}
