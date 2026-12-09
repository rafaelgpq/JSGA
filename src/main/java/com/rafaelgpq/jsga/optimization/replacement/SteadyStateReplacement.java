package com.rafaelgpq.jsga.optimization.replacement;

import com.rafaelgpq.jsga.optimization.EvaluatedSolution;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Stateless one-child replacement policy. Identifies the first worst parent by strict directional comparisons; replaces that slot only if the child's raw score strictly improves it. Ties, including signed zeros, reject the child. Rejection does not undo its evaluation or completed cycle in the runner. Parent order and other wrapper identities are preserved. No objective calls or RNG draws occur in this policy.
 * @param <S> immutable solution representation
 */
public final class SteadyStateReplacement<S> implements ReplacementPolicy<S> {
    /**
     * Plans exactly one child, independent of population size once valid.
     * @param populationSize number of parent slots, at least two
     * @return one
     * @throws IllegalArgumentException if populationSize is below two
     */
    @Override
    public int offspringCount(int populationSize) {
        requirePopulationSize(populationSize);
        return 1;
    }

    /**
     * Copies the input list structures, finds the first worst slot and accepts only a strictly better child. Accepted child takes the victim's original position; rejected child leaves all parent slots intact.
     * @param parents nonnull evaluated population in slot order
     * @param offspring nonnull list containing exactly one evaluated child
     * @param direction nonnull objective direction
     * @param random nonnull run random source, unused
     * @return unmodifiable survivor list preserving evaluated wrapper identities
     * @throws NullPointerException if an argument or slot is null
     * @throws IllegalArgumentException if parent size is below two or child count is not one
     */
    @Override
    public List<EvaluatedSolution<S>> replace(List<EvaluatedSolution<S>> parents,
                                             List<EvaluatedSolution<S>> offspring,
                                             ObjectiveDirection direction, Random random) {
        Objects.requireNonNull(parents, "Parent population must not be null.");
        Objects.requireNonNull(offspring, "Offspring population must not be null.");
        Objects.requireNonNull(direction, "Objective direction must not be null.");
        Objects.requireNonNull(random, "Run random must not be null.");
        List<EvaluatedSolution<S>> parentSnapshot = List.copyOf(parents);
        List<EvaluatedSolution<S>> childSnapshot = List.copyOf(offspring);
        requirePopulationSize(parentSnapshot.size());
        if (childSnapshot.size() != 1) {
            throw new IllegalArgumentException("Steady-state replacement requires exactly one offspring slot.");
        }
        int worst = 0;
        for (int i = 1; i < parentSnapshot.size(); i++) {
            if (direction.isBetter(parentSnapshot.get(worst).fitness(), parentSnapshot.get(i).fitness())) {
                worst = i;
            }
        }
        EvaluatedSolution<S> child = childSnapshot.get(0);
        if (!direction.isBetter(child.fitness(), parentSnapshot.get(worst).fitness())) {
            return parentSnapshot;
        }
        List<EvaluatedSolution<S>> result = new ArrayList<>(parentSnapshot);
        result.set(worst, child);
        return List.copyOf(result);
    }

    /**
     * Rejects invalid small populations before survivor selection.
     * @param populationSize number of parent slots
     * @throws IllegalArgumentException if populationSize is below two
     */
    private static void requirePopulationSize(int populationSize) {
        if (populationSize < 2) {
            throw new IllegalArgumentException("Population size must be at least two.");
        }
    }
}
