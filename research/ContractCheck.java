import ru.mts.itmo.finalwork.TestSupport;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;

class ContractCheck {
    static void send(TestSupport t, String method, String path, String data) throws Exception {
        var response = t.request(method, path, "alice", data);
        System.out.printf("%s %s %s bytes=%d => %d %s%n", LocalTime.now(), method, path,
                data == null ? 0 : data.getBytes(StandardCharsets.UTF_8).length,
                response.statusCode(), response.body());
    }
    public static void main(String[] args) throws Exception {
        try (TestSupport t = new TestSupport()) {
            String path = "/api/orders";
            String base = "{\"title\":\"Атлас\",\"quantity\":2}";
            String limit = base + " ".repeat(16384 - base.getBytes(StandardCharsets.UTF_8).length);
            send(t, "POST", path, limit);
            send(t, "POST", path, limit + " ");
            send(t, "PUT", path, base);
            send(t, "GET", "/api/missing", null);
            send(t, "GET", path, null);
        }
    }
}
