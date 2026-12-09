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
 * Deterministic packed SUS tests for one-offset sampling, exact ordered selection and independence from global RNG state.
 */
class StochasticUniversalSamplingSelectorRngConsumptionTest {

    /**
     * Resets global RNG to seed 54321 before each test.
     */
    @BeforeEach
    void resetGlobalRandom() {
        RandomUtils.initialize(54321L);
    }

    /**
     * Supplies one draw of 0.5 for ten destination members and requires exactly one uniform draw.
     */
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

    /**
     * Runs two independent ten-member selections with identical offset script 0.25 and compares every genome.
     */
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

    /**
     * Changes global seeds from 111 to 999, fixes supplied offset at 0.75 and requires identical ten-member genome sequence.
     */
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

    /**
     * At Java Random seed 55555 with scores -100 and -1, requires over 900 of 1000 children to have the better genome; a fixed-seed characterization, not a general probability bound.
     */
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

    /**
     * Requires null generator rejection with generator diagnostic.
     */
    @Test
    void rejectsNullRandomGenerator() {
        Population parents = createTestPopulation();
        Population children = PopulationFactory.create(10, 8);

        assertThatThrownBy(() -> new StochasticUniversalSamplingSelector().select(parents, children, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Random generator");
    }

    /**
     * With scores -10 and -2 and scripted draw 0.25 requires ten copies of byte 1, one double draw and zero integer draws. This fixture does not prove the worse candidate has zero probability.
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
     * With three scores -100,-50,-10 and scripted draw 0.05 requires seven copies of byte 1 followed by three of byte 2, with exactly one uniform and zero integer draws.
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

    /**
     * Constructs clean eight-bit parents with distinguishable bytes 1 and 2 and adjusted scores -10 and -2.
     * @return two-member fixture
     */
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
