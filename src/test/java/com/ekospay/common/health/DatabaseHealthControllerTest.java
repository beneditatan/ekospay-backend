package com.ekospay.common.health;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class DatabaseHealthControllerTest {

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
