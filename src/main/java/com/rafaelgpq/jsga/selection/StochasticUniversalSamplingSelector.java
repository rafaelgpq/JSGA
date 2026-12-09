package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Population;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Packed-binary stochastic universal sampling (SUS) using normalized minimization probabilities. A single random offset determines an entire set of equally spaced wheel positions, unlike independent roulette draws.
 */
public class StochasticUniversalSamplingSelector implements Selection {

    /**
     * For a nonempty target of size M, draws one uniform offset divided by M, then visits M positions separated by 1/M in increasing order. Advances through cumulative weights in source order; exact boundaries advance to the next interval, with the final index as rounding fallback. Clones every selected candidate. A zero-size target consumes no draws; no objective evaluations occur.
     * @param from distinct source population with finite cached selection fitness
     * @param to preallocated target whose slots are overwritten
     * @param random nonnull caller-owned random generator
     * @throws NullPointerException if a required argument is null
     * @throws IllegalArgumentException if populations alias or a nonempty target has an empty or invalid source
     */
    @Override
    public void select(Population from, Population to, RandomGenerator random) {
        Objects.requireNonNull(
                random,
                "Random generator must not be null.");

        if (SelectionSupport.isEmptyTarget(from, to)) return;
        double[] probabilities = SelectionWeights.forMinimization(from);
        double pointer = random.nextDouble() / to.size();
        double step = 1.0 / to.size();
        double cumulative = probabilities[0];
        int sourceIndex = 0;

        for (int targetIndex = 0; targetIndex < to.size(); targetIndex++) {
            double selectionPoint = pointer + targetIndex * step;
            while (selectionPoint >= cumulative && sourceIndex < probabilities.length - 1) {
                cumulative += probabilities[++sourceIndex];
            }
            SelectionSupport.copySelected(from.get(sourceIndex), to, targetIndex);
        }
    }
}
