package com.rafaelgpq.jsga.random;

import java.util.Random;

/**
 * Deterministic pseudo-random stream for the packed-binary engine, using a 64-bit additive state and SplitMix64-style output mixing. This is not a cryptographic generator. Exact continuation requires the state, primitive draw count, Gaussian-cache flag and cached Gaussian bits; saving only the original seed is insufficient. Individual state operations are synchronized, but callers must preserve draw ordering for repeatability.
 */
public final class StatefulRandom extends Random {
    /**
     * Serialization version identifier for the Java class; distinct from the explicit four-word checkpoint format.
     */
    private static final long serialVersionUID = 1L;
    /**
     * Odd additive step for the 64-bit state, with arithmetic wrapping modulo 2^64.
     */
    private static final long INCREMENT = 0x9E3779B97F4A7C15L;

    /**
     * Current additive generator state before the next primitive draw.
     */
    private long state;
    /**
     * Number of calls to the primitive {@link #next(int)} since initialization or restoration; not the number of high-level random calls.
     */
    private long draws;
    /**
     * Whether the next Gaussian request can use the cached second variate without drawing randomness.
     */
    private boolean hasGaussian;
    /**
     * Cached second Gaussian variate; its bits are retained in snapshots even when the cache flag is false.
     */
    private double gaussian;

    /**
     * Creates a stream at the specified state, with no primitive draws and an empty Gaussian cache.
     * @param seed initial 64-bit generator state
     */
    public StatefulRandom(long seed) {
        super(0L);
        setSeed(seed);
    }

    /**
     * Resets the additive state to the supplied seed, sets the primitive draw count to zero and clears both the Gaussian flag and stored value.
     * @param seed replacement generator state
     */
    @Override
    public synchronized void setSeed(long seed) {
        state = seed;
        draws = 0L;
        hasGaussian = false;
        gaussian = 0.0;
    }

    /**
     * Advances the state once, increments the primitive draw count and mixes the new state. Returns the requested high bits; even a zero-bit request advances the state. Inherited Random operations may call this multiple times or retry draws.
     * @param bits number of high bits requested by the Random contract (0 through 32)
     * @return mixed high bits, or zero for a zero-bit request
     */
    @Override
    protected synchronized int next(int bits) {
        state += INCREMENT;
        draws++;
        long value = state;
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        if (bits == 0) return 0;
        return (int) (value >>> (Long.SIZE - bits));
    }

    /**
     * Generates a standard normal variate using the polar Box-Muller method. Rejects points outside the open unit disk or at its origin. Stores the second variate; the next call returns it without consuming primitive draws. The number of fresh draws depends on rejection attempts.
     * @return pseudo-random standard normal variate
     */
    @Override
    public synchronized double nextGaussian() {
        if (hasGaussian) {
            hasGaussian = false;
            return gaussian;
        }
        double first;
        double second;
        double radius;
        do {
            first = 2.0 * nextDouble() - 1.0;
            second = 2.0 * nextDouble() - 1.0;
            radius = first * first + second * second;
        } while (radius >= 1.0 || radius == 0.0);
        double multiplier = Math.sqrt(-2.0 * Math.log(radius) / radius);
        gaussian = second * multiplier;
        hasGaussian = true;
        return first * multiplier;
    }

    /**
     * Returns a fresh array of exactly four longs in order: additive state, primitive draw count, Gaussian-cache flag (0 or 1), and cached Gaussian double bits. Mutating the array does not alter the stream.
     * @return detached checkpoint state
     */
    public synchronized long[] snapshot() {
        return new long[]{state, draws, hasGaussian ? 1L : 0L, Double.doubleToLongBits(gaussian)};
    }

    /**
     * Creates an independent stream at the supplied checkpoint, including any pending Gaussian variate. The array is not retained.
     * @param state four-word snapshot in the order defined by {@link #snapshot()}
     * @return restored stream with its own state
     * @throws IllegalArgumentException if the snapshot is null, has a length other than four, has a negative draw count, has a cache flag other than 0 or 1, or contains a nonfinite cached variate
     */
    public static StatefulRandom restore(long[] state) {
        if (state == null || state.length != 4 || state[1] < 0
                || (state[2] != 0L && state[2] != 1L)
                || !Double.isFinite(Double.longBitsToDouble(state[3]))) {
            throw new IllegalArgumentException("Random generator state is invalid.");
        }
        StatefulRandom random = new StatefulRandom(0L);
        synchronized (random) {
            random.state = state[0];
            random.draws = state[1];
            random.hasGaussian = state[2] == 1L;
            random.gaussian = Double.longBitsToDouble(state[3]);
        }
        return random;
    }
}
