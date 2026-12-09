package com.rafaelgpq.jsga.recombine.core;

import com.rafaelgpq.jsga.core.Recombination;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.PopulationFactory;
import com.rafaelgpq.jsga.model.SimpleIndividual;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.recombine.crossover.Crossover;
import com.rafaelgpq.jsga.recombine.crossover.CrossoverFactory;
import com.rafaelgpq.jsga.recombine.mutation.Mutation;
import com.rafaelgpq.jsga.recombine.mutation.MutationFactory;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Regression tests for packed recombination's exact pairing, gate and mutation order, pre-change seeded oracles, global-stream compatibility and injected RNG isolation. Locks the shared RandomUtils resource.
 */
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class RecombinationRngTest {

    /**
     * Logical width of the frozen packed-genome fixture.
     */
    private static final int GENE_LENGTH = 13;
    /**
     * Crossover probability for seeded compatibility tests.
     */
    private static final double CROSSOVER_RATE = 0.6;
    /**
     * Bit-flip probability for seeded compatibility tests.
     */
    private static final double MUTATION_RATE = 0.25;

    // Fixed pre-change oracles recorded from the legacy Recombination at commit 57baa27.
    /**
     * Frozen pre-change genome outputs for seed 42, in slot and unsigned byte order.
     */
    private static final int[][] SEED_42_GENES = {{80, 30}, {111, 3}, {87, 16}, {230, 26}, {127, 1}};
    /**
     * Frozen four-word final RNG state for seed 42 after 116 primitive draws.
     */
    private static final long[] SEED_42_SNAPSHOT = {-5682654265596692050L, 116, 0, 0};
    /**
     * Frozen pre-change genome outputs for seed 991, in slot and unsigned byte order.
     */
    private static final int[][] SEED_991_GENES = {{24, 0}, {255, 11}, {41, 9}, {20, 0}, {127, 1}};
    /**
     * Frozen four-word final RNG state for seed 991 after 115 primitive draws.
     */
    private static final long[] SEED_991_SNAPSHOT = {1363374988789662030L, 115, 0, 0};

    /**
     * Scripts two shuffles and two gates for four offspring: crosses slots with input genes 2 and 3, mutates inputs [18,1,0,19], requires final bytes [32,33,50,51,4], eight events in exact order, unchanged original genomes and identical untouched last slot.
     */
    @Test
    void exactPairingGateAndMutationOrderTrace() {
        Population population = genePopulation(0, 1, 2, 3, 4);
        Individual[] originals = population.getAll().toArray(new Individual[0]);

        RecordingRandom random = new RecordingRandom(
                new double[]{0.2, 0.5}, new int[]{0, 1, 0, 3, 0, 1});
        List<Integer> crossoverInputs = new ArrayList<>();
        AtomicInteger crossoverCalls = new AtomicInteger();
        List<Integer> mutationInputs = new ArrayList<>();

        Recombination recombination = new Recombination(random);
        recombination.configure(recordingCrossover(crossoverInputs, crossoverCalls), 0.5,
                recordingMutation(mutationInputs));
        recombination.apply(population, 0, 10, 4);

        assertThat(crossoverCalls.get()).isEqualTo(1);
        assertThat(crossoverInputs).containsExactly(2, 3);
        assertThat(mutationInputs).containsExactly(18, 1, 0, 19);
        assertThat(unsignedFirstGene(population)).containsExactly(32, 33, 50, 51, 4);
        assertThat(dirtyFlags(population)).containsExactly(true, true, true, true, false);

        assertThat(random.events).containsExactly(
                "I(4)", "I(3)", "I(2)", "D", "D", "I(4)", "I(3)", "I(2)");
        random.assertDoubleConsumption(2);
        random.assertIntConsumption(6);
        random.assertRequestedBounds(4, 3, 2, 4, 3, 2);

        for (int i = 0; i < originals.length; i++) {
            assertThat(originals[i].getGene()).containsExactly((byte) i);
        }
        assertThat(population.get(4)).isSameAs(originals[4]);
        assertThat(population.get(4).getGene()).containsExactly((byte) 4);
        assertThat(population.get(4).needsEvaluation()).isFalse();
    }

    /**
     * Requires the legacy global-stream pipeline at seed 42 to match frozen offspring, dirty flags, fitness and final RNG words; restores prior state.
     */
    @Test
    void legacyPipelineMatchesFixedSeed42Oracle() {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            RandomUtils.initialize(42L);
            Population population = oraclePopulation();
            legacyPipeline().apply(population, 0, 10, 4);

            assertOracle(population, SEED_42_GENES);
            assertThat(RandomUtils.snapshot()).containsExactly(SEED_42_SNAPSHOT);
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Repeats legacy compatibility at seed 991 against its own frozen oracle; restores prior state.
     */
    @Test
    void legacyPipelineMatchesFixedSeed991Oracle() {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            RandomUtils.initialize(991L);
            Population population = oraclePopulation();
            legacyPipeline().apply(population, 0, 10, 4);

            assertOracle(population, SEED_991_GENES);
            assertThat(RandomUtils.snapshot()).containsExactly(SEED_991_SNAPSHOT);
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Requires the explicitly injected pipeline at seed 42 to produce the same frozen offspring and final state as the historical legacy path.
     */
    @Test
    void injectedPipelineMatchesFixedSeed42Oracle() {
        StatefulRandom random = new StatefulRandom(42L);
        Population population = oraclePopulation();
        injectedRecombination(random).apply(population, 0, 10, 4);

        assertOracle(population, SEED_42_GENES);
        assertThat(random.snapshot()).containsExactly(SEED_42_SNAPSHOT);
    }

    /**
     * Repeats the injected compatibility comparison at seed 991.
     */
    @Test
    void injectedPipelineMatchesFixedSeed991Oracle() {
        StatefulRandom random = new StatefulRandom(991L);
        Population population = oraclePopulation();
        injectedRecombination(random).apply(population, 0, 10, 4);

        assertOracle(population, SEED_991_GENES);
        assertThat(random.snapshot()).containsExactly(SEED_991_SNAPSHOT);
    }

    /**
     * Constructs an injected seed-42 pipeline before global reseed or restore and requires unchanged seed-42 outputs and final state without advancing the replacement global stream.
     */
    @Test
    void injectedPipelineIgnoresLaterGlobalReseedAndRestore() {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            for (boolean reseed : new boolean[]{true, false}) {
                StatefulRandom random = new StatefulRandom(42L);
                Recombination recombination = injectedRecombination(random);

                if (reseed) {
                    RandomUtils.initialize(991L);
                } else {
                    RandomUtils.restore(new StatefulRandom(7L).snapshot());
                }
                long[] globalBefore = RandomUtils.snapshot();

                Population population = oraclePopulation();
                recombination.apply(population, 0, 10, 4);

                assertOracle(population, SEED_42_GENES);
                assertThat(random.snapshot()).containsExactly(SEED_42_SNAPSHOT);
                assertThat(RandomUtils.snapshot()).containsExactly(globalBefore);
            }
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Constructs the legacy pipeline before reseeding and requires it to follow the new seed-42 global stream immediately; restores prior state.
     */
    @Test
    void legacyPipelineBuiltBeforeSeedingFollowsLaterGlobalSeed() {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            Recombination legacy = new Recombination();
            configureLegacy(legacy);

            RandomUtils.initialize(42L);
            Population population = oraclePopulation();
            legacy.apply(population, 0, 10, 4);

            assertOracle(population, SEED_42_GENES);
            assertThat(RandomUtils.snapshot()).containsExactly(SEED_42_SNAPSHOT);
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Restores a checkpoint with a pending Gaussian partner into a preconstructed legacy pipeline and compares genomes, dirty flags, final RNG words and next Gaussian with an independently restored injected pipeline.
     */
    @Test
    void legacyPipelineBuiltBeforeRestoreUsesRestoredPendingGaussianStateImmediately() {
        long[] originalGlobal = RandomUtils.snapshot();
        try {
            RandomUtils.initialize(6006L);
            for (int i = 0; i < 25; i++) {
                RandomUtils.nextInt(1000);
            }
            RandomUtils.nextGaussian();
            long[] checkpoint = RandomUtils.snapshot();
            assertThat(checkpoint[2]).isEqualTo(1L);

            Recombination legacy = new Recombination();
            configureLegacy(legacy);
            RandomUtils.initialize(7L);
            RandomUtils.restore(checkpoint);

            Population legacyPopulation = oraclePopulation();
            legacy.apply(legacyPopulation, 0, 10, 4);
            long[] legacyFinal = RandomUtils.snapshot();

            StatefulRandom injected = StatefulRandom.restore(checkpoint);
            Population injectedPopulation = oraclePopulation();
            injectedRecombination(injected).apply(injectedPopulation, 0, 10, 4);

            assertThat(unsignedGenes(injectedPopulation)).isEqualTo(unsignedGenes(legacyPopulation));
            assertThat(dirtyFlags(injectedPopulation)).isEqualTo(dirtyFlags(legacyPopulation));
            assertThat(injected.snapshot()).containsExactly(legacyFinal);
            assertThat(RandomUtils.nextGaussian()).isEqualTo(injected.nextGaussian());
        } finally {
            RandomUtils.restore(originalGlobal);
        }
    }

    /**
     * Requires no operator invocations or random draws for the empty population with zero requested offspring.
     */
    @Test
    void emptyPopulationAndZeroOffspringConsumeNoRandomness() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);
        AtomicInteger crossoverCalls = new AtomicInteger();
        AtomicInteger mutationCalls = new AtomicInteger();
        Recombination recombination = new Recombination(random);
        recombination.configure(countingCrossover(crossoverCalls), 0.5, countingMutation(mutationCalls));

        recombination.apply(PopulationFactory.create(0, 8), 0, 1, 0);

        assertThat(crossoverCalls.get()).isZero();
        assertThat(mutationCalls.get()).isZero();
        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    /**
     * Requests one offspring and requires one mutation without shuffle or crossover gates, preserving untouched suffix identities.
     */
    @Test
    void singletonPrefixIsMutatedOnceWithoutShuffleOrGateDraws() {
        Population population = genePopulation(10, 11, 12);
        Individual[] originals = population.getAll().toArray(new Individual[0]);
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);
        AtomicInteger crossoverCalls = new AtomicInteger();
        List<Integer> mutationInputs = new ArrayList<>();

        Recombination recombination = new Recombination(random);
        recombination.configure(countingCrossover(crossoverCalls), 0.5,
                recordingMutation(mutationInputs));
        recombination.apply(population, 0, 10, 1);

        assertThat(crossoverCalls.get()).isZero();
        assertThat(mutationInputs).containsExactly(10);
        assertThat(population.get(0).needsEvaluation()).isTrue();
        assertThat(population.get(1)).isSameAs(originals[1]);
        assertThat(population.get(2)).isSameAs(originals[2]);
        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    /**
     * Requests three offspring and requires one gate, two shuffles of length three, mutation order [1,2,0], and unchanged suffix members.
     */
    @Test
    void oddPrefixGatesFloorHalfPairsAndMutatesEveryPrefixIndividual() {
        Population population = genePopulation(0, 1, 2, 3, 4);
        Individual[] originals = population.getAll().toArray(new Individual[0]);
        RecordingRandom random = new RecordingRandom(new double[]{0.9}, new int[]{0, 0, 0, 0});
        AtomicInteger crossoverCalls = new AtomicInteger();
        List<Integer> mutationInputs = new ArrayList<>();

        Recombination recombination = new Recombination(random);
        recombination.configure(countingCrossover(crossoverCalls), 0.5,
                recordingMutation(mutationInputs));
        recombination.apply(population, 0, 10, 3);

        assertThat(crossoverCalls.get()).isZero();
        assertThat(mutationInputs).containsExactly(1, 2, 0);
        assertThat(population.get(3)).isSameAs(originals[3]);
        assertThat(population.get(4)).isSameAs(originals[4]);
        assertThat(population.get(3).needsEvaluation()).isFalse();
        random.assertDoubleConsumption(1);
        random.assertIntConsumption(4);
        random.assertRequestedBounds(3, 2, 3, 2);
    }

    /**
     * Checks rate zero still consumes one gate per pair but calls no crossover operators.
     */
    @Test
    void crossoverRateZeroConsumesGateDrawsWithoutCrossing() {
        assertCrossoverRateConsumption(0.0, 0);
    }

    /**
     * Checks rate one consumes the same gate/shuffle counts and crosses both pairs.
     */
    @Test
    void crossoverRateOneConsumesGateDrawsAndCrossesEveryPair() {
        assertCrossoverRateConsumption(1.0, 2);
    }

    /**
     * Checks the overload without explicit offspring count mutates all three population slots, consuming one gate and four shuffle draws.
     */
    @Test
    void overloadWithoutOffspringCountUsesWholePopulation() {
        Population population = genePopulation(0, 1, 2);
        RecordingRandom random = new RecordingRandom(new double[]{0.9}, new int[]{0, 0, 0, 0});
        AtomicInteger mutationCalls = new AtomicInteger();

        Recombination recombination = new Recombination(random);
        recombination.configure(countingCrossover(new AtomicInteger()), 0.5,
                countingMutation(mutationCalls));
        recombination.apply(population, 0, 10);

        assertThat(mutationCalls.get()).isEqualTo(3);
        random.assertDoubleConsumption(1);
        random.assertIntConsumption(4);
    }

    /**
     * Requires the injected constructor to reject a null source immediately.
     */
    @Test
    void rejectsNullInjectedGeneratorImmediately() {
        assertThatThrownBy(() -> new Recombination(null))
                .isInstanceOf(NullPointerException.class);
    }

    /**
     * Requires unconfigured use to fail before consuming any supplied randomness.
     */
    @Test
    void unconfiguredInjectedUseRejectedWithoutRandomness() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);
        Recombination recombination = new Recombination(random);

        assertThatThrownBy(() -> recombination.apply(genePopulation(1, 2), 0, 1, 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("configured");
        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    /**
     * Rejects negative or excessive offspring counts and a null population without drawing.
     */
    @Test
    void invalidOffspringCountAndNullPopulationRejectedWithoutRandomness() {
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);
        Recombination recombination = new Recombination(random);
        recombination.configure(countingCrossover(new AtomicInteger()), 0.5,
                countingMutation(new AtomicInteger()));

        assertThatThrownBy(() -> recombination.apply(genePopulation(1, 2, 3), 0, 1, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> recombination.apply(genePopulation(1, 2, 3), 0, 1, 4))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> recombination.apply(null, 0, 1, 0))
                .isInstanceOf(NullPointerException.class);
        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    /**
     * Creates inconsistent logical genome widths and requires rejection before mutation, replacing any member, or drawing randomness.
     */
    @Test
    void malformedPopulationRejectedWithoutRandomnessOrChanges() {
        Population population = genePopulation(1, 2);
        ((SimpleIndividual) population.get(1)).setGeneLength(16);
        Individual[] originals = population.getAll().toArray(new Individual[0]);
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[0], new int[0]);
        AtomicInteger mutationCalls = new AtomicInteger();

        Recombination recombination = new Recombination(random);
        recombination.configure(countingCrossover(new AtomicInteger()), 0.5,
                countingMutation(mutationCalls));

        assertThatThrownBy(() -> recombination.apply(population, 0, 1, 2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("gene lengths");
        assertThat(mutationCalls.get()).isZero();
        assertThat(population.get(0)).isSameAs(originals[0]);
        assertThat(population.get(1)).isSameAs(originals[1]);
        random.assertDoubleConsumption(0);
        random.assertIntConsumption(0);
    }

    /**
     * Checks a four-member prefix at the specified rate with two gate draws and six integer draws; compares actual crossover calls with the expected count.
     * @param rate configured crossover probability
     * @param expectedCrossovers expected number of pair crossovers
     */
    private static void assertCrossoverRateConsumption(double rate, int expectedCrossovers) {
        Population population = genePopulation(0, 1, 2, 3);
        RecordingRandom random = new RecordingRandom(new double[]{0.0, 0.999}, new int[]{0, 0, 0, 0, 0, 0});
        AtomicInteger crossoverCalls = new AtomicInteger();

        Recombination recombination = new Recombination(random);
        recombination.configure(countingCrossover(crossoverCalls), rate, countingMutation(new AtomicInteger()));
        recombination.apply(population, 0, 10, 4);

        assertThat(crossoverCalls.get()).isEqualTo(expectedCrossovers);
        random.assertDoubleConsumption(2);
        random.assertIntConsumption(6);
    }

    /**
     * Constructs and configures a fresh legacy global-stream pipeline.
     * @return configured pipeline
     */
    private static Recombination legacyPipeline() {
        Recombination recombination = new Recombination();
        configureLegacy(recombination);
        return recombination;
    }

    /**
     * Configures the supplied pipeline with legacy one-point crossover and bit-flip mutation at the fixed fixture rates and width.
     * @param recombination pipeline to configure
     */
    private static void configureLegacy(Recombination recombination) {
        recombination.configure(
                CrossoverFactory.create("onepoint", GENE_LENGTH),
                CROSSOVER_RATE,
                MutationFactory.create("bitflip", MUTATION_RATE, GENE_LENGTH, false));
    }

    /**
     * Constructs all three components using the same supplied stateful RNG.
     * @param random caller-owned source
     * @return configured injected pipeline
     */
    private static Recombination injectedRecombination(StatefulRandom random) {
        Recombination recombination = new Recombination(random);
        recombination.configure(
                CrossoverFactory.create("onepoint", GENE_LENGTH, random),
                CROSSOVER_RATE,
                MutationFactory.create("bitflip", MUTATION_RATE, GENE_LENGTH, false, random));
        return recombination;
    }

    /**
     * Creates five clean 13-bit individuals with fixed packed bytes and cached fitness equal to slot index.
     * @return frozen-oracle input population
     */
    private static Population oraclePopulation() {
        byte[][] genes = {
                {0x00, 0x00},
                {(byte) 0xff, 0x1f},
                {0x55, 0x05},
                {(byte) 0xaa, 0x0a},
                {0x7f, 0x01}};
        Population population = PopulationFactory.create(genes.length, GENE_LENGTH);
        for (int i = 0; i < genes.length; i++) {
            setIndividual(population.get(i), genes[i]);
            population.get(i).setFitness(i);
        }
        return population;
    }

    /**
     * Creates clean eight-bit candidates with the given first-byte values.
     * @param firstGeneBytes packed byte values
     * @return fixture population
     */
    private static Population genePopulation(int... firstGeneBytes) {
        Population population = PopulationFactory.create(firstGeneBytes.length, 8);
        for (int i = 0; i < firstGeneBytes.length; i++) {
            setIndividual(population.get(i), new byte[]{(byte) firstGeneBytes[i]});
        }
        return population;
    }

    /**
     * Checks unsigned genome bytes, retained cached fitness values and dirty flags for four offspring and one untouched suffix member.
     * @param population result to inspect
     * @param expectedGenes frozen genome oracle
     */
    private static void assertOracle(Population population, int[][] expectedGenes) {
        for (int i = 0; i < expectedGenes.length; i++) {
            assertThat(unsigned(population.get(i).getGene())).containsExactly(expectedGenes[i]);
            assertThat(population.get(i).getFitness()).isEqualTo((double) i);
        }
        assertThat(dirtyFlags(population)).containsExactly(true, true, true, true, false);
    }

    /**
     * Collects each packed genome as a detached list of unsigned byte values.
     * @param population source population
     * @return slot-ordered genome lists
     */
    private static List<List<Integer>> unsignedGenes(Population population) {
        List<List<Integer>> result = new ArrayList<>();
        for (Individual individual : population.getAll()) {
            List<Integer> values = new ArrayList<>();
            for (int value : unsigned(individual.getGene())) {
                values.add(value);
            }
            result.add(values);
        }
        return result;
    }

    /**
     * Collects first packed byte of each candidate as an unsigned integer.
     * @param population source population
     * @return slot-ordered byte values
     */
    private static List<Integer> unsignedFirstGene(Population population) {
        List<Integer> values = new ArrayList<>();
        for (Individual individual : population.getAll()) {
            values.add(Byte.toUnsignedInt(individual.getGene()[0]));
        }
        return values;
    }

    /**
     * Collects cached dirty evaluation flags in population order.
     * @param population source population
     * @return flags in slot order
     */
    private static List<Boolean> dirtyFlags(Population population) {
        List<Boolean> flags = new ArrayList<>();
        for (Individual individual : population.getAll()) {
            flags.add(individual.needsEvaluation());
        }
        return flags;
    }

    /**
     * Converts all signed Java bytes to unsigned integer values without modifying the input.
     * @param gene packed bytes
     * @return detached unsigned array
     */
    private static int[] unsigned(byte[] gene) {
        int[] values = new int[gene.length];
        for (int i = 0; i < gene.length; i++) {
            values[i] = Byte.toUnsignedInt(gene[i]);
        }
        return values;
    }

    /**
     * Creates a crossover fixture recording input first bytes and invocation count, flipping logical bit four of both supplied candidates and returning them.
     * @param inputs trace destination
     * @param calls invocation counter
     * @return instrumented operator
     */
    private static Crossover recordingCrossover(List<Integer> inputs, AtomicInteger calls) {
        return (parent1, parent2) -> {
            calls.incrementAndGet();
            inputs.add(Byte.toUnsignedInt(parent1.getGene()[0]));
            inputs.add(Byte.toUnsignedInt(parent2.getGene()[0]));
            parent1.flipBit(4);
            parent2.flipBit(4);
            return new Individual[]{parent1, parent2};
        };
    }

    /**
     * Creates a crossover fixture counting calls and returning its supplied candidate references unchanged.
     * @param calls invocation counter
     * @return counting crossover
     */
    private static Crossover countingCrossover(AtomicInteger calls) {
        return (parent1, parent2) -> {
            calls.incrementAndGet();
            return new Individual[]{parent1, parent2};
        };
    }

    /**
     * Creates a mutation fixture recording the first packed byte and flipping logical bit five in place.
     * @param inputs trace destination
     * @return instrumented mutation
     */
    private static Mutation recordingMutation(List<Integer> inputs) {
        return individual -> {
            inputs.add(Byte.toUnsignedInt(individual.getGene()[0]));
            individual.flipBit(5);
            return individual;
        };
    }

    /**
     * Creates a mutation fixture counting invocations without modifying its input.
     * @param calls invocation counter
     * @return counting mutation
     */
    private static Mutation countingMutation(AtomicInteger calls) {
        return individual -> {
            calls.incrementAndGet();
            return individual;
        };
    }

    /**
     * Installs supplied packed bytes, cached fitness zero and a clean evaluation flag.
     * @param individual fixture member
     * @param gene packed bytes
     */
    private static void setIndividual(Individual individual, byte[] gene) {
        individual.setGene(gene);
        individual.setFitness(0.0);
        individual.setNeedsEvaluation(false);
    }

    /**
     * Extends the bounded-integer and uniform script fixture with an interleaved event trace.
     */
    private static final class RecordingRandom extends ScriptedRandomGenerator {

        /**
         * Successful random draw events in chronological order.
         */
        private final List<String> events = new ArrayList<>();

        /**
         * Passes scripts to the base fixture for defensive storage.
         * @param doubles scripted uniforms
         * @param ints scripted bounded integers
         */
        RecordingRandom(double[] doubles, int[] ints) {
            super(doubles, ints);
        }

        /**
         * Delegates a uniform draw and records D only after success.
         * @return next uniform
         */
        @Override
        public double nextDouble() {
            double value = super.nextDouble();
            events.add("D");
            return value;
        }

        /**
         * Delegates a bounded integer draw and records its requested bound only after success.
         * @param bound exclusive positive upper bound
         * @return next scripted integer
         */
        @Override
        public int nextInt(int bound) {
            int value = super.nextInt(bound);
            events.add("I(" + bound + ")");
            return value;
        }
    }
}
