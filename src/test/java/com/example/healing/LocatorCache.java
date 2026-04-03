package com.example.healing;

import com.example.locator.LocatorStrategy;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory cache of healed locators.
 *
 * When a primary locator fails and a fallback heals it, the winning
 * strategy is cached. On the next lookup for the same element, the
 * healed strategy is tried first — before falling back to the full chain.
 *
 * This avoids paying the retry cost on every subsequent interaction
 * with an element whose primary locator is broken.
 */
public class LocatorCache {

    private static final Map<String, LocatorStrategy> cache = new ConcurrentHashMap<>();

    /** Store the healed strategy for a given element name. */
    public static void put(String elementName, LocatorStrategy healedStrategy) {
        cache.put(elementName, healedStrategy);
    }

    /** Retrieve the cached healed strategy, if one exists. */
    public static Optional<LocatorStrategy> get(String elementName) {
        return Optional.ofNullable(cache.get(elementName));
    }

    /** Check whether a healed strategy is cached for this element. */
    public static boolean has(String elementName) {
        return cache.containsKey(elementName);
    }

    /** Clear all cached entries — call between test suites if needed. */
    public static void clear() {
        cache.clear();
    }

    /** Return a snapshot of all cached entries (for reporting). */
    public static Map<String, LocatorStrategy> snapshot() {
        return Map.copyOf(cache);
    }

    public static int size() {
        return cache.size();
    }
}
