package com.voixnova.core.actions.schema;

import com.voixnova.core.actions.ActionType;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Maintains the required payload fields for each {@link ActionType}.
 *
 * <p>
 * This registry is the single source of truth for which fields must be
 * present in the payload when a given action is invoked. Consumers can
 * call {@link #getRequiredFields(ActionType)} to retrieve the list of
 * mandatory field names for validation purposes.
 * </p>
 */
@Component
public class ActionPayloadSchemaRegistry {

    private static final Map<ActionType, List<ActionPayloadFieldDef>> SCHEMA;

    static {
        Map<ActionType, List<ActionPayloadFieldDef>> map = new EnumMap<>(ActionType.class);

        map.put(ActionType.CATALOG_SEARCH, List.of(
                new ActionPayloadFieldDef("query", String.class)));
        map.put(ActionType.CART_ADD, List.of(
                new ActionPayloadFieldDef("sku_id", String.class),
                new ActionPayloadFieldDef("quantity", Number.class)));
        map.put(ActionType.CART_VIEW, List.of(
                new ActionPayloadFieldDef("session_id", String.class)));
        map.put(ActionType.ORDER_STATUS, List.of(
                new ActionPayloadFieldDef("order_id", String.class)));
        map.put(ActionType.ADMIN_OVERRIDE_ORDER_STATUS, List.of(
                new ActionPayloadFieldDef("order_id", String.class),
                new ActionPayloadFieldDef("status", String.class)));
        map.put(ActionType.ADMIN_CLEAR_ORDER_OVERRIDE, List.of(
                new ActionPayloadFieldDef("order_id", String.class)));
        map.put(ActionType.INITIATE_CHECKOUT, List.of(
                new ActionPayloadFieldDef("session_id", String.class)));
        map.put(ActionType.ORDER_CREATE, List.of(
                new ActionPayloadFieldDef("checkout_session_id", String.class),
                new ActionPayloadFieldDef("payment_token", String.class)));

        SCHEMA = Collections.unmodifiableMap(map);
    }

    /**
     * Returns the required payload fields for the given action type.
     *
     * @param actionType the action to look up
     * @return an unmodifiable list of required field names, or an empty list
     *         if the action type has no registered schema
     */
    public List<String> getRequiredFields(ActionType actionType) {
        return getFieldDefinitions(actionType).stream()
                .map(ActionPayloadFieldDef::fieldName)
                .collect(Collectors.toUnmodifiableList());
    }

    /**
     * Returns the required field definitions for the given action type.
     *
     * @param actionType the action to look up
     * @return an unmodifiable list of field definitions, or an empty list if not registered
     */
    public List<ActionPayloadFieldDef> getFieldDefinitions(ActionType actionType) {
        return SCHEMA.getOrDefault(actionType, List.of());
    }

    /**
     * Returns the full schema map (read-only).
     *
     * @return an unmodifiable map of action types to their required fields
     */
    public Map<ActionType, List<ActionPayloadFieldDef>> getAllSchemas() {
        return SCHEMA;
    }
}
