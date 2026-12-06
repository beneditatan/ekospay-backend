package com.ekospay.room;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.web.ErrorResponseException;

class RoomRegistrationValidatorTest {
    private static final ValidatorFactory FACTORY = Validation.buildDefaultValidatorFactory();
    private final RoomRegistrationValidator validator = new RoomRegistrationValidator(FACTORY.getValidator());

    @AfterAll
    static void closeFactory() {
        FACTORY.close();
    }

    @DisplayName("Accepts valid rooms in input order")
    @Test
    void acceptsValidRoomsInInputOrder() {
        var rooms = List.of(room("001", BigDecimal.ONE), room("002", BigDecimal.valueOf(Long.MAX_VALUE)));
        assertThat(validator.validate(new RoomRegistrationPayload(rooms))).containsExactlyElementsOf(rooms);
    }

    @DisplayName("Rejects missing or empty rooms")
    @ParameterizedTest
    @NullAndEmptySource
    void rejectsMissingOrEmptyRooms(List<RoomRegistrationRequest> rooms) {
        assertThat(failure(rooms).getBody().getDetail()).contains("at least one room");
    }

    @DisplayName("Reports an invalid monthly rate at the original room index")
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"0", "-1", "100.00000000000000001", "9223372036854775808"})
    void reportsInvalidRateAtItsInputIndex(String rate) {
        var error = failure(List.of(room("001", BigDecimal.TEN),
                room("002", rate == null ? null : new BigDecimal(rate))));
        assertThat(errors(error)).isNotEmpty().allSatisfy(entry -> {
            assertThat(entry.index()).isEqualTo(1);
            assertThat(entry.field()).isEqualTo("baseMonthlyRate");
        });
    }

    @DisplayName("Aggregates errors across entries and orders fields within each entry")
    @Test
    void aggregatesErrorsAcrossEntriesAndOrdersFieldsWithinEachEntry() {
        var error = failure(Arrays.asList(room("001", BigDecimal.TEN), null, room(" ", null)));
        assertThat(errors(error)).extracting(RoomEntryError::index).containsExactly(1, 2, 2);
        assertThat(errors(error)).extracting(RoomEntryError::field).containsExactly(null, "baseMonthlyRate", "roomNumber");
    }

    private ErrorResponseException failure(List<RoomRegistrationRequest> rooms) {
        var error = assertThrows(ErrorResponseException.class,
                () -> validator.validate(new RoomRegistrationPayload(rooms)));
        assertThat(error.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        return error;
    }

    private static List<RoomEntryError> errors(ErrorResponseException error) {
        return ((List<?>) error.getBody().getProperties().get("errors")).stream()
                .map(RoomEntryError.class::cast).toList();
    }

    private static RoomRegistrationRequest room(String number, BigDecimal rate) {
        return new RoomRegistrationRequest(number, null, rate, null);
    }
}
