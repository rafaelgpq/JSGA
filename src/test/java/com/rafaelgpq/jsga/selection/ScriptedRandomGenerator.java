package com.rafaelgpq.jsga.selection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Test-only scripted random generator for deterministic RNG consumption testing.
 * Tracks all calls and plays back configured sequences.
 *
 * Used to verify that selectors/operators consume the injected RNG correctly
 * and do not fall back to global state.
 *
 * Supports:
 * - Scripted double draws with exact consumption tracking
 * - Scripted bounded integer draws with validation and bounds tracking
 * - Defensive copying of supplied scripts
 * - Clear exhaustion errors with diagnostic context
 * - Exact-draw and exact-bounds assertions
 */
public class ScriptedRandomGenerator implements RandomGenerator {

    private final double[] nextDoubleSequence;
    private final int[] nextIntSequence;
    private final List<Integer> requestedBounds;

    private int doubleIndex = 0;
    private int intIndex = 0;

    /**
     * Create with scripted doubles only.
     *
     * @param nextDoubles array of double draws; must not be null or modified after construction
     * @throws NullPointerException if nextDoubles is null
     */
    public ScriptedRandomGenerator(double[] nextDoubles) {
        this.nextDoubleSequence = defensivelyCopy(nextDoubles, "nextDoubles");
        this.nextIntSequence = new int[0];
        this.requestedBounds = new ArrayList<>();
    }

    /**
     * Create with scripted doubles and bounded integers.
     *
     * @param nextDoubles array of double draws; must not be null
     * @param nextInts array of bounded-integer values; must not be null
     * @throws NullPointerException if either array is null
     */
    public ScriptedRandomGenerator(double[] nextDoubles, int[] nextInts) {
        this.nextDoubleSequence = defensivelyCopy(nextDoubles, "nextDoubles");
        this.nextIntSequence = defensivelyCopy(nextInts, "nextInts");
        this.requestedBounds = new ArrayList<>();
    }

    /**
     * Get the current count of nextDouble calls consumed.
     */
    public int getDoubleConsumption() {
        return doubleIndex;
    }

    /**
     * Get the current count of nextInt(bound) calls consumed.
     */
    public int getIntConsumption() {
        return intIndex;
    }

    /**
     * Get the list of requested bounds in order, for Fisher-Yates verification.
     *
     * @return unmodifiable copy of requested bounds
     */
    public List<Integer> getRequestedBounds() {
        return Collections.unmodifiableList(new ArrayList<>(requestedBounds));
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
     * Verify that exactly the expected number of nextInt(bound) calls were consumed.
     *
     * @throws AssertionError if consumption count does not match
     */
    public void assertIntConsumption(int expected) {
        if (intIndex != expected) {
            throw new AssertionError(
                    "Expected " + expected + " nextInt(bound) calls but consumed " + intIndex
            );
        }
    }

    /**
     * Verify that exactly the expected sequence of bounds was requested.
     *
     * @throws AssertionError if bounds sequence does not match
     */
    public void assertRequestedBounds(int... expected) {
        if (requestedBounds.size() != expected.length) {
            throw new AssertionError(
                    "Expected " + expected.length + " bounds requests but got " + requestedBounds.size() +
                    ": " + requestedBounds
            );
        }
        for (int i = 0; i < expected.length; i++) {
            if (requestedBounds.get(i) != expected[i]) {
                throw new AssertionError(
                        "Bounds mismatch at position " + i + ": expected " + expected[i] +
                        " but got " + requestedBounds.get(i) + "; full sequence: " + requestedBounds
                );
            }
        }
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

    @Override
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive; got " + bound);
        }
        if (intIndex >= nextIntSequence.length) {
            throw new IllegalStateException(
                    "ScriptedRandomGenerator exhausted: requested nextInt(" + bound +
                    ") call #" + (intIndex + 1) + " but only " + nextIntSequence.length +
                    " int values configured"
            );
        }
        int value = nextIntSequence[intIndex++];
        if (value < 0 || value >= bound) {
            throw new IllegalStateException(
                    "Scripted value " + value + " at position " + (intIndex - 1) +
                    " is outside valid range [0," + bound + ")"
            );
        }
        requestedBounds.add(bound);
        return value;
    }

    // Unsupported operations

    @Override
    public long nextLong() {
        throw new UnsupportedOperationException("nextLong not configured for this test");
    }

    @Override
    public int nextInt() {
        throw new UnsupportedOperationException("nextInt() not configured for this test; use nextInt(int bound)");
    }

    @Override
    public double nextDouble(double origin, double bound) {
        throw new UnsupportedOperationException("nextDouble(double, double) not configured for this test");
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

    private static double[] defensivelyCopy(double[] source, String name) {
        if (source == null) {
            throw new NullPointerException(name + " must not be null");
        }
        double[] copy = new double[source.length];
        System.arraycopy(source, 0, copy, 0, source.length);
        return copy;
    }

    private static int[] defensivelyCopy(int[] source, String name) {
        if (source == null) {
            throw new NullPointerException(name + " must not be null");
        }
        int[] copy = new int[source.length];
        System.arraycopy(source, 0, copy, 0, source.length);
        return copy;
    }
}
