package com.vnova.core.plugin;

import com.vnova.contracts.plugin.PluginAction;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Single source of truth for the required payload fields (and their types)
 * for every {@link PluginAction}.
 *
 * <p>If no schema is registered for an action the validator will treat the
 * payload as having no required fields (open schema).</p>
 */
@Component
public class PluginCommandSchemaRegistry {

    private static final Map<PluginAction, List<PluginPayloadFieldDef>> SCHEMAS;

    static {
        Map<PluginAction, List<PluginPayloadFieldDef>> map = new EnumMap<>(PluginAction.class);

        map.put(PluginAction.CATALOG_SEARCH, List.of(
                PluginPayloadFieldDef.stringField("query")
        ));

        map.put(PluginAction.CART_ADD, List.of(
                PluginPayloadFieldDef.stringField("sku_id"),
                PluginPayloadFieldDef.intField("quantity")
        ));

        map.put(PluginAction.CART_VIEW, List.of(
                PluginPayloadFieldDef.stringField("session_id")
        ));

        map.put(PluginAction.ORDER_STATUS, List.of(
                PluginPayloadFieldDef.stringField("order_id")
        ));

        map.put(PluginAction.INITIATE_CHECKOUT, List.of(
                PluginPayloadFieldDef.stringField("session_id")
        ));

        map.put(PluginAction.ORDER_CREATE, List.of(
                PluginPayloadFieldDef.stringField("checkout_session_id"),
                PluginPayloadFieldDef.stringField("payment_token")
        ));

        SCHEMAS = Collections.unmodifiableMap(map);
    }

    /**
     * Returns the required field definitions for the given action.
     *
     * @param action the plugin action
     * @return unmodifiable list of required fields, or empty list if no schema registered
     */
    public List<PluginPayloadFieldDef> getRequiredFields(PluginAction action) {
        return SCHEMAS.getOrDefault(action, List.of());
    }

    /**
     * Returns the full schema map (read-only).
     */
    public Map<PluginAction, List<PluginPayloadFieldDef>> getAllSchemas() {
        return SCHEMAS;
    }
}
