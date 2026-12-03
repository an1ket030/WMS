package com.aniket.wms;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class PostgresWorkflowIntegrationTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("wms_integration")
            .withUsername("wms_test")
            .withPassword("wms_test_password");

    @DynamicPropertySource
    static void configureDatabase(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        properties.add("spring.datasource.username", POSTGRES::getUsername);
        properties.add("spring.datasource.password", POSTGRES::getPassword);
        properties.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
    }

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate rest;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void migrationsAuthenticationAndInventoryAuditWorkAgainstPostgres() {
        String baseUrl = "http://localhost:" + port + "/api/v1";

        ResponseEntity<JsonNode> unauthenticated = rest.getForEntity(baseUrl + "/products", JsonNode.class);
        assertThat(unauthenticated.getStatusCode().value()).isEqualTo(401);

        ResponseEntity<JsonNode> adminLogin = rest.postForEntity(baseUrl + "/auth/login",
                Map.of("email", "admin@wms.local", "password", "Admin@123"), JsonNode.class);
        assertThat(adminLogin.getStatusCode().value()).isEqualTo(200);
        String adminToken = adminLogin.getBody().path("accessToken").asText();
        assertThat(adminToken).isNotBlank();

        ResponseEntity<JsonNode> seededProducts = rest.exchange(baseUrl + "/products", HttpMethod.GET,
                bearer(adminToken), JsonNode.class);
        assertThat(seededProducts.getStatusCode().value()).isEqualTo(200);
        assertThat(seededProducts.getBody().path("content").size()).isEqualTo(5);
        assertThat(jdbc.queryForObject("select count(*) from flyway_schema_history where success = true", Integer.class))
                .isEqualTo(2);

        ResponseEntity<JsonNode> createdManager = rest.exchange(baseUrl + "/auth/register", HttpMethod.POST,
                jsonBearer(adminToken, Map.of(
                        "name", "Integration Manager",
                        "email", "integration-manager@wms.local",
                        "password", "IntegrationPass123",
                        "role", "MANAGER")), JsonNode.class);
        assertThat(createdManager.getStatusCode().value()).isEqualTo(201);
        long managerId = createdManager.getBody().path("id").asLong();
        assertThat(createdManager.getBody().has("passwordHash")).isFalse();

        ResponseEntity<JsonNode> managerLogin = rest.postForEntity(baseUrl + "/auth/login",
                Map.of("email", "integration-manager@wms.local", "password", "IntegrationPass123"), JsonNode.class);
        assertThat(managerLogin.getStatusCode().value()).isEqualTo(200);
        String managerToken = managerLogin.getBody().path("accessToken").asText();

        ResponseEntity<JsonNode> received = rest.exchange(baseUrl + "/inventory/receive", HttpMethod.POST,
                jsonBearer(managerToken, Map.of(
                        "productId", 1,
                        "warehouseId", 1,
                        "quantity", 4,
                        "reason", "PostgreSQL integration check",
                        "referenceId", "IT-PHASE7")), JsonNode.class);
        assertThat(received.getStatusCode().value()).isEqualTo(200);
        assertThat(received.getBody().path("quantityOnHand").asInt()).isEqualTo(4);
        assertThat(jdbc.queryForObject(
                "select performed_by_id from stock_movements where reference_id = ?", Long.class, "IT-PHASE7"))
                .isEqualTo(managerId);

        ResponseEntity<JsonNode> createdOrder = rest.exchange(baseUrl + "/orders", HttpMethod.POST,
                jsonBearer(managerToken, Map.of(
                        "orderNumber", "IT-ORDER-PHASE7",
                        "customerName", "Integration Customer",
                        "customerEmail", "integration-customer@example.test",
                        "warehouseId", 1,
                        "items", new Object[]{Map.of("productId", 1, "quantity", 2)})), JsonNode.class);
        assertThat(createdOrder.getStatusCode().value()).isEqualTo(201);
        long orderId = createdOrder.getBody().path("id").asLong();

        ResponseEntity<JsonNode> confirmed = rest.exchange(
                baseUrl + "/orders/" + orderId + "/confirm", HttpMethod.POST, bearer(managerToken), JsonNode.class);
        assertThat(confirmed.getStatusCode().value()).isEqualTo(200);
        assertThat(confirmed.getBody().path("status").asText()).isEqualTo("CONFIRMED");

        rest.exchange(baseUrl + "/orders/" + orderId + "/pick", HttpMethod.POST, bearer(managerToken), JsonNode.class);
        ResponseEntity<JsonNode> shipped = rest.exchange(
                baseUrl + "/orders/" + orderId + "/ship", HttpMethod.POST, bearer(managerToken), JsonNode.class);
        assertThat(shipped.getStatusCode().value()).isEqualTo(200);
        assertThat(shipped.getBody().path("status").asText()).isEqualTo("SHIPPED");
        assertThat(jdbc.queryForObject(
                "select status from orders where id = ?", String.class, orderId)).isEqualTo("SHIPPED");
        assertThat(jdbc.queryForObject(
                "select quantity_on_hand from inventory_items where product_id = 1 and warehouse_id = 1", Integer.class))
                .isEqualTo(2);
        assertThat(jdbc.queryForObject(
                "select quantity_reserved from inventory_items where product_id = 1 and warehouse_id = 1", Integer.class))
                .isZero();
    }

    private HttpEntity<Void> bearer(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return new HttpEntity<>(headers);
    }

    private HttpEntity<Map<String, Object>> jsonBearer(String token, Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return new HttpEntity<>(body, headers);
    }
}
