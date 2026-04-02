package com.vnova.core.turn.dto;

/**
 * Metadata for a conversation turn.
 * Represents optional client details such as device, locale, and channel.
 */
public record TurnMetadata(
    String device,
    String locale,
    String channel
) {}
