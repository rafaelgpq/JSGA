package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;

import java.util.Objects;

/**
 * Internal validation and cloning support for packed-binary selection. Validates cached selection fitness, not raw objective fitness or the evaluation dirty flag.
 */
final class SelectionSupport {

    /**
     * Prevents instantiation of this stateless utility.
     */
    private SelectionSupport() {
    }

    /**
     * Requires distinct nonnull population objects. If the target has zero slots, returns immediately without inspecting the source contents. Otherwise requires a nonempty source with nonnull individuals and finite cached fitness in every slot. Does not check whether backing lists alias indirectly.
     * @param from source population
     * @param to target population
     * @return true if the distinct target is empty, false if source validation succeeds
     * @throws NullPointerException if either population is null
     * @throws IllegalArgumentException if population references alias or a nonempty target has an empty or invalid source
     */
    static boolean isEmptyTarget(Population from, Population to) {
        Objects.requireNonNull(from, "Source population must not be null.");
        Objects.requireNonNull(to, "Target population must not be null.");
        if (from == to) {
            throw new IllegalArgumentException("Source and target populations must be different instances.");
        }
        if (to.size() == 0) {
            return true;
        }
        if (from.size() == 0) {
            throw new IllegalArgumentException("Source population must not be empty.");
        }
        for (int i = 0; i < from.size(); i++) {
            Individual individual = from.get(i);
            if (individual == null || !Double.isFinite(individual.getFitness())) {
                throw new IllegalArgumentException("Selection requires non-null individuals with finite fitness.");
            }
        }
        return false;
    }

    /**
     * Clones a selected source individual into an existing destination slot. With SimpleIndividual this detaches packed storage while retaining cached fitness and evaluation state.
     * @param individual selected source member
     * @param target destination population
     * @param targetIndex zero-based destination slot
     */
    static void copySelected(Individual individual, Population target, int targetIndex) {
        target.set(targetIndex, individual.clone());
    }
}
