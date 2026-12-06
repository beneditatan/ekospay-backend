package com.ekospay.property;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "ekospay.e2e", matches = "true")
class PropertyRegistrationE2ETest {

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10)).build();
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
        endpoint = URI.create(base + "/api/v1/properties?ownerId=" + testOwnerId());
    }

    @AfterEach
    void closeClient() {
        client.close();
    }

    private static final String PROPERTY = """
            {"name":"E2E Melati","address":"Jl. Melati 12A","province":"West Java","city":"Depok","postalCode":"16415"}
            """;

    @DisplayName("Registers property for existing owner")
    @Test
    void registersPropertyForExistingOwner() throws Exception {
        var response = register(endpoint, PROPERTY);
        assertThat(response.statusCode()).isEqualTo(201);
        var body = JsonPath.parse(response.body());
        assertThat(UUID.fromString(body.read("$.id", String.class))).isNotNull();
        assertThat(body.<String>read("$.ownerId")).isEqualTo(testOwnerId().toString());
        assertThat(body.<String>read("$.city")).isEqualTo("Depok");
        assertThat(body.<String>read("$.propertyType")).isEqualTo("BOARDING_HOUSE");
        assertThat(body.<String>read("$.timeZone")).isEqualTo("Asia/Jakarta");
        assertThat(body.<String>read("$.currency")).isEqualTo("IDR");
    }

    @DisplayName("Rejects blank city")
    @Test
    void rejectsBlankCity() throws Exception {
        var response = register(endpoint, PROPERTY.replace("Depok", ""));
        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(JsonPath.parse(response.body()).<String>read("$.errors[0].field")).isEqualTo("city");
    }

    @DisplayName("Rejects unknown owner")
    @Test
    void rejectsUnknownOwner() throws Exception {
        URI unknownOwner = URI.create(endpoint.getScheme() + "://" + endpoint.getAuthority()
                + endpoint.getPath() + "?ownerId=" + UUID.randomUUID());
        assertThat(register(unknownOwner, PROPERTY).statusCode()).isEqualTo(404);
    }

    @DisplayName("Lists newly created properties for the owner and retrieves one by ID")
    @Test
    @EnabledIfSystemProperty(named = "ekospay.property-reads.e2e", matches = "true")
    void retrievesCreatedProperties() throws Exception {
        var first = register(endpoint, PROPERTY);
        var second = register(endpoint, PROPERTY);
        assertThat(first.statusCode()).isEqualTo(201);
        assertThat(second.statusCode()).isEqualTo(201);
        String firstId = JsonPath.parse(first.body()).read("$.id");
        String secondId = JsonPath.parse(second.body()).read("$.id");

        var list = get(endpoint);
        assertThat(list.statusCode()).isEqualTo(200);
        assertThat(JsonPath.parse(list.body()).<java.util.List<String>>read("$[*].id"))
                .contains(firstId, secondId);

        var detail = get(URI.create(endpoint.toString().split("\\?", 2)[0] + "/" + firstId));
        assertThat(detail.statusCode()).isEqualTo(200);
        assertThat(JsonPath.parse(detail.body()).<String>read("$.id")).isEqualTo(firstId);
    }

    private HttpResponse<String> get(URI uri) throws Exception {
        return client.send(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private UUID testOwnerId() {
        String ownerId = System.getenv("EKOSPAY_TEST_OWNER_ID");
        assertThat(ownerId).as("EKOSPAY_TEST_OWNER_ID").isNotBlank();
        return UUID.fromString(ownerId);
    }

    private HttpResponse<String> register(URI uri, String body) throws Exception {
        var request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
