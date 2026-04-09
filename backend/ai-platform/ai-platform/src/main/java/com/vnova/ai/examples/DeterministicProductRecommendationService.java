package com.vnova.ai.examples;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.vnova.contracts.llm.LLMRequest;
import com.vnova.contracts.llm.LLMResponse;
import com.vnova.contracts.llm.LLMService;

/**
 * Example service demonstrating deterministic LLM execution.
 * 
 * Shows how to leverage the deterministic feature for reproducible
 * AI-driven commerce decisions.
 */
@Service
@ConditionalOnProperty(name = "vnova.ai.examples.enabled", havingValue = "true")
public class DeterministicProductRecommendationService {

    private final LLMService llmService;

    public DeterministicProductRecommendationService(LLMService llmService) {
        this.llmService = llmService;
    }

    /**
     * Recommends a product to a user in a deterministic way.
     * 
     * Same user + same browsing context = same recommendation
     * Different users = different recommendations
     * 
     * @param sessionId       the user's session ID
     * @param userPreferences the user's browsing/purchase history
     * @return a deterministic product recommendation
     */
    public String recommendProduct(String sessionId, String userPreferences) {
        String prompt = buildRecommendationPrompt(userPreferences);

        // Create a request in deterministic mode
        LLMRequest request = new LLMRequest(
                prompt,
                "You are a helpful e-commerce assistant. Recommend one product based on the user's preferences.",
                sessionId,
                null, // tenantId not needed for this example
                500, // maxTokens
                0.0, // temperature (deterministic)
                null
        );

        // The LLM service will automatically apply deterministic seeding
        LLMResponse response = llmService.generate(request);

        return parseRecommendation(response.getContent());
    }

    /**
     * Example: Deterministic pricing for a given user context.
     * Same user in same context always gets same price offer.
     */
    public double generateDeterministicPricingOffer(String sessionId, String productId) {
        String prompt = String.format(
                "Generate a price offer for product %s based on the customer context.",
                productId);

        LLMRequest request = new LLMRequest(
                prompt,
                "You are a pricing engine. Return a single integer price between 10 and 100.",
                sessionId,
                null,
                100, // maxTokens
                0.0, // deterministic
                null
        );

        LLMResponse response = llmService.generate(request);
        return parsePriceFromResponse(response.getContent());
    }

    /**
     * Example: Deterministic personalized message for a user.
     * Same session = same message every time (great for A/B testing)
     */
    public String generatePersonalizedCheckoutMessage(String sessionId, String userName) {
        String prompt = String.format(
                "Write a personalized thank you message for %s who is checking out.",
                userName);

        LLMRequest request = new LLMRequest(
                prompt,
                "Keep it brief (1-2 sentences). Be friendly and welcoming.",
                sessionId,
                null,
                200, // maxTokens
                0.0, // deterministic
                null
        );

        LLMResponse response = llmService.generate(request);
        return response.getContent();
    }

    /**
     * Example: Override deterministic seed for special cases.
     * Use a fixed seed when you want consistent behavior across all sessions.
     */
    public String generateFeaturedProductMessage(String productId) {
        String prompt = String.format(
                "Write a marketing message for our featured product: %s",
                productId);

        LLMRequest request = new LLMRequest(
                prompt,
                "Keep it marketing-focused. Be enthusiastic.",
                null, // No sessionId - same for all
                null,
                300, // maxTokens
                0.0, // deterministic
                null
        );

        // Override with a fixed seed so ALL users see the same featured message
        request.withDeterministicSeed(12345L);

        LLMResponse response = llmService.generate(request);
        return response.getContent();
    }

    // ── Helper methods ──

    private String buildRecommendationPrompt(String userPreferences) {
        return String.format(
                "User preferences: %s. Based on these preferences, which single product would you recommend? "
                        + "Think about what would delight this customer.",
                userPreferences);
    }

    private String parseRecommendation(String response) {
        // Simple parsing - in production, use proper JSON parsing
        return response.contains("DETERMINISTIC-MODE")
                ? "[Deterministically Recommended] Product based on preferences"
                : response;
    }

    private double parsePriceFromResponse(String response) {
        // Extract numeric price from response
        // For this example, return a deterministic value based on the response
        return 50.0 + (response.hashCode() % 40);
    }
}
