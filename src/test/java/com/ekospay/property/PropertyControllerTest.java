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
import java.util.Optional;
import java.util.UUID;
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
    private final PropertyRepository repository = mock(PropertyRepository.class);
    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new PropertyController(new PropertyRegistrationService(repository)))
            .setControllerAdvice(new ApiExceptionHandler())
            .build();

    @Test
    void createsPropertyForAnExistingOwner() throws Exception {
        when(repository.insert(any(), eq(ownerId), any())).thenAnswer(invocation -> {
            PropertyRegistrationRequest request = invocation.getArgument(2);
            return Optional.of(new RegisteredProperty(invocation.getArgument(0), ownerId, request.name(),
                    request.address(), request.province(), request.city(), request.postalCode(),
                    request.phoneNumber(), "BOARDING_HOUSE", "Asia/Jakarta", "IDR"));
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

    @Test
    void rejectsMissingAddressFields() throws Exception {
        mvc.perform(request(PROFILE.replace("Depok", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("city"));
        verifyNoInteractions(repository);
    }

    @Test
    void returnsNotFoundForAnUnknownOwner() throws Exception {
        when(repository.insert(any(), eq(ownerId), any())).thenReturn(Optional.empty());

        mvc.perform(request(PROFILE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    private MockHttpServletRequestBuilder request(String body) {
        return post("/api/v1/owners/{ownerId}/properties", ownerId)
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
