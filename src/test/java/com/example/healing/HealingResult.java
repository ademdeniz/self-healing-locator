package com.example.healing;

import com.example.locator.LocatorStrategy;

/**
 * Result of a single element lookup attempt by the self-healing engine.
 */
public class HealingResult {

    public enum Status { PRIMARY_SUCCESS, HEALED, FAILED }

    private final String          elementName;
    private final Status          status;
    private final LocatorStrategy usedStrategy;
    private final LocatorStrategy primaryStrategy;
    private final int             attemptsCount;

    public HealingResult(String elementName,
                         Status status,
                         LocatorStrategy usedStrategy,
                         LocatorStrategy primaryStrategy,
                         int attemptsCount) {
        this.elementName     = elementName;
        this.status          = status;
        this.usedStrategy    = usedStrategy;
        this.primaryStrategy = primaryStrategy;
        this.attemptsCount   = attemptsCount;
    }

    public boolean wasHealed()   { return status == Status.HEALED; }
    public boolean wasSuccess()  { return status != Status.FAILED; }

    public String          getElementName()     { return elementName; }
    public Status          getStatus()          { return status; }
    public LocatorStrategy getUsedStrategy()    { return usedStrategy; }
    public LocatorStrategy getPrimaryStrategy() { return primaryStrategy; }
    public int             getAttemptsCount()   { return attemptsCount; }

    @Override
    public String toString() {
        return switch (status) {
            case PRIMARY_SUCCESS ->
                String.format("[✓] %s — primary %s worked on first try",
                        elementName, primaryStrategy);
            case HEALED ->
                String.format("[⚕] %s — primary %s FAILED, healed with %s (attempt %d)",
                        elementName, primaryStrategy, usedStrategy, attemptsCount);
            case FAILED ->
                String.format("[✗] %s — ALL %d strategies exhausted, element not found",
                        elementName, attemptsCount);
        };
    }
}
