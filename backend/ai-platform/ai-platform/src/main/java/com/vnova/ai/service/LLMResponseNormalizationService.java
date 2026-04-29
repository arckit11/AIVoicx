package com.vnova.ai.service;

import com.vnova.contracts.provider.LLMVendor;
import com.vnova.llm.response.LLMResponseAdapter;
import com.vnova.llm.response.NormalizedLLMResponse;
import com.vnova.llm.response.LLMResponseParsingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Service responsible for routing a raw LLM response to the appropriate
 * vendor-specific adapter, returning a standardized NormalizedLLMResponse.
 */
@Service
public class LLMResponseNormalizationService {

    private static final Logger logger = LoggerFactory.getLogger(LLMResponseNormalizationService.class);

    private final Map<LLMVendor, LLMResponseAdapter> adapters;

    /**
     * Constructs the normalization service with a map of supported adapters.
     * In a Spring environment, this would typically involve an injection strategy
     * populated by a configuration or factory class.
     *
     * @param adapters mapped dependencies of vendor -> adapter
     */
    public LLMResponseNormalizationService(Map<LLMVendor, LLMResponseAdapter> adapters) {
        this.adapters = adapters;
    }

    /**
     * Normalizes a vendor-specific raw response string into a standard format.
     *
     * @param rawResponse the raw JSON response from the LLM provider
     * @param vendor      the LLM vendor identifier
     * @return a structured, vendor-independent {@link NormalizedLLMResponse}
     * @throws LLMResponseParsingException if the vendor is unsupported or parsing
     *                                     fails
     */
    public NormalizedLLMResponse normalize(String rawResponse, LLMVendor vendor) {
        if (logger.isDebugEnabled()) {
            logger.debug("Received raw LLM response. Vendor: [{}], Raw Response: [{}]", vendor, rawResponse);
        }

        if (vendor == null) {
            String errorMsg = "Unsupported LLMVendor or missing adapter configuration: "
                    + "null";
            logger.error(errorMsg);
            throw new LLMResponseParsingException(errorMsg);
        }

        LLMResponseAdapter adapter = adapters.get(vendor);
        if (adapter == null) {
            String errorMsg = "Unsupported LLMVendor or missing adapter configuration: " + vendor.name();
            logger.error(errorMsg);
            throw new LLMResponseParsingException(errorMsg);
        }

        NormalizedLLMResponse normalizedResponse = adapter.adapt(rawResponse);

        if (logger.isDebugEnabled()) {
            logger.debug("Successfully normalized LLM response. Vendor: [{}], Normalized Response: [{}]", vendor,
                    normalizedResponse);
        }

        return normalizedResponse;
    }
}
