package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
     * Population overload, hand-traced against the scripted draws {0,1,1,0,4,0,2,1}.
     *
     * Parents genes {0..4}, selected genes {20..24}, gap 0.4, replacement count int(0.4 * 5) = 2.
     * Offspring shuffle (bounds 5,4,3,2; draws 0,1,1,0) yields order [2,4,3,1,0], so the first two
     * offspring are 22 and 24.
     * Survivor shuffle (bounds 5,4,3,2; draws 4,0,2,1) yields order [3,1,2,0,4], so the three
     * survivors are parents 3, 1 and 2.
     */
    @Test
    void populationGapHandlerFisherYatesExactSequence() {
        int[] script = {0, 1, 1, 0, 4, 0, 2, 1};
        Population parents = populationWithGenes(5, 0);
        Population selected = populationWithGenes(5, 20);
        List<Individual> originalParents = List.copyOf(parents.getAll());
        List<Individual> originalSelected = List.copyOf(selected.getAll());
        byte[][] parentGenes = parentGenes(parents);
        byte[][] selectedGenes = parentGenes(selected);
        long[] globalStateBefore = RandomUtils.snapshot();

        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(new double[0], script);
        int replacementCount = new GapHandler().applyGap(parents, selected, 0.4, scripted);

        assertThat(replacementCount).isEqualTo(2);
        assertThat(selected.getAll()).extracting(individual -> individual.getGene()[0])
                .containsExactly((byte) 22, (byte) 24, (byte) 3, (byte) 1, (byte) 2);
        assertThat(scripted.getRequestedBounds()).containsExactly(5, 4, 3, 2, 5, 4, 3, 2);
        assertThat(scripted.getIntConsumption()).isEqualTo(8);
        assertThat(scripted.getDoubleConsumption()).isZero();

        List<Individual> forbidden = new ArrayList<>(originalParents);
        forbidden.addAll(originalSelected);
        assertNoIdentityOverlap(selected.getAll(), forbidden);
        assertGenesUnchanged(parents, parentGenes);
        assertGenesUnchanged(originalSelected, selectedGenes);
        assertThat(RandomUtils.snapshot()).containsExactly(globalStateBefore);
    }

    @Test
    void populationGapResultIsIndependentOfGlobalRandomUtilsSeed() {
        RandomUtils.initialize(1L);
        List<Byte> first = populationGapGenesWithScript();
        RandomUtils.initialize(987_654_321L);
        List<Byte> second = populationGapGenesWithScript();

        assertThat(second).containsExactly((byte) 22, (byte) 24, (byte) 3, (byte) 1, (byte) 2);
        assertThat(second).isEqualTo(first);
    }

    /**
     * Array overload, hand-traced against the same scripted draws as the population overload.
     *
     * Sample {10,11,12,13,14,99}, populationSize 5, gap 0.4, replacement count 2.
     * Offspring order [2,4,3,1,0] places sample values 12,14,13,11,10 in the front slots;
     * slots 0 and 1 keep 12 and 14. Survivor order [3,1,2,0,4] fills slots 2..4 with 2,0,4.
     * The tail value 99 is untouched.
     */
    @Test
    void arrayGapHandlerFisherYatesExactSequence() {
        int[] sample = {10, 11, 12, 13, 14, 99};
        ScriptedRandomGenerator scripted = new ScriptedRandomGenerator(
                new double[0], new int[]{0, 1, 1, 0, 4, 0, 2, 1});
        long[] globalStateBefore = RandomUtils.snapshot();

        new GapHandler().applyGap(sample, 0.4, 5, scripted);

        assertThat(sample).containsExactly(12, 14, 2, 0, 4, 99);
        assertThat(scripted.getRequestedBounds()).containsExactly(5, 4, 3, 2, 5, 4, 3, 2);
        assertThat(scripted.getIntConsumption()).isEqualTo(8);
        assertThat(scripted.getDoubleConsumption()).isZero();
        assertThat(RandomUtils.snapshot()).containsExactly(globalStateBefore);
    }

    @Test
    void arrayGapResultIsIndependentOfGlobalRandomUtilsSeed() {
        RandomUtils.initialize(1L);
        int[] first = arrayGapWithScript();
        RandomUtils.initialize(987_654_321L);
        int[] second = arrayGapWithScript();

        assertThat(second).containsExactly(12, 14, 2, 0, 4, 99);
        assertThat(second).containsExactly(first);
    }

    @Test
    void nullGeneratorIsRejectedForSingletonPopulationsOnBothOverloads() {
        GapHandler handler = new GapHandler();
        Population parents = populationWithGenes(1, 0);
        Population selected = populationWithGenes(1, 10);
        int[] sample = {5};

        for (double gapSize : new double[]{0.0, 0.5, 1.0}) {
            assertThatThrownBy(() -> handler.applyGap(parents, selected, gapSize, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("Random generator");
            assertThatThrownBy(() -> handler.applyGap(sample, gapSize, 1, null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("Random generator");
        }
        assertThat(selected.get(0).getGene()[0]).isEqualTo((byte) 10);
        assertThat(sample).containsExactly(5);
    }

    private static List<Byte> populationGapGenesWithScript() {
        Population parents = populationWithGenes(5, 0);
        Population selected = populationWithGenes(5, 20);
        new GapHandler().applyGap(parents, selected, 0.4,
                new ScriptedRandomGenerator(new double[0], new int[]{0, 1, 1, 0, 4, 0, 2, 1}));
        List<Byte> genes = new ArrayList<>();
        for (Individual individual : selected.getAll()) {
            genes.add(individual.getGene()[0]);
        }
        return genes;
    }

    private static int[] arrayGapWithScript() {
        int[] sample = {10, 11, 12, 13, 14, 99};
        new GapHandler().applyGap(sample, 0.4, 5,
                new ScriptedRandomGenerator(new double[0], new int[]{0, 1, 1, 0, 4, 0, 2, 1}));
        return sample;
    }

    private static void assertNoIdentityOverlap(List<Individual> results, List<Individual> forbidden) {
        for (Individual result : results) {
            for (Individual original : forbidden) {
                assertThat(result).isNotSameAs(original);
            }
        }
    }

    private static void assertGenesUnchanged(Population population, byte[][] expectedGenes) {
        assertGenesUnchanged(population.getAll(), expectedGenes);
    }

    private static void assertGenesUnchanged(List<Individual> individuals, byte[][] expectedGenes) {
        assertThat(individuals).hasSize(expectedGenes.length);
        for (int i = 0; i < expectedGenes.length; i++) {
            assertThat(individuals.get(i).getGene()).containsExactly(expectedGenes[i]);
        }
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
