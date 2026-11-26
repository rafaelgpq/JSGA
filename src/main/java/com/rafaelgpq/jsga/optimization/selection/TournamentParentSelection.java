package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * With-replacement tournaments over untransformed finite objective scores.
 *
 * <p>Preparation copies the scores in list order, so later changes to the caller's list do not affect
 * prepared samplers. Each successful pick draws {@code tournamentSize} bounded indices with replacement.
 * A later candidate replaces the winner only when it is strictly better, so ties keep the first sampled
 * winner. Each prepared sampler owns an independent budget.
 */
public final class TournamentParentSelection implements ParentSelection {
    private final int tournamentSize;

    /**
     * @param tournamentSize number of candidates drawn per pick (positive)
     * @throws IllegalArgumentException if {@code tournamentSize} is less than 1
     */
    public TournamentParentSelection(int tournamentSize) {
        if (tournamentSize < 1) {
            throw new IllegalArgumentException("Tournament size must be positive.");
        }
        this.tournamentSize = tournamentSize;
    }

    @Override
    public ParentSampler prepare(List<Double> fitness, ObjectiveDirection direction, long parentCount) {
        Objects.requireNonNull(fitness, "Fitness values must not be null.");
        Objects.requireNonNull(direction, "Objective direction must not be null.");
        int size = fitness.size();
        if (size == 0) {
            throw new IllegalArgumentException("Fitness values must not be empty.");
        }
        if (tournamentSize > size) {
            throw new IllegalArgumentException("Tournament size must not exceed population size.");
        }
        if (parentCount < 0) {
            throw new IllegalArgumentException("Parent count must not be negative.");
        }
        double[] scores = new double[size];
        int index = 0;
        for (Double value : fitness) {
            Objects.requireNonNull(value, "Fitness value must not be null.");
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Fitness values must be finite.");
            }
            scores[index++] = value;
        }
        return new ParentSampler() {
            private long remaining = parentCount;

            @Override
            public int select(Random random) {
                Objects.requireNonNull(random, "Random must not be null.");
                if (remaining == 0) {
                    throw new IllegalStateException("Parent sampler is exhausted.");
                }
                int winner = random.nextInt(scores.length);
                for (int i = 1; i < tournamentSize; i++) {
                    int candidate = random.nextInt(scores.length);
                    if (direction.isBetter(scores[candidate], scores[winner])) {
                        winner = candidate;
                    }
                }
                remaining--;
                return winner;
            }
        };
    }
}
