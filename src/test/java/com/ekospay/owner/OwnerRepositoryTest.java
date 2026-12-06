package com.ekospay.owner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Types;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.simple.JdbcClient;

class OwnerRepositoryTest {

    @DisplayName("Binds the email for a case-insensitive lookup and returns the optional result")
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @SuppressWarnings("unchecked")
    void findsOwnerByEmail(boolean found) {
        JdbcClient jdbc = mock(JdbcClient.class);
        var statement = mock(JdbcClient.StatementSpec.class, Answers.RETURNS_SELF);
        JdbcClient.MappedQuerySpec<OwnerProfile> query = mock(JdbcClient.MappedQuerySpec.class);
        when(jdbc.sql(anyString())).thenReturn(statement);
        when(statement.query(OwnerProfile.class)).thenReturn(query);
        var owner = new OwnerProfile(UUID.randomUUID(), "Demo", null, "owner@example.com", "+628123456789");
        var expected = found ? Optional.of(owner) : Optional.<OwnerProfile>empty();
        when(query.optional()).thenReturn(expected);

        assertThat(new OwnerRepository(jdbc).findByEmail("OWNER@example.com")).isEqualTo(expected);

        var sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).sql(sql.capture());
        assertThat(sql.getValue()).contains("WHERE LOWER(email) = LOWER(:email)");
        verify(statement).param("email", "OWNER@example.com");
    }

    @DisplayName("Binds owner fields and reports whether a row was inserted")
    @ParameterizedTest
    @CsvSource({"1, true", "0, false"})
    void bindsOwnerFieldsAndReportsWhetherARowWasInserted(int rowsUpdated, boolean inserted) {
        JdbcClient jdbcClient = mock(JdbcClient.class);
        JdbcClient.StatementSpec statement = mock(JdbcClient.StatementSpec.class, Answers.RETURNS_SELF);
        when(jdbcClient.sql(anyString())).thenReturn(statement);
        when(statement.update()).thenReturn(rowsUpdated);
        OwnerProfile owner = new OwnerProfile(
                UUID.randomUUID(), "Benedita", null, "owner@example.com", "+628123456789"
        );

        assertThat(new OwnerRepository(jdbcClient).insert(owner)).isEqualTo(inserted);

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbcClient).sql(sql.capture());
        assertThat(sql.getValue()).contains("INSERT INTO owners", "ON CONFLICT (LOWER(email)) DO NOTHING");
        verify(statement).param("id", owner.id());
        verify(statement).param("firstName", owner.firstName());
        verify(statement).param("lastName", null, Types.VARCHAR);
        verify(statement).param("email", owner.email());
        verify(statement).param("phoneNumber", owner.phoneNumber());
        verify(statement).update();
    }
}
