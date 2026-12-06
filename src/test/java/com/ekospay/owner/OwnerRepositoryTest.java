package com.ekospay.owner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.sql.Types;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.simple.JdbcClient;

class OwnerRepositoryTest {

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
