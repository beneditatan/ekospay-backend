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
        endpoint = URI.create(base + "/api/v1/properties/" + testPropertyId() + "/rooms");
    }

    @AfterEach
    void closeClient() {
        client.close();
    }

    @Test
    void registersVacantRoomForExistingProperty() throws Exception {
        String number = newRoomNumber();
        var response = register(endpoint, number, 1500000);
        assertThat(response.statusCode()).isEqualTo(201);
        var body = JsonPath.parse(response.body());
        assertThat(UUID.fromString(body.read("$.id", String.class))).isNotNull();
        assertThat(body.<String>read("$.propertyId")).isEqualTo(testPropertyId().toString());
        assertThat(body.<String>read("$.roomNumber")).isEqualTo(number);
        assertThat(body.<Integer>read("$.baseMonthlyRate")).isEqualTo(1500000);
        assertThat(body.<String>read("$.status")).isEqualTo("VACANT");
    }

    @Test
    void rejectsDuplicateRoomNumber() throws Exception {
        String number = newRoomNumber();
        assertThat(register(endpoint, number, 1500000).statusCode()).isEqualTo(201);

        var duplicate = register(endpoint, number, 1500000);
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(JsonPath.parse(duplicate.body()).<Integer>read("$.status")).isEqualTo(409);
    }

    @Test
    void rejectsInvalidRent() throws Exception {
        assertThat(register(endpoint, newRoomNumber(), 0).statusCode()).isEqualTo(400);
    }

    @Test
    void rejectsUnknownProperty() throws Exception {
        URI unknownProperty = endpoint.resolve("../" + UUID.randomUUID() + "/rooms");
        assertThat(register(unknownProperty, newRoomNumber(), 1500000).statusCode()).isEqualTo(404);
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
                {"roomNumber":"%s","baseMonthlyRate":%d}
                """.formatted(roomNumber, rate);
        var request = HttpRequest.newBuilder(uri)
                .timeout(Duration.ofSeconds(30))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
