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
 *
 * The test uses a ScriptedRandomGenerator to verify exact RNG consumption and prove
 * that changing global RandomUtils state does not affect the selector's behavior.
 */
class StochasticUniversalSamplingSelectorRngConsumptionTest {

    @BeforeEach
    void resetGlobalRandom() {
        RandomUtils.initialize(54321L);
    }

    @Test
    void susSelectorConsumesOneInitialDrawFromSuppliedGenerator() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(10, 8);

        // SUS requires one initial nextDouble call for the offset
        // The rest is deterministic based on cumulative fitness
        double[] draws = {0.5};  // One draw for the offset
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(draws);

        new StochasticUniversalSamplingSelector().select(parents, children, scripted);

        // Verify exactly one draw was consumed (the initial offset)
        scripted.assertDoubleConsumption(1);
    }

    @Test
    void susProducesConsistentSelectionWithScriptedRng() {
        Population parents = createTestPopulation();
        Population children1 = PopulationFactory.create(10, 8);
        Population children2 = PopulationFactory.create(10, 8);

        // Use the same scripted sequence for both runs
        double[] draws = {0.25};  // Same offset
        ScriptedRandomGenerator scripted1 = new ScriptedRandomGenerator(draws);
        ScriptedRandomGenerator scripted2 = new ScriptedRandomGenerator(draws);

        new StochasticUniversalSamplingSelector().select(parents, children1, scripted1);
        new StochasticUniversalSamplingSelector().select(parents, children2, scripted2);

        // With identical scripts, selection results must be identical
        for (int i = 0; i < 10; i++) {
            byte[] genes1 = children1.get(i).getGene();
            byte[] genes2 = children2.get(i).getGene();
            assertThat(genes1).isEqualTo(genes2)
                    .withFailMessage("Child %d differs with same RNG sequence", i);
        }
    }

    @Test
    void susIgnoresGlobalRandomUtilsState() {
        Population parents = createTestPopulation();

        // Prepare two runs with same script
        double[] draws = {0.75};

        // Run 1: with specific global seed and scripted RNG
        RandomUtils.initialize(111L);
        Population children1 = PopulationFactory.create(10, 8);
        ScriptedRandomGenerator scripted1 = new ScriptedRandomGenerator(draws);
        new StochasticUniversalSamplingSelector().select(parents, children1, scripted1);

        // Run 2: different global seed, same scripted RNG
        RandomUtils.initialize(999L);
        Population children2 = PopulationFactory.create(10, 8);
        ScriptedRandomGenerator scripted2 = new ScriptedRandomGenerator(draws);
        new StochasticUniversalSamplingSelector().select(parents, children2, scripted2);

        // Results must be identical despite different global seeds
        for (int i = 0; i < 10; i++) {
            assertThat(children1.get(i).getGene())
                    .isEqualTo(children2.get(i).getGene())
                    .withFailMessage("Different global seed affected selection despite scripted RNG");
        }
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

    /**
     * Hand-calculated SUS selection test (degenerate case).
     *
     * Population: two parents
     *   [0] gene=1, fitness=-10.0 (much better)
     *   [1] gene=2, fitness=-2.0 (much worse)
     *
     * With minimization weights, parent 0 occupies approximately [0, 1.0) and
     * parent 1 occupies only the epsilon sliver near 1.0.
     *
     * Selection points with offset 0.25 and step 0.1 (for 10 targets):
     *   All selection pointers fall within parent 0's range,
     *   so all 10 children are selected from parent 0.
     *
     * Offset: 0.25
     * Expected: {1, 1, 1, 1, 1, 1, 1, 1, 1, 1}
     */
    @Test
    void susSelectorDegeneratePopulationSelectsAllFromBetterParent() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(10, 1);

        double[] draws = {0.25};  // Initial offset
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(draws);

        new StochasticUniversalSamplingSelector().select(parents, children, scripted);

        // Verify all children are from parent 0 (the much better one)
        assertThat(children.getAll())
                .extracting(individual -> individual.getGene()[0])
                .containsExactly(
                        (byte) 1, (byte) 1, (byte) 1, (byte) 1, (byte) 1,
                        (byte) 1, (byte) 1, (byte) 1, (byte) 1, (byte) 1);

        // Verify exactly one draw was consumed (the initial offset)
        scripted.assertDoubleConsumption(1);
        scripted.assertIntConsumption(0);
    }

    /**
     * Hand-calculated SUS selection test (non-degenerate case).
     *
     * Population: three parents with distinct fitness values
     *   [0] gene=1, fitness=-100.0 (best)
     *   [1] gene=2, fitness=-50.0 (middle)
     *   [2] gene=3, fitness=-10.0 (worst)
     *
     * SelectionWeights.forMinimization() calculation:
     *   1. Scale = max(|-100|, |-50|, |-10|) = 100
     *   2. Scaled fitness: [-1.0, -0.5, -0.1]
     *   3. Range = max - min = -0.1 - (-1.0) = 0.9
     *   4. Raw weights (before normalization):
     *      w0 = (max - sf0) / range = (-0.1 - (-1.0)) / 0.9 = 0.9 / 0.9 = 1.0 + ε
     *      w1 = (max - sf1) / range = (-0.1 - (-0.5)) / 0.9 = 0.4 / 0.9 = 0.444... + ε
     *      w2 = (max - sf2) / range = (-0.1 - (-0.1)) / 0.9 = 0.0 / 0.9 = 0.0 + ε (ε = 1e-12, negligible)
     *   5. Normalized weights:
     *      weight0 ≈ 0.6923 (69.23%)
     *      weight1 ≈ 0.3077 (30.77%)
     *      weight2 ≈ 0.0000 (0.00%)
     *   6. Cumulative selection ranges:
     *      parent 0 occupies approximately [0, 0.6923)
     *      parent 1 occupies approximately [0.6923, 1.0), subject to the epsilon contribution
     *      parent 2 occupies only the negligible minimum-weight interval near 1.0
     *
     * SUS with step = 1.0 / 10 = 0.1 and offset = 0.05:
     *   Selection pointers: 0.05, 0.15, 0.25, 0.35, 0.45, 0.55, 0.65, 0.75, 0.85, 0.95
     *   Parent selections (which cumulative range does each pointer fall into):
     *     0.05 < 0.6923 => parent 0 (gene 1)
     *     0.15 < 0.6923 => parent 0 (gene 1)
     *     0.25 < 0.6923 => parent 0 (gene 1)
     *     0.35 < 0.6923 => parent 0 (gene 1)
     *     0.45 < 0.6923 => parent 0 (gene 1)
     *     0.55 < 0.6923 => parent 0 (gene 1)
     *     0.65 < 0.6923 => parent 0 (gene 1)
     *     0.75 >= 0.6923 => parent 1 (gene 2)
     *     0.85 >= 0.6923 => parent 1 (gene 2)
     *     0.95 >= 0.6923 => parent 1 (gene 2)
     *
     * Expected sequence: {1, 1, 1, 1, 1, 1, 1, 2, 2, 2}
     *
     * Note: Parent 2 receives NO selections because its weight is essentially 0.
     * For minimization, fitness -10 is worse than -50, not marginally better: -100 is best,
     * -50 is intermediate, and -10 is worst.
     */
    @Test
    void susSelectorNonDegeneratePopulationProducesHandCalculatedSequence() {
        Population parents = PopulationFactory.create(3, 1);
        parents.get(0).setGene(new byte[]{1});
        parents.get(0).setFitness(-100.0);
        parents.get(0).setNeedsEvaluation(false);
        parents.get(1).setGene(new byte[]{2});
        parents.get(1).setFitness(-50.0);
        parents.get(1).setNeedsEvaluation(false);
        parents.get(2).setGene(new byte[]{3});
        parents.get(2).setFitness(-10.0);
        parents.get(2).setNeedsEvaluation(false);

        Population children = PopulationFactory.create(10, 1);

        double[] draws = {0.05};  // Initial offset for step=0.1
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(draws);

        new StochasticUniversalSamplingSelector().select(parents, children, scripted);

        // Verify exact hand-calculated sequence based on actual SelectionWeights
        assertThat(children.getAll())
                .extracting(individual -> individual.getGene()[0])
                .containsExactly(
                        (byte) 1, (byte) 1, (byte) 1, (byte) 1, (byte) 1,
                        (byte) 1, (byte) 1, (byte) 2, (byte) 2, (byte) 2);

        // Verify exactly one draw was consumed
        scripted.assertDoubleConsumption(1);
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
}
