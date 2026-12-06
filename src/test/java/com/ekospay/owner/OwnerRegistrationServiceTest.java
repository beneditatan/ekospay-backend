package com.ekospay.owner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class OwnerRegistrationServiceTest {
    private final OwnerRepository repository = mock(OwnerRepository.class);
    private final OwnerRegistrationService service = new OwnerRegistrationService(repository);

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

    private OwnerRegistrationRequest request(String lastName) {
        return new OwnerRegistrationRequest(
                "  Benedita  ", lastName, "owner@example.com", "+628123456789"
        );
    }
}
