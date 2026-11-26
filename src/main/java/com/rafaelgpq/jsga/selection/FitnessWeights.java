package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import java.util.Objects;

/** Converts finite objective scores to positive normalized selection weights. */
public final class FitnessWeights {

    private static final double MINIMUM_WEIGHT = 1.0e-12;

    private FitnessWeights() {}

    /**
     * Returns selection probabilities in the same order as {@code fitness}.
     *
     * <p>Scores are scaled by their maximum absolute magnitude, then mapped to a raw weight: for
     * {@link ObjectiveDirection#MINIMIZE} the weight is {@code (max - s) / range + 1e-12}, and for
     * {@link ObjectiveDirection#MAXIMIZE} it is {@code (s - min) / range + 1e-12}. If all scaled
     * scores are equal, every raw weight is 1.0. The weights are then divided by their sequential
     * sum. The returned array is always new; the input array is neither changed nor retained.
     *
     * @param fitness finite objective scores
     * @param direction the direction in which a score improves
     * @return a fresh array of normalized probabilities
     * @throws NullPointerException if {@code fitness} or {@code direction} is null
     * @throws IllegalArgumentException if {@code fitness} is empty or contains NaN or infinity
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
