package com.rafaelgpq.jsga.representation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Immutable ordered finite double coordinates, suitable for continuous optimization. The representation itself does not impose dimensionality, coordinate bounds or objective direction. Empty vectors are valid. Construction and exports preserve raw signed-zero bits; ordered equality distinguishes positive and negative zero even though objective comparisons may treat them as tied.
 */
public final class RealVector {
    /**
     * Owned finite coordinate array in original order, not exposed directly.
     */
    private final double[] values;

    /**
     * Copies the input then checks every coordinate for finiteness.
     * @param values nonnull array, including an empty array
     * @throws NullPointerException if values is null
     * @throws IllegalArgumentException if a coordinate is NaN or infinite
     */
    private RealVector(double[] values) {
        this.values = Objects.requireNonNull(values, "Coordinates must not be null.").clone();
        for (double value : this.values) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Coordinates must be finite.");
            }
        }
    }

    /**
     * Creates a vector with independent primitive storage.
     * @param values finite coordinates in order, possibly empty
     * @return immutable vector
     * @throws NullPointerException if array is null
     * @throws IllegalArgumentException if any coordinate is nonfinite
     */
    public static RealVector of(double... values) { return new RealVector(values); }

    /**
     * Unboxes a list in order, then validates the copied coordinates for finiteness.
     * @param values nonnull list of nonnull finite coordinates, possibly empty
     * @return immutable vector independent of the list
     * @throws NullPointerException if list or any element is null
     * @throws IllegalArgumentException if any coordinate is nonfinite
     */
    public static RealVector copyOf(List<Double> values) {
        Objects.requireNonNull(values, "Coordinates must not be null.");
        double[] copy = new double[values.size()];
        for (int i = 0; i < copy.length; i++) {
            copy[i] = Objects.requireNonNull(values.get(i), "Coordinate must not be null.");
        }
        return new RealVector(copy);
    }

    /**
     * Returns intrinsic dimensionality without imposing a problem-specific shape.
     * @return number of stored coordinates, possibly zero
     */
    public int size() { return values.length; }
    /**
     * Reads one stored coordinate without exposing the array.
     * @param index zero-based coordinate position
     * @return finite coordinate, including its sign if zero
     * @throws IndexOutOfBoundsException if index is outside {@code [0, size())}
     */
    public double get(int index) { return values[index]; }

    /**
     * Exports an independent primitive copy with unchanged coordinate bits.
     * @return fresh coordinate array
     */
    public double[] toArray() { return values.clone(); }

    /**
     * Boxes each coordinate in order, returning an independent unmodifiable list.
     * @return read-only list of finite coordinates
     */
    public List<Double> toList() {
        List<Double> copy = new ArrayList<>(values.length);
        for (double value : values) copy.add(value);
        return List.copyOf(copy);
    }

    /**
     * Compares length and coordinates in order using double-array equality, including distinct signed zeros.
     * @param other candidate object, possibly null
     * @return true exactly for an equal RealVector
     */
    @Override public boolean equals(Object other) {
        return this == other || other instanceof RealVector vector && Arrays.equals(values, vector.values);
    }
    /**
     * Computes the ordered double-array hash with signed-zero distinction.
     * @return hash consistent with equality
     */
    @Override public int hashCode() { return Arrays.hashCode(values); }
    /**
     * Formats the stored coordinates in a bracketed diagnostic list; this is not a checkpoint format.
     * @return readable coordinate sequence
     */
    @Override public String toString() { return Arrays.toString(values); }
}
