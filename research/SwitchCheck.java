import com.microsoft.playwright.*;
import java.nio.file.Path;
import java.time.LocalTime;
import java.util.concurrent.atomic.AtomicReference;
import ru.mts.itmo.finalwork.TestSupport;

class SwitchCheck {
    public static void main(String[] args) throws Exception {
        try (TestSupport t = new TestSupport()) {
            Page page = t.page();
            page.fill("#title", "Атлас Алисы");
            page.click("button[type=submit]");
            page.getByText("Заказ создан").waitFor();
            String path = "/api/orders/" + page.locator("#orders tr").getAttribute("data-id");
            var pending = new AtomicReference<Route>();
            page.route(t.app.baseUrl() + path, pending::set);
            page.getByText("Подробнее").click();
            page.waitForCondition(() -> pending.get() != null);
            Route route = pending.get();
            APIResponse response = route.fetch();
            System.out.println(LocalTime.now() + " Alice GET " + response.status() + " " + response.text());
            page.selectOption("#user", "bob");
            page.waitForCondition(() -> page.locator("#orders tr").count() == 0);
            System.out.println(LocalTime.now() + " Bob before delivery: " + page.innerText("#details"));
            route.fulfill(new Route.FulfillOptions().setResponse(response));
            page.locator("#details").getByText("Атлас Алисы").waitFor();
            System.out.println(LocalTime.now() + " user=" + page.inputValue("#user") +
                " rows=" + page.locator("#orders tr").count() + " details=" + page.innerText("#details"));
            page.screenshot(new Page.ScreenshotOptions().setFullPage(true).setPath(Path.of(args[0])));
            var denied = t.request("GET", path, "bob", null);
            System.out.println(LocalTime.now() + " Bob GET " + denied.statusCode() + " " + denied.body());
        }
    }
}
