package com.nexus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Starts the whole application on an in-memory database and drives the complaint scenario over HTTP. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:nexus;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.ai.model.chat=none",
        "nexus.jwt.secret=test-secret-test-secret-test-secret-123"
})
class ApiFlowTest {
    @Value("${local.server.port}")
    int port;

    private final HttpClient http = HttpClient.newHttpClient();
    private final JsonMapper json = JsonMapper.builder().build();
    private String token;

    private JsonNode call(String method, String path, String body, int expectedStatus) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body));
        if (token != null) request.header("Authorization", "Bearer " + token);
        var response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expectedStatus, response.statusCode(), response.body());
        return response.body().isBlank() ? null : json.readTree(response.body());
    }

    @Test
    void complaintIsClassifiedSavedAndNotified() throws Exception {
        call("GET", "/api/workflows", null, 401);
        call("POST", "/api/auth/register",
                "{\"name\":\"Test\",\"email\":\"t@example.com\",\"password\":\"password123\"}", 201);
        token = call("POST", "/api/auth/login",
                "{\"email\":\"t@example.com\",\"password\":\"password123\"}", 200).get("token").asString();

        long workflowId = call("POST", "/api/workflows", """
                {"name":"Complaints","triggerEvent":"COMPLAINT_RECEIVED",
                 "instruction":"Classify complaints, save them to the database and notify if urgent"}
                """, 201).get("id").asLong();
        call("PATCH", "/api/workflows/" + workflowId + "/activate", null, 200);

        long executionId = call("POST", "/api/complaints",
                "{\"customerId\":101,\"message\":\"My payment was deducted twice\"}", 202)
                .get("executionIds").get(0).asLong();

        String status = "PENDING";
        for (int i = 0; i < 50 && !status.equals("SUCCESS") && !status.equals("FAILED"); i++) {
            Thread.sleep(100);
            status = call("GET", "/api/executions/" + executionId, null, 200)
                    .get("execution").get("status").asString();
        }
        assertEquals("SUCCESS", status);
        assertEquals("PAYMENT", call("GET", "/api/complaints", null, 200).get(0).get("category").asString());
        assertEquals(1, call("GET", "/api/notifications", null, 200).size());
        assertEquals(1, call("GET", "/api/analytics", null, 200).get("successful").asInt());
    }
}
