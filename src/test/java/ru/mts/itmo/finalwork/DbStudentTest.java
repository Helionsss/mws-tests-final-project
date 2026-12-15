package ru.mts.itmo.finalwork;

import java.sql.*;
import java.util.UUID;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("db")
class DbStudentTest {
    @Test
    void DB01_savedOrderHasExpectedColumns() throws Exception {
        try (TestSupport t = new TestSupport(); var connection = t.app.database().connection()) {
            var response = t.request("POST", "/api/orders", "alice", "{\"title\":\"  Карта  \",\"quantity\":5}");
            assertEquals(201, response.statusCode());
            String id = App.JSON.readTree(response.body()).get("id").asText();
            checkOrder(connection, id, "NEW");
            assertEquals(200, t.request("POST", "/api/orders/" + id + "/cancel", "alice", null).statusCode());
            checkOrder(connection, id, "CANCELLED");
        }
    }

    @Test
    void DB02_databaseRejectsInvalidQuantity() throws Exception {
        try (TestSupport t = new TestSupport(); var connection = t.app.database().connection();
             var insert = connection.prepareStatement(
                 "INSERT INTO orders (id, owner, title, quantity, total_rub, status) VALUES (?, 'alice', 'Карта', ?, 1000, ?)");
             var count = connection.prepareStatement("SELECT COUNT(*) FROM orders WHERE id = ?")) {
            String id = UUID.randomUUID().toString();
            insert.setString(1, id);
            count.setString(1, id);
            insert.setInt(2, 0);
            insert.setString(3, "NEW");
            assertRejected(insert, count, "23513", 0);
            insert.setInt(2, 6);
            assertRejected(insert, count, "23513", 0);
            insert.setInt(2, 1);
            insert.setString(3, "PAID");
            assertRejected(insert, count, "23513", 0);
            insert.setString(3, "NEW");
            assertEquals(1, insert.executeUpdate());
            assertRejected(insert, count, "23505", 1);
        }
    }

    private void checkOrder(Connection connection, String id, String status) throws SQLException {
        try (var query = connection.prepareStatement(
                "SELECT owner, title, quantity, total_rub, status FROM orders WHERE id = ?")) {
            query.setString(1, id);
            try (var rows = query.executeQuery()) {
                assertTrue(rows.next());
                assertEquals("alice", rows.getString("owner"));
                assertEquals("Карта", rows.getString("title"));
                assertEquals(5, rows.getInt("quantity"));
                assertEquals(4500, rows.getInt("total_rub"));
                assertEquals(status, rows.getString("status"));
                assertFalse(rows.next());
            }
        }
    }

    private void assertRejected(PreparedStatement insert, PreparedStatement count,
                                String state, int expectedCount) throws SQLException {
        SQLException error = assertThrows(SQLException.class, insert::executeUpdate);
        assertEquals(state, error.getSQLState());
        try (var rows = count.executeQuery()) {
            assertTrue(rows.next());
            assertEquals(expectedCount, rows.getInt(1));
        }
    }
}
