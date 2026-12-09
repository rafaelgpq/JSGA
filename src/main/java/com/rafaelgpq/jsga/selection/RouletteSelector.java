package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Population;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Packed-binary roulette wheel selection using positive, direction-scaled minimization probabilities. Each target slot is sampled independently with replacement; score magnitude influences selection after linear scaling.
 */
public class RouletteSelector implements Selection {
    /**
     * Builds probabilities from cached selection fitness via {@link FitnessWeights}. Draws one uniform pointer per target slot, subtracting weights in original source order until the remainder is strictly negative. A pointer on a boundary proceeds to the next interval, and the final source index is the rounding fallback. Clones the selected candidate; no objective calls or source reordering occur.
     * @param from distinct source population with finite cached selection fitness
     * @param to preallocated target whose slots are overwritten
     * @param random nonnull caller-owned random generator
     * @throws NullPointerException if a required argument is null
     * @throws IllegalArgumentException if populations alias or a nonempty target has an empty or invalid source
     */
    @Override
    public void select(Population from, Population to, RandomGenerator random) {

        Objects.requireNonNull(random, "Random generator must not be null.");

        if (SelectionSupport.isEmptyTarget(from, to)) return;
        double[] weights = SelectionWeights.forMinimization(from);
        for (int i = 0; i < to.size(); i++) {
            double pointer = random.nextDouble();
            int selectedIndex = weights.length - 1;
            for (int sourceIndex = 0; sourceIndex < weights.length; sourceIndex++) {
                pointer -= weights[sourceIndex];
                if (pointer < 0.0) {
                    selectedIndex = sourceIndex;
                    break;
                }
            }
            SelectionSupport.copySelected(from.get(selectedIndex), to, i);
        }
    }
}
