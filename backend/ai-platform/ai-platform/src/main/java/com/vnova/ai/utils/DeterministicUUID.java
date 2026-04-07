package com.vnova.ai.utils;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public final class DeterministicUUID {

    private DeterministicUUID() {
    }

    public static UUID fromSeed(long seed) {
        long mostSig = nextLong(seed);
        long leastSig = nextLong(seed ^ 0x5DEECE66DL);
        return new UUID(mostSig, leastSig);
    }

    public static UUID fromString(String key) {
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    private static long nextLong(long seed) {
        return seed * 6364136223846793005L + 1;
    }
}
