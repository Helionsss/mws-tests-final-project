import com.microsoft.playwright.*;
import java.util.concurrent.atomic.AtomicReference;
import java.nio.file.Path;
import java.time.LocalTime;
import ru.mts.itmo.finalwork.TestSupport;

class ListCheck {
    static void state(Page page, String name) {
        System.out.println(LocalTime.now() + " " + name + " user=" + page.inputValue("#user")
            + " rows=" + page.innerText("#orders") + " message=" + page.innerText("#message"));
        page.screenshot(new Page.ScreenshotOptions().setFullPage(true).setPath(Path.of("target/" + name + ".png")));
    }

    public static void main(String[] args) throws Exception {
        try (TestSupport t = new TestSupport()) {
            var page = t.page();
            page.fill("#title", "Карта Алисы");
            page.click("button[type=submit]");
            page.getByText("Заказ создан").waitFor();
            String path = "/api/orders/" + page.locator("#orders tr").getAttribute("data-id");
            var pending = new AtomicReference<Route>();
            page.route(t.app.baseUrl() + "/api/orders", route -> {
                if (route.request().headers().get("authorization").endsWith("alice")) pending.set(route);
                else route.resume();
            });
            page.selectOption("#user", "bob");
            page.waitForCondition(() -> page.locator("#orders tr").count() == 0);
            page.selectOption("#user", "alice");
            page.waitForCondition(() -> pending.get() != null);
            var response = pending.get().fetch();
            System.out.println("Alice GET " + response.status() + " " + response.text());
            var bob = page.waitForResponse(r -> r.url().endsWith("/api/orders"),
                () -> page.selectOption("#user", "bob"));
            System.out.println("Bob GET " + bob.status() + " " + bob.text());
            state(page, "list-before");
            pending.get().fulfill(new Route.FulfillOptions().setResponse(response));
            page.getByText("Карта Алисы").waitFor();
            state(page, "list-after");
            var result = page.waitForResponse(r -> r.url().endsWith("/cancel"),
                () -> page.getByText("Отменить").click());
            page.getByText("Нет доступа к заказу").waitFor();
            System.out.println("Bob cancel " + result.status() + " " + result.text());
            state(page, "list-cancel");
            System.out.println("Alice GET after attempt " + t.request("GET", path, "alice", null).body());
        }
    }
}
