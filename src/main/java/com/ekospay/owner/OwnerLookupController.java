package com.ekospay.owner;

import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/owners")
@Profile("(dev | test) & !prod & !production")
@ConditionalOnProperty(name = "ekospay.owner-lookup.enabled", havingValue = "true")
class OwnerLookupController {
    private final OwnerService service;

    OwnerLookupController(OwnerService service) {
        this.service = service;
    }

    @PostMapping("/lookup")
    OwnerProfile lookup(@Valid @RequestBody OwnerLookupRequest request) {
        return service.lookup(request);
    }
}
