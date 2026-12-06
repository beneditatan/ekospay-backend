package com.ekospay.common.health;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "ekospay.e2e", matches = "true")
class DatabaseHealthE2ETest {

    @DisplayName("The API can query the expected test database")
    @Test
    void testApiCanQueryItsExpectedDatabase() throws Exception {
        String baseUrl = System.getenv("EKOSPAY_TEST_BASE_URL");
        String databaseName = System.getenv("EKOSPAY_TEST_DATABASE_NAME");
        assertThat(baseUrl).as("EKOSPAY_TEST_BASE_URL").isNotBlank();
        assertThat(databaseName).as("EKOSPAY_TEST_DATABASE_NAME").isNotBlank();

        URI endpoint = URI.create(baseUrl.replaceAll("/+$", "") + "/api/v1/health/database");
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(30))
                .GET()
                .build();
        try (HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build()) {
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            assertThat(response.statusCode()).isEqualTo(200);
            var body = JsonPath.parse(response.body());
            assertThat(body.<String>read("$.status")).isEqualTo("UP");
            assertThat(body.<String>read("$.database")).isEqualTo(databaseName);
        }
    }
}
