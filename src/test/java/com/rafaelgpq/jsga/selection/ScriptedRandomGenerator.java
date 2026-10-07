package com.rafaelgpq.jsga.selection;

import java.util.random.RandomGenerator;

/**
 * Test-only scripted random generator for deterministic RNG consumption testing.
 * Tracks all calls and plays back configured sequences.
 *
 * Used to verify that selectors/operators consume the injected RNG correctly
 * and do not fall back to global state.
 */
public class ScriptedRandomGenerator implements RandomGenerator {

    private final double[] nextDoubleSequence;
    private final int[] nextIntSequence;
    private int doubleIndex = 0;
    private int intIndex = 0;

    public ScriptedRandomGenerator(double[] nextDoubles) {
        this.nextDoubleSequence = nextDoubles;
        this.nextIntSequence = new int[0];
    }

    public ScriptedRandomGenerator(double[] nextDoubles, int[] nextInts) {
        this.nextDoubleSequence = nextDoubles;
        this.nextIntSequence = nextInts;
    }

    @Override
    public long nextLong() {
        throw new UnsupportedOperationException("nextLong not configured for this test");
    }

    @Override
    public int nextInt() {
        if (intIndex >= nextIntSequence.length) {
            throw new IllegalStateException(
                    "ScriptedRandomGenerator exhausted: requested nextInt() call #" +
                    (intIndex + 1) + " but only " + nextIntSequence.length + " configured"
            );
        }
        return nextIntSequence[intIndex++];
    }

    @Override
    public double nextDouble() {
        if (doubleIndex >= nextDoubleSequence.length) {
            throw new IllegalStateException(
                    "ScriptedRandomGenerator exhausted: requested nextDouble() call #" +
                    (doubleIndex + 1) + " but only " + nextDoubleSequence.length + " configured"
            );
        }
        return nextDoubleSequence[doubleIndex++];
    }

    /**
     * Get the current count of nextDouble calls consumed.
     */
    public int getDoubleConsumption() {
        return doubleIndex;
    }

    /**
     * Get the current count of nextInt calls consumed.
     */
    public int getIntConsumption() {
        return intIndex;
    }

    /**
     * Verify that exactly the expected number of nextDouble calls were consumed.
     *
     * @throws AssertionError if consumption count does not match
     */
    public void assertDoubleConsumption(int expected) {
        if (doubleIndex != expected) {
            throw new AssertionError(
                    "Expected " + expected + " nextDouble() calls but consumed " + doubleIndex
            );
        }
    }

    /**
     * Verify that exactly the expected number of nextInt calls were consumed.
     *
     * @throws AssertionError if consumption count does not match
     */
    public void assertIntConsumption(int expected) {
        if (intIndex != expected) {
            throw new AssertionError(
                    "Expected " + expected + " nextInt() calls but consumed " + intIndex
            );
        }
    }

    @Override
    public double nextDouble(double origin, double bound) {
        throw new UnsupportedOperationException("nextDouble(double, double) not configured for this test");
    }

    @Override
    public int nextInt(int bound) {
        throw new UnsupportedOperationException("nextInt(int) not configured for this test");
    }

    @Override
    public int nextInt(int origin, int bound) {
        throw new UnsupportedOperationException("nextInt(int, int) not configured for this test");
    }

    @Override
    public long nextLong(long origin, long bound) {
        throw new UnsupportedOperationException("nextLong(long, long) not configured for this test");
    }

    @Override
    public double nextGaussian() {
        throw new UnsupportedOperationException("nextGaussian not configured for this test");
    }

    @Override
    public boolean nextBoolean() {
        throw new UnsupportedOperationException("nextBoolean not configured for this test");
    }

    @Override
    public float nextFloat() {
        throw new UnsupportedOperationException("nextFloat not configured for this test");
    }

    @Override
    public long nextLong(long streamSize) {
        throw new UnsupportedOperationException("nextLong(long) not configured for this test");
    }

    @Override
    public double nextDouble(double streamSize) {
        throw new UnsupportedOperationException("nextDouble(double) not configured for this test");
    }

    @Override
    public float nextFloat(float streamSize) {
        throw new UnsupportedOperationException("nextFloat(float) not configured for this test");
    }
}
