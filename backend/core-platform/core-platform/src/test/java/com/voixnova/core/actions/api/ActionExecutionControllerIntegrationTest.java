package com.voixnova.core.actions.api;

import com.vnova.core.CorePlatformApplication;
import java.util.Map;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(
        classes = CorePlatformApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.jpa.hibernate.ddl-auto=none"
        })
@ActiveProfiles("test")
class ActionExecutionControllerIntegrationTest {

    static {
        TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
        System.setProperty("user.timezone", "UTC");
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void execute_returnsBadRequestWhenActionIsBlank() {
        Map<String, Object> requestBody = Map.of(
                "action", " ",
                "payload", Map.of("order_id", "ORD-1001"));
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody);

        System.out.println("HTTP REQUEST");
        System.out.println("POST /internal/actions/execute");
        System.out.println("Content-Type: application/json");
        System.out.println("Body: " + requestBody);

        ResponseEntity<Map> response = restTemplate.postForEntity("/internal/actions/execute", request, Map.class);

        System.out.println("HTTP RESPONSE");
        System.out.println("Status: " + response.getStatusCode().value());
        System.out.println("Body: " + response.getBody());

        org.junit.jupiter.api.Assertions.assertEquals(400, response.getStatusCode().value());
        org.junit.jupiter.api.Assertions.assertEquals(MediaType.APPLICATION_JSON, response.getHeaders().getContentType());
        org.junit.jupiter.api.Assertions.assertEquals("FAILURE", response.getBody().get("status"));
        org.junit.jupiter.api.Assertions.assertEquals("INVALID_REQUEST", response.getBody().get("errorCode"));
        org.junit.jupiter.api.Assertions.assertEquals("action is required", response.getBody().get("errorMessage"));
    }
}
