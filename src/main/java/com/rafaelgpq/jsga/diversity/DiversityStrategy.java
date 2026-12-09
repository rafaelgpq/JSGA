package com.rafaelgpq.jsga.diversity;

import com.rafaelgpq.jsga.model.Population;

/**
 * In-place diversity hook for a packed population at a generation boundary. Implementations may replace members, reorder slots or change cached fitness; evaluation and scheduling are the caller's responsibility. This interface does not imply independent persistent islands or a common random-stream contract.
 */
@FunctionalInterface
public interface DiversityStrategy {
    /**
     * Applies the configured diversity policy to the supplied population.
     * @param nextGen population to modify, subject to the implementation's validation
     * @param generation generation index; individual strategies define whether it affects scheduling
     */
    void apply(Population nextGen, int generation);
}
