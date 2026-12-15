package ru.mts.itmo.finalwork;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.http.HttpResponse;
import java.util.UUID;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("api")
class ApiStudentTest {
    @Test
    void API01_createOrderOverHttp() throws Exception {
        try (TestSupport t = new TestSupport()) {
            var order = create(t, "alice", "  Книга  ", 3);
            assertEquals(2700, order.path("totalRub").longValue());
            String path = ORDERS + "/" + order.get("id").asText();
            assertEquals(order, body(t.request("GET", path, "alice", null), 200));
        }
    }

    @Test
    void API02_invalidQuantityIsRejected() throws Exception {
        try (TestSupport t = new TestSupport()) {
            var before = body(t.request("GET", ORDERS, "alice", null), 200);
            assertTrue(before.isArray() && before.isEmpty());
            error(t.request("POST", ORDERS, "alice", payload("Атлас", 6)), 400, "VALIDATION");
            assertEquals(before, body(t.request("GET", ORDERS, "alice", null), 200));
        }
    }

    @Test
    @Tag("smoke")
    void API03_anotherUserCannotRead() throws Exception {
        try (TestSupport t = new TestSupport()) {
            String title = "Личный дневник";
            var order = create(t, "alice", title, 1);
            String path = ORDERS + "/" + order.get("id").asText();
            var response = t.request("GET", path, "bob", null);
            var denied = error(response, 403, "FORBIDDEN");
            assertFalse(denied.toString().contains(title));
            assertFalse(denied.toString().contains(order.get("id").asText()));
            assertEquals(order, body(t.request("GET", path, "alice", null), 200));
        }
    }

    @Test
    void API04_titleAndQuantityBoundaries() throws Exception {
        try (TestSupport t = new TestSupport()) {
            assertEquals(1000, create(t, "alice", " Я ", 1).get("totalRub").longValue());
            assertEquals(4500, create(t, "alice", " " + "Я".repeat(80) + " ", 5).get("totalRub").longValue());
            var before = body(t.request("GET", ORDERS, "alice", null), 200);
            assertTrue(before.isArray());
            assertEquals(2, before.size());
            for (String invalid : new String[] {
                payload(" ", 1), payload("Я".repeat(81), 1), payload("Я", 0), payload(null, 1),
                "", "{", "{}", "{\"title\":\"Я\"}", "{\"quantity\":1}", payload("Я", 1) + "{}",
                "{\"title\":\"Я\",\"quantity\":null}", "{\"title\":\"Я\",\"quantity\":1.5}",
                "{\"title\":\"Я\",\"quantity\":\"1\"}", "{\"title\":123,\"quantity\":1}"
            }) {
                error(t.request("POST", ORDERS, "alice", invalid), 400, "VALIDATION");
                assertEquals(before, body(t.request("GET", ORDERS, "alice", null), 200), invalid);
            }
        }
    }

    @Test
    void API05_listsArePrivate() throws Exception {
        try (TestSupport t = new TestSupport()) {
            var alice = create(t, "alice", "Атлас", 2);
            var bob = create(t, "bob", "Атлас", 2);
            assertNotEquals(alice.get("id"), bob.get("id"));
            assertEquals(App.JSON.createArrayNode().add(alice), body(t.request("GET", ORDERS, "alice", null), 200));
            assertEquals(App.JSON.createArrayNode().add(bob), body(t.request("GET", ORDERS, "bob", null), 200));
        }
    }

    @Test
    void API06_cancelOnlyOwnNewOrder() throws Exception {
        try (TestSupport t = new TestSupport()) {
            var order = create(t, "alice", "Атлас", 3);
            String path = ORDERS + "/" + order.get("id").asText();
            String cancel = path + "/cancel";
            error(t.request("POST", cancel, "bob", null), 403, "FORBIDDEN");
            assertEquals(order, body(t.request("GET", path, "alice", null), 200));
            var cancelled = body(t.request("POST", cancel, "alice", null), 200);
            assertEquals("CANCELLED", cancelled.path("status").asText());
            assertEquals(order.get("id"), cancelled.get("id"));
            error(t.request("POST", cancel, "alice", null), 409, "ALREADY_CANCELLED");
            assertEquals(cancelled, body(t.request("GET", path, "alice", null), 200));
            String missing = ORDERS + "/" + UUID.randomUUID();
            error(t.request("GET", missing, "alice", null), 404, "NOT_FOUND");
            error(t.request("POST", missing + "/cancel", "alice", null), 404, "NOT_FOUND");
        }
    }

    @Test
    void API07_missingAndUnknownTokens() throws Exception {
        try (TestSupport t = new TestSupport()) {
            var order = create(t, "alice", "Атлас", 3);
            String path = ORDERS + "/" + order.get("id").asText();
            for (String user : new String[]{null, "unknown"}) {
                error(t.request("GET", ORDERS, user, null), 401, "UNAUTHORIZED");
                error(t.request("POST", ORDERS, user, payload("Я", 1)), 401, "UNAUTHORIZED");
                error(t.request("GET", path, user, null), 401, "UNAUTHORIZED");
                error(t.request("POST", path + "/cancel", user, null), 401, "UNAUTHORIZED");
            }
            assertEquals(App.JSON.createArrayNode().add(order), body(t.request("GET", ORDERS, "alice", null), 200));
        }
    }

    private static final String ORDERS = "/api/orders";

    private static String payload(String title, int quantity) throws Exception {
        return App.JSON.writeValueAsString(App.JSON.createObjectNode().put("title", title).put("quantity", quantity));
    }

    private static JsonNode body(HttpResponse<String> response, int status) throws Exception {
        assertEquals(status, response.statusCode(), response::body);
        return App.JSON.readTree(response.body());
    }

    private static JsonNode error(HttpResponse<String> response, int status, String code) throws Exception {
        var problem = body(response, status);
        assertEquals(code, problem.path("code").asText());
        assertTrue(problem.path("message").isTextual() && !problem.get("message").asText().isBlank());
        assertEquals(2, problem.size(), "Ожидаются только code и message");
        return problem;
    }

    private static JsonNode create(TestSupport t, String user, String title, int quantity) throws Exception {
        var order = body(t.request("POST", ORDERS, user, payload(title, quantity)), 201);
        String id = order.path("id").asText();
        assertEquals(UUID.fromString(id).toString(), id);
        assertEquals(user, order.path("owner").asText());
        assertEquals(title.strip(), order.path("title").asText());
        assertTrue(order.path("quantity").isIntegralNumber());
        assertEquals(quantity, order.path("quantity").longValue());
        assertTrue(order.path("totalRub").isIntegralNumber());
        assertEquals("NEW", order.path("status").asText());
        return order;
    }
}
