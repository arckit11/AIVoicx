package com.vnova.core.turn.service.context;

import com.vnova.core.turn.orchestrator.dto.VoiceProcessingRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Implementation of ContextAwarenessService.
 * Tracks conversation history and analyzes context for each turn.
 */
@Service
public class ContextAwarenessServiceImpl implements ContextAwarenessService {

    private static final Logger log = LoggerFactory.getLogger(ContextAwarenessServiceImpl.class);

    // Session history storage (TODO: Replace with database)
    private final ConcurrentHashMap<UUID, SessionHistory> sessionHistories = new ConcurrentHashMap<>();

    private static class SessionHistory {
        long startTimeMs;
        List<String> intentSequence;
        Set<String> mentionedItems;
        Set<String> activeTopics;
        String lastIntent;

        SessionHistory() {
            this.startTimeMs = System.currentTimeMillis();
            this.intentSequence = new ArrayList<>();
            this.mentionedItems = ConcurrentHashMap.newKeySet();
            this.activeTopics = ConcurrentHashMap.newKeySet();
            this.lastIntent = null;
        }
    }

    @Override
    public Mono<ConversationContext> analyzeContext(
            UUID sessionId,
            VoiceProcessingRequest currentRequest,
            int turnNumber
    ) {
        return Mono.fromCallable(() -> {
            SessionHistory history = sessionHistories.computeIfAbsent(sessionId, k -> new SessionHistory());
            
            long conversationDurationMs = System.currentTimeMillis() - history.startTimeMs;
            boolean isFollowUp = !history.intentSequence.isEmpty();
            
            ConversationContext context = ConversationContext.builder()
                    .turnNumber(turnNumber)
                    .previouslyMentionedItems(new ArrayList<>(history.mentionedItems))
                    .intentSequence(new ArrayList<>(history.intentSequence))
                    .impliedContext(extractImpliedContext(history))
                    .conversationDurationMs(conversationDurationMs)
                    .currentlyActiveTopics(history.activeTopics)
                    .isFollowUp(isFollowUp)
                    .lastUserIntent(history.lastIntent)
                    .build();
            
            log.debug("Context analyzed | sessionId={} | {}", sessionId, context.summarizeContext());
            
            return context;
        });
    }

    @Override
    public Mono<Boolean> shouldMentionAgain(UUID sessionId, String information) {
        return Mono.fromCallable(() -> {
            SessionHistory history = sessionHistories.get(sessionId);
            if (history == null) {
                return true;  // First mention of this session
            }
            
            // Check if already mentioned
            String lower = information.toLowerCase();
            boolean wasMentioned = history.mentionedItems.stream()
                    .anyMatch(item -> item.toLowerCase().contains(lower) || lower.contains(item.toLowerCase()));
            
            log.debug("Mention recency check | sessionId={} | info={} | wasMentioned={}", 
                    sessionId, information, wasMentioned);
            
            return !wasMentioned;
        });
    }

    @Override
    public Mono<String> predictNextIntent(UUID sessionId) {
        return Mono.fromCallable(() -> {
            SessionHistory history = sessionHistories.get(sessionId);
            if (history == null || history.intentSequence.isEmpty()) {
                return null;  // Cannot predict without history
            }
            
            // Simple prediction based on trajectory
            String lastIntent = history.lastIntent;
            
            // Define common intent progressions
            String predicted = switch (lastIntent) {
                case "BROWSE_PRODUCTS" -> "VIEW_PRODUCT_DETAIL";
                case "VIEW_PRODUCT_DETAIL" -> "ADD_TO_CART";
                case "ADD_TO_CART" -> "CHECKOUT";
                case "CHECKOUT" -> "PAYMENT";
                case "PAYMENT" -> "ORDER_CONFIRMATION";
                default -> null;
            };
            
            log.debug("Intent prediction | sessionId={} | lastIntent={} | predicted={}", 
                    sessionId, lastIntent, predicted);
            
            return predicted;
        });
    }

    @Override
    public Mono<Void> recordMentionedItems(UUID sessionId, UUID turnId, String[] mentionedItems) {
        return Mono.fromRunnable(() -> {
            SessionHistory history = sessionHistories.computeIfAbsent(sessionId, k -> new SessionHistory());
            
            if (mentionedItems != null) {
                for (String item : mentionedItems) {
                    history.mentionedItems.add(item);
                }
                
                log.debug("Mentioned items recorded | sessionId={} | turnId={} | items={}",
                        sessionId, turnId, Arrays.asList(mentionedItems));
            }
        });
    }

    @Override
    public Mono<Void> recordUserIntent(UUID sessionId, UUID turnId, String intent) {
        return Mono.fromRunnable(() -> {
            SessionHistory history = sessionHistories.computeIfAbsent(sessionId, k -> new SessionHistory());
            
            // Add to sequence if not duplicate
            if (!intent.equals(history.lastIntent)) {
                history.intentSequence.add(intent);
            }
            
            history.lastIntent = intent;
            
            // Extract topic from intent for active topics tracking
            String topic = extractTopicFromIntent(intent);
            if (topic != null) {
                history.activeTopics.add(topic);
            }
            
            log.debug("User intent recorded | sessionId={} | turnId={} | intent={} | trajectory={}",
                    sessionId, turnId, intent, history.intentSequence);
        });
    }

    /**
     * Extract implied context from conversation history.
     */
    private Map<String, Object> extractImpliedContext(SessionHistory history) {
        Map<String, Object> context = new HashMap<>();
        
        // Extract what we know from intent sequence
        if (history.intentSequence.contains("ADD_TO_CART")) {
            context.put("hasItems", true);
            context.put("isShoppingContext", true);
        }
        
        if (history.intentSequence.contains("CHECKOUT") || history.intentSequence.contains("PAYMENT")) {
            context.put("isCheckoutContext", true);
            context.put("hasItems", true);
        }
        
        if (history.intentSequence.contains("SEARCH_PRODUCTS")) {
            context.put("isSearching", true);
        }
        
        return context;
    }

    /**
     * Extract topic from intent (e.g., BROWSE_PRODUCTS -> "products").
     */
    private String extractTopicFromIntent(String intent) {
        if (intent == null) return null;
        
        return switch (intent) {
            case "BROWSE_PRODUCTS", "VIEW_PRODUCT_DETAIL", "SEARCH_PRODUCTS" -> "products";
            case "ADD_TO_CART", "REMOVE_FROM_CART", "VIEW_CART" -> "cart";
            case "CHECKOUT", "PAYMENT", "ORDER_CONFIRMATION" -> "order";
            case "CHECK_ORDER_STATUS", "TRACK_ORDER" -> "orderstatus";
            default -> null;
        };
    }
}
