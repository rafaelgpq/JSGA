package com.rafaelgpq.jsga.representation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Regression oracles for real-coordinate value semantics, finite-domain validation, defensive ownership and signed-zero preservation. These tests do not measure continuous optimization effectiveness.
 */
class RealVectorTest {
    /**
     * Changes the source array and an exported array after constructing a vector of [1, -2, 3]; both changes must leave the stored coordinates unchanged.
     */
    @Test
    void arrayInputAndOutputAreIndependentDefensiveCopies() {
        double[] source = {1, -2, 3}; RealVector vector = RealVector.of(source);
        source[0] = 99; assertThat(vector.toArray()).containsExactly(1, -2, 3);
        double[] result = vector.toArray(); result[1] = 99;
        assertThat(vector.toArray()).containsExactly(1, -2, 3);
    }

    /**
     * Clears the source list and attempts set and add on exports; the original ordered values must survive and both modification attempts must throw UnsupportedOperationException.
     */
    @Test
    void listInputAndOutputPreserveOrderAndDoNotExposeMutableState() {
        List<Double> source = new ArrayList<>(List.of(3.0, -1.0, 2.0));
        RealVector vector = RealVector.copyOf(source); source.clear();
        assertThat(vector.toList()).containsExactly(3.0, -1.0, 2.0);
        assertThatThrownBy(() -> vector.toList().set(0, 9.0)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> vector.toList().add(9.0)).isInstanceOf(UnsupportedOperationException.class);
        assertThat(vector.toArray()).containsExactly(3, -1, 2);
    }

    /**
     * Checks empty arrays and lists produce equal zero-dimensional vectors, and a singleton containing seven retains its value and length.
     */
    @Test
    void emptyAndSingletonAreValidValuesWithoutImposingConsumerDimensions() {
        assertThat(RealVector.of().size()).isZero(); assertThat(RealVector.of().toList()).isEmpty();
        assertThat(RealVector.of().toArray()).isEmpty(); assertThat(RealVector.copyOf(List.of())).isEqualTo(RealVector.of());
        assertThat(RealVector.of(7).size()).isEqualTo(1); assertThat(RealVector.of(7).get(0)).isEqualTo(7);
    }

    /**
     * Requires NullPointerException for null arrays, null lists and a list containing a null coordinate.
     */
    @Test
    void nullInputsAndNullListCoordinatesAreRejected() {
        assertThatThrownBy(() -> RealVector.of((double[]) null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> RealVector.copyOf(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> RealVector.copyOf(Arrays.asList(1.0, null))).isInstanceOf(NullPointerException.class);
    }

    /**
     * Requires IllegalArgumentException for NaN and both infinities in either factory.
     */
    @Test
    void everyNonfiniteCoordinateIsRejectedThroughBothFactories() {
        for (double invalid : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            assertThatThrownBy(() -> RealVector.of(1, invalid)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> RealVector.copyOf(List.of(invalid, 1.0))).isInstanceOf(IllegalArgumentException.class);
        }
    }

    /**
     * Checks raw double bits at every position after array-to-list-to-array round trips, including finite extremes, subnormals and both signed zeros.
     */
    @Test
    void finiteExtremesSubnormalsAndSignedZeroBitsSurviveAllConversions() {
        double[] source = {-Double.MAX_VALUE, -Double.MIN_VALUE, -0.0, +0.0, Double.MIN_VALUE, Double.MAX_VALUE};
        RealVector a = RealVector.of(source), b = RealVector.copyOf(a.toList()), c = RealVector.of(b.toArray());
        for (int i = 0; i < source.length; i++) {
            assertThat(Double.doubleToRawLongBits(a.get(i))).isEqualTo(Double.doubleToRawLongBits(source[i]));
            assertThat(Double.doubleToRawLongBits(b.get(i))).isEqualTo(Double.doubleToRawLongBits(source[i]));
            assertThat(Double.doubleToRawLongBits(c.get(i))).isEqualTo(Double.doubleToRawLongBits(source[i]));
        }
    }

    /**
     * Checks reflexivity, symmetry, equal hashes, null and unrelated types, order and length differences, distinct signed zeros and two distinct values in a hash set.
     */
    @Test
    void equalityAndHashAreOrderedValueSemanticsWithDistinctSignedZero() {
        RealVector a = RealVector.of(1, 2), b = RealVector.copyOf(List.of(1.0, 2.0));
        assertThat(a.equals(a)).isTrue(); assertThat(a).isEqualTo(b); assertThat(b).isEqualTo(a);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
        assertThat(a.equals(null)).isFalse(); assertThat(a.equals(List.of(1.0, 2.0))).isFalse();
        assertThat(a).isNotEqualTo(RealVector.of(2, 1)).isNotEqualTo(RealVector.of(1));
        assertThat(RealVector.of(-0.0)).isNotEqualTo(RealVector.of(+0.0));
        assertThat(new HashSet<>(List.of(a, b, RealVector.of(2, 1)))).hasSize(2);
    }

    /**
     * Requires IndexOutOfBoundsException for negative and upper-bound indexes and any access into an empty vector.
     */
    @Test
    void indexedAccessRejectsBothOutsideBounds() {
        RealVector vector = RealVector.of(1, 2);
        assertThatThrownBy(() -> vector.get(-1)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> vector.get(2)).isInstanceOf(IndexOutOfBoundsException.class);
        assertThatThrownBy(() -> RealVector.of().get(0)).isInstanceOf(IndexOutOfBoundsException.class);
    }

    /**
     * Checks exact diagnostic strings for empty and mixed-sign coordinates, including negative zero.
     */
    @Test
    void stringFormIsAPlainOrderedCoordinateList() {
        assertThat(RealVector.of().toString()).isEqualTo("[]");
        assertThat(RealVector.of(-0.0, 1.5, -2).toString()).isEqualTo("[-0.0, 1.5, -2.0]");
    }
}
