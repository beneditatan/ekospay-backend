package com.ekospay.property;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PropertyRegistrationServiceTest {
    private final UUID ownerId = UUID.randomUUID();
    private final PropertyRegistrationRequest request =
            new PropertyRegistrationRequest("Melati", "Jl. Melati 12A", "West Java", "Depok", "16415", null);
    private final PropertyRepository repository = mock(PropertyRepository.class);
    private final PropertyRegistrationService service = new PropertyRegistrationService(repository);

    @DisplayName("Generates an ID and returns the persisted property")
    @Test
    void generatesAnIdAndReturnsThePersistedProperty() {
        when(repository.insert(any(), eq(ownerId), eq(request))).thenAnswer(invocation -> Optional.of(
                new RegisteredProperty(invocation.getArgument(0), ownerId, request.name(), request.address(),
                        request.province(), request.city(), request.postalCode(), request.phoneNumber(),
                        "BOARDING_HOUSE", "Asia/Jakarta", "IDR")));

        var result = service.register(ownerId, request);

        var id = ArgumentCaptor.forClass(UUID.class);
        verify(repository).insert(id.capture(), eq(ownerId), eq(request));
        assertThat(id.getValue()).isNotNull().isEqualTo(result.id());
        assertThat(result.ownerId()).isEqualTo(ownerId);
        assertThat(result.currency()).isEqualTo("IDR");
    }

    @DisplayName("Reports an unknown owner when no row was inserted")
    @Test
    void reportsAnUnknownOwnerWhenNoRowWasInserted() {
        when(repository.insert(any(), eq(ownerId), eq(request))).thenReturn(Optional.empty());
        assertThrows(OwnerNotFoundException.class, () -> service.register(ownerId, request));
    }
}
