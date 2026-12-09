package com.rafaelgpq.jsga.optimization.operator;

import java.util.Random;

/**
 * Produces one immutable child from two immutable parents in the generic optimizer. Implementations must not modify parents; returning either parent by identity is allowed. Java generics do not enforce immutability, so consumers and implementers must honor it. Stochastic choices use the run-owned random source, and any mutable operator state must be scoped to a run.
 * @param <S> immutable solution representation
 */
@FunctionalInterface
public interface CrossoverOperator<S> {
    /**
     * Combines two selected parents into a candidate; representation-specific compatibility and the number of random draws depend on the implementation. This contract does not evaluate the objective.
     * @param first immutable first parent
     * @param second immutable second parent
     * @param random run-owned random source
     * @return immutable child, possibly one of the original parents
     */
    S crossover(S first, S second, Random random);
}
