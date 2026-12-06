package com.ekospay.property;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Types;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.simple.JdbcClient;

class PropertyRepositoryTest {
    private final JdbcClient jdbc = mock(JdbcClient.class);
    private final JdbcClient.StatementSpec statement = mock(JdbcClient.StatementSpec.class, Answers.RETURNS_SELF);
    private final PropertyRepository repository = new PropertyRepository(jdbc);

    @BeforeEach
    void stubStatement() {
        when(jdbc.sql(anyString())).thenReturn(statement);
    }

    @DisplayName("Binds property fields and returns the insert outcome")
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @SuppressWarnings("unchecked")
    void bindsPropertyFieldsAndReturnsTheInsertOutcome(boolean inserted) {
        var id = UUID.randomUUID();
        var ownerId = UUID.randomUUID();
        var request = new PropertyRegistrationRequest("Melati", "Jl. Melati 12A", "West Java", "Depok", "16415", null);
        JdbcClient.MappedQuerySpec<RegisteredProperty> query = mock(JdbcClient.MappedQuerySpec.class);
        when(statement.query(RegisteredProperty.class)).thenReturn(query);
        var property = new RegisteredProperty(id, ownerId, request.name(), request.address(),
                request.province(), request.city(), request.postalCode(), null, "BOARDING_HOUSE", "Asia/Jakarta", "IDR");
        var expected = inserted ? Optional.of(property) : Optional.<RegisteredProperty>empty();
        when(query.optional()).thenReturn(expected);

        assertThat(repository.insert(id, ownerId, request)).isEqualTo(expected);

        var sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).sql(sql.capture());
        assertThat(sql.getValue()).contains("INSERT INTO properties", "FROM owners WHERE id = :ownerId", "RETURNING");
        verify(statement).param("id", id);
        verify(statement).param("ownerId", ownerId);
        verify(statement).param("name", request.name());
        verify(statement).param("address", request.address());
        verify(statement).param("province", request.province());
        verify(statement).param("city", request.city());
        verify(statement).param("postalCode", request.postalCode());
        verify(statement).param("phoneNumber", null, Types.VARCHAR);
    }
}
