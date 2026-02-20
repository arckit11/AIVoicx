package com.vnova.core.domain;

import com.vnova.contracts.action.ActionType;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure domain model representing the state of a conversation.
 */
public class ConversationState {

    private String sessionId;
    private final List<Turn> turns = new ArrayList<>();
    private ActionType lastActionType;

    public ConversationState(String sessionId) {
        this.sessionId = sessionId;
    }

    public void addTurn(String role, String content) {
        turns.add(new Turn(role, content));
    }

    public List<Turn> getTurns() {
        return List.copyOf(turns);
    }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public ActionType getLastActionType() { return lastActionType; }
    public void setLastActionType(ActionType lastActionType) { this.lastActionType = lastActionType; }

    public record Turn(String role, String content) {}
}
