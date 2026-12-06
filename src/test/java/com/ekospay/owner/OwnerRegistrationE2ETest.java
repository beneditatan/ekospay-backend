package com.ekospay.owner;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "ekospay.e2e", matches = "true")
class OwnerRegistrationE2ETest {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
    private final String email = "owner-e2e-" + UUID.randomUUID() + "@example.com";
    private URI endpoint;

    @BeforeEach
    void verifyTestDatabase() throws Exception {
        String baseUrl = System.getenv("EKOSPAY_TEST_BASE_URL");
        String expectedDatabase = System.getenv("EKOSPAY_TEST_DATABASE_NAME");
        assertThat(baseUrl).as("EKOSPAY_TEST_BASE_URL").isNotBlank();
        assertThat(expectedDatabase).as("EKOSPAY_TEST_DATABASE_NAME").isNotBlank();
        String base = baseUrl.replaceAll("/+$", "");

        var health = client.send(HttpRequest.newBuilder(URI.create(base + "/api/v1/health/database"))
                .timeout(Duration.ofSeconds(30)).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertThat(health.statusCode()).isEqualTo(200);
        assertThat(JsonPath.parse(health.body()).<String>read("$.database"))
                .as("Database targeted by the test API").isEqualTo(expectedDatabase);
        endpoint = URI.create(base + "/api/v1/owners");
    }

    @AfterEach
    void closeClient() {
        client.close();
    }

    @DisplayName("Creates owner with unique email")
    @Test
    void createsOwnerWithUniqueEmail() throws Exception {
        var created = register(email);
        assertThat(created.statusCode()).isEqualTo(201);
        var body = JsonPath.parse(created.body());
        assertThat(UUID.fromString(body.<String>read("$.id"))).isNotNull();
        assertThat(body.<String>read("$.email")).isEqualTo(email);
    }

    @DisplayName("Rejects duplicate emails that differ only in case")
    @Test
    void rejectsCaseInsensitiveDuplicateEmail() throws Exception {
        assertThat(register(email).statusCode()).isEqualTo(201);

        var duplicate = register(email.toUpperCase(Locale.ROOT));
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(JsonPath.parse(duplicate.body()).<Integer>read("$.status")).isEqualTo(409);
    }

    @DisplayName("Looks up a registered demo owner by email regardless of case")
    @Test
    @EnabledIfSystemProperty(named = "ekospay.owner-lookup.e2e", matches = "true")
    void looksUpOwnerByEmail() throws Exception {
        var created = register(email);
        assertThat(created.statusCode()).isEqualTo(201);

        var request = HttpRequest.newBuilder(URI.create(endpoint + "/lookup"))
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"email":"%s"}
                        """.formatted(email.toUpperCase(Locale.ROOT))))
                .build();
        var found = client.send(request, HttpResponse.BodyHandlers.ofString());
        assertThat(found.statusCode()).isEqualTo(200);
        assertThat(JsonPath.parse(found.body()).<String>read("$.id"))
                .isEqualTo(JsonPath.parse(created.body()).<String>read("$.id"));
    }

    private HttpResponse<String> register(String email) throws Exception {
        String profile = """
                {"firstName":"E2E Owner","email":"%s","phoneNumber":"+628123456789"}
                """.formatted(email);
        var request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(profile))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
