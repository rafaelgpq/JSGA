package com.rafaelgpq.jsga.diversity;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.function.Supplier;
import java.util.random.RandomGenerator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class RandomImmigrantsRngTest {

    private static final int GENE_LENGTH = 13;
    private static final int POPULATION_SIZE = 5;

    @Test
    void suppliedGeneratorDrivesDescendingShuffleAndReplacementBytes() {
        Population population = population();
        Individual[] originals = individuals(population);
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(
                new double[0], new int[]{0, 1, 1, 0, 255, 255, 128, 34});

        new RandomImmigrantsStrategy(2, GENE_LENGTH, random).apply(population, 0);

        random.assertRequestedBounds(5, 4, 3, 2, 256, 256, 256, 256);
        random.assertIntConsumption(8);
        random.assertDoubleConsumption(0);
        assertThat(population.size()).isEqualTo(POPULATION_SIZE);

        assertThat(population.get(0)).isSameAs(originals[0]);
        assertGene(population.get(0), 0, 0);
        assertThat(population.get(0).needsEvaluation()).isFalse();

        assertThat(population.get(1)).isSameAs(originals[1]);
        assertGene(population.get(1), 1, 0);
        assertThat(population.get(1).needsEvaluation()).isFalse();

        assertThat(population.get(2)).isNotSameAs(originals[2]);
        assertGene(population.get(2), 255, 31);
        assertThat(population.get(2).needsEvaluation()).isTrue();

        assertThat(population.get(3)).isSameAs(originals[3]);
        assertGene(population.get(3), 3, 0);
        assertThat(population.get(3).needsEvaluation()).isFalse();

        assertThat(population.get(4)).isNotSameAs(originals[4]);
        assertGene(population.get(4), 128, 2);
        assertThat(population.get(4).needsEvaluation()).isTrue();

        for (int i = 0; i < POPULATION_SIZE; i++) {
            assertThat(originals[i].getGeneLength()).isEqualTo(GENE_LENGTH);
        }
        assertGene(originals[2], 2, 0);
        assertGene(originals[4], 4, 0);
    }

    @Test
    void zeroCountStillConsumesShuffleDrawsWithoutReplacements() {
        Population population = population();
        Individual[] originals = individuals(population);
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(
                new double[0], new int[]{0, 1, 1, 0});

        new RandomImmigrantsStrategy(0, GENE_LENGTH, random).apply(population, 0);

        random.assertRequestedBounds(5, 4, 3, 2);
        random.assertIntConsumption(4);
        random.assertDoubleConsumption(0);
        for (int i = 0; i < POPULATION_SIZE; i++) {
            assertThat(population.get(i)).isSameAs(originals[i]);
            assertGene(population.get(i), i, 0);
            assertThat(population.get(i).needsEvaluation()).isFalse();
        }
    }

    @Test
    void emptyAndSingletonZeroCountDrawNothing() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);
        new RandomImmigrantsStrategy(0, GENE_LENGTH, random).apply(PopulationFactory.create(0, GENE_LENGTH), 0);
        random.assertIntConsumption(0);

        Population singleton = PopulationFactory.create(1, GENE_LENGTH);
        Individual original = singleton.get(0);
        new RandomImmigrantsStrategy(0, GENE_LENGTH, random).apply(singleton, 0);
        random.assertIntConsumption(0);
        assertThat(singleton.get(0)).isSameAs(original);
    }

    @Test
    void singletonReplacementUsesOnlyByteDraws() {
        Population singleton = PopulationFactory.create(1, GENE_LENGTH);
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[]{255, 255});

        new RandomImmigrantsStrategy(1, GENE_LENGTH, random).apply(singleton, 0);

        random.assertRequestedBounds(256, 256);
        random.assertIntConsumption(2);
        random.assertDoubleConsumption(0);
        assertGene(singleton.get(0), 255, 31);
        assertThat(singleton.get(0).needsEvaluation()).isTrue();
    }

    @Test
    void invalidConfigurationAndPopulationRejectWithoutConsumingDraws() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(
                new double[0], new int[]{0, 1, 1, 0, 255, 255, 128, 34});

        assertThatThrownBy(() -> new RandomImmigrantsStrategy(-1, GENE_LENGTH, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(1, 0, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(1, GENE_LENGTH, (RandomGenerator) null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Random generator must not be null.");

        assertThatThrownBy(() -> new RandomImmigrantsStrategy(POPULATION_SIZE + 1, GENE_LENGTH, random)
                .apply(population(), 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must not exceed population size");

        Population nullMember = population();
        nullMember.set(2, null);
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(2, GENE_LENGTH, random).apply(nullMember, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gene length");

        Population wrongLength = PopulationFactory.create(POPULATION_SIZE, 8);
        assertThatThrownBy(() -> new RandomImmigrantsStrategy(2, GENE_LENGTH, random).apply(wrongLength, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gene length");

        assertThatThrownBy(() -> new RandomImmigrantsStrategy(2, GENE_LENGTH, random).apply(null, 0))
                .isInstanceOf(IllegalArgumentException.class);

        random.assertIntConsumption(0);
        random.assertDoubleConsumption(0);
    }

    @Test
    void injectedStrategyIgnoresGlobalReseedAndRestore() {
        long[] saved = RandomUtils.snapshot();
        try {
            long[] advanced = advancedSnapshot(9L, 17);
            assertInjectedOwnership(() -> RandomUtils.initialize(7L));
            assertInjectedOwnership(() -> RandomUtils.restore(advanced));
        } finally {
            RandomUtils.restore(saved);
        }
    }

    @Test
    void legacyStrategyFollowsLateGlobalReseedAndRestore() {
        long[] saved = RandomUtils.snapshot();
        try {
            RandomImmigrantsStrategy legacy = new RandomImmigrantsStrategy(2, GENE_LENGTH);
            long[] advanced = advancedSnapshot(31L, 5);
            assertLegacyScenario(legacy, () -> RandomUtils.initialize(101L), () -> new StatefulRandom(101L));
            assertLegacyScenario(legacy, () -> RandomUtils.initialize(202L), () -> new StatefulRandom(202L));
            assertLegacyScenario(legacy, () -> RandomUtils.restore(advanced), () -> StatefulRandom.restore(advanced));
        } finally {
            RandomUtils.restore(saved);
        }
    }

    private static void assertInjectedOwnership(Runnable replaceGlobal) {
        StatefulRandom supplied = new StatefulRandom(42L);
        RandomImmigrantsStrategy injected = new RandomImmigrantsStrategy(2, GENE_LENGTH, supplied);
        replaceGlobal.run();
        long[] globalBefore = RandomUtils.snapshot();

        Population actual = population();
        injected.apply(actual, 0);

        StatefulRandom reference = new StatefulRandom(42L);
        Population expected = population();
        new RandomImmigrantsStrategy(2, GENE_LENGTH, reference).apply(expected, 0);

        assertSameState(actual, expected);
        assertThat(supplied.snapshot()).containsExactly(reference.snapshot());
        assertThat(RandomUtils.snapshot()).containsExactly(globalBefore);
    }

    private static void assertLegacyScenario(RandomImmigrantsStrategy legacy, Runnable replaceGlobal,
                                             Supplier<StatefulRandom> referenceFactory) {
        replaceGlobal.run();
        Population actual = population();
        legacy.apply(actual, 0);

        StatefulRandom reference = referenceFactory.get();
        Population expected = population();
        new RandomImmigrantsStrategy(2, GENE_LENGTH, reference).apply(expected, 0);

        assertSameState(actual, expected);
        assertThat(RandomUtils.snapshot()).containsExactly(reference.snapshot());
    }

    private static long[] advancedSnapshot(long seed, int draws) {
        StatefulRandom random = new StatefulRandom(seed);
        for (int i = 0; i < draws; i++) {
            random.nextInt();
        }
        return random.snapshot();
    }

    private static Population population() {
        Population population = PopulationFactory.create(POPULATION_SIZE, GENE_LENGTH);
        for (int i = 0; i < POPULATION_SIZE; i++) {
            Individual individual = population.get(i);
            individual.setGene(new byte[]{(byte) i, 0});
            individual.setFitness(i);
            individual.setRawFitness(i);
            individual.setNeedsEvaluation(false);
        }
        return population;
    }

    private static Individual[] individuals(Population population) {
        Individual[] result = new Individual[population.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = population.get(i);
        }
        return result;
    }

    private static void assertSameState(Population actual, Population expected) {
        assertThat(actual.size()).isEqualTo(expected.size());
        for (int i = 0; i < actual.size(); i++) {
            assertThat(actual.get(i).getGene()).containsExactly(expected.get(i).getGene());
            assertThat(actual.get(i).needsEvaluation()).isEqualTo(expected.get(i).needsEvaluation());
        }
    }

    private static void assertGene(Individual individual, int... unsignedBytes) {
        byte[] expected = new byte[unsignedBytes.length];
        for (int i = 0; i < expected.length; i++) {
            expected[i] = (byte) unsignedBytes[i];
        }
        assertThat(individual.getGene()).containsExactly(expected);
    }
}
