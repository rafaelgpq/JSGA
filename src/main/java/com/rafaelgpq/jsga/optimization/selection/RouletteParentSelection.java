package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.selection.FitnessWeights;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Generic roulette parent selection with replacement using shared direction-aware normalized objective weights. Prepared samplers own their snapshots and independent long budgets, retain no caller list or RNG, and are thread-confined. Preparation consumes no randomness; each successful pick consumes one nextDouble, including singleton populations.
 */
public final class RouletteParentSelection implements ParentSelection {

    /**
     * Copies the objective scores and builds normalized probabilities in original index order. A pick draws a uniform pointer and subtracts weights until the remainder is strictly negative, with the last index as rounding fallback. The sampler enforces its budget before drawing and does not evaluate the objective.
     * @param fitness nonempty finite objective scores in population order
     * @param direction objective improvement direction
     * @param parentCount nonnegative long pick budget
     * @return independent thread-confined index sampler
     * @throws NullPointerException if the list, direction or an element is null
     * @throws IllegalArgumentException if the count is negative, list empty or a score nonfinite
     */
    @Override
    public ParentSampler prepare(List<Double> fitness, ObjectiveDirection direction, long parentCount) {
        Objects.requireNonNull(fitness, "Fitness values must not be null.");
        Objects.requireNonNull(direction, "Objective direction must not be null.");
        if (parentCount < 0) {
            throw new IllegalArgumentException("Parent count must not be negative.");
        }
        double[] scores = new double[fitness.size()];
        int index = 0;
        for (Double value : fitness) {
            scores[index++] = Objects.requireNonNull(value, "Fitness value must not be null.");
        }
        double[] weights = FitnessWeights.forObjective(scores, direction);
        return new ParentSampler() {
            private long remaining = parentCount;

            @Override
            public int select(Random random) {
                Objects.requireNonNull(random, "Random must not be null.");
                if (remaining == 0) {
                    throw new IllegalStateException("Parent sampler is exhausted.");
                }
                double pointer = random.nextDouble();
                int selected = weights.length - 1;
                for (int source = 0; source < weights.length; source++) {
                    pointer -= weights[source];
                    if (pointer < 0.0) {
                        selected = source;
                        break;
                    }
                }
                remaining--;
                return selected;
            }
        };
    }
}
