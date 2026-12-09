package com.rafaelgpq.jsga.core;

import com.rafaelgpq.jsga.model.Population;

/**
 * Lifecycle vocabulary for packed-population evolutionary operations. Implementations define their own state and ownership details; these declarations alone do not enforce evaluation budgets, cloning or restart semantics.
 */
public interface GeneticOperators {

    /**
     * Initializes the supplied population using the implementation's configured strategy.
     * @param population target population
     */
    void initialize(Population population);

    /**
     * Selects members from a source population into a destination population. Copying and sampling details belong to the implementation.
     * @param from source population
     * @param to destination population
     */
    void select(Population from, Population to);

    /**
     * Applies mutation with access to generation progress.
     * @param population population subject to variation
     * @param generation current generation index
     * @param maxGenerations configured generation limit
     */
    void mutate(Population population, int generation, int maxGenerations);

    /**
     * Applies recombination to population members under the implementation's crossover policy.
     * @param population population subject to recombination
     */
    void crossover(Population population);

    /**
     * Transfers elite candidates according to the implementation's replacement policy.
     * @param oldPop prior population
     * @param newPop successor population
     */
    void elitist(Population oldPop, Population newPop);

    /**
     * Updates objective or fitness information according to the implementation's evaluation policy.
     * @param population candidates to evaluate
     */
    void evaluate(Population population);

    /**
     * Restores or reinitializes run state according to the configured restart policy.
     */
    void restart();

    /**
     * Performs dynamic parameter encoding processing on the population.
     * @param population current packed population
     */
    void performDpe(Population population);

    /**
     * Reports the best candidate according to the implementation's scoring convention.
     * @param population population to inspect
     */
    void printBest(Population population);

    /**
     * Indicates whether elite preservation is configured.
     * @return true if enabled
     */
    boolean isElitismEnabled();

    /**
     * Indicates whether full rather than selective evaluation is configured.
     * @return true if all candidates should be evaluated
     */
    boolean isEvaluateAll();

    /**
     * Indicates whether best-solution persistence is requested.
     * @return true if best results should be saved
     */
    boolean shouldSaveBest();

    /**
     * Exposes the configured interval for dynamic parameter encoding.
     * @return DPE frequency as defined by the implementation
     */
    int getDpeFrequency();
}

