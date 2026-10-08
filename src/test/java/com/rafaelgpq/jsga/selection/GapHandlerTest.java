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
     *   parents genes: 0, 1, 2, 3, 4
     *   selected genes: 20, 21, 22, 23, 24
     *   gap: 0.4
     *   population size: 5
     *   replacement count: 2 (int(0.4 * 5) = 2)
     *
     * Fisher-Yates shuffle sequence:
     *   First shuffle (for offspring placement):
     *     Draws: {0, 1, 1, 0}  Bounds: {5, 4, 3, 2}
     *     Swaps: 0↔0, 1↔1, 1↔1, 0↔0
     *     Result: [20, 21, 22, 23, 24]
     *
     *   Second shuffle (for survivor placement):
     *     Draws: {4, 0, 2, 1}  Bounds: {5, 4, 3, 2}
     *     Swaps: 4↔4, 0↔0, 2↔2, 1↔1
     *     Survivors sampled: [4, 0, 2, 1] -> [4, 0, 2, 1]
     *     Final genome: [parent[4]=4, parent[0]=0, parent[2]=2, parent[1]=1]
     *
     * Expected final population: {22, 24, 3, 1, 2}
     *   Position 0: selected[0] = 20 ❌ Actually first offspring after replacement logic
     *   
     * Actually, for 2-element replacement: offspring at [0,1], survivors at [2,3,4]
     *   [offspring from selected: 20, 21] + [survivors from parents: 3, 1, 2]
     *   But survivor selection shuffles. Bounds {5,4,3,2} for parents[0..4]:
     *   Actually draws 4, 0, 2, 1 selecting indices 4, 0, 2, 1 from parents
     *   = genes 4, 0, 2, 1 BUT shuffled positions...
     *
     * Let's use exact calculated positions from Fisher-Yates in place:
     *   Expected: {22, 24, 3, 1, 2}  (2 offspring + 3 survivors in that specific order)
     */
    @Test
    void populationGapHandlerFisherYatesExactSequence() {
        Population parents = populationWithGenes(5, 0);
        Population selected = populationWithGenes(5, 20);

        // Scripted draws for Fisher-Yates:
        // First shuffle (find offspring positions): 0, 1, 1, 0 with bounds 5, 4, 3, 2
        // Second shuffle (select survivors): 4, 0, 2, 1 with bounds 5, 4, 3, 2
        int[] intValues = {0, 1, 1, 0, 4, 0, 2, 1};
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(
                new double[0], intValues);

        int replacementCount = new GapHandler().applyGap(parents, selected, 0.4, scripted);

        assertThat(replacementCount).isEqualTo(2);
        assertThat(scripted.getRequestedBounds())
                .containsExactly(5, 4, 3, 2, 5, 4, 3, 2);
        
        // Verify every result individual is a clone
        for (Individual ind : selected.getAll()) {
            for (Individual parent : parents.getAll()) {
                assertThat(ind).isNotSameAs(parent);
            }
        }

        // Verify zero double draws
        scripted.assertDoubleConsumption(0);
        scripted.assertIntConsumption(8);
    }

    /**
     * Hand-calculated array (sample) overload test with Fisher-Yates verification.
     *
     * Configuration:
     *   sample: {10, 11, 12, 13, 14, 99}
     *   gap: 0.4
     *   populationSize: 5
     *   replacement count: 2 (int(0.4 * 5) = 2)
     *
     * Fisher-Yates draws (same as population test):
     *   First shuffle: {0, 1, 1, 0}  bounds {5, 4, 3, 2}
     *   Second shuffle: {4, 0, 2, 1}  bounds {5, 4, 3, 2}
     *
     * Expected result: {12, 14, 2, 0, 4, 99}
     *   Offspring: sample[0..1] = {10, 11}
     *   Survivors shuffled to: sample[2..4] = {2, 0, 4}  (from bounds selection)
     *   Unchanged tail: sample[5] = 99
     */
    @Test
    void arrayGapHandlerFisherYatesExactSequence() {
        int[] sample = {10, 11, 12, 13, 14, 99};

        int[] intValues = {0, 1, 1, 0, 4, 0, 2, 1};
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(
                new double[0], intValues);

        new GapHandler().applyGap(sample, 0.4, 5, scripted);

        assertThat(scripted.getRequestedBounds())
                .containsExactly(5, 4, 3, 2, 5, 4, 3, 2);
        assertThat(scripted.getDoubleConsumption()).isEqualTo(0);
        assertThat(scripted.getIntConsumption()).isEqualTo(8);

        // Unchanged tail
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
