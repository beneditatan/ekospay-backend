package com.ekospay.room;

import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponseException;

@Component
class RoomRegistrationValidator {
    private final Validator validator;

    RoomRegistrationValidator(Validator validator) {
        this.validator = validator;
    }

    List<RoomRegistrationRequest> validate(RoomRegistrationPayload payload) {
        List<RoomRegistrationRequest> requests = payload.rooms();
        if (requests == null || requests.isEmpty()) {
            var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                    "The rooms array must contain at least one room.");
            throw new ErrorResponseException(HttpStatus.BAD_REQUEST, problem, null);
        }
        List<RoomEntryError> errors = new ArrayList<>();
        for (int index = 0; index < requests.size(); index++) {
            validateEntry(requests.get(index), index, errors);
        }
        if (!errors.isEmpty()) {
            var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                    "Invalid room registration request.");
            problem.setProperty("errors", errors);
            throw new ErrorResponseException(HttpStatus.BAD_REQUEST, problem, null);
        }
        return requests;
    }

    private void validateEntry(RoomRegistrationRequest request, int index, List<RoomEntryError> errors) {
        if (request == null) {
            errors.add(new RoomEntryError(index, null, "Expected a room object."));
            return;
        }
        validator.validate(request).stream()
                .sorted(Comparator.comparing(violation -> violation.getPropertyPath().toString()))
                .map(violation -> new RoomEntryError(index, violation.getPropertyPath().toString(),
                        violation.getMessage()))
                .forEach(errors::add);
    }
}
