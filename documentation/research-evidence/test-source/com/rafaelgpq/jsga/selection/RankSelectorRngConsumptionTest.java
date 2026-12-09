package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Individual;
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
 * not from global RandomUtils. This is a regression test for a bug where
 * RankSelector was using RandomUtils.nextDouble() instead of the injected parameter.
 *
 * The test uses a ScriptedRandomGenerator to verify exact RNG consumption and prove
 * that changing global RandomUtils state does not affect the selector's behavior.
 */
class RankSelectorRngConsumptionTest {

    @BeforeEach
    void resetGlobalRandom() {
        RandomUtils.initialize(12345L);
    }

    @Test
    void rankSelectorConsumesExactNumberOfDrawsFromSuppliedGenerator() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(100, 8);

        // RankSelector needs one nextDouble per child to select from parents
        // For 100 children, expect exactly 100 nextDouble calls
        double[] draws = generateSequence(100, 0.5); // 100 draws at 0.5 each
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(draws);

        new RankSelector().select(parents, children, scripted);

        // Verify exactly 100 draws were consumed (one per child)
        scripted.assertDoubleConsumption(100);
    }

    @Test
    void rankSelectorProducesConsistentSelectionWithScriptedRng() {
        Population parents = createTestPopulation();
        Population children1 = PopulationFactory.create(10, 8);
        Population children2 = PopulationFactory.create(10, 8);

        // Use the same scripted sequence for both runs
        double[] draws = {0.1, 0.9, 0.5, 0.2, 0.8, 0.3, 0.7, 0.4, 0.6, 0.99};
        ScriptedRandomGenerator scripted1 = new ScriptedRandomGenerator(draws);
        ScriptedRandomGenerator scripted2 = new ScriptedRandomGenerator(draws);

        new RankSelector().select(parents, children1, scripted1);
        new RankSelector().select(parents, children2, scripted2);

        // With identical scripts, selection results must be identical
        for (int i = 0; i < 10; i++) {
            byte[] genes1 = children1.get(i).getGene();
            byte[] genes2 = children2.get(i).getGene();
            assertThat(genes1).isEqualTo(genes2)
                    .withFailMessage("Child %d differs with same RNG sequence", i);
        }
    }

    @Test
    void rankSelectorIgnoresGlobalRandomUtilsState() {
        Population parents = createTestPopulation();

        // Prepare two runs with same script
        double[] draws = generateSequence(5, 0.5);

        // Run 1: with specific global seed and scripted RNG
        RandomUtils.initialize(111L);
        Population children1 = PopulationFactory.create(5, 8);
        ScriptedRandomGenerator scripted1 = new ScriptedRandomGenerator(draws);
        new RankSelector().select(parents, children1, scripted1);

        // Run 2: different global seed, same scripted RNG
        RandomUtils.initialize(999L);
        Population children2 = PopulationFactory.create(5, 8);
        ScriptedRandomGenerator scripted2 = new ScriptedRandomGenerator(draws);
        new RankSelector().select(parents, children2, scripted2);

        // Results must be identical despite different global seeds
        for (int i = 0; i < 5; i++) {
            assertThat(children1.get(i).getGene())
                    .isEqualTo(children2.get(i).getGene())
                    .withFailMessage("Different global seed affected selection despite scripted RNG");
        }
    }

    @Test
    void rankSelectorRejectsNullRandomGenerator() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(10, 8);

        assertThatThrownBy(() -> new RankSelector().select(parents, children, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Random generator");
    }

    @Test
    void scriptedRandomGeneratorThrowsOnExhaustion() {
        double[] draws = {0.5, 0.7};
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(draws);

        scripted.nextDouble();
        scripted.nextDouble();

        assertThatThrownBy(scripted::nextDouble)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("exhausted");
    }

    /**
     * Hand-calculated Rank selection test.
     *
     * Population: two parents
     *   [0] gene=1, fitness=-10.0 (better, rank=2)
     *   [1] gene=2, fitness=-2.0 (worse, rank=1)
     *
     * Selection weights: parent 0 has weight 2 (probability 2/3), parent 1 has weight 1
     * (probability 1/3). The cumulative boundary between them is 2/3.
     *
     * For each draw D, select parent:
     *   D < 2/3 => parent 0 (gene 1)
     *   D >= 2/3 => parent 1 (gene 2)
     *
     * Draws: {0.10, 0.90, 0.50, 0.20, 0.80, 0.30, 0.70, 0.40, 0.60, 0.99}
     * Expected: {1, 2, 1, 1, 2, 1, 2, 1, 1, 2}
     */
    @Test
    void rankSelectorProducesHandCalculatedExactSequence() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(10, 1);

        double[] draws = {0.10, 0.90, 0.50, 0.20, 0.80, 0.30, 0.70, 0.40, 0.60, 0.99};
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(draws);

        new RankSelector().select(parents, children, scripted);

        // Verify exact expected gene sequence
        assertThat(children.getAll())
                .extracting(individual -> individual.getGene()[0])
                .containsExactly(
                        (byte) 1, (byte) 2, (byte) 1, (byte) 1, (byte) 2,
                        (byte) 1, (byte) 2, (byte) 1, (byte) 1, (byte) 2);

        // Verify exact draw count
        scripted.assertDoubleConsumption(10);
        scripted.assertIntConsumption(0);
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

    private static double[] generateSequence(int count, double value) {
        double[] result = new double[count];
        for (int i = 0; i < count; i++) {
            result[i] = value;
        }
        return result;
    }
}
