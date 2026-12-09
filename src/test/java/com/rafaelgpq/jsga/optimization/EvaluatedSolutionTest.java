package com.rafaelgpq.jsga.optimization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/**
 * Regression oracles for the cached evaluated-slot wrapper: reference identity, exact raw score bits and validation.
 */
class EvaluatedSolutionTest {
    /**
     * Checks that the original object identity and every raw score bit survive construction, including signed zeros, subnormals, finite extremes and ordinary scores.
     */
    @Test
    void keepsTheSolutionReferenceAndExactFiniteRawScore() {
        Object solution = new Object();
        for (double score : new double[] {0.0, -0.0, Double.MIN_VALUE, -Double.MIN_VALUE,
                Double.MAX_VALUE, -Double.MAX_VALUE, 7.5, -8.25}) {
            EvaluatedSolution<Object> evaluated = new EvaluatedSolution<>(solution, score);
            assertThat(evaluated.solution()).isSameAs(solution);
            assertThat(Double.doubleToRawLongBits(evaluated.fitness())).isEqualTo(Double.doubleToRawLongBits(score));
        }
    }

    /**
     * Requires a null solution to throw NullPointerException with the specified diagnostic; NaN and either infinity must throw IllegalArgumentException with the finite-score diagnostic.
     */
    @Test
    void rejectsMissingSolutionsAndNonfiniteRawScores() {
        assertThatThrownBy(() -> new EvaluatedSolution<>(null, 1.0)).isInstanceOf(NullPointerException.class)
                .hasMessage("Evaluated solution must not be null.");
        for (double score : new double[] {Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}) {
            assertThatThrownBy(() -> new EvaluatedSolution<>(new Object(), score)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Evaluated fitness must be finite.");
        }
    }
}
