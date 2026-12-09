package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Generic tournament selection over raw finite objective scores. Each pick draws a fixed number of indices with replacement, and strict improvement replaces the current winner; ties preserve the first sampled winner. Unlike packed tournaments, candidate indices may repeat within a tournament. The policy is immutable and each sampler has an independent budget.
 */
public final class TournamentParentSelection implements ParentSelection {
    /**
     * Number of bounded index draws made per successful pick.
     */
    private final int tournamentSize;

    /**
     * Creates a tournament policy. The population-size upper bound is validated when preparing a round.
     * @param tournamentSize positive number of candidate draws per pick
     * @throws IllegalArgumentException if tournament size is less than one
     */
    public TournamentParentSelection(int tournamentSize) {
        if (tournamentSize < 1) {
            throw new IllegalArgumentException("Tournament size must be positive.");
        }
        this.tournamentSize = tournamentSize;
    }

    /**
     * Snapshots finite scores in original order and creates a sampler that draws exactly tournamentSize bounded indices per successful pick, choosing the strictly better objective value in the configured direction. Ties retain the first winning index. Exhausted picks fail before consuming randomness; preparation draws nothing and does not retain the caller's list.
     * @param fitness nonempty finite objective scores
     * @param direction objective improvement direction
     * @param parentCount nonnegative long pick budget
     * @return independent thread-confined index sampler
     * @throws NullPointerException if the list, direction or an element is null
     * @throws IllegalArgumentException if the list is empty, tournament size exceeds its size, the count is negative or a score is nonfinite
     */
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
