package com.example.healing;

import com.example.locator.LocatorDefinition;
import com.example.locator.LocatorStrategy;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.logging.Logger;

/**
 * Self-healing WebDriver wrapper.
 *
 * Wraps a standard WebDriver and intercepts element lookups.
 * When the primary locator fails, it walks the fallback chain
 * until the element is found — then caches the winning strategy.
 *
 * Healing logic:
 *   1. Check LocatorCache — if a healed strategy is cached, try it first
 *   2. Try strategies in priority order (primary → fallback 1 → fallback 2 → …)
 *   3. On success with a non-primary strategy: cache it + log the heal event
 *   4. On total failure: throw NoSuchElementException with full context
 */
public class SelfHealingDriver {

    private static final Logger log = Logger.getLogger(SelfHealingDriver.class.getName());

    private final WebDriver    driver;
    private final WebDriverWait wait;
    private final HealingReport report;

    public SelfHealingDriver(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.wait   = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
        this.report = HealingReport.getInstance();
    }

    public SelfHealingDriver(WebDriver driver) {
        this(driver, 10);
    }

    /**
     * Find an element using the self-healing strategy chain.
     *
     * @param definition  All known locators for this element, in priority order
     * @return            The found WebElement
     * @throws NoSuchElementException if all strategies fail
     */
    public WebElement findElement(LocatorDefinition definition) {
        String elementName = definition.getElementName();
        List<LocatorStrategy> strategies = definition.getSortedStrategies();

        if (strategies.isEmpty()) {
            throw new IllegalArgumentException("No strategies defined for: " + elementName);
        }

        LocatorStrategy primary = strategies.get(0);

        // --- 1. Try cached healed strategy first ---
        if (LocatorCache.has(elementName)) {
            LocatorStrategy cached = LocatorCache.get(elementName).get();
            WebElement el = tryLocate(cached.toBy());
            if (el != null) {
                log.info(String.format("[cache hit] %s → %s", elementName, cached));
                HealingResult result = new HealingResult(
                        elementName, HealingResult.Status.HEALED, cached, primary, 1);
                report.record(result);
                return el;
            }
            // Cache is stale — clear and fall through to full chain
            LocatorCache.clear();
        }

        // --- 2. Walk the full strategy chain ---
        int attempts = 0;
        for (LocatorStrategy strategy : strategies) {
            attempts++;
            WebElement el = tryLocate(strategy.toBy());
            if (el != null) {
                HealingResult.Status status = (attempts == 1)
                        ? HealingResult.Status.PRIMARY_SUCCESS
                        : HealingResult.Status.HEALED;

                HealingResult result = new HealingResult(
                        elementName, status, strategy, primary, attempts);
                report.record(result);

                if (status == HealingResult.Status.HEALED) {
                    log.warning(String.format(
                            "[HEALED] %s — primary '%s' failed, using '%s'",
                            elementName, primary, strategy));
                    LocatorCache.put(elementName, strategy);
                }

                return el;
            }
        }

        // --- 3. All strategies exhausted ---
        HealingResult failed = new HealingResult(
                elementName, HealingResult.Status.FAILED, null, primary, attempts);
        report.record(failed);

        throw new NoSuchElementException(String.format(
                "Element '%s' not found after trying %d strategies: %s",
                elementName, attempts, strategies));
    }

    /**
     * Attempt to locate an element using the given By.
     * Returns null (instead of throwing) if the element is not found.
     */
    private WebElement tryLocate(By by) {
        try {
            return wait.until(ExpectedConditions.presenceOfElementLocated(by));
        } catch (Exception e) {
            return null;
        }
    }

    /** Delegate standard WebDriver calls through to the underlying driver. */
    public WebDriver getDriver() { return driver; }

    public void get(String url)  { driver.get(url); }
    public void quit()           { driver.quit(); }
    public String getTitle()     { return driver.getTitle(); }
    public String getCurrentUrl(){ return driver.getCurrentUrl(); }
}
