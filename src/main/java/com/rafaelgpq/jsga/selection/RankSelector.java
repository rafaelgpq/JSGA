package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/**
 * Packed-binary linear-rank selection. It depends on ordinal fitness order, not score magnitude. Unlike generic linear-rank selection, tied candidates keep their original order and may receive different weights.
 */
public class RankSelector implements Selection {
    /**
     * Stably sorts a separate list by ascending cached fitness using Double.compare semantics (including signed-zero ordering). Assigns rank weights N through 1, draws one uniform pointer per target slot and clones the chosen candidate. Selection is with replacement across slots. A pointer on a rank boundary belongs to the next rank; the final rank is the fallback. No source reordering or objective calls occur.
     * @param from distinct source population with finite cached selection fitness
     * @param to preallocated target whose slots are overwritten
     * @param random nonnull caller-owned random generator
     * @throws NullPointerException if a required argument is null
     * @throws IllegalArgumentException if populations alias or a nonempty target has an empty or invalid source
     */
    @Override
    public void select(Population from, Population to, RandomGenerator random) {

        Objects.requireNonNull(random, "Random generator must not be null.");

        if (SelectionSupport.isEmptyTarget(from, to)) {
            return;
        }
        List<Individual> sorted = new java.util.ArrayList<>(from.getAll());
        sorted.sort(Comparator.comparingDouble(Individual::getFitness));
        int size = sorted.size();
        double totalWeight = (double) size * (size + 1) / 2.0;
        for (int i = 0; i < to.size(); i++) {
            double pointer = random.nextDouble() * totalWeight;
            int rank = 0;
            while (rank < size - 1 && pointer >= size - rank) {
                pointer -= size - rank;
                rank++;
            }
            SelectionSupport.copySelected(sorted.get(rank), to, i);
        }
    }
}
