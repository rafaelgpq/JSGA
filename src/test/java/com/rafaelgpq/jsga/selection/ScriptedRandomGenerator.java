package com.rafaelgpq.jsga.selection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.random.RandomGenerator;

/**
 * Deterministic RandomGenerator test double supporting only unbounded double and bounded int draws. Stores defensive script copies, tracks consumption and requested successful bounds, and rejects unconfigured operations. Double script values are returned literally, without range validation.
 */
public class ScriptedRandomGenerator implements RandomGenerator {

    /**
     * Private uniform-value script (not necessarily restricted to valid uniform values).
     */
    private final double[] nextDoubleSequence;
    /**
     * Private bounded-integer script.
     */
    private final int[] nextIntSequence;
    /**
     * Successful requested integer bounds in order.
     */
    private final List<Integer> requestedBounds;

    /**
     * Number of double values consumed.
     */
    private int doubleIndex = 0;
    /**
     * Number of integer values consumed, including a value rejected for exceeding its requested bound.
     */
    private int intIndex = 0;

    /**
     * Creates a double-only script; integer requests will exhaust the empty integer script.
     * @param nextDoubles scripted double values
     */
    public ScriptedRandomGenerator(double[] nextDoubles) {
        this.nextDoubleSequence = defensivelyCopy(nextDoubles, "nextDoubles");
        this.nextIntSequence = new int[0];
        this.requestedBounds = new ArrayList<>();
    }

    /**
     * Creates independent double and integer scripts by defensive copying.
     * @param nextDoubles scripted double values
     * @param nextInts scripted integer values
     */
    public ScriptedRandomGenerator(double[] nextDoubles, int[] nextInts) {
        this.nextDoubleSequence = defensivelyCopy(nextDoubles, "nextDoubles");
        this.nextIntSequence = defensivelyCopy(nextInts, "nextInts");
        this.requestedBounds = new ArrayList<>();
    }

    /**
     * Returns consumed double values.
     * @return double script cursor
     */
    public int getDoubleConsumption() {
        return doubleIndex;
    }

    /**
     * Returns consumed integer values.
     * @return integer script cursor
     */
    public int getIntConsumption() {
        return intIndex;
    }

    /**
     * Returns an unmodifiable detached snapshot of successful bounded requests.
     * @return requested bounds in order
     */
    public List<Integer> getRequestedBounds() {
        return Collections.unmodifiableList(new ArrayList<>(requestedBounds));
    }

    /**
     * Requires exactly the specified double consumption.
     * @param expected expected count
     * @throws AssertionError for a mismatch
     */
    public void assertDoubleConsumption(int expected) {
        if (doubleIndex != expected) {
            throw new AssertionError(
                    "Expected " + expected + " nextDouble() calls but consumed " + doubleIndex
            );
        }
    }

    /**
     * Requires exactly the specified integer consumption.
     * @param expected expected count
     * @throws AssertionError for a mismatch
     */
    public void assertIntConsumption(int expected) {
        if (intIndex != expected) {
            throw new AssertionError(
                    "Expected " + expected + " nextInt(bound) calls but consumed " + intIndex
            );
        }
    }

    /**
     * Compares successful requested bounds by length and value at each index.
     * @param expected expected bounds
     * @throws AssertionError for any mismatch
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

    /**
     * Returns and consumes the next scripted double unchanged.
     * @return scripted value
     * @throws IllegalStateException on exhaustion
     */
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
     * Validates a positive bound, consumes the next scripted integer and checks its range before recording the bound. An out-of-range scripted integer is consumed but not recorded.
     * @param bound exclusive positive upper limit
     * @return scripted integer
     * @throws IllegalArgumentException for nonpositive bound
     * @throws IllegalStateException on exhaustion or out-of-range script
     */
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

    /**
     * Rejects unconfigured long draws.
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public long nextLong() {
        throw new UnsupportedOperationException("nextLong not configured for this test");
    }

    /**
     * Rejects unbounded integer draws; use the bounded method.
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public int nextInt() {
        throw new UnsupportedOperationException("nextInt() not configured for this test; use nextInt(int bound)");
    }

    /**
     * Rejects ranged double draws.
     * @param origin unused lower bound
     * @param bound unused upper bound
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public double nextDouble(double origin, double bound) {
        throw new UnsupportedOperationException("nextDouble(double, double) not configured for this test");
    }

    /**
     * Rejects ranged integer draws.
     * @param origin unused lower bound
     * @param bound unused upper bound
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public int nextInt(int origin, int bound) {
        throw new UnsupportedOperationException("nextInt(int, int) not configured for this test");
    }

    /**
     * Rejects ranged long draws.
     * @param origin unused lower bound
     * @param bound unused upper bound
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public long nextLong(long origin, long bound) {
        throw new UnsupportedOperationException("nextLong(long, long) not configured for this test");
    }

    /**
     * Rejects Gaussian draws unless a subclass supplies a script.
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public double nextGaussian() {
        throw new UnsupportedOperationException("nextGaussian not configured for this test");
    }

    /**
     * Rejects Boolean draws.
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public boolean nextBoolean() {
        throw new UnsupportedOperationException("nextBoolean not configured for this test");
    }

    /**
     * Rejects float draws.
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public float nextFloat() {
        throw new UnsupportedOperationException("nextFloat not configured for this test");
    }

    /**
     * Rejects bounded long draws.
     * @param streamSize unused upper bound
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public long nextLong(long streamSize) {
        throw new UnsupportedOperationException("nextLong(long) not configured for this test");
    }

    /**
     * Rejects bounded double draws.
     * @param streamSize unused upper bound
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public double nextDouble(double streamSize) {
        throw new UnsupportedOperationException("nextDouble(double) not configured for this test");
    }

    /**
     * Rejects bounded float draws.
     * @param streamSize unused upper bound
     * @return never returns normally
     * @throws UnsupportedOperationException always
     */
    @Override
    public float nextFloat(float streamSize) {
        throw new UnsupportedOperationException("nextFloat(float) not configured for this test");
    }

    /**
     * Copies the double array, rejecting null with the supplied diagnostic label.
     * @param source source script
     * @param name diagnostic label
     * @return detached array
     * @throws NullPointerException for null source
     */
    private static double[] defensivelyCopy(double[] source, String name) {
        if (source == null) {
            throw new NullPointerException(name + " must not be null");
        }
        double[] copy = new double[source.length];
        System.arraycopy(source, 0, copy, 0, source.length);
        return copy;
    }

    /**
     * Copies the integer array, rejecting null with the supplied diagnostic label.
     * @param source source script
     * @param name diagnostic label
     * @return detached array
     * @throws NullPointerException for null source
     */
    private static int[] defensivelyCopy(int[] source, String name) {
        if (source == null) {
            throw new NullPointerException(name + " must not be null");
        }
        int[] copy = new int[source.length];
        System.arraycopy(source, 0, copy, 0, source.length);
        return copy;
    }
}
