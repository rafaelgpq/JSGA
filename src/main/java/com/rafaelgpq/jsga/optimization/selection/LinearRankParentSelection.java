package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Linear-rank selection with replacement over finite raw objective scores.
 *
 * <p>Best-to-worst ordinal positions have weights N, N-1, ..., 1. Equal-score groups receive
 * the average of the weights they occupy, so equal scores have equal selection probability;
 * signed zeros are equal. Ranking uses the objective direction without scaling score magnitudes.
 * Samples scan weights in original population-index order, not sorted-rank order.
 *
 * <p>Preparation is O(N log N) and consumes no randomness. Each successful pick draws exactly one
 * nextDouble, including singleton populations, multiplies it by N*(N+1)/2, then advances
 * while the pointer is at or above each original-index weight, subtracting passed weights. The final
 * index is the rounding fallback.
 * Prepared samplers have independent private snapshots and long budgets, are thread-confined,
 * and retain no RNG or caller list. The policy has no mutable state.
 */
public final class LinearRankParentSelection implements ParentSelection {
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
