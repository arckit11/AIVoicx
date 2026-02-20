package com.vnova.core.authorization;

import com.vnova.contracts.action.ActionType;
import com.vnova.security.ContextHolder;
import com.vnova.security.TenantContext;
import com.vnova.core.exception.CoreException;
import com.vnova.core.exception.ErrorCodes;
import org.springframework.stereotype.Service;

/**
 * Enforces business-level authorization rules for actions.
 */
@Service
public class ActionAuthorizationService {

    /**
     * Check if the current tenant/session is allowed to perform the given action.
     */
    public void authorize(ActionType actionType) {
        TenantContext tenant = ContextHolder.getTenantContext();
        if (tenant == null) {
            throw new CoreException(ErrorCodes.UNAUTHORIZED, "No tenant context found");
        }

        // Future: enforce per-tenant action limits, plan restrictions, etc.
    }
}
