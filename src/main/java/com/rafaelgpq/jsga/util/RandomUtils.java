package com.rafaelgpq.jsga.util;

import com.rafaelgpq.jsga.random.StatefulRandom;

import java.util.Random;

/**
 * Legacy process-wide random stream used by packed-binary operations that do not receive an explicit generator. Reseeding and restoration replace the shared StatefulRandom instance. Use injected random sources for independent runs; this class does not coordinate concurrent users or guarantee isolation.
 */
public class RandomUtils {

    /**
     * Current shared generator, seeded from System.nanoTime until explicitly initialized or restored.
     */
    private static StatefulRandom globalRandom = new StatefulRandom(System.nanoTime());

    /**
     * Replaces the shared generator with a new deterministic stream from the supplied seed; previously obtained Random references still point to the older instance.
     * @param seed initial generator seed
     */
    public static void initialize(long seed) {
        globalRandom = new StatefulRandom(seed);
    }

    /**
     * Draws a bounded integer using the current shared stream.
     * @param bound positive exclusive upper bound
     * @return integer from zero (inclusive) to bound (exclusive)
     * @throws IllegalArgumentException if bound is nonpositive
     */
    public static int nextInt(int bound) {
        return globalRandom.nextInt(bound);
    }

    /**
     * Draws a uniform double from the shared stream.
     * @return value in [0, 1)
     */
    public static double nextDouble() {
        return globalRandom.nextDouble();
    }

    /**
     * Consumes one uniform double and compares it strictly with the supplied threshold. No probability validation or endpoint shortcut is performed here; NaN produces false.
     * @param probability comparison threshold, normally in [0, 1]
     * @return true when the draw is strictly smaller than the threshold
     */
    public static boolean coinFlip(double probability) {
        return globalRandom.nextDouble() < probability;
    }

    /**
     * Draws a standard normal variate from the current generator, which may use its cached Gaussian state.
     * @return Gaussian variate with nominal mean zero and variance one
     */
    public static double nextGaussian() {
        return globalRandom.nextGaussian();
    }

    /**
     * Exposes the current mutable generator reference, not a copy or dynamically updating proxy. Calls through this reference consume that generator's state.
     * @return current shared Random instance
     */
    public static Random getInstance() {
        return globalRandom;
    }

    /**
     * Captures the current generator state, including its Gaussian cache, in a detached array.
     * @return restorable state from StatefulRandom
     */
    public static long[] snapshot() {
        return globalRandom.snapshot();
    }

    /**
     * Replaces the shared generator using the supplied snapshot; callers holding the previous instance are unaffected.
     * @param state valid StatefulRandom snapshot
     */
    public static void restore(long[] state) {
        globalRandom = StatefulRandom.restore(state);
    }

}
