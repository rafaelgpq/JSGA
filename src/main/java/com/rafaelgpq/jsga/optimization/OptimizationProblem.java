package com.rafaelgpq.jsga.optimization;

import java.util.Random;

/**
 * Domain adapter for the generic genetic algorithm. Defines solution creation, objective evaluation, variation, objective direction and optional solved criterion. The runner keeps solution references in evaluated slots, so implementations must return immutable solutions and preserve the association between each solution and its cached score. A problem may supply its own operators or callers may substitute operators compatible with the same representation.
 * @param <S> immutable solution representation
 */
public interface OptimizationProblem<S> {

    /**
     * Identifies the problem for diagnostics. The runner rejects null or whitespace-only names.
     * @return nonempty problem name
     */
    String name();

    /**
     * Generates one initial immutable candidate using the run random stream. Domain validity and constraints are the problem's responsibility.
     * @param random caller-owned random source
     * @return nonnull immutable candidate
     */
    S randomSolution(Random random);

    /**
     * Computes the untransformed objective of a candidate. The generic runner counts its own invocations and rejects nonfinite returned scores; hidden evaluations inside domain operators are outside that ledger.
     * @param solution candidate in the problem representation
     * @return finite raw score in the declared direction
     */
    double evaluate(S solution);

    /**
     * Produces an immutable offspring without changing either parent's stored value or cached score association.
     * @param first first parent
     * @param second second parent
     * @param random run random source
     * @return nonnull immutable offspring, possibly an existing parent
     */
    S crossover(S first, S second, Random random);

    /**
     * Applies domain-specific mutation. The mutation rate's per-locus or per-solution interpretation belongs to the implementation, and the input must remain unchanged.
     * @param solution candidate to mutate
     * @param mutationRate configured finite probability in [0, 1]
     * @param random run random source
     * @return nonnull immutable result, possibly the original reference
     */
    S mutate(S solution, double mutationRate, Random random);

    /**
     * Declares the direction used for strict comparisons of raw scores. Override for maximization instead of negating the objective.
     * @return minimization unless overridden
     */
    default ObjectiveDirection objectiveDirection() {
        return ObjectiveDirection.MINIMIZE;
    }

    /**
     * Tests whether a best-ever raw score satisfies the domain's stopping criterion. The default never reports solved; a true result is only as strong as the problem's criterion, not a general proof of global optimality.
     * @param fitness finite untransformed raw objective
     * @return true if accepted as solved
     */
    default boolean isSolved(double fitness) {
        return false;
    }
}
