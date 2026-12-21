package io.github.todosievnikolay.helpdesk;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Whole application against a real PostgreSQL in Docker. The LLM is off, so triage uses the rules. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.ai.enabled=false")
@Testcontainers(disabledWithoutDocker = true)
class HelpdeskIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired
    private TestRestTemplate rest;

    @Test
    void ticketLifecycleWithRolesAndPrivacy() {
        String customer = login("customer", "demo-password");

        ResponseEntity<JsonNode> created = call(HttpMethod.POST, "/api/tickets", customer, Map.of(
                "subject", "Charged twice",
                "description", "My card 4111 1111 1111 1111 was charged twice. Please refund one payment."));
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long id = created.getBody().get("id").asLong();
        assertThat(created.getBody().get("category").asText()).isEqualTo("BILLING");
        assertThat(created.getBody().at("/triage/source").asText()).isEqualTo("RULES");

        // another customer cannot see it, and cannot even tell that it exists
        call(HttpMethod.POST, "/api/auth/register", null, Map.of("username", "eve", "password", "eve-password-123"));
        String eve = login("eve", "eve-password-123");
        assertThat(call(HttpMethod.GET, "/api/tickets/" + id, eve, null).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        // customers cannot change the classification, agents can
        assertThat(call(HttpMethod.PATCH, "/api/tickets/" + id, customer, Map.of("priority", "CRITICAL")).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        String agent = login("agent", "demo-password");
        ResponseEntity<JsonNode> updated = call(HttpMethod.PATCH, "/api/tickets/" + id, agent,
                Map.of("status", "IN_PROGRESS", "assignee", "agent", "priority", "MEDIUM"));
        assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(updated.getBody().get("status").asText()).isEqualTo("IN_PROGRESS");
        assertThat(updated.getBody().at("/triage/humanOverride").asBoolean()).isTrue();

        // only admins see the triage quality statistics
        assertThat(call(HttpMethod.GET, "/api/admin/triage-stats", agent, null).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        ResponseEntity<JsonNode> stats = call(HttpMethod.GET, "/api/admin/triage-stats", login("admin", "demo-password"), null);
        assertThat(stats.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(stats.getBody().get("totalTickets").asLong()).isGreaterThanOrEqualTo(1);
    }

    @Test
    void wrongPasswordIsUnauthorized() {
        ResponseEntity<JsonNode> response = call(HttpMethod.POST, "/api/auth/token", null,
                Map.of("username", "customer", "password", "wrong"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private String login(String username, String password) {
        ResponseEntity<JsonNode> response = call(HttpMethod.POST, "/api/auth/token", null,
                Map.of("username", username, "password", password));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return response.getBody().get("accessToken").asText();
    }

    private ResponseEntity<JsonNode> call(HttpMethod method, String path, String token, Object body) {
        HttpHeaders headers = new HttpHeaders();
        if (token != null) {
            headers.setBearerAuth(token);
        }
        return rest.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }
}
