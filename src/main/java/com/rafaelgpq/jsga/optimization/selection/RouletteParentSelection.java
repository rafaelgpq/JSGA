package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.selection.FitnessWeights;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Roulette sampling with replacement using the shared direction-aware fitness weights.
 *
 * <p>This policy uses FitnessWeights' scaled, range-mapped probabilities, rather than raw scores
 * as probabilities. Preparation snapshots scores and weights in list order without randomness;
 * each successful sample consumes exactly one nextDouble, including singleton populations.
 * Subtract weights in order and select the first negative remainder; if rounding leaves no
 * negative remainder, select the last index. Prepared samplers own independent long budgets and
 * are thread-confined. The policy itself has no mutable state and retains no RNG or caller list.
 */
public final class RouletteParentSelection implements ParentSelection {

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
