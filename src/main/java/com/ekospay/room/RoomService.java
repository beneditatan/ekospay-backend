package com.ekospay.room;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.server.ResponseStatusException;

@Service
class RoomService {
    private final RoomRepository repository;

    RoomService(RoomRepository repository) {
        this.repository = repository;
    }

    List<RegisteredRoom> listByProperty(UUID propertyId) {
        var rooms = repository.findByPropertyId(propertyId);
        if (rooms.isEmpty() && !repository.propertyExists(propertyId)) {
            throw new PropertyNotFoundException(propertyId);
        }
        return rooms;
    }

    RegisteredRoom get(UUID roomId) {
        return repository.findById(roomId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Room not found."));
    }

    @Transactional
    public List<RegisteredRoom> registerAll(UUID propertyId, List<RoomRegistrationRequest> requests) {
        Map<String, List<Integer>> indexesByNumber = new HashMap<>();
        for (int index = 0; index < requests.size(); index++) {
            String number = requests.get(index).roomNumber().strip();
            indexesByNumber.computeIfAbsent(number, ignored -> new ArrayList<>()).add(index);
        }
        List<RoomEntryError> duplicates = indexesByNumber.values().stream()
                .filter(indexes -> indexes.size() > 1)
                .flatMap(List::stream)
                .sorted()
                .map(index -> new RoomEntryError(index, "roomNumber", "Duplicate room number in the submission."))
                .toList();
        if (!duplicates.isEmpty()) {
            throw conflict(duplicates);
        }
        if (!repository.propertyExists(propertyId)) {
            throw new PropertyNotFoundException(propertyId);
        }

        List<RegisteredRoom> rooms = new ArrayList<>();
        List<RoomEntryError> conflicts = new ArrayList<>();
        for (int index = 0; index < requests.size(); index++) {
            var room = repository.insert(UUID.randomUUID(), propertyId, requests.get(index));
            if (room.isEmpty()) {
                conflicts.add(new RoomEntryError(index, "roomNumber", "Room number already exists in the property."));
            } else {
                rooms.add(room.get());
            }
        }
        if (!conflicts.isEmpty()) {
            if (!repository.propertyExists(propertyId)) {
                throw new PropertyNotFoundException(propertyId);
            }
            throw conflict(conflicts);
        }
        return rooms;
    }

    private ErrorResponseException conflict(List<RoomEntryError> errors) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "Room numbers conflict.");
        problem.setProperty("errors", errors);
        return new ErrorResponseException(HttpStatus.CONFLICT, problem, null);
    }
}
