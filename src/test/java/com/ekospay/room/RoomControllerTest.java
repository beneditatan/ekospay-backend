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

class RoomControllerTest {
    private final UUID propertyId = UUID.randomUUID();
    private final RoomRepository repository = mock(RoomRepository.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new RoomController(new RoomRegistrationService(repository)))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @Test
    void createsVacantRoom() throws Exception {
        when(repository.insert(any(), eq(propertyId), any())).thenAnswer(invocation ->
                Optional.of(new RegisteredRoom(invocation.getArgument(0), propertyId, "001",
                        null, 1500000, null, RoomStatus.VACANT)));

        mvc.perform(request("1500000"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.propertyId").value(propertyId.toString()))
                .andExpect(jsonPath("$.roomNumber").value("001"))
                .andExpect(jsonPath("$.baseMonthlyRate").value(1500000))
                .andExpect(jsonPath("$.status").value("VACANT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "100.25", "9223372036854775808", "null"})
    void rejectsInvalidRent(String rate) throws Exception {
        mvc.perform(request(rate)).andExpect(status().isBadRequest());
        verifyNoInteractions(repository);
    }

    @Test
    void rejectsUnknownProperty() throws Exception {
        when(repository.insert(any(), eq(propertyId), any())).thenReturn(Optional.empty());
        when(repository.propertyExists(propertyId)).thenReturn(false);
        mvc.perform(request("1500000")).andExpect(status().isNotFound());
    }

    @Test
    void rejectsDuplicateRoomNumber() throws Exception {
        when(repository.insert(any(), eq(propertyId), any())).thenReturn(Optional.empty());
        when(repository.propertyExists(propertyId)).thenReturn(true);
        mvc.perform(request("1500000")).andExpect(status().isConflict());
    }

    private MockHttpServletRequestBuilder request(String rate) {
        return post("/api/v1/properties/{propertyId}/rooms", propertyId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"roomNumber":"001","baseMonthlyRate":%s}
                        """.formatted(rate));
    }
}
