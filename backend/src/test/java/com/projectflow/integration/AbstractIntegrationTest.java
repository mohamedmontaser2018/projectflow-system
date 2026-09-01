package com.projectflow.integration;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import java.util.Map;

/**
 * Base class for real, end-to-end integration tests: a full Spring context, a real HTTP
 * server on a random port, and a real PostgreSQL database ({@code projectflow_test}, the
 * same instance the rest of the portfolio's WSL2 Postgres serves other projects from).
 *
 * <p>Every test gets a clean schema: {@code @BeforeEach} runs {@code flyway.clean()} +
 * {@code flyway.migrate()}, which drops and recreates all tables and re-runs the V2 RBAC
 * seed migration (admin/pm1/member1 users). This trades a little per-test overhead for
 * full isolation — no test can see another test's leftover rows.</p>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    @LocalServerPort
    protected int port;

    @Autowired
    protected TestRestTemplate restTemplate;

    @Autowired
    protected Flyway flyway;

    @BeforeEach
    void resetDatabase() {
        flyway.clean();
        flyway.migrate();
    }

    protected String baseUrl() {
        return "http://localhost:" + port;
    }

    protected String loginAndGetToken(String username, String password) {
        Map<String, String> body = Map.of("username", username, "password", password);
        ResponseEntity<Map> response = restTemplate.postForEntity(baseUrl() + "/api/auth/login", body, Map.class);
        if (!response.getStatusCode().is2xxSuccessful() || response.getBody() == null) {
            throw new IllegalStateException("Login failed for " + username + ": " + response);
        }
        return (String) response.getBody().get("accessToken");
    }

    protected HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);
        return headers;
    }

    protected <T> ResponseEntity<T> postAs(String token, String path, Object body, Class<T> responseType) {
        HttpEntity<Object> entity = new HttpEntity<>(body, authHeaders(token));
        return restTemplate.exchange(baseUrl() + path, HttpMethod.POST, entity, responseType);
    }

    protected <T> ResponseEntity<T> patchAs(String token, String path, Object body, Class<T> responseType) {
        HttpEntity<Object> entity = new HttpEntity<>(body, authHeaders(token));
        return restTemplate.exchange(baseUrl() + path, HttpMethod.PATCH, entity, responseType);
    }

    protected <T> ResponseEntity<T> getAs(String token, String path, Class<T> responseType) {
        HttpEntity<Void> entity = new HttpEntity<>(authHeaders(token));
        return restTemplate.exchange(baseUrl() + path, HttpMethod.GET, entity, responseType);
    }
}
