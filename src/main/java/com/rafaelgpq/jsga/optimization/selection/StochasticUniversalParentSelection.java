package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.selection.FitnessWeights;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Generic stochastic universal parent sampling over direction-aware weights. A round of M picks visits wheel positions conceptually (j + u)/M in increasing order, with a single uniform phase u drawn on the first successful pick. A prefix of a round is not equivalent to a shorter round. The implementation compares u against M times cumulative weight minus j using Math.fma; double precision limits apply for large counts, especially beyond 2^53. Preparation is independent of M in space, consumes no randomness and retains no caller list or RNG. Samplers are thread-confined.
 */
public final class StochasticUniversalParentSelection implements ParentSelection {
    /**
     * Copies finite scores and creates a budgeted sampler over their normalized weights. The first successful pick draws the phase; later successful picks advance a cumulative index without further random draws. Exact boundaries advance to the next interval and the final index is the fallback. A zero budget is valid but no pick can succeed. Each pick requires a nonnull RNG, even when no draw is needed.
     * @param fitness nonempty finite objective scores in original population order
     * @param direction objective improvement direction
     * @param parentCount nonnegative long round size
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
