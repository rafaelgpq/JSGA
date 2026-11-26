package com.rafaelgpq.jsga.representation;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable ordering of distinct integer identifiers.
 *
 * <p>Identifiers may be any distinct {@code int} values; they are not normalized, and their
 * numeric values imply no distance, priority, or fitness. Empty and singleton permutations are
 * valid. Domain-specific size or numbering rules belong to the problems that use this type.
 * Construction copies the supplied array, and {@link #toArray()} returns a fresh copy on each call.
 */
public final class Permutation {
    private final int[] values;

    private Permutation(int[] input) {
        this.values = input.clone();
        Set<Integer> seen = new HashSet<>();
        for (int value : this.values) {
            if (!seen.add(value)) {
                throw new IllegalArgumentException("Duplicate identifier: " + value);
            }
        }
    }

    /**
     * Creates a permutation from the given identifiers in the given order.
     *
     * @param values identifiers in order; copied, not retained
     * @return a new immutable permutation
     * @throws NullPointerException if {@code values} is null
     * @throws IllegalArgumentException if any identifier occurs more than once
     */
    public static Permutation of(int... values) {
        Objects.requireNonNull(values, "Permutation values");
        return new Permutation(values);
    }

    /** Returns the number of identifiers. */
    public int size() {
        return values.length;
    }

    /**
     * Returns the identifier at the given position.
     *
     * @throws IndexOutOfBoundsException if {@code index} is outside {@code [0, size())}
     */
    public int get(int index) {
        return values[index];
    }

    /** Returns a fresh array copy of the identifiers in order. */
    public int[] toArray() {
        return values.clone();
    }

    /**
     * Returns whether {@code other} contains exactly the same identifiers, ignoring order.
     *
     * @throws NullPointerException if {@code other} is null
     */
    public boolean hasSameElementsAs(Permutation other) {
        Objects.requireNonNull(other, "Other permutation");
        if (values.length != other.values.length) {
            return false;
        }
        Set<Integer> elements = new HashSet<>();
        for (int value : values) {
            elements.add(value);
        }
        for (int value : other.values) {
            if (!elements.contains(value)) {
                return false;
            }
        }
        return true;
    }

    /** Equal when both hold the same identifiers in the same order. */
    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Permutation that)) {
            return false;
        }
        return Arrays.equals(values, that.values);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(values);
    }

    /** Returns the identifiers in order, formatted as by {@link Arrays#toString(int[])}. */
    @Override
    public String toString() {
        return Arrays.toString(values);
    }
}
