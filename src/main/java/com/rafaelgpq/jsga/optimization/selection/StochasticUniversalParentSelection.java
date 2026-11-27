package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.selection.FitnessWeights;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Stochastic universal sampling over shared direction-aware fitness weights.
 *
 * <p>A prepared round of M picks uses one uniform phase u on the first successful pick. Its
 * conceptual wheel positions are (j + u) / M, j = 0..M-1, in increasing index order without
 * shuffling. Later picks require a non-null RNG but draw nothing and retain no RNG reference.
 * Consuming a prefix is not equivalent to preparing a smaller round.
 *
 * <p>To preserve the fractional phase at boundaries, compare u against M * cumulativeWeight - j
 * using Math.fma rather than rounding j + u first. Cumulative weights and thresholds use double
 * precision; counts beyond 2^53 also have finite precision on conversion to double. Every valid
 * nonnegative long count is supported without count-sized allocation. A boundary belongs to the
 * next interval; the final index is the rounding fallback. Samplers are thread-confined and own
 * independent snapshots and budgets. Preparation consumes no randomness.
 */
public final class StochasticUniversalParentSelection implements ParentSelection {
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
            private long emitted;
            private boolean started;
            private double phase;
            private int source;
            private double cumulative = weights[0];

            @Override
            public int select(Random random) {
                Objects.requireNonNull(random, "Random must not be null.");
                if (emitted == parentCount) {
                    throw new IllegalStateException("Parent sampler is exhausted.");
                }
                if (!started) {
                    phase = random.nextDouble();
                    started = true;
                }
                while (source < weights.length - 1
                        && phase >= Math.fma(cumulative, (double) parentCount, -(double) emitted)) {
                    cumulative += weights[++source];
                }
                emitted++;
                return source;
            }
        };
    }
}
