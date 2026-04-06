package com.voixnova.core.actions.schema;

import com.voixnova.core.actions.ActionType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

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
public class ActionPayloadSchemaRegistry {

    private static final Map<ActionType, List<String>> SCHEMA;

    static {
        Map<ActionType, List<String>> map = new EnumMap<>(ActionType.class);

        map.put(ActionType.CATALOG_SEARCH, List.of("query"));
        map.put(ActionType.CART_ADD,       List.of("sku_id", "quantity"));
        map.put(ActionType.CART_VIEW,      List.of("session_id"));
        map.put(ActionType.ORDER_STATUS,   List.of("order_id"));
        map.put(ActionType.ADMIN_OVERRIDE_ORDER_STATUS, List.of("order_id", "status"));
        map.put(ActionType.ADMIN_CLEAR_ORDER_OVERRIDE,  List.of("order_id"));
        map.put(ActionType.INITIATE_CHECKOUT,           List.of("session_id"));
        map.put(ActionType.ORDER_CREATE,                List.of("checkout_session_id", "payment_token"));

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
        return SCHEMA.getOrDefault(actionType, List.of());
    }

    /**
     * Returns the full schema map (read-only).
     *
     * @return an unmodifiable map of action types to their required fields
     */
    public Map<ActionType, List<String>> getAllSchemas() {
        return SCHEMA;
    }
}
