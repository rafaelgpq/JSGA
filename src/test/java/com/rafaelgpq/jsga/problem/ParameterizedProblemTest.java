package com.rafaelgpq.jsga.problem;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Checks the default packed-genome entry point of a parameterized objective; decoding must be performed before evaluation.
 */
class ParameterizedProblemTest {

    /**
     * Invokes the default method on a lambda returning parameter count and requires IllegalStateException with a DPE decoding diagnostic.
     */
    @Test
    void defaultPackedGenomeEvaluationExplainsThatDpeDecodingIsRequired() {
        ParameterizedProblem problem = parameters -> parameters.length;

        assertThatThrownBy(() -> problem.evaluate(new byte[]{1}, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("requires DPE parameter decoding");
    }
}
