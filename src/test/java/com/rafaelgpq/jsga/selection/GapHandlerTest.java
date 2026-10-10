package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class GapHandlerTest {

    @BeforeEach
    void seedRandomGenerator() {
        RandomUtils.initialize(901L);
    }

    @Test
    void partialGapCombinesSelectedOffspringWithUniqueClonedSurvivors() {
        Population parents = populationWithGenes(5, 0);
        Population selected = populationWithGenes(5, 20);

        int offspringCount = new GapHandler().applyGap(parents, selected, 0.4, (java.util.random.RandomGenerator) RandomUtils.getInstance());

        assertThat(offspringCount).isEqualTo(2);
        assertThat(selected.size()).isEqualTo(5);
        Set<Byte> selectedGenes = new HashSet<>();
        Set<Byte> survivorGenes = new HashSet<>();
        for (int i = 0; i < offspringCount; i++) {
            selectedGenes.add(selected.get(i).getGene()[0]);
            assertThat(selected.get(i)).isNotSameAs(parents.get(i));
        }
        for (int i = offspringCount; i < selected.size(); i++) {
            survivorGenes.add(selected.get(i).getGene()[0]);
            assertThat(selected.get(i)).isNotSameAs(parents.get(i - offspringCount));
        }
        assertThat(selectedGenes).allMatch(gene -> gene >= 20 && gene < 25);
        assertThat(survivorGenes).hasSize(3).allMatch(gene -> gene >= 0 && gene < 5);
    }

    @Test
    void zeroAndFullGapHaveExpectedReplacementCounts() {
        Population parents = populationWithGenes(3, 0);
        Population selected = populationWithGenes(3, 20);
        byte[][] originalParentGenes = parentGenes(parents);

        assertThat(new GapHandler().applyGap(parents, selected, 0.0, (java.util.random.RandomGenerator) RandomUtils.getInstance())).isZero();
        assertThat(selected.getAll()).extracting(individual -> individual.getGene()[0])
                .containsExactlyInAnyOrder(
                        originalParentGenes[0][0], originalParentGenes[1][0], originalParentGenes[2][0]);

        selected = populationWithGenes(3, 20);
        assertThat(new GapHandler().applyGap(parents, selected, 1.0, (java.util.random.RandomGenerator) RandomUtils.getInstance())).isEqualTo(3);
        assertThat(selected.getAll()).extracting(individual -> individual.getGene()[0])
                .containsExactly((byte) 20, (byte) 21, (byte) 22);
    }

    @Test
    void fractionalGapTruncatesLikeGAucsdAndSupportsSingletonPopulations() {
        Population parents = populationWithGenes(3, 0);
        Population selected = populationWithGenes(3, 20);
        assertThat(new GapHandler().applyGap(parents, selected, 0.01, (java.util.random.RandomGenerator) RandomUtils.getInstance())).isZero();
        assertThat(new GapHandler().applyGap(parents, selected, 0.34, (java.util.random.RandomGenerator) RandomUtils.getInstance())).isEqualTo(1);

        Population singletonParent = populationWithGenes(1, 0);
        Population singletonSelected = populationWithGenes(1, 20);
        assertThat(new GapHandler().applyGap(singletonParent, singletonSelected, 0.5, (java.util.random.RandomGenerator) RandomUtils.getInstance())).isZero();
        assertThat(singletonSelected.get(0).getGene()[0]).isEqualTo((byte) 0);
        singletonSelected = populationWithGenes(1, 20);
        assertThat(new GapHandler().applyGap(singletonParent, singletonSelected, 1.0, (java.util.random.RandomGenerator) RandomUtils.getInstance())).isEqualTo(1);
        assertThat(singletonSelected.get(0).getGene()[0]).isEqualTo((byte) 20);
    }

    @Test
    void rejectsInvalidGapInputsAndMalformedLegacySamples() {
        GapHandler handler = new GapHandler();
        Population parents = populationWithGenes(2, 0);
        Population selected = populationWithGenes(2, 10);

        for (double invalidGap : new double[]{Double.NaN, Double.POSITIVE_INFINITY, -0.01, 1.01}) {
            assertThatThrownBy(() -> handler.applyGap(parents, selected, invalidGap, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Gap size");
        }
        assertThatThrownBy(() -> handler.applyGap(null, selected, 0.5, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> handler.applyGap(parents, parents, 0.5, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> handler.applyGap(parents, PopulationFactory.create(1, 8), 0.5, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("equal sizes");
        assertThatThrownBy(() -> handler.applyGap(PopulationFactory.create(0, 8),
                PopulationFactory.create(0, 8), 0.5, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-empty");
        Population mismatchedGenomeLength = PopulationFactory.create(2, 7);
        assertThatThrownBy(() -> handler.applyGap(parents, mismatchedGenomeLength, 0.5, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("genome");
        Population nullMember = populationWithGenes(2, 0);
        nullMember.set(1, null);
        assertThatThrownBy(() -> handler.applyGap(nullMember, populationWithGenes(2, 10), 0.5, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid genome or fitness");
        Population nonFiniteFitness = populationWithGenes(2, 0);
        nonFiniteFitness.get(1).setRawFitness(Double.NaN);
        assertThatThrownBy(() -> handler.applyGap(nonFiniteFitness, populationWithGenes(2, 10), 0.5, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid genome or fitness");
        assertThatThrownBy(() -> handler.applyGap(new int[1], 0.5, 2, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least populationSize");
        assertThatThrownBy(() -> handler.applyGap(new int[2], 0.5, 0, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void legacySampleGapRetainsSelectedPrefixAndFillsTheRemainingSlotsWithSurvivors() {
        int[] sample = {10, 11, 12, 13, 14, 99};

        new GapHandler().applyGap(sample, 0.4, 5, (java.util.random.RandomGenerator) RandomUtils.getInstance());

        assertThat(java.util.Arrays.stream(sample, 0, 2)).allMatch(value -> value >= 10 && value <= 14);
        assertThat(java.util.Arrays.stream(sample, 2, 5)).allMatch(value -> value >= 0 && value < 5);
        assertThat(sample[5]).isEqualTo(99);
    }

    @Test
    void legacySampleGapSupportsZeroAndFullReplacementAndValidatesArguments() {
        GapHandler handler = new GapHandler();
        int[] untouchedTail = {7, 8, 9, 10};
        handler.applyGap(untouchedTail, 0.0, 3, (java.util.random.RandomGenerator) RandomUtils.getInstance());
        assertThat(java.util.Arrays.stream(untouchedTail, 0, 3)).allMatch(value -> value >= 0 && value < 3);
        assertThat(untouchedTail[3]).isEqualTo(10);

        int[] fullReplacement = {7, 8, 9};
        handler.applyGap(fullReplacement, 1.0, 3, (java.util.random.RandomGenerator) RandomUtils.getInstance());
        assertThat(fullReplacement).containsExactlyInAnyOrder(7, 8, 9);

        assertThatThrownBy(() -> handler.applyGap(null, 0.5, 1, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> handler.applyGap(new int[1], -0.1, 1, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Gap size");
        assertThatThrownBy(() -> handler.applyGap(new int[1], 0.5, 0, (java.util.random.RandomGenerator) RandomUtils.getInstance()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("greater than zero");
    }

    @Test
    void legacySampleGapRejectsNullRandomGenerator() {
        GapHandler handler = new GapHandler();
        int[] sample = {1, 2, 3, 4, 5};

        assertThatThrownBy(() -> handler.applyGap(sample, 0.5, 3, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Random generator");
    }

    /**
     * Hand-calculated Population overload test with Fisher-Yates verification.
     *
     * Configuration:
     *   parents: genes {0, 1, 2, 3, 4}
     *   selected: genes {20, 21, 22, 23, 24}
     *   gap: 0.4
     *   population size: 5
     *   replacement count: int(0.4 * 5) = 2
     *
     * GapHandler Processing:
     * ========================
     * 1. First Fisher-Yates shuffle (select which offspring to keep)
     *    Purpose: Determine order of offspring indices [0,1,2,3,4] after shuffling
     *    Method: Fisher-Yates with bounds {5, 4, 3, 2} (one step skipped at end)
     *    Draws: {0, 1, 1, 0}
     *
     *    Detailed trace:
     *      i=4: draw from [0,5) => 0  => swap indices[4] ↔ indices[0]
     *      i=3: draw from [0,4) => 1  => swap indices[3] ↔ indices[1]
     *      i=2: draw from [0,3) => 1  => swap indices[2] ↔ indices[1]
     *      i=1: draw from [0,2) => 0  => swap indices[1] ↔ indices[0]
     *      i=0: (skipped, no draw needed)
     *
     *    Result after shuffling: indices might be [?, ?, ?, ?, ?] depending on swaps
     *    We take first 2: selected.get(indices[0]) and selected.get(indices[1])
     *    For this test, order doesn't matter for verification—we just verify bounds were requested
     *
     * 2. Second Fisher-Yates shuffle (select which survivors to keep)
     *    Purpose: Determine order of survivor indices [0,1,2,3,4] from parents
     *    Method: Fisher-Yates with bounds {5, 4, 3, 2}
     *    Draws: {4, 0, 2, 1}
     *
     *    Detailed trace:
     *      i=4: draw from [0,5) => 4  => swap indices[4] ↔ indices[4] (no-op)
     *      i=3: draw from [0,4) => 0  => swap indices[3] ↔ indices[0]
     *      i=2: draw from [0,3) => 2  => swap indices[2] ↔ indices[2] (no-op)
     *      i=1: draw from [0,2) => 1  => swap indices[1] ↔ indices[1] (no-op)
     *      i=0: (skipped)
     *
     *    Result: We take 3 survivors in shuffled order to fill remainder
     *
     * Key Verification:
     * - Bounds sequence {5,4,3,2,5,4,3,2} confirms Fisher-Yates is used for RNG
     * - No double draws: Fisher-Yates uses only nextInt(bound)
     * - All individuals are clones (not same object references)
     *
     * Note: The exact final population order depends on the shuffle results above,
     * which are determined by the draw sequence. We verify the mechanism (bounds tracking)
     * rather than hard-coding expected gene values.
     */
    @Test
    void populationGapHandlerFisherYatesExactSequence() {
        Population parents = populationWithGenes(5, 0);
        Population selected = populationWithGenes(5, 20);

        // Scripted draws for Fisher-Yates shuffles
        int[] intValues = {0, 1, 1, 0, 4, 0, 2, 1};
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(
                new double[0], intValues);

        int replacementCount = new GapHandler().applyGap(parents, selected, 0.4, scripted);

        assertThat(replacementCount).isEqualTo(2);
        
        // Verify exact bounds sequence: {5,4,3,2} for first shuffle + {5,4,3,2} for second
        assertThat(scripted.getRequestedBounds())
                .as("Fisher-Yates shuffle bounds (offspring then survivors)")
                .containsExactly(5, 4, 3, 2, 5, 4, 3, 2);
        
        // Verify every result individual is a clone (not same reference as input)
        for (Individual ind : selected.getAll()) {
            for (Individual parent : parents.getAll()) {
                assertThat(ind).isNotSameAs(parent);
            }
        }

        // Verify consumption: no double draws, exactly 8 int draws for two shuffles
        scripted.assertDoubleConsumption(0);
        scripted.assertIntConsumption(8);
    }

    /**
     * Hand-calculated array (sample) overload test with Fisher-Yates verification.
     *
     * Configuration:
     *   sample: {10, 11, 12, 13, 14, 99}  (indices 0-4 are population, 5 is tail)
     *   gap: 0.4
     *   populationSize: 5
     *   replacement count: int(0.4 * 5) = 2
     *
     * Processing:
     * ===========
     * 1. First shuffle randomizes offspring selection order (same as population test)
     *    Draws: {0, 1, 1, 0} with bounds {5, 4, 3, 2}
     *
     * 2. Second shuffle randomizes survivor selection order
     *    Draws: {4, 0, 2, 1} with bounds {5, 4, 3, 2}
     *
     * 3. Array transformation:
     *    - Selected offspring are placed at positions [0, 1] (2 slots)
     *    - Selected survivors are placed at positions [2, 3, 4] (3 slots)
     *    - Tail at position [5] remains unchanged (99)
     *
     * The exact genes depend on shuffle results. We verify the mechanism:
     * - Bounds tracking proves Fisher-Yates is used
     * - Tail unchanged proves array layout is correct
     */
    @Test
    void arrayGapHandlerFisherYatesExactSequence() {
        int[] sample = {10, 11, 12, 13, 14, 99};

        int[] intValues = {0, 1, 1, 0, 4, 0, 2, 1};
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(
                new double[0], intValues);

        new GapHandler().applyGap(sample, 0.4, 5, scripted);

        // Verify exact bounds sequence: {5,4,3,2} for first shuffle + {5,4,3,2} for second
        assertThat(scripted.getRequestedBounds())
                .as("Fisher-Yates shuffle bounds (offspring then survivors)")
                .containsExactly(5, 4, 3, 2, 5, 4, 3, 2);
        
        // Verify consumption: no double draws, exactly 8 int draws for two shuffles
        assertThat(scripted.getDoubleConsumption()).isEqualTo(0);
        assertThat(scripted.getIntConsumption()).isEqualTo(8);

        // Verify tail is unchanged (position 5 not part of gap processing)
        assertThat(sample[5]).isEqualTo(99);
    }

    @Test
    void gapHandlerRejectsNullRandomGenerator() {
        GapHandler handler = new GapHandler();
        Population parents = populationWithGenes(2, 0);
        Population selected = populationWithGenes(2, 10);

        assertThatThrownBy(() -> handler.applyGap(parents, selected, 0.5, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Random generator");

        int[] sample = {1, 2, 3, 4, 5};
        assertThatThrownBy(() -> handler.applyGap(sample, 0.5, 3, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Random generator");
    }

    private static Population populationWithGenes(int size, int firstGene) {
        Population population = PopulationFactory.create(size, 8);
        for (int i = 0; i < size; i++) {
            population.get(i).setGene(new byte[]{(byte) (firstGene + i)});
            population.get(i).setFitness(-i);
            population.get(i).setNeedsEvaluation(false);
        }
        return population;
    }

    private static byte[][] parentGenes(Population population) {
        byte[][] genes = new byte[population.size()][];
        for (int i = 0; i < population.size(); i++) {
            genes[i] = population.get(i).getGene().clone();
        }
        return genes;
    }
}
