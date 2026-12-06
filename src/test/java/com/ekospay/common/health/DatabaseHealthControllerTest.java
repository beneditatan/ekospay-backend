package com.ekospay.common.health;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ekospay.common.error.ApiExceptionHandler;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DatabaseHealthControllerTest {

    @DisplayName("Returns a generic error response when the database query fails")
    @Test
    void returnsGenericProblemWhenDatabaseQueryFails() throws Exception {
        JdbcClient jdbcClient = mock(JdbcClient.class);
        when(jdbcClient.sql("select current_database()"))
                .thenThrow(new IllegalStateException("Internal connection details"));

        MockMvcBuilders.standaloneSetup(new DatabaseHealthController(jdbcClient))
                .setControllerAdvice(new ApiExceptionHandler())
                .build()
                .perform(get("/api/v1/health/database"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.detail").value("An unexpected error occurred."));
    }

    @DisplayName("Reports UP and returns the connected database name")
    @Test
    void reportsUpAndReturnsTheConnectedDatabaseName() throws Exception {
        JdbcClient jdbcClient = mock(JdbcClient.class, Answers.RETURNS_DEEP_STUBS);
        when(jdbcClient.sql("select current_database()").query(String.class).single())
                .thenReturn("ekospay_test");

        MockMvcBuilders.standaloneSetup(new DatabaseHealthController(jdbcClient))
                .build()
                .perform(get("/api/v1/health/database"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database").value("ekospay_test"));
    }
}
