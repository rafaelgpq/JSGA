package com.rafaelgpq.jsga.optimization.replacement;

import com.rafaelgpq.jsga.optimization.EvaluatedSolution;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.List;
import java.util.Random;

/**
 * Separates survivor selection from mating selection. A policy first specifies how many offspring slots a complete cycle requires, then chooses the next population from already evaluated parent and child slots. The generic runner owns the objective ledger, best-ever tracking, stopping and observations; it validates that survivors are supplied wrapper identities. Policies must use only the supplied RNG for documented stochastic behavior and must not mutate solution-score associations.
 * @param <S> immutable solution representation
 */
public interface ReplacementPolicy<S> {
    /**
     * Plans the exact child count for one complete cycle. The generic runner requires a positive count and checks its evaluation budget before preparing mating.
     * @param populationSize number of current parent slots
     * @return positive number of required offspring slots
     */
    int offspringCount(int populationSize);

    /**
     * Selects a complete, structurally unmodifiable next population from cached evaluated slots. The generic runner requires the returned list to contain exactly N supplied wrapper identities, permits repeated identities and snapshots it; individual policy implementations define order, ties and validation.
     * @param parents evaluated parent slots in population order
     * @param offspring evaluated child slots in creation order
     * @param direction raw objective comparison direction
     * @param random run-owned source for any policy draws
     * @return structurally unmodifiable survivor list of N supplied evaluated slots
     */
    List<EvaluatedSolution<S>> replace(List<EvaluatedSolution<S>> parents,
                                      List<EvaluatedSolution<S>> offspring,
                                      ObjectiveDirection direction, Random random);
}
