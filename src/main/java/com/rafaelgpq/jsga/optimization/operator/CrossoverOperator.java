package com.rafaelgpq.jsga.optimization.operator;

import java.util.Random;

/**
 * Produces one child from two selected parents for the generic runner.
 *
 * <p>Parents and the returned child must be immutable: implementations must not modify
 * {@code first} or {@code second}. Returning one of the parents by identity is allowed.
 * Java generics cannot enforce this; the caller owns that obligation. Stochastic decisions must
 * use the supplied run-owned {@code random}, and any mutable runtime state must belong to one run.
 */
@FunctionalInterface
public interface CrossoverOperator<S> {
    S crossover(S first, S second, Random random);
}
