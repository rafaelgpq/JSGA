package com.rafaelgpq.jsga.optimization.replacement;

import com.rafaelgpq.jsga.optimization.EvaluatedSolution;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.List;
import java.util.Random;

/**
 * Plans an offspring-slot count and selects a complete next population from
 * already evaluated parent and offspring slots. Parent selection for mating is
 * a separate contract. Implementations document their counts, ordering and ties.
 *
 * <p>The caller owns evaluation, RNG state, best-ever tracking, stopping and
 * observations. A policy uses only the supplied run RNG when randomness is
 * part of its documented behavior, never a global or privately owned generator.
 * Callers must not mutate solution-score associations.
 */
public interface ReplacementPolicy<S> {
    /** Returns the exact number of offspring slots required for a population of this size. */
    int offspringCount(int populationSize);

    /**
     * Returns a complete, structurally unmodifiable survivor list using cached
     * raw scores and the supplied direction. Slots may share solution references.
     * Implementations specify input validation; no universal deep copying is promised.
     */
    List<EvaluatedSolution<S>> replace(List<EvaluatedSolution<S>> parents,
                                      List<EvaluatedSolution<S>> offspring,
                                      ObjectiveDirection direction, Random random);
}
