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

/**
 * Regression fixture for the random immigrant policy. Checks descending Fisher-Yates draw order, replacement bytes and dirty flags, zero-count draw behavior, invalid-input rejection and independence from global RNG replacement. Uses a resource lock for shared-stream tests.
 */
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class RandomImmigrantsRngTest {

    /**
     * Thirteen logical bits expose final-byte padding behavior.
     */
    private static final int GENE_LENGTH = 13;
    /**
     * Five slots require four shuffle draws.
     */
    private static final int POPULATION_SIZE = 5;

    /**
     * Requires bounds 5, 4, 3, 2 followed by four bound-256 byte draws and no doubles. Slots two and four are replaced by exact bytes [255,31] and [128,2]; other slots retain identity and clean state. Original genomes remain unchanged.
     */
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

    /**
     * Zero immigrants still consume the four shuffle draws; every slot retains its original reference, bytes and clean state.
     */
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

    /**
     * Empty and singleton populations with zero immigrants consume no integer draws; singleton identity is retained.
     */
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

    /**
     * Replacing the singleton consumes only two bound-256 byte draws, masks padding to [255,31], and marks the immigrant dirty.
     */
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

    /**
     * Invalid count, logical length, null generator, excessive count and invalid population members are rejected without consuming draws.
     */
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

    /**
     * Checks that explicit generator ownership survives global reseeding and restoration; restores shared state in finally.
     */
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

    /**
     * Checks that a strategy constructed before global reseeding or restoration follows the new global generator. Restores original shared state in finally.
     */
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

    /**
     * Runs an explicit seed-42 strategy after replacing the global stream, then compares population and generator snapshots with an independent seed-42 reference and requires no global state change.
     * @param replaceGlobal shared-generator replacement action
     */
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

    /**
     * Compares an existing legacy strategy after a global stream replacement with a matching independent reference and checks final RNG state.
     * @param legacy strategy under test
     * @param replaceGlobal shared-stream replacement
     * @param referenceFactory factory for matching generator
     */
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

    /**
     * Advances a seeded stream by unbounded integer calls.
     * @param seed initial seed
     * @param draws number of calls
     * @return restorable generator state
     */
    private static long[] advancedSnapshot(long seed, int draws) {
        StatefulRandom random = new StatefulRandom(seed);
        for (int i = 0; i < draws; i++) {
            random.nextInt();
        }
        return random.snapshot();
    }

    /**
     * Creates five clean 13-bit genomes with first byte and both fitness scores equal to slot index.
     * @return independent fixture population
     */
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

    /**
     * Captures current member identities before replacements.
     * @param population source population
     * @return array of existing references
     */
    private static Individual[] individuals(Population population) {
        Individual[] result = new Individual[population.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = population.get(i);
        }
        return result;
    }

    /**
     * Checks exact packed genome bytes and dirty flags in corresponding slots, after checking equal population sizes.
     * @param actual observed population
     * @param expected reference population
     */
    private static void assertSameState(Population actual, Population expected) {
        assertThat(actual.size()).isEqualTo(expected.size());
        for (int i = 0; i < actual.size(); i++) {
            assertThat(actual.get(i).getGene()).containsExactly(expected.get(i).getGene());
            assertThat(actual.get(i).needsEvaluation()).isEqualTo(expected.get(i).needsEvaluation());
        }
    }

    /**
     * Compares packed storage with the supplied unsigned byte literals cast to Java bytes.
     * @param individual member to inspect
     * @param unsignedBytes expected bytes
     */
    private static void assertGene(Individual individual, int... unsignedBytes) {
        byte[] expected = new byte[unsignedBytes.length];
        for (int i = 0; i < expected.length; i++) {
            expected[i] = (byte) unsignedBytes[i];
        }
        assertThat(individual.getGene()).containsExactly(expected);
    }
}
