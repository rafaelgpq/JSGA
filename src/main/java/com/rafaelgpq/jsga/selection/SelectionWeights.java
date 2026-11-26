package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;

final class SelectionWeights {

    private SelectionWeights() {}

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
