package com.ekospay.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.server.ResponseStatusException;

class RoomServiceTest {
    private final UUID propertyId = UUID.randomUUID();
    private final RoomRepository repository = mock(RoomRepository.class);
    private final RoomService service = new RoomService(repository);
    private final RoomRegistrationRequest first = room("001");
    private final RoomRegistrationRequest second = room("002");
    private final RoomRegistrationRequest third = room("003");

    @DisplayName("Returns an empty list for an existing property")
    @Test
    void returnsEmptyListForKnownProperty() {
        when(repository.findByPropertyId(propertyId)).thenReturn(List.of());
        when(repository.propertyExists(propertyId)).thenReturn(true);
        assertThat(service.listByProperty(propertyId)).isEmpty();
    }

    @DisplayName("Reports an unknown property instead of an empty room list")
    @Test
    void reportsUnknownPropertyForList() {
        when(repository.findByPropertyId(propertyId)).thenReturn(List.of());
        assertThrows(PropertyNotFoundException.class, () -> service.listByProperty(propertyId));
    }

    @DisplayName("Reports 404 when no room matches the requested UUID")
    @Test
    void reportsUnknownRoom() {
        var roomId = UUID.randomUUID();
        when(repository.findById(roomId)).thenReturn(Optional.empty());
        var failure = assertThrows(ResponseStatusException.class, () -> service.get(roomId));
        assertThat(failure.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @DisplayName("Inserts each room with a unique ID and returns results in order")
    @Test
    void insertsEachRoomWithItsOwnIdAndReturnsResultsInOrder() {
        when(repository.propertyExists(propertyId)).thenReturn(true);
        when(repository.insert(any(), eq(propertyId), any())).thenAnswer(invocation -> {
            RoomRegistrationRequest request = invocation.getArgument(2);
            return Optional.of(new RegisteredRoom(invocation.getArgument(0), propertyId, request.roomNumber(),
                    null, 10, null, RoomStatus.VACANT));
        });

        var result = service.registerAll(propertyId, List.of(first, second));

        var ids = ArgumentCaptor.forClass(UUID.class);
        var order = inOrder(repository);
        order.verify(repository).propertyExists(propertyId);
        order.verify(repository).insert(ids.capture(), eq(propertyId), eq(first));
        order.verify(repository).insert(ids.capture(), eq(propertyId), eq(second));
        assertThat(ids.getAllValues()).doesNotContainNull().doesNotHaveDuplicates();
        assertThat(result).extracting(RegisteredRoom::id).containsExactlyElementsOf(ids.getAllValues());
        assertThat(result).extracting(RegisteredRoom::roomNumber).containsExactly("001", "002");
    }

    @DisplayName("Reports all duplicate room indexes after trimming without calling the repository")
    @Test
    void reportsAllDuplicateIndexesAfterTrimmingWithoutCallingRepository() {
        var error = conflictFor(List.of(first, second, room(" 001 "), room(" 002 ")));
        assertThat(errors(error)).extracting(RoomEntryError::index).containsExactly(0, 1, 2, 3);
        verifyNoInteractions(repository);
    }

    @DisplayName("Reports existing room numbers at their original request indexes")
    @Test
    void reportsAllExistingRoomNumbersAtTheirOriginalIndexes() {
        when(repository.propertyExists(propertyId)).thenReturn(true);
        when(repository.insert(any(), eq(propertyId), eq(first))).thenReturn(Optional.empty());
        when(repository.insert(any(), eq(propertyId), eq(second))).thenReturn(Optional.of(
                new RegisteredRoom(UUID.randomUUID(), propertyId, "002", null, 10, null, RoomStatus.VACANT)));
        when(repository.insert(any(), eq(propertyId), eq(third))).thenReturn(Optional.empty());

        var error = conflictFor(List.of(first, second, third));
        assertThat(errors(error)).extracting(RoomEntryError::index).containsExactly(0, 2);
        assertThat(errors(error)).extracting(RoomEntryError::field).containsOnly("roomNumber");
    }

    @DisplayName("Rejects missing property before any insert")
    @Test
    void rejectsMissingPropertyBeforeAnyInsert() {
        when(repository.propertyExists(propertyId)).thenReturn(false);
        assertThrows(PropertyNotFoundException.class, () -> service.registerAll(propertyId, List.of(first)));
        verify(repository).propertyExists(propertyId);
        verifyNoMoreInteractions(repository);
    }

    @DisplayName("Reports a missing property if it disappears before insert")
    @Test
    void reportsNotFoundIfPropertyDisappearsBeforeInsert() {
        when(repository.propertyExists(propertyId)).thenReturn(true, false);
        when(repository.insert(any(), eq(propertyId), eq(first))).thenReturn(Optional.empty());

        assertThrows(PropertyNotFoundException.class, () -> service.registerAll(propertyId, List.of(first)));
    }

    private ErrorResponseException conflictFor(List<RoomRegistrationRequest> requests) {
        var error = assertThrows(ErrorResponseException.class, () -> service.registerAll(propertyId, requests));
        assertThat(error.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        return error;
    }

    private static List<RoomEntryError> errors(ErrorResponseException error) {
        return ((List<?>) error.getBody().getProperties().get("errors")).stream()
                .map(RoomEntryError.class::cast).toList();
    }

    private static RoomRegistrationRequest room(String number) {
        return new RoomRegistrationRequest(number, null, BigDecimal.TEN, null);
    }
}
