package com.vnova.execution.commerce.service.gemini;

import com.fasterxml.jackson.databind.JsonNode;

public record GeminiFunctionCall(String id, String name, JsonNode arguments, String thoughtSignature) {
}
