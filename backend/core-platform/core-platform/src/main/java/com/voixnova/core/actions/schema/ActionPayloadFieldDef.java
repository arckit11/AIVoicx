package com.voixnova.core.actions.schema;

/**
 * Describes a required action payload field and its expected Java type.
 *
 * @param fieldName required payload key
 * @param expectedType required Java type for the field value
 */
public record ActionPayloadFieldDef(String fieldName, Class<?> expectedType) {
}
