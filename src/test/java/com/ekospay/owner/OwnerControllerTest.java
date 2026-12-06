package com.ekospay.owner;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ekospay.common.error.ApiExceptionHandler;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class OwnerControllerTest {
    private static final String VALID_PROFILE = """
            {"firstName":"Test","email":"owner@example.com","phoneNumber":"+628123456789"}
            """;

    private final OwnerRegistrationService service = mock(OwnerRegistrationService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new OwnerController(service))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @DisplayName("Creates an owner without alast name")
    @Test
    void createsAnOwnerWithoutALastName() throws Exception {
        when(service.register(any())).thenReturn(
                new OwnerProfile(UUID.randomUUID(), "Test", null, "owner@example.com", "+628123456789"));

        mvc.perform(post("/api/v1/owners").contentType(MediaType.APPLICATION_JSON).content(VALID_PROFILE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.email").value("owner@example.com"));
    }

    @DisplayName("Rejects invalid input before calling the service")
    @Test
    void rejectsInvalidInputBeforeCallingTheService() throws Exception {
        mvc.perform(post("/api/v1/owners").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PROFILE.replace("+628123456789", "08123456789")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("phoneNumber"));
        verifyNoInteractions(service);
    }

    @DisplayName("Returns 409 when the email already exists")
    @Test
    void returnsConflictWhenTheEmailAlreadyExists() throws Exception {
        when(service.register(any())).thenThrow(new OwnerEmailAlreadyExistsException());

        mvc.perform(post("/api/v1/owners").contentType(MediaType.APPLICATION_JSON).content(VALID_PROFILE))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An owner with this email already exists."));
    }
}
