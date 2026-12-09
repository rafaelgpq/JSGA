package com.rafaelgpq.jsga.optimization;

import java.util.Objects;

/**
 * Associates an immutable solution reference with its already computed finite raw objective. No evaluation, copying or selection scaling is performed. Multiple population slots may reference the same wrapper. Callers must not change a solution while its cached score is in use.
 * @param <S> immutable solution representation
 * @param solution nonnull original solution reference
 * @param fitness finite raw score, including signed zero
 */
public record EvaluatedSolution<S>(S solution, double fitness) {
    /**
     * Validates the solution reference first, then the raw score; stores both without alteration.
     * @param solution nonnull immutable solution
     * @param fitness finite raw objective score
     * @throws NullPointerException if solution is null
     * @throws IllegalArgumentException if fitness is NaN or infinite
     */
    public EvaluatedSolution {
        Objects.requireNonNull(solution, "Evaluated solution must not be null.");
        if (!Double.isFinite(fitness)) {
            throw new IllegalArgumentException("Evaluated fitness must be finite.");
        }
    }
}
