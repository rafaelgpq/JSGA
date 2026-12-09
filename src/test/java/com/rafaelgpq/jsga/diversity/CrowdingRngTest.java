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
 * Deterministic regression fixture for consensus replacement. Checks strict cutoff, first-best preservation, exact byte-draw ordering, padding, pre-draw validation and separation of injected and legacy random streams. The resource lock protects the shared global stream during reseeding tests.
 */
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class CrowdingRngTest {

    /**
     * Thirteen logical loci require two storage bytes, with three unused high bits in the second byte.
     */
    private static final int GENE_LENGTH = 13;
    /**
     * Scores with tied minima at slots one and two; used to test first-best protection.
     */
    private static final double[] TIED_FITNESS = {3, 1, 1, 5};

    /**
     * All four zero genomes qualify; the first minimum-fitness slot one survives. Requires six bound-256 integer draws, no doubles, exact replacement bytes at slots zero, two and three, dirty immigrants and unchanged original genomes.
     */
    @Test
    void suppliedGeneratorReplacesEligibleMembersExceptFirstBestInAscendingOrder() {
        Population population = zeroPopulation(TIED_FITNESS);
        Individual[] originals = individuals(population);
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(
                new double[0], new int[]{255, 255, 128, 34, 1, 64});

        new CrowdingStrategy(GENE_LENGTH, 0.5, random).apply(population, 0);

        random.assertRequestedBounds(256, 256, 256, 256, 256, 256);
        random.assertIntConsumption(6);
        random.assertDoubleConsumption(0);

        assertThat(population.get(0)).isNotSameAs(originals[0]);
        assertGene(population.get(0), 255, 31);
        assertThat(population.get(0).needsEvaluation()).isTrue();

        assertThat(population.get(1)).isSameAs(originals[1]);
        assertGene(population.get(1), 0, 0);
        assertThat(population.get(1).needsEvaluation()).isFalse();

        assertThat(population.get(2)).isNotSameAs(originals[2]);
        assertGene(population.get(2), 128, 2);
        assertThat(population.get(2).needsEvaluation()).isTrue();

        assertThat(population.get(3)).isNotSameAs(originals[3]);
        assertGene(population.get(3), 1, 0);
        assertThat(population.get(3).needsEvaluation()).isTrue();

        for (Individual original : originals) {
            assertGene(original, 0, 0);
        }
    }

    /**
     * For logical length two and cutoff two, the all-one member is exactly at the cutoff and remains unchanged; the zero member is replaced by byte 2 using one integer draw.
     */
    @Test
    void strictCutoffKeepsDistanceEqualToThresholdAndReplacesOnlyEligibleMember() {
        Population population = PopulationFactory.create(2, 2);
        population.get(0).setGene(new byte[]{0});
        population.get(0).setFitness(0);
        population.get(0).setRawFitness(0);
        population.get(0).setNeedsEvaluation(false);
        population.get(1).setGene(new byte[]{3});
        population.get(1).setFitness(1);
        population.get(1).setRawFitness(1);
        population.get(1).setNeedsEvaluation(false);
        Individual survivor = population.get(1);

        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[]{2});
        new CrowdingStrategy(2, 1.0, random).apply(population, 0);

        random.assertRequestedBounds(256);
        random.assertIntConsumption(1);
        random.assertDoubleConsumption(0);
        assertThat(population.get(0).getGene()).containsExactly((byte) 2);
        assertThat(population.get(0).needsEvaluation()).isTrue();
        assertThat(population.get(1)).isSameAs(survivor);
        assertThat(population.get(1).getGene()).containsExactly((byte) 3);
        assertThat(population.get(1).needsEvaluation()).isFalse();
    }

    /**
     * Checks no draws for an empty population, disabled threshold or singleton protected by first-best retention. Disabled and singleton members keep identity.
     */
    @Test
    void emptyThresholdZeroAndSingletonEligibleCasesDrawNothing() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);

        new CrowdingStrategy(GENE_LENGTH, 0.5, random).apply(PopulationFactory.create(0, GENE_LENGTH), 0);
        random.assertIntConsumption(0);

        Population disabled = zeroPopulation(TIED_FITNESS);
        Individual[] disabledOriginals = individuals(disabled);
        new CrowdingStrategy(GENE_LENGTH, 0.0, random).apply(disabled, 0);
        random.assertIntConsumption(0);
        for (int i = 0; i < disabledOriginals.length; i++) {
            assertThat(disabled.get(i)).isSameAs(disabledOriginals[i]);
        }

        Population singleton = zeroPopulation(new double[]{2});
        Individual original = singleton.get(0);
        new CrowdingStrategy(GENE_LENGTH, 0.5, random).apply(singleton, 0);
        random.assertIntConsumption(0);
        assertThat(singleton.get(0)).isSameAs(original);
        assertThat(singleton.get(0).needsEvaluation()).isFalse();
    }

    /**
     * Checks rejection of invalid length, nonfinite/out-of-range threshold, null generator/population, malformed shape, nonfinite current fitness and null member, with zero integer and double draws.
     */
    @Test
    void invalidConfigurationAndPopulationRejectWithoutConsumingDraws() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(
                new double[0], new int[]{255, 255, 128, 34, 1, 64});

        assertThatThrownBy(() -> new CrowdingStrategy(0, 0.5, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CrowdingStrategy(GENE_LENGTH, Double.NaN, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CrowdingStrategy(GENE_LENGTH, -0.1, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CrowdingStrategy(GENE_LENGTH, 1.1, random))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CrowdingStrategy(GENE_LENGTH, 0.5, (RandomGenerator) null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Random generator must not be null.");

        assertThatThrownBy(() -> new CrowdingStrategy(GENE_LENGTH, 0.5, random).apply(null, 0))
                .isInstanceOf(NullPointerException.class);

        Population malformedShape = zeroPopulation(TIED_FITNESS);
        malformedShape.get(2).setGene(new byte[1]);
        assertThatThrownBy(() -> new CrowdingStrategy(GENE_LENGTH, 0.5, random).apply(malformedShape, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");

        Population nonFinite = zeroPopulation(TIED_FITNESS);
        nonFinite.get(1).setFitness(Double.NaN);
        assertThatThrownBy(() -> new CrowdingStrategy(GENE_LENGTH, 0.5, random).apply(nonFinite, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite");

        Population nullMember = zeroPopulation(TIED_FITNESS);
        nullMember.set(2, null);
        assertThatThrownBy(() -> new CrowdingStrategy(GENE_LENGTH, 0.5, random).apply(nullMember, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("invalid");

        random.assertIntConsumption(0);
        random.assertDoubleConsumption(0);
    }

    /**
     * Uses global reseed and restoration scenarios to require an injected stream to remain independent; restores the original global state in finally.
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
     * Constructs the legacy strategy before global reseeds and restore, then checks it uses the new current stream in each scenario. Restores the original global state in finally.
     */
    @Test
    void legacyStrategyFollowsLateGlobalReseedAndRestore() {
        long[] saved = RandomUtils.snapshot();
        try {
            CrowdingStrategy legacy = new CrowdingStrategy(GENE_LENGTH, 0.5);
            long[] advanced = advancedSnapshot(31L, 5);
            assertLegacyScenario(legacy, () -> RandomUtils.initialize(101L), () -> new StatefulRandom(101L));
            assertLegacyScenario(legacy, () -> RandomUtils.initialize(202L), () -> new StatefulRandom(202L));
            assertLegacyScenario(legacy, () -> RandomUtils.restore(advanced), () -> StatefulRandom.restore(advanced));
        } finally {
            RandomUtils.restore(saved);
        }
    }

    /**
     * Runs an injected seed-42 strategy after changing the global stream, compares exact genomes and dirty flags with an independent seed-42 reference, and requires the global snapshot to remain unchanged.
     * @param replaceGlobal operation replacing shared generator state
     */
    private static void assertInjectedOwnership(Runnable replaceGlobal) {
        StatefulRandom supplied = new StatefulRandom(42L);
        CrowdingStrategy injected = new CrowdingStrategy(GENE_LENGTH, 0.5, supplied);
        replaceGlobal.run();
        long[] globalBefore = RandomUtils.snapshot();

        Population actual = zeroPopulation(TIED_FITNESS);
        injected.apply(actual, 0);

        StatefulRandom reference = new StatefulRandom(42L);
        Population expected = zeroPopulation(TIED_FITNESS);
        new CrowdingStrategy(GENE_LENGTH, 0.5, reference).apply(expected, 0);

        assertSameState(actual, expected);
        assertThat(supplied.snapshot()).containsExactly(reference.snapshot());
        assertThat(RandomUtils.snapshot()).containsExactly(globalBefore);
    }

    /**
     * Changes the shared stream, runs the already constructed legacy strategy, and compares population state and final RNG snapshot with an explicit reference stream.
     * @param legacy strategy under test
     * @param replaceGlobal global stream replacement
     * @param referenceFactory factory for equivalent independent generator
     */
    private static void assertLegacyScenario(CrowdingStrategy legacy, Runnable replaceGlobal,
                                             Supplier<StatefulRandom> referenceFactory) {
        replaceGlobal.run();
        Population actual = zeroPopulation(TIED_FITNESS);
        legacy.apply(actual, 0);

        StatefulRandom reference = referenceFactory.get();
        Population expected = zeroPopulation(TIED_FITNESS);
        new CrowdingStrategy(GENE_LENGTH, 0.5, reference).apply(expected, 0);

        assertSameState(actual, expected);
        assertThat(RandomUtils.snapshot()).containsExactly(reference.snapshot());
    }

    /**
     * Advances a seeded generator by a specified number of unbounded integer calls.
     * @param seed starting seed
     * @param draws number of calls
     * @return resulting generator snapshot
     */
    private static long[] advancedSnapshot(long seed, int draws) {
        StatefulRandom random = new StatefulRandom(seed);
        for (int i = 0; i < draws; i++) {
            random.nextInt();
        }
        return random.snapshot();
    }

    /**
     * Creates a population of clean zero-genome individuals with supplied current and raw fitness values.
     * @param fitness cached scores in slot order
     * @return initialized population
     */
    private static Population zeroPopulation(double[] fitness) {
        Population population = PopulationFactory.create(fitness.length, GENE_LENGTH);
        for (int i = 0; i < fitness.length; i++) {
            Individual individual = population.get(i);
            individual.setGene(new byte[2]);
            individual.setFitness(fitness[i]);
            individual.setRawFitness(fitness[i]);
            individual.setNeedsEvaluation(false);
        }
        return population;
    }

    /**
     * Captures references to the current slots for identity assertions.
     * @param population source population
     * @return array of original member references
     */
    private static Individual[] individuals(Population population) {
        Individual[] result = new Individual[population.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = population.get(i);
        }
        return result;
    }

    /**
     * Requires equal size, exact packed bytes and matching evaluation flags in corresponding slots.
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
     * Casts unsigned byte literals to Java bytes and requires the exact packed array.
     * @param individual member under test
     * @param unsignedBytes expected byte values
     */
    private static void assertGene(Individual individual, int... unsignedBytes) {
        byte[] expected = new byte[unsignedBytes.length];
        for (int i = 0; i < expected.length; i++) {
            expected[i] = (byte) unsignedBytes[i];
        }
        assertThat(individual.getGene()).containsExactly(expected);
    }
}
