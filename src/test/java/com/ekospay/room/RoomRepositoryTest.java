package com.ekospay.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import java.math.BigDecimal;
import java.sql.Types;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.simple.JdbcClient;

class RoomRepositoryTest {
    private final JdbcClient jdbc = mock(JdbcClient.class);
    private final RoomRepository repository = new RoomRepository(jdbc);

    @DisplayName("Binds room fields and returns the insert outcome")
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void bindsRoomFieldsAndReturnsTheInsertOutcome(boolean inserted) {
        var id = UUID.randomUUID();
        var propertyId = UUID.randomUUID();
        var request = new RoomRegistrationRequest(" 001 ", null, BigDecimal.valueOf(1500000), "Window");
        var room = new RegisteredRoom(id, propertyId, "001", null, 1500000, "Window", RoomStatus.VACANT);
        var expected = inserted ? Optional.of(room) : Optional.<RegisteredRoom>empty();
        JdbcClient.StatementSpec statement = mock(JdbcClient.StatementSpec.class, Answers.RETURNS_SELF);
        when(jdbc.sql(anyString())).thenReturn(statement);
        stubOptional(statement, RegisteredRoom.class, expected);

        assertThat(repository.insert(id, propertyId, request)).isEqualTo(expected);

        var sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).sql(sql.capture());
        assertThat(sql.getValue()).contains("INSERT INTO rooms", "FROM properties WHERE id = :propertyId",
                "ON CONFLICT ON CONSTRAINT rooms_property_room_number_unique DO NOTHING", "RETURNING");
        verify(statement).param("id", id);
        verify(statement).param("propertyId", propertyId);
        verify(statement).param("roomNumber", "001");
        verify(statement).param("floor", null, Types.VARCHAR);
        verify(statement).param("rate", 1500000L);
        verify(statement).param("description", "Window", Types.VARCHAR);
    }

    @DisplayName("Binds property ID and returns whether the property exists")
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void bindsPropertyIdAndReturnsWhetherThePropertyExists(boolean exists) {
        var propertyId = UUID.randomUUID();
        JdbcClient.StatementSpec statement = mock(JdbcClient.StatementSpec.class, Answers.RETURNS_SELF);
        JdbcClient.MappedQuerySpec<Boolean> query = queryMock();
        when(jdbc.sql("SELECT EXISTS (SELECT 1 FROM properties WHERE id = :propertyId)")).thenReturn(statement);
        when(statement.query(Boolean.class)).thenReturn(query);
        when(query.single()).thenReturn(exists);

        assertThat(repository.propertyExists(propertyId)).isEqualTo(exists);
        verify(statement).param("propertyId", propertyId);
    }

    private static <T> void stubOptional(JdbcClient.StatementSpec statement, Class<T> type, Optional<T> result) {
        JdbcClient.MappedQuerySpec<T> query = queryMock();
        when(statement.query(type)).thenReturn(query);
        when(query.optional()).thenReturn(result);
    }

    @SuppressWarnings("unchecked")
    private static <T> JdbcClient.MappedQuerySpec<T> queryMock() {
        return mock(JdbcClient.MappedQuerySpec.class);
    }
}
