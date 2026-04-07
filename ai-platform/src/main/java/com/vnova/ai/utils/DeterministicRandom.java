package com.vnova.ai.utils;

import java.util.Random;
import java.util.List;
import java.util.ArrayList;

public class DeterministicRandom {

    private final Random random;

    public DeterministicRandom(long seed) {
        this.random = new Random(seed);
    }

    public int nextInt(int bound) {
        return random.nextInt(bound);
    }

    public double nextDouble() {
        return random.nextDouble();
    }

    public List<Integer> generateRandomList(int n, int bound) {
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            list.add(random.nextInt(bound));
        }
        return list;
    }

    public static void main(String[] args) {
        long seed = 12345L; // fixed seed
        DeterministicRandom dr1 = new DeterministicRandom(seed);
        DeterministicRandom dr2 = new DeterministicRandom(seed);

        System.out.println("First run: " + dr1.generateRandomList(5, 100));
        System.out.println("Second run: " + dr2.generateRandomList(5, 100));
    }
}
