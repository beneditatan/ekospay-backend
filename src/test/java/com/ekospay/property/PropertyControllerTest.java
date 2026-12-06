package com.ekospay.property;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ekospay.common.error.ApiExceptionHandler;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PropertyControllerTest {
    private static final String PROFILE = """
            {"name":"Melati","address":"Jl. Melati 12A","province":"West Java","city":"Depok","postalCode":"16415"}
            """;
    private final UUID ownerId = UUID.randomUUID();
    private final PropertyService service = mock(PropertyService.class);
    private final MockMvc mvc = mvcFor("test");

    private MockMvc mvcFor(String... profiles) {
        var environment = new MockEnvironment();
        environment.setActiveProfiles(profiles);
        return MockMvcBuilders.standaloneSetup(new PropertyController(service, environment))
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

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

    @DisplayName("Lists multiple properties for the requested owner")
    @Test
    void listsProperties() throws Exception {
        var first = property("First");
        var second = property("Second");
        when(service.listByOwner(ownerId)).thenReturn(List.of(first, second));
        mvc.perform(get("/api/v1/properties").param("ownerId", ownerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(first.id().toString()))
                .andExpect(jsonPath("$[1].id").value(second.id().toString()));
    }

    @DisplayName("Returns one property for the requested property ID")
    @Test
    void getsProperty() throws Exception {
        var property = property("Melati");
        when(service.get(property.id())).thenReturn(property);
        mvc.perform(get("/api/v1/properties/{propertyId}", property.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(property.id().toString()));
    }

    @DisplayName("Rejects an unscoped property list")
    @Test
    void requiresOwnerId() throws Exception {
        mvc.perform(get("/api/v1/properties")).andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @DisplayName("Blocks both property reads when production is active")
    @Test
    void blocksReadsInProduction() throws Exception {
        var productionMvc = mvcFor("test", "production");
        productionMvc.perform(get("/api/v1/properties").param("ownerId", ownerId.toString()))
                .andExpect(status().isNotFound());
        productionMvc.perform(get("/api/v1/properties/{propertyId}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
        verifyNoInteractions(service);
    }

    private RegisteredProperty property(String name) {
        return new RegisteredProperty(UUID.randomUUID(), ownerId, name, "Jl. Melati 12A", "West Java",
                "Depok", "16415", null, "BOARDING_HOUSE", "Asia/Jakarta", "IDR");
    }

    private MockHttpServletRequestBuilder request(String body) {
        return post("/api/v1/properties").param("ownerId", ownerId.toString())
                .contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
