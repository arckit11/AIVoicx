package com.vnova.core.turn.service.context;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Represents the conversational context.
 * Analyzes previous turns to provide context-aware responses.
 */
public class ConversationContext {

    private final int turnNumber;
    private final List<String> previouslyMentionedItems;
    private final List<String> intentSequence;
    private final Map<String, Object> impliedContext;
    private final long conversationDurationMs;
    private final Set<String> currentlyActiveTopics;
    private final boolean isFollowUp;
    private final String lastUserIntent;

    public ConversationContext(
            int turnNumber,
            List<String> previouslyMentionedItems,
            List<String> intentSequence,
            Map<String, Object> impliedContext,
            long conversationDurationMs,
            Set<String> currentlyActiveTopics,
            boolean isFollowUp,
            String lastUserIntent
    ) {
        this.turnNumber = turnNumber;
        this.previouslyMentionedItems = previouslyMentionedItems;
        this.intentSequence = intentSequence;
        this.impliedContext = impliedContext;
        this.conversationDurationMs = conversationDurationMs;
        this.currentlyActiveTopics = currentlyActiveTopics;
        this.isFollowUp = isFollowUp;
        this.lastUserIntent = lastUserIntent;
    }

    public int getTurnNumber() {
        return turnNumber;
    }

    public List<String> getPreviouslyMentionedItems() {
        return previouslyMentionedItems;
    }

    public List<String> getIntentSequence() {
        return intentSequence;
    }

    public Map<String, Object> getImpliedContext() {
        return impliedContext;
    }

    public long getConversationDurationMs() {
        return conversationDurationMs;
    }

    public Set<String> getCurrentlyActiveTopics() {
        return currentlyActiveTopics;
    }

    public boolean isFollowUp() {
        return isFollowUp;
    }

    public String getLastUserIntent() {
        return lastUserIntent;
    }

    /**
     * Check if an item was already mentioned to the user.
     * Helps avoid repetition.
     */
    public boolean wasAlreadyMentioned(String item) {
        if (previouslyMentionedItems == null) return false;
        return previouslyMentionedItems.stream()
                .anyMatch(mentioned -> mentioned.toLowerCase().contains(item.toLowerCase()));
    }

    /**
     * Get the user's intent trajectory (e.g., BROWSE -> ADD -> CHECKOUT).
     */
    public String getIntentTrajectory() {
        if (intentSequence == null || intentSequence.isEmpty()) return "";
        return String.join(" -> ", intentSequence);
    }

    /**
     * Build context representation for logging/observability.
     */
    public String summarizeContext() {
        return String.format(
                "Turn %d | Trajectory: %s | Topics: %s | Duration: %dms | FollowUp: %b",
                turnNumber,
                getIntentTrajectory(),
                currentlyActiveTopics,
                conversationDurationMs,
                isFollowUp
        );
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private int turnNumber;
        private List<String> previouslyMentionedItems;
        private List<String> intentSequence;
        private Map<String, Object> impliedContext;
        private long conversationDurationMs;
        private Set<String> currentlyActiveTopics;
        private boolean isFollowUp;
        private String lastUserIntent;

        public Builder turnNumber(int turnNumber) {
            this.turnNumber = turnNumber;
            return this;
        }

        public Builder previouslyMentionedItems(List<String> items) {
            this.previouslyMentionedItems = items;
            return this;
        }

        public Builder intentSequence(List<String> sequence) {
            this.intentSequence = sequence;
            return this;
        }

        public Builder impliedContext(Map<String, Object> context) {
            this.impliedContext = context;
            return this;
        }

        public Builder conversationDurationMs(long durationMs) {
            this.conversationDurationMs = durationMs;
            return this;
        }

        public Builder currentlyActiveTopics(Set<String> topics) {
            this.currentlyActiveTopics = topics;
            return this;
        }

        public Builder isFollowUp(boolean isFollowUp) {
            this.isFollowUp = isFollowUp;
            return this;
        }

        public Builder lastUserIntent(String intent) {
            this.lastUserIntent = intent;
            return this;
        }

        public ConversationContext build() {
            return new ConversationContext(
                    turnNumber,
                    previouslyMentionedItems,
                    intentSequence,
                    impliedContext,
                    conversationDurationMs,
                    currentlyActiveTopics,
                    isFollowUp,
                    lastUserIntent
            );
        }
    }
}
