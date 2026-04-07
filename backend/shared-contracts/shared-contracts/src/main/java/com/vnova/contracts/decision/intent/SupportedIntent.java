package com.vnova.contracts.decision.intent;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Strict registry of intent types supported by Core routing.
 *
 * <p>Core must never execute unknown actions. Use {@link #fromIntentName(String)} to convert an
 * incoming intent name into a deterministic enum value (falling back to {@link #UNSUPPORTED}).</p>
 *
 * <p><b>Important:</b> Intent name matching is intentionally tolerant. The mapping canonicalizes the
 * input (case-insensitive; ignores non-alphanumeric separators) so that common wire variants such as
 * {@code "cart.add"}, {@code "cart_add"}, {@code "CART ADD"}, etc. resolve to the same supported intent.</p>
 */
public enum SupportedIntent {
    PRODUCT_SEARCH("product.search"),
    PRODUCT_DETAILS("product.details"),
    ADD_TO_CART("cart.add"),
    REMOVE_FROM_CART("cart.remove"),
    VIEW_CART("cart.view"),
    CHECKOUT("checkout"),
    ORDER_STATUS("order.status"),
    UNSUPPORTED("unsupported");

    private static final Map<String, SupportedIntent> LOOKUP = buildLookup();

    private final String intentName;

    SupportedIntent(String intentName) {
        this.intentName = intentName;
    }

    public String intentName() {
        return intentName;
    }

    public boolean isSupported() {
        return this != UNSUPPORTED;
    }

    public static SupportedIntent fromIntentName(String rawIntentName) {
        if (rawIntentName == null || rawIntentName.isBlank()) {
            return UNSUPPORTED;
        }
        return LOOKUP.getOrDefault(canonicalKey(rawIntentName), UNSUPPORTED);
    }

    private static Map<String, SupportedIntent> buildLookup() {
        var map = new LinkedHashMap<String, SupportedIntent>();
        for (var intent : values()) {
            map.put(canonicalKey(intent.intentName), intent);
            map.put(canonicalKey(intent.name()), intent);
        }
        return Map.copyOf(map);
    }

    private static String canonicalKey(String value) {
        var lowered = value.toLowerCase(Locale.ROOT);
        var out = new StringBuilder(lowered.length());
        for (int i = 0; i < lowered.length(); i++) {
            char c = lowered.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                out.append(c);
            }
        }
        return out.toString();
    }
}
