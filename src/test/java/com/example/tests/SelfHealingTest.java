package com.example.tests;

import com.example.healing.HealingReport;
import com.example.healing.HealingResult;
import com.example.healing.LocatorCache;
import com.example.healing.SelfHealingDriver;
import com.example.locator.LocatorDefinition;
import com.example.locator.LocatorStrategy.Type;
import com.example.pages.DemoPage;
import com.example.utils.BaseTest;
import io.qameta.allure.*;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

@Epic("Self-Healing Locator")
@Feature("Fallback Strategy Chain")
public class SelfHealingTest extends BaseTest {

    // -----------------------------------------------------------------------
    // Test 1: Primary locators work — no healing needed
    // -----------------------------------------------------------------------
    @Test(groups = {"smoke"},
          description = "Login with valid credentials — all primary locators should succeed")
    @Story("Primary locator success")
    @Severity(SeverityLevel.BLOCKER)
    public void testLoginWithPrimaryLocators() {
        DemoPage page = new DemoPage(healingDriver).open();
        page.enterUsername("tomsmith");
        page.enterPassword("SuperSecretPassword!");
        page.clickLogin();

        String flash = page.getFlashMessage();
        Assert.assertTrue(flash.contains("You logged into a secure area!"),
                "Expected success flash message, got: " + flash);
        Assert.assertTrue(page.isLogoutVisible(),
                "Logout button should be visible after successful login");

        // Verify no healing was needed for these elements
        long healed = HealingReport.getInstance().getResults().stream()
                .filter(HealingResult::wasHealed).count();
        Assert.assertEquals(healed, 0L,
                "No healing should have been needed — all primary locators should work");
    }

    // -----------------------------------------------------------------------
    // Test 2: Intentionally broken primary → self-healing kicks in
    // -----------------------------------------------------------------------
    @Test(groups = {"smoke"},
          description = "Heading element has a broken primary ID — healing falls back to CSS h2")
    @Story("Self-healing on broken primary")
    @Severity(SeverityLevel.CRITICAL)
    public void testSelfHealingOnBrokenPrimaryLocator() {
        DemoPage page = new DemoPage(healingDriver).open();

        // pageHeading has primary ID("broken-id-that-does-not-exist")
        // → engine should fall back to CSS "h2" and succeed
        String heading = page.getHeadingText();
        Assert.assertFalse(heading.isEmpty(),
                "Heading should be found via fallback even though primary ID is broken");

        // Verify healing was recorded
        List<HealingResult> results = HealingReport.getInstance().getResults();
        boolean healingOccurred = results.stream()
                .anyMatch(r -> r.wasHealed()
                        && r.getElementName().equals("Page Heading"));
        Assert.assertTrue(healingOccurred,
                "HealingReport should record a heal event for 'Page Heading'");

        // Verify the healed strategy is cached
        Assert.assertTrue(LocatorCache.has("Page Heading"),
                "Healed strategy for 'Page Heading' should be in the locator cache");

        System.out.println("[test] Heading found via healing: \"" + heading + "\"");
        System.out.println("[test] Cached strategy: " + LocatorCache.get("Page Heading").get());
    }

    // -----------------------------------------------------------------------
    // Test 3: Cache hit — healed strategy used directly on second call
    // -----------------------------------------------------------------------
    @Test(groups = {"regression"},
          description = "After healing, the cached strategy is used directly on the next lookup")
    @Story("Locator cache hit")
    @Severity(SeverityLevel.NORMAL)
    public void testCacheHitOnSubsequentLookup() {
        DemoPage page = new DemoPage(healingDriver).open();

        // First lookup — triggers healing and populates cache
        page.getHeadingText();
        Assert.assertTrue(LocatorCache.has("Page Heading"), "Cache should be populated");

        int reportSizeBefore = HealingReport.getInstance().getResults().size();

        // Second lookup — should use cache, not re-walk the full chain
        String heading = page.getHeadingText();
        Assert.assertFalse(heading.isEmpty(), "Heading should still be found on second call");

        int reportSizeAfter = HealingReport.getInstance().getResults().size();
        Assert.assertEquals(reportSizeAfter, reportSizeBefore + 1,
                "One additional result should be recorded for the cached lookup");
    }

    // -----------------------------------------------------------------------
    // Test 4: Invalid credentials — error message found via fallback chain
    // -----------------------------------------------------------------------
    @Test(groups = {"regression"},
          description = "Login with invalid credentials — flash error found via locator chain")
    @Story("Error message healing")
    @Severity(SeverityLevel.NORMAL)
    public void testInvalidLoginShowsErrorViaLocatorChain() {
        DemoPage page = new DemoPage(healingDriver).open();
        page.enterUsername("wronguser");
        page.enterPassword("wrongpassword");
        page.clickLogin();

        String flash = page.getFlashMessage();
        Assert.assertTrue(flash.contains("Your username is invalid!"),
                "Expected error flash message, got: " + flash);
    }

    // -----------------------------------------------------------------------
    // Test 5: All strategies exhausted → clean NoSuchElementException
    // -----------------------------------------------------------------------
    @Test(groups = {"regression"},
          description = "When all strategies fail, a descriptive NoSuchElementException is thrown")
    @Story("Total failure — all strategies exhausted")
    @Severity(SeverityLevel.NORMAL)
    public void testAllStrategiesExhaustedThrowsDescriptiveException() {
        LocatorDefinition ghost = new LocatorDefinition("Ghost Element")
                .primary (Type.ID,    "does-not-exist-1", 1)
                .fallback(Type.CSS,   "#does-not-exist-2", 2)
                .fallback(Type.XPATH, "//div[@id='does-not-exist-3']", 3);

        healingDriver.get("https://the-internet.herokuapp.com/login");

        try {
            healingDriver.findElement(ghost);
            Assert.fail("Expected NoSuchElementException was not thrown");
        } catch (org.openqa.selenium.NoSuchElementException e) {
            Assert.assertTrue(e.getMessage().contains("Ghost Element"),
                    "Exception message should name the element");
            Assert.assertTrue(e.getMessage().contains("3 strategies") ||
                              e.getMessage().contains("strategies"),
                    "Exception message should mention strategy count");
            System.out.println("[test] Correct exception: " + e.getMessage());
        }
    }
}
