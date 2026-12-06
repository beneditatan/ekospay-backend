package com.ekospay.room;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

@EnabledIfSystemProperty(named = "ekospay.e2e", matches = "true")
class RoomRegistrationE2ETest {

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
        endpoint = URI.create(base + "/api/v1/rooms?propertyId=" + testPropertyId());
    }

    @AfterEach
    void closeClient() {
        client.close();
    }

    @DisplayName("Registers vacant room for existing property")
    @Test
    void registersVacantRoomForExistingProperty() throws Exception {
        String number = newRoomNumber();
        var response = register(endpoint, number, 1500000);
        assertThat(response.statusCode()).isEqualTo(201);
        var body = JsonPath.parse(response.body());
        assertThat(UUID.fromString(body.read("$[0].id", String.class))).isNotNull();
        assertThat(body.<String>read("$[0].propertyId")).isEqualTo(testPropertyId().toString());
        assertThat(body.<String>read("$[0].roomNumber")).isEqualTo(number);
        assertThat(body.<Integer>read("$[0].baseMonthlyRate")).isEqualTo(1500000);
        assertThat(body.<String>read("$[0].status")).isEqualTo("VACANT");
    }

    @DisplayName("Rejects duplicate room number")
    @Test
    void rejectsDuplicateRoomNumber() throws Exception {
        String number = newRoomNumber();
        assertThat(register(endpoint, number, 1500000).statusCode()).isEqualTo(201);

        var duplicate = register(endpoint, number, 1500000);
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(JsonPath.parse(duplicate.body()).<Integer>read("$.status")).isEqualTo(409);
    }

    @DisplayName("Rejects an invalid monthly rate")
    @Test
    void rejectsInvalidRent() throws Exception {
        assertThat(register(endpoint, newRoomNumber(), 0).statusCode()).isEqualTo(400);
    }

    @DisplayName("Rejects unknown property")
    @Test
    void rejectsUnknownProperty() throws Exception {
        URI unknownProperty = endpoint.resolve(endpoint.getPath() + "?propertyId=" + UUID.randomUUID());
        assertThat(register(unknownProperty, newRoomNumber(), 1500000).statusCode()).isEqualTo(404);
    }

    @DisplayName("Rolls back earlier inserts when a later room conflicts")
    @Test
    void rollsBackEarlierInsertWhenLaterRoomConflicts() throws Exception {
        String existing = newRoomNumber();
        String candidate = Integer.toString(100 + (Integer.parseInt(existing) - 100 + 1) % 900);
        assertThat(register(endpoint, existing, 1500000).statusCode()).isEqualTo(201);

        var response = post(endpoint, """
                {"rooms":[{"roomNumber":"%s","baseMonthlyRate":1500000},
                 {"roomNumber":"%s","baseMonthlyRate":1500000}]}
                """.formatted(candidate, existing));
        assertThat(response.statusCode()).isEqualTo(409);
        var problem = JsonPath.parse(response.body());
        assertThat(problem.<java.util.List<Integer>>read("$.errors[*].index")).containsExactly(1);

        assertThat(register(endpoint, candidate, 1500000).statusCode())
                .as("The earlier room number is available after rollback")
                .isEqualTo(201);
    }

    @DisplayName("Lists a newly created room under its property and retrieves it by UUID")
    @Test
    @EnabledIfSystemProperty(named = "ekospay.room-reads.e2e", matches = "true")
    void retrievesCreatedRoom() throws Exception {
        var created = register(endpoint, newRoomNumber(), 1500000);
        assertThat(created.statusCode()).isEqualTo(201);
        String id = JsonPath.parse(created.body()).read("$[0].id");

        var list = get(endpoint);
        assertThat(list.statusCode()).isEqualTo(200);
        assertThat(JsonPath.parse(list.body()).<java.util.List<String>>read("$[*].id")).contains(id);

        var detail = get(endpoint.resolve(endpoint.getPath() + "/" + id));
        assertThat(detail.statusCode()).isEqualTo(200);
        assertThat(JsonPath.parse(detail.body()).<String>read("$.id")).isEqualTo(id);
    }

    private HttpResponse<String> get(URI uri) throws Exception {
        return client.send(HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(30)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private UUID testPropertyId() {
        String propertyId = System.getenv("EKOSPAY_TEST_PROPERTY_ID");
        assertThat(propertyId).as("EKOSPAY_TEST_PROPERTY_ID").isNotBlank();
        return UUID.fromString(propertyId);
    }

    private String newRoomNumber() {
        return Integer.toString(ThreadLocalRandom.current().nextInt(100, 1000));
    }

    private HttpResponse<String> register(URI uri, String roomNumber, long rate) throws Exception {
        String body = """
                {"rooms":[{"roomNumber":"%s","baseMonthlyRate":%d}]}
                """.formatted(roomNumber, rate);
        return post(uri, body);
    }

    private HttpResponse<String> post(URI uri, String body) throws Exception {
        var request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
