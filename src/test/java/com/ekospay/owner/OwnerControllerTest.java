package com.ekospay.owner;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ekospay.common.error.ApiExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class OwnerControllerTest {
    private static final String VALID_PROFILE = """
            {"firstName":"Test","email":"owner@example.com","phoneNumber":"+628123456789"}
            """;

    private final OwnerRepository repository = mock(OwnerRepository.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new OwnerController(new OwnerRegistrationService(repository)))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @Test
    void createsAnOwnerWithoutALastName() throws Exception {
        when(repository.insert(any())).thenReturn(true);

        mvc.perform(post("/api/v1/owners").contentType(MediaType.APPLICATION_JSON).content(VALID_PROFILE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.email").value("owner@example.com"));
    }

    @Test
    void rejectsInvalidInputBeforeCallingTheRepository() throws Exception {
        mvc.perform(post("/api/v1/owners").contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_PROFILE.replace("+628123456789", "08123456789")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("phoneNumber"));
        verifyNoInteractions(repository);
    }

    @Test
    void returnsConflictWhenTheEmailAlreadyExists() throws Exception {
        when(repository.insert(any())).thenReturn(false);

        mvc.perform(post("/api/v1/owners").contentType(MediaType.APPLICATION_JSON).content(VALID_PROFILE))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An owner with this email already exists."));
    }
}
