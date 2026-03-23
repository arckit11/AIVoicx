package com.vnova.ai.utils;

import java.util.*;
import java.util.concurrent.*;

public class DeterministicExecutorExample {

    public static void main(String[] args) throws InterruptedException {
        int numTasks = 5;
        long seed = 12345L;

        // Single-threaded deterministic RNG
        DeterministicRandom dr = new DeterministicRandom(seed);
        int[] preGenerated = new int[numTasks];
        for (int i = 0; i < numTasks; i++) {
            preGenerated[i] = dr.nextInt(100);
        }

        // Pre-allocate array for results
        TaskResult[] results = new TaskResult[numTasks];

        ExecutorService executor = Executors.newFixedThreadPool(numTasks);
        CountDownLatch latch = new CountDownLatch(numTasks);

        for (int i = 0; i < numTasks; i++) {
            final int taskId = i;
            executor.submit(() -> {
                // Each thread takes its pre-generated number
                results[taskId] = new TaskResult(taskId, preGenerated[taskId]);
                latch.countDown();
            });
        }

        latch.await();

        System.out.println("Multithreaded results exactly matching single-threaded RNG:");
        for (TaskResult r : results) {
            System.out.println("Task " + r.taskId + ": " + r.value);
        }

        executor.shutdown();
    }

    static class TaskResult {
        int taskId;
        int value;

        TaskResult(int taskId, int value) {
            this.taskId = taskId;
            this.value = value;
        }
    }
}