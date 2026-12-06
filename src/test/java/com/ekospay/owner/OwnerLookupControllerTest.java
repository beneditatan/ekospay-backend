package com.ekospay.owner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ekospay.common.error.ApiExceptionHandler;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

class OwnerLookupControllerTest {
    private final OwnerService service = mock(OwnerService.class);
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new OwnerLookupController(service))
            .setControllerAdvice(new ApiExceptionHandler()).build();

    @DisplayName("Returns the owner profile for a known email")
    @Test
    void returnsOwnerProfile() throws Exception {
        var owner = new OwnerProfile(UUID.randomUUID(), "Demo", null, "owner@example.com", "+628123456789");
        when(service.lookup(new OwnerLookupRequest(owner.email()))).thenReturn(owner);
        mvc.perform(lookup("{\"email\":\"owner@example.com\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(owner.id().toString()))
                .andExpect(jsonPath("$.email").value(owner.email()));
    }

    @DisplayName("Rejects missing, blank, or invalid emails before querying")
    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"email\":\"\"}", "{\"email\":\"invalid\"}"})
    void rejectsInvalidEmail(String body) throws Exception {
        mvc.perform(lookup(body)).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("email"));
        verifyNoInteractions(service);
    }

    @DisplayName("Returns a generic 404 for an unknown email")
    @Test
    void returnsNotFound() throws Exception {
        when(service.lookup(new OwnerLookupRequest("missing@example.com")))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Owner not found."));
        mvc.perform(lookup("{\"email\":\"missing@example.com\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Owner not found."));
    }

    @DisplayName("Loads lookup only when explicitly enabled in a non-production dev or test profile")
    @ParameterizedTest
    @CsvSource({"dev,true,true", "test,true,true", "dev,false,false", "test,false,false",
            "default,true,false", "'dev,prod',true,false", "'test,production',true,false"})
    void gatesLookupByProfileAndFlag(String profiles, boolean enabled, boolean expected) {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles(profiles.split(","));
            var settings = enabled ? Map.<String, Object>of("ekospay.owner-lookup.enabled", true)
                    : Map.<String, Object>of();
            context.getEnvironment().getPropertySources().addFirst(new MapPropertySource("test", settings));
            context.registerBean(OwnerService.class, () -> service);
            context.register(OwnerLookupController.class);
            context.refresh();
            assertThat(context.getBeansOfType(OwnerLookupController.class)).hasSize(expected ? 1 : 0);
        }
    }

    private MockHttpServletRequestBuilder lookup(String body) {
        return post("/api/v1/owners/lookup").contentType(MediaType.APPLICATION_JSON).content(body);
    }
}
