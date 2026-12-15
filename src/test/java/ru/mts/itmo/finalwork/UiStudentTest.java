package ru.mts.itmo.finalwork;

import com.microsoft.playwright.options.AriaRole;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

@Tag("assignment")
@Tag("ui")
class UiStudentTest {
    @Test
    @Tag("smoke")
    void UI01_createAndCancelInBrowser() throws Exception {
        try (TestSupport t = new TestSupport()) {
            var page = t.page();
            page.getByLabel("Название заказа").fill("Атлас");
            page.getByLabel("Количество").fill("3");
            page.getByText("Создать заказ").click();
            var message = page.getByRole(AriaRole.ALERT);
            assertThat(message).hasText("Заказ создан");
            var row = page.locator("#orders tr");
            assertThat(row).hasCount(1);
            var cells = row.getByRole(AriaRole.CELL);
            assertThat(cells.nth(0)).hasText("Атлас");
            assertThat(cells.nth(1)).hasText("3");
            assertThat(cells.nth(2)).hasText("2700");
            assertThat(cells.nth(3)).hasText("NEW");
            String id = row.getAttribute("data-id");
            row.getByText("Подробнее").click();
            var details = page.locator("#details");
            assertThat(details).containsText(id);
            assertThat(details).containsText("NEW");
            var cancel = row.getByText("Отменить");
            cancel.click();
            assertThat(message).hasText("Заказ отменён");
            assertThat(row).hasAttribute("data-id", id);
            assertThat(cells.nth(3)).hasText("CANCELLED");
            assertThat(cancel).isDisabled();
            row.getByText("Подробнее").click();
            assertThat(details).containsText("CANCELLED");
            assertThat(details).containsText(id);
        }
    }

    @Test
    void UI02_showServerValidationError() throws Exception {
        try (TestSupport t = new TestSupport()) {
            var page = t.page();
            page.getByLabel("Название заказа").fill("");
            var response = page.waitForResponse(
                r -> r.url().equals(t.app.baseUrl() + "/api/orders") && r.request().method().equals("POST"),
                () -> page.getByText("Создать заказ").click());
            assertEquals(400, response.status());
            var error = App.JSON.readTree(response.text());
            assertEquals("VALIDATION", error.path("code").asText());
            String message = "Название: от 1 до 80 символов после удаления пробелов по краям";
            assertEquals(message, error.path("message").asText());
            assertThat(page.getByRole(AriaRole.ALERT)).hasText(message);
            assertThat(page.locator("#orders tr")).hasCount(0);
        }
    }
}
