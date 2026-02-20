package com.vnova.observability.event;

import com.vnova.contracts.action.ActionType;
import java.util.Map;

/**
 * Event emitted after an action has been executed.
 */
public class ActionExecutedEvent extends BaseEvent {

    private final String sessionId;
    private final ActionType actionType;
    private final boolean success;
    private final Map<String, Object> resultData;

    public ActionExecutedEvent(String sessionId, ActionType actionType,
                                boolean success, Map<String, Object> resultData) {
        super("execution-layer");
        this.sessionId = sessionId;
        this.actionType = actionType;
        this.success = success;
        this.resultData = resultData != null ? resultData : Map.of();
    }

    @Override
    public String getEventType() {
        return "ACTION_EXECUTED";
    }

    public String getSessionId() { return sessionId; }
    public ActionType getActionType() { return actionType; }
    public boolean isSuccess() { return success; }
    public Map<String, Object> getResultData() { return resultData; }
}
