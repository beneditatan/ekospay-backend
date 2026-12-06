package com.ekospay.room;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ekospay.common.error.ApiExceptionHandler;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.ErrorResponseException;

class RoomControllerTest {
    private final UUID propertyId = UUID.randomUUID();
    private final RoomRegistrationRequest first = new RoomRegistrationRequest("001", null, BigDecimal.TEN, null);
    private final RoomRegistrationRequest second = new RoomRegistrationRequest("002", null, BigDecimal.TEN, null);
    private final List<RoomRegistrationRequest> rooms = List.of(first, second);
    private final RoomService service = mock(RoomService.class);
    private final RoomRegistrationValidator validator = mock(RoomRegistrationValidator.class);
    private final MockMvc mvc = mvcFor("test");

    private MockMvc mvcFor(String... profiles) {
        var environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        return MockMvcBuilders.standaloneSetup(new RoomController(service, validator, environment))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @DisplayName("Lists multiple rooms for the requested property")
    @Test
    void listsRooms() throws Exception {
        var firstRoom = registered(first);
        var secondRoom = registered(second);
        when(service.listByProperty(propertyId)).thenReturn(List.of(firstRoom, secondRoom));
        mvc.perform(get("/api/v1/rooms").param("propertyId", propertyId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(firstRoom.id().toString()))
                .andExpect(jsonPath("$[1].id").value(secondRoom.id().toString()));
    }

    @DisplayName("Returns a room by UUID")
    @Test
    void getsRoom() throws Exception {
        var room = registered(first);
        when(service.get(room.id())).thenReturn(room);
        mvc.perform(get("/api/v1/rooms/{roomId}", room.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomNumber").value(room.roomNumber()));
    }

    @DisplayName("Rejects an unscoped room list and blocks reads in production")
    @Test
    void guardsRoomReads() throws Exception {
        mvc.perform(get("/api/v1/rooms")).andExpect(status().isBadRequest());
        var production = mvcFor("test", "production");
        production.perform(get("/api/v1/rooms").param("propertyId", propertyId.toString()))
                .andExpect(status().isNotFound());
        production.perform(get("/api/v1/rooms/{roomId}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
        verifyNoInteractions(service);
    }

    @DisplayName("Returns 201 and serializes rooms in request order")
    @Test
    void returnsCreatedAndSerializesRoomsInOrder() throws Exception {
        when(validator.validate(new RoomRegistrationPayload(rooms))).thenReturn(rooms);
        when(service.registerAll(propertyId, rooms)).thenReturn(List.of(
                registered(first), registered(second)));

        mvc.perform(request("10")).andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].propertyId").value(propertyId.toString()))
                .andExpect(jsonPath("$[0].roomNumber").value("001"))
                .andExpect(jsonPath("$[1].roomNumber").value("002"))
                .andExpect(jsonPath("$[1].baseMonthlyRate").value(10))
                .andExpect(jsonPath("$[1].status").value("VACANT"));
    }

    @DisplayName("Returns indexed validation errors without calling service")
    @Test
    void returnsIndexedValidationErrorsWithoutCallingService() throws Exception {
        when(validator.validate(any())).thenThrow(problem(HttpStatus.BAD_REQUEST, 1, "baseMonthlyRate"));

        mvc.perform(request("-1")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].index").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("baseMonthlyRate"));
        verifyNoInteractions(service);
    }

    @DisplayName("Reports the room index when a JSON field has the wrong type")
    @Test
    void returnsAnIndexedErrorForAnInvalidJsonFieldType() throws Exception {
        mvc.perform(request("{}")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].index").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("baseMonthlyRate"));
        verifyNoInteractions(validator, service);
    }

    @DisplayName("Returns 404 for an unknown property")
    @Test
    void returnsNotFoundForAnUnknownProperty() throws Exception {
        when(validator.validate(any())).thenReturn(rooms);
        when(service.registerAll(propertyId, rooms)).thenThrow(new PropertyNotFoundException(propertyId));
        mvc.perform(request("10")).andExpect(status().isNotFound());
    }

    @DisplayName("Returns 409 with the conflicting room index")
    @Test
    void returnsIndexedConflictFromService() throws Exception {
        when(validator.validate(any())).thenReturn(rooms);
        when(service.registerAll(propertyId, rooms)).thenThrow(problem(HttpStatus.CONFLICT, 1, "roomNumber"));
        mvc.perform(request("10")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.errors[0].index").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("roomNumber"));
    }

    private static ErrorResponseException problem(HttpStatus status, int index, String field) {
        var body = ProblemDetail.forStatus(status);
        body.setProperty("errors", List.of(new RoomEntryError(index, field, "Invalid entry.")));
        return new ErrorResponseException(status, body, null);
    }

    private RegisteredRoom registered(RoomRegistrationRequest room) {
        return new RegisteredRoom(UUID.randomUUID(), propertyId, room.roomNumber(), null, 10, null, RoomStatus.VACANT);
    }

    private MockHttpServletRequestBuilder request(String secondRate) {
        return post("/api/v1/rooms").param("propertyId", propertyId.toString())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"rooms":[{"roomNumber":"001","baseMonthlyRate":10},{"roomNumber":"002","baseMonthlyRate":%s}]}
                        """.formatted(secondRate));
    }
}
