package dev.homelab.web;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("browser-smoke")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "spring.datasource.url=jdbc:h2:mem:playwright-smoke;DB_CLOSE_DELAY=-1"
)
public class MigrationPlanningSmokeTest {
    @LocalServerPort
    private int port;

    @Test
    public void createsTargetAndTracksRetirementDetails() {
        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true))) {
            Page page = browser.newPage();
            page.navigate("http://127.0.0.1:" + port);
            page.locator("[data-view='migration']").click();
            page.locator("#create-migration-plan").click();
            page.locator("#migration-plan-form input[name='name']").fill("Browser migration smoke");
            page.locator("#migration-plan-form textarea[name='description']").fill("Verify the planning workflow.");
            page.locator("#migration-plan-form button[type='submit']").click();
            page.locator("#migration-workspace:not([hidden])").waitFor();

            int currentCount = Integer.parseInt(page.locator("#current-entity-count").textContent());
            assertTrue(currentCount > 0, "The Current snapshot should include the seeded inventory.");
            page.locator("#seed-target").click();
            page.waitForFunction("() => document.querySelector('#target-entity-count').textContent === document.querySelector('#current-entity-count').textContent");
            assertEquals(currentCount, Integer.parseInt(page.locator("#target-entity-count").textContent()));

            Locator firstDisposition = page.locator("#current-entity-list [data-decision-field='disposition']").first();
            firstDisposition.selectOption("RETIRE");
            page.waitForFunction("() => document.querySelector('#retirement-count').textContent === '1'");
            Locator retirementNotes = page.locator("#current-entity-list [data-decision-field='retirementNotes']").first();
            retirementNotes.fill("Decommission after cutover.");
            page.locator("#current-entity-list [data-decision-field='plannedRetirementDate']").first().fill("2027-03-01");
            page.waitForFunction("() => document.querySelector('#retirement-list').textContent.includes('Decommission after cutover.') && document.querySelector('#retirement-list').textContent.includes('2027-03-01')");

            assertEquals("1", page.locator("#retirement-count").textContent());
            assertTrue(page.locator("#retirement-list").textContent().contains("Decommission after cutover."));
        }
    }
}
