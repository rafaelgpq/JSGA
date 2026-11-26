package com.rafaelgpq.jsga.optimization;

import java.util.Random;

/**
 * Defines an immutable solution representation and its problem-specific GA operators.
 * Returned solutions must be immutable because the runner retains elites by reference.
 */
public interface OptimizationProblem<S> {

    String name();

    S randomSolution(Random random);

    double evaluate(S solution);

    S crossover(S first, S second, Random random);

    S mutate(S solution, double mutationRate, Random random);

    /**
     * Returns the direction in which {@link #evaluate} scores improve. The default is
     * {@link ObjectiveDirection#MINIMIZE}. Problems that naturally maximize their score
     * override this method rather than negating the score.
     */
    default ObjectiveDirection objectiveDirection() {
        return ObjectiveDirection.MINIMIZE;
    }

    /**
     * Returns whether {@code fitness}, the untransformed finite score from {@link #evaluate},
     * is accepted as solved.
     */
    default boolean isSolved(double fitness) {
        return false;
    }
}
