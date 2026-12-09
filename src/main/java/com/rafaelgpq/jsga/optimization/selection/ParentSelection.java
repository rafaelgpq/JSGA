package com.rafaelgpq.jsga.optimization.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.List;

/**
 * Generic optimizer strategy for preparing parent sampling independently of the evolving solution objects. Preparation snapshots finite objective scores and creates a fresh pick budget without consuming or retaining randomness. Objective direction controls ranking; individual policies determine whether and how to weight scores, how to handle ties and whether picks may repeat.
 */
@FunctionalInterface
public interface ParentSelection {

    /**
     * Prepares an independent, thread-confined sampler for one selection round. Zero requested parents creates an exhausted sampler; the score list must still be nonempty and finite. Preparation makes no random draws.
     * @param fitness finite objective scores in original population-index order
     * @param direction minimization or maximization ordering
     * @param parentCount maximum number of successful picks, nonnegative
     * @return fresh sampler with an independent budget
     * @throws NullPointerException if fitness, direction or a score is null
     * @throws IllegalArgumentException if the score list is empty, a score is nonfinite, or parentCount is negative
     */
    ParentSampler prepare(List<Double> fitness, ObjectiveDirection direction, long parentCount);
}
