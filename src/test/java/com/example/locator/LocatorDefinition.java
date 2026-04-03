package com.example.locator;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Holds all known strategies for finding a single element.
 *
 * Usage:
 *   LocatorDefinition loginBtn = new LocatorDefinition("Login Button")
 *       .primary(LocatorStrategy.Type.ID,    "login-btn",        1)
 *       .fallback(LocatorStrategy.Type.CSS,  "button.login",     2)
 *       .fallback(LocatorStrategy.Type.XPATH,"//button[@data-qa='login']", 3)
 *       .fallback(LocatorStrategy.Type.TAG_AND_TEXT, "Log In",   4);
 */
public class LocatorDefinition {

    private final String                 elementName;
    private final List<LocatorStrategy>  strategies = new ArrayList<>();

    public LocatorDefinition(String elementName) {
        this.elementName = elementName;
    }

    public LocatorDefinition primary(LocatorStrategy.Type type, String value, int priority) {
        strategies.add(new LocatorStrategy(type, value, priority));
        return this;
    }

    public LocatorDefinition fallback(LocatorStrategy.Type type, String value, int priority) {
        strategies.add(new LocatorStrategy(type, value, priority));
        return this;
    }

    /** Returns strategies sorted by priority (lowest first). */
    public List<LocatorStrategy> getSortedStrategies() {
        return strategies.stream()
                .sorted(Comparator.comparingInt(LocatorStrategy::getPriority))
                .toList();
    }

    public String getElementName() { return elementName; }

    @Override
    public String toString() { return "LocatorDefinition[" + elementName + "]"; }
}
