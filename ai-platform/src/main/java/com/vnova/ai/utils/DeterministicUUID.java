package com.vnova.ai.utils;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class DeterministicUUID {

    /**
     * Generates a deterministic UUID from a given seed.
     * Same seed → same UUID every time.
     *
     * @param seed deterministic long value
     * @return UUID generated deterministically
     */
    public static UUID fromSeed(long seed) {
        // Linear Congruential Generator (LCG) to produce deterministic longs
        long mostSig = nextLong(seed);
        long leastSig = nextLong(seed ^ 0x5DEECE66DL); // mix seed a bit for variation
        return new UUID(mostSig, leastSig);
    }

    /**
     * Deterministic long generator based on seed.
     */
    private static long nextLong(long seed) {
        seed = (seed * 6364136223846793005L + 1) & 0xFFFFFFFFFFFFFFFFL;
        return seed;
    }

    // Quick test
    public static void main(String[] args) {
        long seed = 123456L;
        System.out.println("UUID for seed " + seed + ": " + fromSeed(seed));
        System.out.println("UUID for same seed: " + fromSeed(seed));
    }
    public static UUID fromString(String key) {
    return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
}
}
