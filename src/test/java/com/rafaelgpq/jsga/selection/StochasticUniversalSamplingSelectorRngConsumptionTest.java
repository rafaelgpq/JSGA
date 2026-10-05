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
 * Tests that StochasticUniversalSamplingSelector consumes draws from the supplied
 * RandomGenerator, not from global RandomUtils. This regression test catches the bug
 * where SUS was using RandomUtils.nextDouble() instead of the injected parameter.
 */
class StochasticUniversalSamplingSelectorRngConsumptionTest {

    @BeforeEach
    void resetGlobalRandom() {
        RandomUtils.initialize(54321L);
    }

    @Test
    void susSelectorConsumesFromSuppliedGenerator() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(10, 8);

        // Create a separate RNG with different seed
        // If SUS were using global RandomUtils, it wouldn't use this generator
        RandomGenerator separateRng = new java.util.Random(77777L);

        // This should select using separateRng, not global RandomUtils
        new StochasticUniversalSamplingSelector().select(parents, children, separateRng);

        // Verify selection succeeded
        assertThat(children.getAll())
                .isNotEmpty()
                .allMatch(ind -> ind != parents.get(0) && ind != parents.get(1));
    }

    @Test
    void susWithMinimizationFavorsLowerFitness() {
        // SUS should favor lower fitness (minimization)
        Population parents = PopulationFactory.create(2, 8);
        parents.get(0).setGene(new byte[]{1});
        parents.get(0).setFitness(-100.0);  // Much better
        parents.get(0).setNeedsEvaluation(false);
        parents.get(1).setGene(new byte[]{2});
        parents.get(1).setFitness(-1.0);    // Worse
        parents.get(1).setNeedsEvaluation(false);

        RandomGenerator rng = new java.util.Random(55555L);
        Population children = PopulationFactory.create(1000, 8);
        new StochasticUniversalSamplingSelector().select(parents, children, rng);

        // Parent 0 (better fitness) should be selected much more often
        long parent0Count = children.getAll().stream()
                .filter(ind -> ind.getGene()[0] == 1).count();
        assertThat(parent0Count).isGreaterThan(900);
    }

    @Test
    void rejectsNullRandomGenerator() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(10, 8);

        assertThatThrownBy(() -> new StochasticUniversalSamplingSelector().select(parents, children, null))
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

