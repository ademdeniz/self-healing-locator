package com.example.locator;

import org.openqa.selenium.By;

/**
 * Represents a single locator strategy with a priority rank.
 *
 * Strategies are tried in order of priority (lower = tried first).
 * When the primary locator fails, the engine walks down the chain
 * until it finds a working one — or exhausts all options.
 */
public class LocatorStrategy {

    public enum Type {
        ID,
        CSS,
        XPATH,
        NAME,
        LINK_TEXT,
        PARTIAL_LINK_TEXT,
        TAG_AND_TEXT,
        ACCESSIBILITY_ID   // for Appium / aria-label
    }

    private final Type   type;
    private final String value;
    private final int    priority;   // lower = tried sooner

    public LocatorStrategy(Type type, String value, int priority) {
        this.type     = type;
        this.value    = value;
        this.priority = priority;
    }

    /** Convert to a Selenium By locator. */
    public By toBy() {
        return switch (type) {
            case ID                -> By.id(value);
            case CSS               -> By.cssSelector(value);
            case XPATH             -> By.xpath(value);
            case NAME              -> By.name(value);
            case LINK_TEXT         -> By.linkText(value);
            case PARTIAL_LINK_TEXT -> By.partialLinkText(value);
            case TAG_AND_TEXT      -> By.xpath("//*[normalize-space(text())='" + value + "']");
            case ACCESSIBILITY_ID  -> By.cssSelector("[aria-label='" + value + "']");
        };
    }

    public Type   getType()     { return type; }
    public String getValue()    { return value; }
    public int    getPriority() { return priority; }

    @Override
    public String toString() {
        return String.format("%s(\"%s\")", type, value);
    }
}
