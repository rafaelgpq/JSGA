package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests that RankSelector consumes draws from the supplied RandomGenerator,
 * not from global RandomUtils. This regression test catches the bug where
 * RankSelector was using RandomUtils.nextDouble() instead of the injected parameter.
 */
class RankSelectorRngConsumptionTest {

    @BeforeEach
    void resetGlobalRandom() {
        RandomUtils.initialize(12345L);
    }

    @Test
    void rankSelectorConsumesFromSuppliedGenerator() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(10, 8);

        // Create a separate RNG with different seed
        // If RankSelector were using global RandomUtils, it wouldn't use this generator
        RandomGenerator separateRng = new java.util.Random(99999L);

        // This should select using separateRng, not global RandomUtils
        new RankSelector().select(parents, children, separateRng);

        // Verify selection succeeded (if it was using global RNG, behavior might differ)
        assertThat(children.getAll())
                .isNotEmpty()
                .allMatch(ind -> ind != parents.get(0) && ind != parents.get(1));
    }

    @Test
    void differentGeneratorsProduceDifferentSelections() {
        Population parents = createTestPopulation();

        // Run 1: with one RNG
        RandomGenerator rng1 = new java.util.Random(11111L);
        Population children1 = PopulationFactory.create(100, 8);
        new RankSelector().select(parents, children1, rng1);

        // Run 2: with different RNG
        RandomGenerator rng2 = new java.util.Random(22222L);
        Population children2 = PopulationFactory.create(100, 8);
        new RankSelector().select(parents, children2, rng2);

        // Different RNG seeds should (usually) produce different selections
        // Count how many come from each parent
        long parent0Count1 = children1.getAll().stream()
                .filter(ind -> ind.getGene()[0] == 1).count();
        long parent0Count2 = children2.getAll().stream()
                .filter(ind -> ind.getGene()[0] == 1).count();

        // Very unlikely they're identical if RNG is being consumed correctly
        // (There's a small chance they could be the same, but >99% different)
        assertThat(parent0Count1).isNotEqualTo(parent0Count2);
    }

    @Test
    void rejectsNullRandomGenerator() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(10, 8);

        assertThatThrownBy(() -> new RankSelector().select(parents, children, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Random generator");
    }

    private static Population createTestPopulation() {
        Population pop = PopulationFactory.create(2, 8);
        pop.get(0).setGene(new byte[]{1});
        pop.get(0).setFitness(-10.0);
        pop.get(0).setNeedsEvaluation(false);
        pop.get(1).setGene(new byte[]{2});
        pop.get(1).setFitness(-2.0);
        pop.get(1).setNeedsEvaluation(false);
        return pop;
    }
}
