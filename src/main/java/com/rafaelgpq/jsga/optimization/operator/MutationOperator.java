package com.rafaelgpq.jsga.optimization.operator;

import java.util.Random;

/**
 * Produces a mutant of one selected child for the generic runner.
 *
 * <p>The input must not be modified, and the returned solution must be immutable. Returning the
 * input by identity is allowed as a no-op. Java generics cannot enforce immutability; the caller
 * owns that obligation. The {@code mutationRate} is passed unchanged from the run configuration,
 * and the operator defines how it applies within its representation. Stochastic decisions must use
 * the supplied run-owned {@code random}.
 */
@FunctionalInterface
public interface MutationOperator<S> {
    S mutate(S solution, double mutationRate, Random random);
}
