package com.ekospay.property;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PropertyControllerTest {
    private static final String PROFILE = """
            {"name":"Melati","address":"Jl. Melati 12A","province":"West Java","city":"Depok","postalCode":"16415"}
            """;
    private final UUID ownerId = UUID.randomUUID();
    private final PropertyRegistrationService service = mock(PropertyRegistrationService.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new PropertyController(service))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @DisplayName("Creates property for an existing owner")
    @Test
    void createsPropertyForAnExistingOwner() throws Exception {
        when(service.register(eq(ownerId), any())).thenAnswer(invocation -> {
            PropertyRegistrationRequest request = invocation.getArgument(1);
            return new RegisteredProperty(UUID.randomUUID(), ownerId, request.name(),
                    request.address(), request.province(), request.city(), request.postalCode(),
                    request.phoneNumber(), "BOARDING_HOUSE", "Asia/Jakarta", "IDR");
        });

        mvc.perform(request(PROFILE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.ownerId").value(ownerId.toString()))
                .andExpect(jsonPath("$.city").value("Depok"))
                .andExpect(jsonPath("$.propertyType").value("BOARDING_HOUSE"))
                .andExpect(jsonPath("$.timeZone").value("Asia/Jakarta"))
                .andExpect(jsonPath("$.currency").value("IDR"));
    }

    @DisplayName("Rejects missing address fields")
    @Test
    void rejectsMissingAddressFields() throws Exception {
        mvc.perform(request(PROFILE.replace("Depok", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("city"));
        verifyNoInteractions(service);
    }

    @DisplayName("Returns 404 for an unknown owner")
    @Test
    void returnsNotFoundForAnUnknownOwner() throws Exception {
        when(service.register(eq(ownerId), any())).thenThrow(new OwnerNotFoundException(ownerId));

        mvc.perform(request(PROFILE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private MockHttpServletRequestBuilder request(String body) {
        return post("/api/v1/owners/{ownerId}/properties", ownerId)
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
