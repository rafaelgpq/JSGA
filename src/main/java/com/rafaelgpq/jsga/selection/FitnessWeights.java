package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.Objects;

/**
 * Shared conversion of finite objective scores into strictly positive normalized sampling weights. Scaling by the largest absolute score avoids overflow in the range of extreme finite input values. The method is direction-aware and does not rank scores or exponentiate them.
 */
public final class FitnessWeights {

    /**
     * Positive floor added to nonconstant raw weights, preventing the worst finite score from receiving exactly zero probability.
     */
    private static final double MINIMUM_WEIGHT = 1.0e-12;

    /**
     * Prevents instantiation of this stateless utility.
     */
    private FitnessWeights() {}

    /**
     * Scales each score by the largest absolute input magnitude (all zeros map to zero). For minimization, raw weight is {@code (max - s) / range + 1e-12}; for maximization it is {@code (s - min) / range + 1e-12}. A zero scaled range yields uniform weights. Divides each raw weight by their sequential sum. Finite precision can collapse distinct scaled values, so exact strict ranking is not guaranteed. Does not mutate or retain the input.
     * @param fitness nonempty array of finite objective scores in source order
     * @param direction objective improvement direction
     * @return fresh array of positive normalized probabilities in the same order
     * @throws NullPointerException if either argument is null
     * @throws IllegalArgumentException if the array is empty or contains NaN or infinity
     */
    public static double[] forObjective(double[] fitness, ObjectiveDirection direction) {
        Objects.requireNonNull(fitness, "Fitness values must not be null.");
        Objects.requireNonNull(direction, "Objective direction must not be null.");
        if (fitness.length == 0) {
            throw new IllegalArgumentException("Fitness values must not be empty.");
        }
        double scale = 0.0;
        for (double value : fitness) {
            if (!Double.isFinite(value)) {
                throw new IllegalArgumentException("Selection requires finite fitness values.");
            }
            scale = Math.max(scale, Math.abs(value));
        }
        double[] scaledFitness = new double[fitness.length];
        double minimum = Double.POSITIVE_INFINITY;
        double maximum = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < fitness.length; i++) {
            double value = scale == 0.0 ? 0.0 : fitness[i] / scale;
            scaledFitness[i] = value;
            minimum = Math.min(minimum, value);
            maximum = Math.max(maximum, value);
        }
        double[] weights = new double[fitness.length];
        double sum = 0.0;
        double range = maximum - minimum;
        for (int i = 0; i < weights.length; i++) {
            if (range == 0.0) {
                weights[i] = 1.0;
            } else if (direction == ObjectiveDirection.MINIMIZE) {
                weights[i] = (maximum - scaledFitness[i]) / range + MINIMUM_WEIGHT;
            } else {
                weights[i] = (scaledFitness[i] - minimum) / range + MINIMUM_WEIGHT;
            }
            sum += weights[i];
        }
        for (int i = 0; i < weights.length; i++) {
            weights[i] /= sum;
        }
        return weights;
    }
}
