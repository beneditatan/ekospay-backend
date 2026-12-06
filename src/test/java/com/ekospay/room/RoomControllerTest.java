package com.ekospay.room;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ekospay.common.error.ApiExceptionHandler;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

class RoomControllerTest {
    private final UUID propertyId = UUID.randomUUID();
    private final RoomRepository repository = mock(RoomRepository.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new RoomController(new RoomRegistrationService(repository),
                    new RoomRegistrationValidator(validator())))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @Test
    void createsVacantRoom() throws Exception {
        when(repository.propertyExists(propertyId)).thenReturn(true);
        when(repository.insert(any(), eq(propertyId), any())).thenAnswer(invocation ->
                Optional.of(new RegisteredRoom(invocation.getArgument(0), propertyId, "001",
                        null, 1500000, null, RoomStatus.VACANT)));

        mvc.perform(request("1500000"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].id").isNotEmpty())
                .andExpect(jsonPath("$[0].propertyId").value(propertyId.toString()))
                .andExpect(jsonPath("$[0].roomNumber").value("001"))
                .andExpect(jsonPath("$[0].baseMonthlyRate").value(1500000))
                .andExpect(jsonPath("$[0].status").value("VACANT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "100.25", "9223372036854775808", "null"})
    void rejectsInvalidRent(String rate) throws Exception {
        mvc.perform(request(rate)).andExpect(status().isBadRequest());
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsUnknownProperty() throws Exception {
        when(repository.propertyExists(propertyId)).thenReturn(false);
        mvc.perform(request("1500000")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsDuplicateRoomNumber() throws Exception {
        when(repository.insert(any(), eq(propertyId), any())).thenReturn(Optional.empty());
        when(repository.propertyExists(propertyId)).thenReturn(true);
        mvc.perform(request("1500000")).andExpect(status().isConflict());
    }

    @Test
    void createsMultipleVacantRooms() throws Exception {
        when(repository.propertyExists(propertyId)).thenReturn(true);
        when(repository.insert(any(), eq(propertyId), any())).thenAnswer(invocation -> {
            RoomRegistrationRequest entry = invocation.getArgument(2);
            return Optional.of(new RegisteredRoom(invocation.getArgument(0), propertyId, entry.roomNumber(),
                    null, 1500000, null, RoomStatus.VACANT));
        });

        mvc.perform(batch("001", "002", "1500000"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].roomNumber").value("001"))
                .andExpect(jsonPath("$[1].roomNumber").value("002"))
                .andExpect(jsonPath("$[1].status").value("VACANT"));
    }

    @Test
    void identifiesInvalidBatchEntryBeforeWriting() throws Exception {
        mvc.perform(batch("001", "002", "100.00000000000000001"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].index").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("baseMonthlyRate"));
        verifyNoInteractions(repository);
    }

    @Test
    void identifiesAnEntryWithAnInvalidFieldType() throws Exception {
        mvc.perform(batch("001", "002", "{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].index").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("baseMonthlyRate"));
        verifyNoInteractions(repository);
    }

    @Test
    void identifiesBothDuplicateEntriesBeforeWriting() throws Exception {
        mvc.perform(batch("001", " 001 ", "1500000"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].index").value(0))
                .andExpect(jsonPath("$.errors[1].index").value(1));
        verifyNoInteractions(repository);
    }

    @ParameterizedTest
    @ValueSource(strings = {"[]", "{}", "{\"rooms\":[]}", "{\"roomNumber\":\"001\",\"baseMonthlyRate\":1500000}"})
    void rejectsPayloadsWithoutANonEmptyRoomsArray(String payload) throws Exception {
        mvc.perform(post("/api/v1/properties/{propertyId}/rooms", propertyId)
                        .contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(repository);
    }

    private static LocalValidatorFactoryBean validator() {
        var validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        return validator;
    }

    private MockHttpServletRequestBuilder batch(String first, String second, String rate) {
        return post("/api/v1/properties/{propertyId}/rooms", propertyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"rooms":[{"roomNumber":"%s","baseMonthlyRate":1500000},{"roomNumber":"%s","baseMonthlyRate":%s}]}
                        """.formatted(first, second, rate));
    }

    private MockHttpServletRequestBuilder request(String rate) {
        return post("/api/v1/properties/{propertyId}/rooms", propertyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"rooms":[{"roomNumber":"001","baseMonthlyRate":%s}]}
                        """.formatted(rate));
    }
}
