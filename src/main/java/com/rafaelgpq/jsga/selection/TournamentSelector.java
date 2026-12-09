package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;

import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Packed-binary tournament selection without replacement within each tournament. The configurable fraction determines how many distinct candidates compete for each target slot; winners can repeat across slots. This differs from generic tournament parent selection, which draws with replacement.
 */
public class TournamentSelector implements Selection {
    /**
     * Fraction of source slots sampled in each tournament; the product with source size is rounded upward.
     */
    private final double selectionPressure;

    /**
     * Sets the tournament fraction; one means that every source slot competes. Larger tournaments favor low cached fitness more strongly, but ties are resolved by sampling order.
     * @param selectionPressure finite fraction strictly above zero and at most one
     * @throws IllegalArgumentException if the fraction is outside that range or nonfinite
     */
    public TournamentSelector(double selectionPressure) {
        if (!Double.isFinite(selectionPressure) || selectionPressure <= 0.0 || selectionPressure > 1.0) {
            throw new IllegalArgumentException("Selection pressure must be finite, greater than 0, and at most 1.");
        }
        this.selectionPressure = selectionPressure;
    }

    /**
     * For every target slot, initializes source indices then partially shuffles them to sample K distinct candidates, where K is ceil(fraction times source size), at least one. Consumes exactly K bounded nextInt calls per slot, including a final bound of one when sampling every slot. Chooses the lowest cached fitness, with the first sampled candidate winning equal scores. Clones the winner without changing source order.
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

        if (SelectionSupport.isEmptyTarget(from, to)) {
            return;
        }
        int tournamentSize = Math.max(
                1,
                (int) Math.ceil(selectionPressure * from.size()));

        for (int i = 0; i < to.size(); i++) {
            int[] sampledIndices = new int[from.size()];
            for (int candidate = 0; candidate < sampledIndices.length; candidate++) {
                sampledIndices[candidate] = candidate;
            }
            for (int candidate = 0; candidate < tournamentSize; candidate++) {
                int selected = candidate + random.nextInt(from.size() - candidate);
                int temp = sampledIndices[candidate];
                sampledIndices[candidate] = sampledIndices[selected];
                sampledIndices[selected] = temp;
            }
            Individual winner = from.get(sampledIndices[0]);
            for (int candidate = 1; candidate < tournamentSize; candidate++) {
                Individual challenger = from.get(sampledIndices[candidate]);
                if (challenger.getFitness() < winner.getFitness()) {
                    winner = challenger;
                }
            }
            SelectionSupport.copySelected(winner, to, i);
        }
    }
}
