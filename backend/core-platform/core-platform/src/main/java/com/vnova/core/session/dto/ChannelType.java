package com.vnova.core.session.dto;

/**
 * Supported conversation channels.
 *
 * <p>A session can originate from either a {@code VOICE} or {@code TEXT} channel.
 * The enum provides safe parsing via {@link #fromString(String)}.</p>
 */
public enum ChannelType {

    VOICE("voice"),
    TEXT("text");

    private final String value;

    ChannelType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    /**
     * Parses a string into a {@link ChannelType}, case-insensitively.
     *
     * @param input the channel string (e.g. "voice", "TEXT")
     * @return the matching ChannelType
     * @throws IllegalArgumentException if the input does not match any channel
     */
    public static ChannelType fromString(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalArgumentException("Channel must not be null or blank");
        }
        for (ChannelType type : values()) {
            if (type.value.equalsIgnoreCase(input.trim())) {
                return type;
            }
        }
        throw new IllegalArgumentException(
                "Invalid channel: '" + input + "'. Must be 'voice' or 'text'");
    }
}
