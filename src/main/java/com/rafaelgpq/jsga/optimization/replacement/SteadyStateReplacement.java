package com.rafaelgpq.jsga.optimization.replacement;

import com.rafaelgpq.jsga.optimization.EvaluatedSolution;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Plans one child per cycle and replaces the first worst parent only when the
 * child's cached raw score is strictly better. Ties, including signed zeros,
 * reject the child. Accepted children occupy the victim's original position;
 * all other parent slots keep their order and wrapper identity.
 *
 * <p>This stateless policy neither evaluates nor draws from or retains the
 * required run RNG. Inputs are structurally copied, the result is unmodifiable,
 * and solutions/wrappers are retained by reference. Rejection still follows a
 * completed child evaluation when used through solveWithReplacement.
 */
public final class SteadyStateReplacement<S> implements ReplacementPolicy<S> {
    @Override
    public int offspringCount(int populationSize) {
        requirePopulationSize(populationSize);
        return 1;
    }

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

    private static void requirePopulationSize(int populationSize) {
        if (populationSize < 2) {
            throw new IllegalArgumentException("Population size must be at least two.");
        }
    }
}
