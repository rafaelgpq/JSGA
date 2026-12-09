package com.rafaelgpq.jsga.optimization.operator;

import java.util.Random;

/**
 * Produces an immutable candidate from an immutable input in the generic optimizer. The input must not be modified; returning the input unchanged is valid. The configured rate is forwarded unchanged and its interpretation is representation-specific, for example a probability of one swap or a per-coordinate probability. Stochastic decisions use the supplied run-owned random source.
 * @param <S> immutable solution representation
 */
@FunctionalInterface
public interface MutationOperator<S> {
    /**
     * Applies representation-specific variation, without modifying the original solution.
     * @param solution immutable input candidate
     * @param mutationRate configured rate interpreted by the implementation
     * @param random run-owned random source
     * @return immutable resulting candidate, possibly the original value
     */
    S mutate(S solution, double mutationRate, Random random);
}
