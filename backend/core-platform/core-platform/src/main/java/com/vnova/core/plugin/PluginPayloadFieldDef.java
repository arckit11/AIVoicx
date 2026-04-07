package com.vnova.core.plugin;

/**
 * Describes a single required field in a plugin command payload schema.
 *
 * @param fieldName    the JSON field name expected in the payload
 * @param expectedType the Java type the value must be assignable to
 */
public record PluginPayloadFieldDef(String fieldName, Class<?> expectedType) {

    /**
     * Convenience factory for a String field.
     */
    public static PluginPayloadFieldDef stringField(String name) {
        return new PluginPayloadFieldDef(name, String.class);
    }

    /**
     * Convenience factory for an integer/number field.
     */
    public static PluginPayloadFieldDef intField(String name) {
        return new PluginPayloadFieldDef(name, Number.class);
    }
}
