package dev.homelab.web;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.WaitForSelectorState;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("browser-smoke")
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "spring.datasource.url=jdbc:h2:mem:discovery-smoke;DB_CLOSE_DELAY=-1"
)
public class DynamicDiscoverySmokeTest {
    @LocalServerPort
    private int port;

    @Test
    public void displaysMethodAvailabilityAndRequiresScopeConfirmation() {
        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true))) {
            Page page = browser.newPage();
            page.navigate("http://127.0.0.1:" + port);
            page.locator("[data-view='discovery']").click();
            page.locator("#discovery-catalog .discovery-method-card").first().waitFor();

            String catalog = page.locator("#discovery-catalog").textContent();
            assertTrue(catalog.contains("mDNS / DNS-SD"));
            assertTrue(catalog.contains("DHCP lease data"));
            assertTrue(catalog.contains("Not available yet"));
            assertFalse(page.locator("#discovery-scope-confirmation").isChecked());
            assertTrue(page.locator("#start-discovery").isDisabled());
        }
    }

    @Test
    public void savesNetworkSegmentSubnetFromInventory() {
        try (Playwright playwright = Playwright.create();
             Browser browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true))) {
            Page page = browser.newPage();
            page.navigate("http://127.0.0.1:" + port);
            page.locator("[data-view='network']").click();
            page.locator("[data-add='NETWORK']").click();
            page.locator("#entity-dialog").waitFor();

            assertEquals("NETWORK", page.locator("#entity-form select[name='type']").inputValue());
            page.locator("#entity-form input[name='name']").fill("Browser VLAN segment");
            page.locator("#entity-form input[name='role']").fill("VLAN 77");
            page.locator("#entity-form input[name='vlan']").fill("77");
            page.locator("#entity-form textarea[name='subnets']").fill("172.20.77.0/24");
            page.locator("#save-button").click();
            page.locator("#entity-dialog").waitFor(new Locator.WaitForOptions().setState(WaitForSelectorState.HIDDEN));

            assertTrue(page.locator("#vlan-grid").textContent().contains("172.20.77.0/24"));
        }
    }
}
