package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Generic linear-rank parent selection with replacement. Assigns ordinal weights N through 1 from best to worst; equal scores (including signed zeros) share their group's mean weight. Unlike packed rank selection, ties receive equal probability. Sampling scans original population indices. Preparation costs O(N log N) time, stores O(N) data and draws no randomness. Each pick uses one nextDouble, even for a singleton. Independent samplers are thread-confined; the policy is stateless.
 */
public final class LinearRankParentSelection implements ParentSelection {
    /**
     * Snapshots finite raw objective scores, ranks in the requested direction and assigns tied groups the average rank weight. Creates a sampler that uses one uniform pointer in the total rank weight per successful pick, subtracting weights in original index order; exact boundaries move to the next interval and the last index is the rounding fallback. The sampler does not retain the caller's list or RNG and rejects exhausted picks before drawing.
     * @param fitness nonempty finite objective scores, in population order
     * @param direction objective improvement direction
     * @param parentCount nonnegative long pick budget, including zero
     * @return independent thread-confined sampler over original population indices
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
        int size = fitness.size();
        if (size == 0) {
            throw new IllegalArgumentException("Fitness values must not be empty.");
        }
        double[] scores = new double[size];
        List<Integer> order = new ArrayList<>(size);
        int index = 0;
        for (Double value : fitness) {
            Objects.requireNonNull(value, "Fitness value must not be null.");
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Fitness values must be finite.");
            }
            scores[index] = value;
            order.add(index++);
        }
        order.sort((first, second) -> {
            double a = scores[first];
            double b = scores[second];
            if (a == b) {
                return 0;
            }
            return direction.isBetter(a, b) ? -1 : 1;
        });
        double[] weights = new double[size];
        for (int start = 0; start < size;) {
            int end = start + 1;
            while (end < size && scores[order.get(end)] == scores[order.get(start)]) {
                end++;
            }
            double firstWeight = size - start;
            double lastWeight = size - end + 1;
            double groupWeight = (firstWeight + lastWeight) / 2.0;
            for (int position = start; position < end; position++) {
                weights[order.get(position)] = groupWeight;
            }
            start = end;
        }
        double totalWeight = (double) size * (size + 1.0) / 2.0;
        return new ParentSampler() {
            private long remaining = parentCount;
            @Override
            public int select(Random random) {
                Objects.requireNonNull(random, "Random must not be null.");
                if (remaining == 0) {
                    throw new IllegalStateException("Parent sampler is exhausted.");
                }
                double pointer = random.nextDouble() * totalWeight;
                int selected = 0;
                while (selected < weights.length - 1 && pointer >= weights[selected]) {
                    pointer -= weights[selected++];
                }
                remaining--;
                return selected;
            }
        };
    }
}
