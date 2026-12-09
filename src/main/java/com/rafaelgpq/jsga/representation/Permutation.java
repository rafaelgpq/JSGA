package com.rafaelgpq.jsga.representation;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable ordered sequence of distinct integer identifiers, useful for encoding routes or orderings. Identifiers may be arbitrary integers, including negatives and extreme values; they have no inherent distance or priority. Empty and singleton sequences are legal. Consumer problems impose any additional numbering, length or feasibility requirements. Construction and array access copy the sequence.
 */
public final class Permutation {
    /**
     * Owned array in permutation order; uniqueness is established during construction.
     */
    private final int[] values;

    /**
     * Copies the source and detects repeated identifiers using a set, without reordering or modifying the caller array.
     * @param input nonnull sequence of identifiers
     * @throws IllegalArgumentException if any identifier repeats
     */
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
     * Creates a permutation preserving the exact order and identifier values.
     * @param values identifier array (may be empty), copied rather than retained
     * @return independent immutable permutation
     * @throws NullPointerException if values is null
     * @throws IllegalArgumentException if any identifier repeats
     */
    public static Permutation of(int... values) {
        Objects.requireNonNull(values, "Permutation values");
        return new Permutation(values);
    }

    /**
     * Returns the number of positions in the ordering.
     * @return nonnegative permutation length
     */
    public int size() {
        return values.length;
    }

    /**
     * Reads the identifier at a particular position; the identifier itself is not an index.
     * @param index zero-based position
     * @return stored identifier
     * @throws IndexOutOfBoundsException if index is outside {@code [0, size())}
     */
    public int get(int index) {
        return values[index];
    }

    /**
     * Exports a fresh copy of the ordering, which can be changed without affecting the permutation.
     * @return independent primitive array
     */
    public int[] toArray() {
        return values.clone();
    }

    /**
     * Checks universe compatibility for permutation crossover. Since both sequences contain unique identifiers, equal sizes and membership imply equal sets even if order differs. Uses a temporary set and does not reorder either operand.
     * @param other nonnull permutation to compare
     * @return true exactly when the identifier sets coincide
     * @throws NullPointerException if other is null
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

    /**
     * Compares ordered value identity, not just the identifier universe.
     * @param other candidate object, possibly null
     * @return true exactly for a Permutation with the same ordered identifiers
     */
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

    /**
     * Computes the ordered array hash, stable because the value is immutable.
     * @return hash consistent with equality
     */
    @Override
    public int hashCode() {
        return Arrays.hashCode(values);
    }

    /**
     * Formats the identifiers in order, including an empty sequence as {@code []}.
     * @return diagnostic bracketed list
     */
    @Override
    public String toString() {
        return Arrays.toString(values);
    }
}
