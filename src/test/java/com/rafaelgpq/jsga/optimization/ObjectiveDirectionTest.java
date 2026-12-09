package com.rafaelgpq.jsga.optimization;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression oracles for strict raw-objective comparison: minimization, maximization, ties, finite extremes and invalid inputs. These tests establish comparison behavior, not search effectiveness.
 */
class ObjectiveDirectionTest {

    /**
     * Requires -1 to improve 0 for minimization, the reverse to fail, and equal twos to tie.
     */
    @Test
    void minimizeAcceptsOnlyStrictlySmallerFiniteScores() {
        assertThat(ObjectiveDirection.MINIMIZE.isBetter(-1.0, 0.0)).isTrue();
        assertThat(ObjectiveDirection.MINIMIZE.isBetter(0.0, -1.0)).isFalse();
        assertThat(ObjectiveDirection.MINIMIZE.isBetter(2.0, 2.0)).isFalse();
    }

    /**
     * Requires 3 to improve 2 and -1 to improve -2 for maximization; reverse and equal comparisons must fail.
     */
    @Test
    void maximizeAcceptsOnlyStrictlyLargerFiniteScores() {
        assertThat(ObjectiveDirection.MAXIMIZE.isBetter(3.0, 2.0)).isTrue();
        assertThat(ObjectiveDirection.MAXIMIZE.isBetter(-1.0, -2.0)).isTrue();
        assertThat(ObjectiveDirection.MAXIMIZE.isBetter(2.0, 3.0)).isFalse();
        assertThat(ObjectiveDirection.MAXIMIZE.isBetter(2.0, 2.0)).isFalse();
    }

    /**
     * Checks that neither sign of zero strictly improves the other in either direction.
     */
    @Test
    void signedZerosTieInBothDirections() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            assertThat(direction.isBetter(-0.0, 0.0)).isFalse();
            assertThat(direction.isBetter(0.0, -0.0)).isFalse();
        }
    }

    /**
     * Checks directional comparisons across both signs of Double.MAX_VALUE without subtracting the operands.
     */
    @Test
    void comparesFiniteExtremesWithoutArithmetic() {
        assertThat(ObjectiveDirection.MINIMIZE.isBetter(-Double.MAX_VALUE, Double.MAX_VALUE)).isTrue();
        assertThat(ObjectiveDirection.MINIMIZE.isBetter(Double.MAX_VALUE, -Double.MAX_VALUE)).isFalse();
        assertThat(ObjectiveDirection.MAXIMIZE.isBetter(Double.MAX_VALUE, -Double.MAX_VALUE)).isTrue();
        assertThat(ObjectiveDirection.MAXIMIZE.isBetter(-Double.MAX_VALUE, Double.MAX_VALUE)).isFalse();
    }

    /**
     * Requires IllegalArgumentException for NaN and either infinity in either comparison position for both directions.
     */
    @Test
    void rejectsNonfiniteArgumentsInEitherPosition() {
        double[] nonfinite = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (double value : nonfinite) {
                assertThatThrownBy(() -> direction.isBetter(value, 0.0))
                        .isInstanceOf(IllegalArgumentException.class);
                assertThatThrownBy(() -> direction.isBetter(0.0, value))
                        .isInstanceOf(IllegalArgumentException.class);
            }
        }
    }
}
