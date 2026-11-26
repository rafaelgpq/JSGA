package com.rafaelgpq.jsga.util;

import com.rafaelgpq.jsga.random.StatefulRandom;

import java.util.Random;

/**
 * Provides utility methods for reproducible and centralized randomness.
 */
public class RandomUtils {

    private static StatefulRandom globalRandom = new StatefulRandom(System.nanoTime());

    public static void initialize(long seed) {
        globalRandom = new StatefulRandom(seed);
    }

    public static int nextInt(int bound) {
        return globalRandom.nextInt(bound);
    }

    public static double nextDouble() {
        return globalRandom.nextDouble();
    }

    public static boolean coinFlip(double probability) {
        return globalRandom.nextDouble() < probability;
    }

    public static double nextGaussian() {
        return globalRandom.nextGaussian();
    }

    public static Random getInstance() {
        return globalRandom;
    }

    public static long[] snapshot() {
        return globalRandom.snapshot();
    }

    public static void restore(long[] state) {
        globalRandom = StatefulRandom.restore(state);
    }

}
