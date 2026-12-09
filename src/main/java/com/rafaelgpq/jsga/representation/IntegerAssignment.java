package com.rafaelgpq.jsga.representation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Immutable nonempty ordered vector of integers in the common domain {@code [0, upperBoundExclusive)}. Repetitions are allowed, making this suitable for assigning several items to one bin or several vertices to one color. The bound is part of value identity; length and feasibility constraints beyond this domain belong to consumers. Factories validate bound, null sequence, empty sequence and then elements in index order. Arrays are copied and list exports are independent and unmodifiable.
 */
public final class IntegerAssignment {
    /**
     * Positive exclusive domain bound; included in equality and hashing.
     */
    private final int upperBoundExclusive;
    /**
     * Owned sequence of bounded integers, in assignment order; duplicate values are permitted.
     */
    private final int[] values;

    /**
     * Copies an already validated nonempty sequence. Only public factories establish its validity.
     * @param upperBoundExclusive positive validated domain bound
     * @param input validated sequence, not retained
     */
    private IntegerAssignment(int upperBoundExclusive, int[] input) {
        this.upperBoundExclusive = upperBoundExclusive;
        this.values = input.clone();
    }

    /**
     * Creates a value from a primitive array, retaining order and repetitions. Validates bound first, then the sequence and each value.
     * @param upperBoundExclusive positive exclusive bound
     * @param values nonempty array of legal values
     * @return independent immutable assignment
     * @throws NullPointerException if values is null
     * @throws IllegalArgumentException if bound is nonpositive, sequence is empty or a value is out of range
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
     * Creates a value from a boxed list, validating each entry in order before copying it into owned storage.
     * @param upperBoundExclusive positive exclusive bound
     * @param values nonempty list of nonnull legal values
     * @return independent immutable assignment
     * @throws NullPointerException if list or an encountered element is null
     * @throws IllegalArgumentException if bound is nonpositive, list empty or an encountered value is out of range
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

    /**
     * Returns the intrinsic sequence length, not the number of distinct assigned values.
     * @return positive number of positions
     */
    public int size() {
        return values.length;
    }

    /**
     * Reads a position without exposing mutable storage.
     * @param index zero-based position
     * @return integer assigned at that position
     * @throws IndexOutOfBoundsException if index is outside {@code [0, size())}
     */
    public int get(int index) {
        Objects.checkIndex(index, values.length);
        return values[index];
    }

    /**
     * Returns the common domain bound, which need not equal the sequence length.
     * @return positive exclusive upper bound
     */
    public int upperBoundExclusive() {
        return upperBoundExclusive;
    }

    /**
     * Copies the ordered sequence into fresh primitive storage. Changes to the returned array cannot affect this value.
     * @return independent array containing all assignments
     */
    public int[] toArray() {
        return values.clone();
    }

    /**
     * Boxes the sequence in order into a fresh unmodifiable list.
     * @return independent list of assigned integers
     */
    public List<Integer> toList() {
        List<Integer> copy = new ArrayList<>(values.length);
        for (int value : values) {
            copy.add(value);
        }
        return List.copyOf(copy);
    }

    /**
     * Tests equality of both domain and ordered values, not merely membership or length.
     * @param other candidate value, possibly null
     * @return true exactly for an IntegerAssignment with the same bound and sequence
     */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof IntegerAssignment that
                && upperBoundExclusive == that.upperBoundExclusive
                && Arrays.equals(values, that.values);
    }

    /**
     * Computes a hash combining the bound and ordered array hash.
     * @return value hash consistent with equality
     */
    @Override
    public int hashCode() {
        return 31 * upperBoundExclusive + Arrays.hashCode(values);
    }

    /**
     * Formats the domain and sequence for diagnostics, for example {@code IntegerAssignment[bound=4, values=[0, 3, 1]]}.
     * @return readable ordered assignment, not a persistence contract
     */
    @Override
    public String toString() {
        return "IntegerAssignment[bound=" + upperBoundExclusive + ", values=" + Arrays.toString(values) + "]";
    }

    /**
     * Rejects a domain that cannot contain any legal integer.
     * @param upperBoundExclusive proposed exclusive bound
     * @throws IllegalArgumentException if bound is nonpositive
     */
    private static void requirePositiveBound(int upperBoundExclusive) {
        if (upperBoundExclusive <= 0) {
            throw new IllegalArgumentException("Upper bound must be positive: " + upperBoundExclusive);
        }
    }

    /**
     * Rejects a zero-length assignment before element validation.
     * @param length array or list size
     * @throws IllegalArgumentException if length is zero
     */
    private static void requireNonEmpty(int length) {
        if (length == 0) {
            throw new IllegalArgumentException("Assignment must contain at least one value.");
        }
    }

    /**
     * Checks membership in the half-open integer domain.
     * @param value proposed assigned integer
     * @param upperBoundExclusive validated positive bound
     * @throws IllegalArgumentException if value is negative or at least the bound
     */
    private static void requireInRange(int value, int upperBoundExclusive) {
        if (value < 0 || value >= upperBoundExclusive) {
            throw new IllegalArgumentException(
                    "Value " + value + " is outside [0, " + upperBoundExclusive + ").");
        }
    }
}
