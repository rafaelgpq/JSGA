package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;

/**
 * Adapter from packed-binary populations to the shared direction-aware fitness-weight calculation. The packed engine always uses minimization selection fitness, including any diversity adjustment.
 */
final class SelectionWeights {

    /**
     * Prevents instantiation of this stateless adapter.
     */
    private SelectionWeights() {}

    /**
     * Collects finite selection fitness in slot order and delegates to the shared minimization scaling and normalization. Raw objective fitness is not substituted; no objective calls are made.
     * @param population nonempty population containing nonnull individuals with finite cached selection fitness
     * @return fresh normalized probability array in source order
     * @throws IllegalArgumentException if the population is null or empty or contains a null member or nonfinite selection fitness
     */
    static double[] forMinimization(Population population) {
        if (population == null) {
            throw new IllegalArgumentException("Source population must not be null.");
        }
        if (population.size() == 0) {
            throw new IllegalArgumentException("Source population must not be empty.");
        }
        double[] fitness = new double[population.size()];
        for (int i = 0; i < fitness.length; i++) {
            Individual individual = population.get(i);
            if (individual == null || !Double.isFinite(individual.getFitness())) {
                throw new IllegalArgumentException("Selection requires finite fitness values.");
            }
            fitness[i] = individual.getFitness();
        }
        return FitnessWeights.forObjective(fitness, ObjectiveDirection.MINIMIZE);
    }
}
