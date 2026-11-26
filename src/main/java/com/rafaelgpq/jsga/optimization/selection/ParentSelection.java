package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.List;

/**
 * Prepares parent-index sampling for one selection round.
 *
 * <p>Preparation snapshots the finite objective scores, creates an independent sampling budget,
 * and consumes no randomness. It does not take, create, reseed, or retain a {@link java.util.Random}.
 * The returned indices are zero-based positions in {@code fitness}.
 */
@FunctionalInterface
public interface ParentSelection {

    /**
     * Prepares a sampler for one selection round.
     *
     * @param fitness finite objective scores; list order defines the returned indices
     * @param direction objective direction used to compare scores
     * @param parentCount maximum number of successful picks from the returned sampler (nonnegative)
     * @return a fresh, thread-confined sampler with its own budget
     * @throws NullPointerException if any argument or fitness element is null
     * @throws IllegalArgumentException if the list is empty, a score is not finite, or parentCount is negative
     */
    ParentSampler prepare(List<Double> fitness, ObjectiveDirection direction, long parentCount);
}
