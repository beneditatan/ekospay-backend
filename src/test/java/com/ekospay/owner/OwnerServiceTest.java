package com.ekospay.owner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class OwnerServiceTest {
    private final OwnerRepository repository = mock(OwnerRepository.class);
    private final OwnerService service = new OwnerService(repository);

    @DisplayName("Generates an ID and persists the normalized owner profile")
    @Test
    void generatesAnIdAndPersistsTheNormalizedProfile() {
        when(repository.insert(any())).thenReturn(true);

        OwnerProfile owner = service.register(request("  Tan  "));

        assertThat(owner.id()).isNotNull();
        assertThat(owner.firstName()).isEqualTo("Benedita");
        assertThat(owner.lastName()).isEqualTo("Tan");
        assertThat(owner.email()).isEqualTo("owner@example.com");
        assertThat(owner.phoneNumber()).isEqualTo("+628123456789");
        verify(repository).insert(owner);
    }

    @DisplayName("Persists a missing or blank last name as null")
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void persistsAnAbsentLastNameAsNull(String lastName) {
        when(repository.insert(any())).thenReturn(true);

        OwnerProfile owner = service.register(request(lastName));

        assertThat(owner.lastName()).isNull();
        verify(repository).insert(owner);
    }

    @DisplayName("Reports an email conflict when no row was inserted")
    @Test
    void reportsAnEmailConflictWhenNoRowWasInserted() {
        when(repository.insert(any())).thenReturn(false);

        assertThatThrownBy(() -> service.register(request(null)))
                .isInstanceOf(OwnerEmailAlreadyExistsException.class);
    }

    @DisplayName("Returns the matching profile without writing to the repository")
    @Test
    void returnsMatchingOwner() {
        var owner = new OwnerProfile(UUID.randomUUID(), "Demo", null, "owner@example.com", "+628123456789");
        when(repository.findByEmail("OWNER@example.com")).thenReturn(Optional.of(owner));
        assertThat(service.lookup(new OwnerLookupRequest("OWNER@example.com"))).isEqualTo(owner);
        verify(repository).findByEmail("OWNER@example.com");
        verifyNoMoreInteractions(repository);
    }

    @DisplayName("Reports not found when the email has no matching profile")
    @Test
    void reportsMissingOwner() {
        when(repository.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.lookup(new OwnerLookupRequest("missing@example.com")))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        failure -> assertThat(failure.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    private OwnerRegistrationRequest request(String lastName) {
        return new OwnerRegistrationRequest(
                "  Benedita  ", lastName, "owner@example.com", "+628123456789"
        );
    }
}
