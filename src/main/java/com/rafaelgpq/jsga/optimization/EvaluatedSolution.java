package com.rafaelgpq.jsga.optimization;

import java.util.Objects;

/**
 * A solution reference and its already evaluated, finite raw objective score.
 * The wrapper does not evaluate or copy the solution. Callers must preserve the
 * solution-score association and treat solutions as immutable while in use.
 * Repeated references are valid population slots; this is not a uniqueness key.
 */
public record EvaluatedSolution<S>(S solution, double fitness) {
    public EvaluatedSolution {
        Objects.requireNonNull(solution, "Evaluated solution must not be null.");
        if (!Double.isFinite(fitness)) {
            throw new IllegalArgumentException("Evaluated fitness must be finite.");
        }
    }
}
