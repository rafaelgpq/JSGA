package com.rafaelgpq.jsga.track;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.PopulationFactory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression tests for bounded minimization archives. Covers duplicate suppression, ranking, strict admission capacity, recorded metadata, structural immutability of the returned list and input rejection.
 */
class BestSetManagerTest {

    /**
     * Offers scores 5, -3 and 1 to a two-slot unique archive, also offering a duplicate of the first genome. Requires the retained scores in exact ascending order [-3, 1], discovery generation 2 for the best entry and rejection of clear on the returned list.
     */
    @Test
    void retainsBestUniqueGenotypesInAscendingFitnessOrder() {
        BestSetManager manager = new BestSetManager(2, false);
        Individual first = individual(1, 5.0);
        Individual second = individual(2, -3.0);
        Individual third = individual(3, 1.0);

        manager.trySave(first, 0, 2);
        manager.trySave(individual(1, 5.0), 1, 4);
        manager.trySave(second, 2, 6);
        manager.trySave(third, 3, 8);

        assertThat(manager.getBestSet()).hasSize(2);
        assertThat(manager.getBestSet()).extracting(entry -> entry.individual.getFitness())
                .containsExactly(-3.0, 1.0);
        assertThat(manager.getBestSet().get(0).generation).isEqualTo(2);
        assertThatThrownBy(() -> manager.getBestSet().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * With duplicates enabled, requires two entries with identical genomes to be retained. Separately checks rejection of zero capacity, null candidate, NaN fitness and negative generation.
     */
    @Test
    void supportsDuplicatesOnlyWhenRequestedAndValidatesInputs() {
        BestSetManager duplicates = new BestSetManager(2, true);
        duplicates.trySave(individual(1, 1.0), 0, 0);
        duplicates.trySave(individual(1, 1.0), 1, 1);
        assertThat(duplicates.getBestSet()).hasSize(2);

        assertThatThrownBy(() -> new BestSetManager(0, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> duplicates.trySave(null, 0, 0))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> duplicates.trySave(individual(2, Double.NaN), 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> duplicates.trySave(individual(2, 0.0), -1, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Creates a clean eight-bit fixture individual with the prescribed single storage byte and cached score.
     * @param gene integer cast to the packed byte
     * @param fitness cached test fitness
     * @return initialized individual
     */
    private static Individual individual(int gene, double fitness) {
        Individual individual = PopulationFactory.create(1, 8).get(0);
        individual.setGene(new byte[]{(byte) gene});
        individual.setFitness(fitness);
        individual.setNeedsEvaluation(false);
        return individual;
    }
}
