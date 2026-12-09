package com.rafaelgpq.jsga.selection;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import org.assertj.core.data.Offset;
import org.junit.jupiter.api.Test;

/**
 * Numerical and ownership regression tests for direction-aware linear fitness scaling. Frozen raw-bit oracles protect rounding behavior; separate tests exercise normalization, invalid inputs and array independence.
 */
class FitnessWeightsTest {

    /**
     * Score fixtures including positive and negative ranges, extreme finite magnitudes, signed zeros, equal scores and subnormal values.
     */
    private static final double[][] FITNESS = {
            {0.0, 10.0},
            {-50.0, -20.0, -10.0},
            {-Double.MAX_VALUE, 0.0, Double.MAX_VALUE},
            {0.0, -0.0},
            {-3.0, -3.0, -3.0},
            {Double.MIN_VALUE, 2 * Double.MIN_VALUE}
    };

    /**
     * Frozen raw double bits for minimization probabilities, in the same row order as FITNESS.
     */
    private static final long[][] MIN_BITS = {
            {4607182418800008400L, 4427486594234958689L},
            {4605380978949059121L, 4596373779694339745L, 4425954050701863993L},
            {4604180019048431072L, 4599676419421066580L, 4424633581326632065L},
            {4602678819172646912L, 4602678819172646912L},
            {4599676419421066581L, 4599676419421066581L, 4599676419421066581L},
            {4607182418800008400L, 4427486594234958689L}
    };

    /**
     * Frozen raw double bits for maximization probabilities, in the same row order as FITNESS.
     */
    private static final long[][] MAX_BITS = {
            {4427486594234958689L, 4607182418800008400L},
            {4423690388915751471L, 4601392076421966686L, 4603322190547981879L},
            {4424633581326632066L, 4599676419421066581L, 4604180019048431073L},
            {4602678819172646912L, 4602678819172646912L},
            {4599676419421066581L, 4599676419421066581L, 4599676419421066581L},
            {4427486594234958689L, 4607182418800008400L}
    };

    /**
     * Checks exact raw bits for each fixture in both directions, detecting even small changes to scaling or summation order.
     */
    @Test
    void matchesFrozenMinimizeAndMaximizeBitOracles() {
        for (int row = 0; row < FITNESS.length; row++) {
            assertBits(FitnessWeights.forObjective(FITNESS[row], ObjectiveDirection.MINIMIZE),
                    MIN_BITS[row]);
            assertBits(FitnessWeights.forObjective(FITNESS[row], ObjectiveDirection.MAXIMIZE),
                    MAX_BITS[row]);
        }
    }

    /**
     * Checks exact one-third weights for three equal scores, one-half for signed zeros and one for a singleton, in both directions.
     */
    @Test
    void uniformAndSingletonScoresGiveExactProbabilities() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            assertThat(FitnessWeights.forObjective(new double[]{-3.0, -3.0, -3.0}, direction))
                    .containsExactly(1.0 / 3.0, 1.0 / 3.0, 1.0 / 3.0);
            assertThat(FitnessWeights.forObjective(new double[]{0.0, -0.0}, direction))
                    .containsExactly(0.5, 0.5);
            assertThat(FitnessWeights.forObjective(new double[]{42.5}, direction))
                    .containsExactly(1.0);
        }
    }

    /**
     * Checks finite strictly positive weights, normalization within 1e-12 and directional inequalities for mixed extreme, negative and subnormal scores.
     */
    @Test
    void extremeNegativeAndSubnormalScoresStayFiniteAndNormalized() {
        double[] mixed = {-1.0e308, -1.0e-300, 0.0, 1.0e-320};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            double[] weights = FitnessWeights.forObjective(mixed, direction);
            for (double weight : weights) {
                assertThat(Double.isFinite(weight)).isTrue();
                assertThat(weight).isPositive();
            }
            assertThat(sum(weights)).isCloseTo(1.0, Offset.offset(1.0e-12));
        }
        double[] minimized = FitnessWeights.forObjective(mixed, ObjectiveDirection.MINIMIZE);
        assertThat(minimized[0]).isGreaterThan(minimized[3]);
        assertThat(minimized[1]).isGreaterThanOrEqualTo(minimized[3]);
        double[] maximized = FitnessWeights.forObjective(mixed, ObjectiveDirection.MAXIMIZE);
        assertThat(maximized[3]).isGreaterThan(maximized[0]);
        assertThat(maximized[2]).isGreaterThanOrEqualTo(maximized[0]);
    }

    /**
     * Checks null array and direction, empty array and all three nonfinite score cases; verifies exception classes and relevant diagnostic fragments for each direction.
     */
    @Test
    void rejectsNullEmptyAndNonfiniteInputsInBothDirections() {
        double[] valid = {1.0, 2.0};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            assertThatThrownBy(() -> FitnessWeights.forObjective(null, direction))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> FitnessWeights.forObjective(valid, null))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> FitnessWeights.forObjective(new double[0], direction))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("empty");
            for (double bad : new double[]{Double.NaN, Double.POSITIVE_INFINITY,
                    Double.NEGATIVE_INFINITY}) {
                assertThatThrownBy(() -> FitnessWeights.forObjective(
                        new double[]{1.0, bad, 2.0}, direction))
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("finite");
            }
        }
    }

    /**
     * Checks that input score bits are unchanged, that later input mutation cannot change a newly calculated result from the original values, and that modifying one output does not alter other fresh arrays.
     */
    @Test
    void preservesInputScoresAndReturnsIndependentFreshArrays() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            double[] fitness = {-5.0, 0.0, 7.0};
            long[] before = bits(fitness);
            double[] first = FitnessWeights.forObjective(fitness, direction);
            assertThat(bits(fitness)).containsExactly(before[0], before[1], before[2]);

            double[] expected = first.clone();
            fitness[0] = 1.0e6;
            fitness[2] = -1.0e6;
            double[] second = FitnessWeights.forObjective(new double[]{-5.0, 0.0, 7.0}, direction);
            assertThat(second).containsExactly(expected);

            first[0] = 99.0;
            double[] third = FitnessWeights.forObjective(new double[]{-5.0, 0.0, 7.0}, direction);
            assertThat(third).containsExactly(expected);
            assertThat(third).isNotSameAs(second);
            assertThat(second).isNotSameAs(first);
        }
    }

    /**
     * Compares every raw double bit pattern and array length to a frozen oracle.
     * @param actual computed probabilities
     * @param expectedBits expected raw double bits in order
     */
    private static void assertBits(double[] actual, long[] expectedBits) {
        assertThat(actual).hasSize(expectedBits.length);
        for (int i = 0; i < actual.length; i++) {
            assertThat(Double.doubleToRawLongBits(actual[i])).isEqualTo(expectedBits[i]);
        }
    }

    /**
     * Extracts the raw IEEE 754 bit pattern of every double into independent storage.
     * @param values doubles to encode
     * @return fresh array of raw bit patterns in input order
     */
    private static long[] bits(double[] values) {
        long[] result = new long[values.length];
        for (int i = 0; i < values.length; i++) {
            result[i] = Double.doubleToRawLongBits(values[i]);
        }
        return result;
    }

    /**
     * Accumulates values in input order using ordinary double addition for the normalization assertion.
     * @param values probabilities to sum
     * @return sequential floating-point sum
     */
    private static double sum(double[] values) {
        double total = 0.0;
        for (double value : values) {
            total += value;
        }
        return total;
    }
}
