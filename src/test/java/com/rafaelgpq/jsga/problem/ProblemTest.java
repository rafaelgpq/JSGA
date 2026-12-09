package com.rafaelgpq.jsga.problem;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Verifies packed and decoded objective contracts and reflective problem-factory validation.
 */
class ProblemTest {

    /**
     * Uses a byte of eight ones with logical width three; expects negative three, excluding all five padding bits.
     */
    @Test
    void maxOnesEvaluatesOnlyLogicalBits() {
        assertThat(new MaxOnesProblem().evaluate(new byte[]{(byte) 0xff}, 3)).isEqualTo(-3.0);
    }

    /**
     * Uses the vector (-3, 4) to require squared norm 25 and rejects a NaN coordinate.
     */
    @Test
    void sphereProblemMinimizesDecodedParameterVectors() {
        SphereProblem sphere = new SphereProblem();
        assertThat(sphere.evaluateParameters(new double[]{-3.0, 4.0})).isEqualTo(25.0);
        assertThatThrownBy(() -> sphere.evaluateParameters(new double[]{Double.NaN}))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Requires the default factory choice to be MaxOnes; rejects both an existing incompatible Java class and a nonexistent class with distinct diagnostics.
     */
    @Test
    void factoryCreatesConfiguredProblemsAndRejectsInvalidTypes() {
        assertThat(ProblemFactory.create(ProblemFactory.DEFAULT_PROBLEM)).isInstanceOf(MaxOnesProblem.class);
        assertThatThrownBy(() -> ProblemFactory.create("java.lang.String"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("implement");
        assertThatThrownBy(() -> ProblemFactory.create("no.such.Problem"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unable to create");
    }
}
