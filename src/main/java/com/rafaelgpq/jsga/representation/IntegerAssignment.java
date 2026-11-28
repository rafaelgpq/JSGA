package com.rafaelgpq.jsga.representation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Immutable ordered sequence of integers, each in {@code [0, upperBoundExclusive)}.
 *
 * <p>The bound defines the legal domain and is part of equality and hashing. Repeated values are
 * valid. Length is intrinsic to the value; consumer-specific required lengths belong to the
 * consumers that use this type. Construction copies the input; each accessor returns a copy or an
 * unmodifiable view.
 *
 * <p>Validation order for {@link #of} and {@link #copyOf}: the bound is checked first (must be
 * positive), then the sequence must be non-null, then non-empty, then each element in index order
 * must be non-null and within range. The first failing check determines the exception.
 */
public final class IntegerAssignment {
    private final int upperBoundExclusive;
    private final int[] values;

    private IntegerAssignment(int upperBoundExclusive, int[] input) {
        this.upperBoundExclusive = upperBoundExclusive;
        this.values = input.clone();
    }

    /**
     * Creates an assignment from the given values, copied in order.
     *
     * @param upperBoundExclusive positive exclusive upper bound of every value
     * @param values non-empty values, each in {@code [0, upperBoundExclusive)}
     * @return a new immutable assignment
     * @throws NullPointerException if {@code values} is null
     * @throws IllegalArgumentException if the bound is not positive, the array is empty, or a value is out of range
     */
    public static IntegerAssignment of(int upperBoundExclusive, int... values) {
        requirePositiveBound(upperBoundExclusive);
        Objects.requireNonNull(values, "Assignment values must not be null.");
        requireNonEmpty(values.length);
        for (int value : values) {
            requireInRange(value, upperBoundExclusive);
        }
        return new IntegerAssignment(upperBoundExclusive, values);
    }

    /**
     * Creates an assignment from a list, copied in list order.
     *
     * @param upperBoundExclusive positive exclusive upper bound of every value
     * @param values non-null, non-empty list of non-null values, each in {@code [0, upperBoundExclusive)}
     * @return a new immutable assignment
     * @throws NullPointerException if {@code values} or any element is null
     * @throws IllegalArgumentException if the bound is not positive, the list is empty, or a value is out of range
     */
    public static IntegerAssignment copyOf(int upperBoundExclusive, List<Integer> values) {
        requirePositiveBound(upperBoundExclusive);
        Objects.requireNonNull(values, "Assignment values must not be null.");
        requireNonEmpty(values.size());
        int[] copy = new int[values.size()];
        for (int i = 0; i < copy.length; i++) {
            int value = Objects.requireNonNull(values.get(i), "Assignment value must not be null.");
            requireInRange(value, upperBoundExclusive);
            copy[i] = value;
        }
        return new IntegerAssignment(upperBoundExclusive, copy);
    }

    /** Returns the number of values. */
    public int size() {
        return values.length;
    }

    /**
     * Returns the value at the given position.
     *
     * @throws IndexOutOfBoundsException if {@code index} is outside {@code [0, size())}
     */
    public int get(int index) {
        Objects.checkIndex(index, values.length);
        return values[index];
    }

    /** Returns the exclusive upper bound that every value must be below. */
    public int upperBoundExclusive() {
        return upperBoundExclusive;
    }

    /** Returns a fresh array copy of the values in order. */
    public int[] toArray() {
        return values.clone();
    }

    /** Returns an independent unmodifiable boxed copy of the values in order. */
    public List<Integer> toList() {
        List<Integer> copy = new ArrayList<>(values.length);
        for (int value : values) {
            copy.add(value);
        }
        return List.copyOf(copy);
    }

    /** Equal when both have the same bound and the same values in the same order. */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof IntegerAssignment that
                && upperBoundExclusive == that.upperBoundExclusive
                && Arrays.equals(values, that.values);
    }

    @Override
    public int hashCode() {
        return 31 * upperBoundExclusive + Arrays.hashCode(values);
    }

    /** Returns for example {@code IntegerAssignment[bound=4, values=[0, 3, 1]]}. */
    @Override
    public String toString() {
        return "IntegerAssignment[bound=" + upperBoundExclusive + ", values=" + Arrays.toString(values) + "]";
    }

    private static void requirePositiveBound(int upperBoundExclusive) {
        if (upperBoundExclusive <= 0) {
            throw new IllegalArgumentException("Upper bound must be positive: " + upperBoundExclusive);
        }
    }

    private static void requireNonEmpty(int length) {
        if (length == 0) {
            throw new IllegalArgumentException("Assignment must contain at least one value.");
        }
    }

    private static void requireInRange(int value, int upperBoundExclusive) {
        if (value < 0 || value >= upperBoundExclusive) {
            throw new IllegalArgumentException(
                    "Value " + value + " is outside [0, " + upperBoundExclusive + ").");
        }
    }
}
