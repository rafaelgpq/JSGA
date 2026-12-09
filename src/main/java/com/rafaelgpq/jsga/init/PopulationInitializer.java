package com.rafaelgpq.jsga.init;

import com.rafaelgpq.jsga.model.Population;

/**
 * Contract for supplying initial genomes to an existing packed-binary population. The supplied implementations replace packed arrays and mark affected members for evaluation.
 */
@FunctionalInterface
public interface PopulationInitializer {
    /**
     * Initializes genome contents in place according to the strategy.
     * @param population allocated destination population
     */
    void initialize(Population population);
}
