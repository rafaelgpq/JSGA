package com.rafaelgpq.jsga.representation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Immutable ordered finite coordinates, independent of objective, bounds and RNG.
 * Empty vectors are valid values; consumer shape/domain rules are separate.
 * Copies preserve signed-zero bits. Equality/hash use ordered double values,
 * distinguishing opposite-sign zeros, while objective comparisons may tie them.
 */
public final class RealVector {
    private final double[] values;

    private RealVector(double[] values) {
        this.values = Objects.requireNonNull(values, "Coordinates must not be null.").clone();
        for (double value : this.values) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Coordinates must be finite.");
            }
        }
    }

    /** Copies finite coordinates; does not retain the caller's array. */
    public static RealVector of(double... values) { return new RealVector(values); }

    /** Copies a nonnull list of nonnull finite coordinates in list order. */
    public static RealVector copyOf(List<Double> values) {
        Objects.requireNonNull(values, "Coordinates must not be null.");
        double[] copy = new double[values.size()];
        for (int i = 0; i < copy.length; i++) {
            copy[i] = Objects.requireNonNull(values.get(i), "Coordinate must not be null.");
        }
        return new RealVector(copy);
    }

    public int size() { return values.length; }
    public double get(int index) { return values[index]; }

    /** Returns a defensive primitive-array copy, preserving each coordinate bit. */
    public double[] toArray() { return values.clone(); }

    /** Returns an independent unmodifiable boxed copy for existing list consumers. */
    public List<Double> toList() {
        List<Double> copy = new ArrayList<>(values.length);
        for (double value : values) copy.add(value);
        return List.copyOf(copy);
    }

    @Override public boolean equals(Object other) {
        return this == other || other instanceof RealVector vector && Arrays.equals(values, vector.values);
    }
    @Override public int hashCode() { return Arrays.hashCode(values); }
    @Override public String toString() { return Arrays.toString(values); }
}
