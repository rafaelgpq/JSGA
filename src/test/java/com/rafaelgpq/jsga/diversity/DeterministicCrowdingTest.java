package com.rafaelgpq.jsga.diversity;

import com.rafaelgpq.jsga.diversity.DeterministicCrowding.Result;
import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.model.SimpleIndividual;
import com.rafaelgpq.jsga.model.SimplePopulation;
import com.rafaelgpq.jsga.problem.MaxOnesProblem;
import com.rafaelgpq.jsga.problem.Problem;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.recombine.crossover.Crossover;
import com.rafaelgpq.jsga.recombine.crossover.CrossoverFactory;
import com.rafaelgpq.jsga.recombine.mutation.Mutation;
import com.rafaelgpq.jsga.recombine.mutation.MutationFactory;
import com.rafaelgpq.jsga.selection.ScriptedRandomGenerator;
import com.rafaelgpq.jsga.util.DebugUtils;
import com.rafaelgpq.jsga.util.RandomUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Deterministic crowding regression tests with literal Hamming-matching and objective oracles, strict random scripts, independent offspring ownership, malformed state rejection and real seeded operator compatibility. Locks the shared global RNG.
 */
@ResourceLock("com.rafaelgpq.jsga.util.RandomUtils")
class DeterministicCrowdingTest {
    /**
     * Packed MaxOnes objective used for literal negative one-count scores.
     */
    private static final Problem MAX_ONES = new MaxOnesProblem();
    /**
     * Fail-fast crossover fixture; any invocation indicates an unexpected call.
     */
    private static final Crossover UNEXPECTED_CROSSOVER = (a, b) -> {
        throw new AssertionError("Crossover should not run.");
    };
    /**
     * Fail-fast mutation fixture; any invocation indicates an unexpected call.
     */
    private static final Mutation UNEXPECTED_MUTATION = child -> {
        throw new AssertionError("Mutation should not run.");
    };
    /**
     * Fail-fast objective fixture; any invocation indicates an unexpected call.
     */
    private static final Problem UNEXPECTED_OBJECTIVE = (gene, length) -> {
        throw new AssertionError("Objective should not run.");
    };

    /**
     * Reverses the same two children to force direct and crossed matching; both must retain winners in the matched parent slots as 1000 and 1111 with two objective evaluations.
     */
    @Test
    void directAndCrossedAssignmentsKeepWinnersInTheirMatchedParentSlots() {
        // With parents 0000/1111, direct costs are 2 vs 6 for 1000/0111,
        // and 6 vs 2 when their order is reversed. Only the child near 0000 wins.
        Result direct = pair("0000", "1111", "1000", "0111");
        Result crossed = pair("0000", "1111", "0111", "1000");
        assertSurvivors(direct, "1000", "1111");
        assertSurvivors(crossed, "1000", "1111");
        assertThat(direct.evaluations()).isEqualTo(2);
        assertThat(crossed.evaluations()).isEqualTo(2);
    }

    /**
     * Constructs a matching-distance tie of five, requiring direct assignment, and a raw-fitness tie that retains the second parent's detached copy including its adjusted score 84 and raw score minus two.
     */
    @Test
    void equalDistanceUsesDirectPairingAndEqualRawFitnessKeepsTheParent() {
        // Both assignments cost 5. Under direct pairing 1011 beats 0000,
        // and 0110 ties 1100. The crossed assignment would replace both parents.
        Individual first = parent("0000");
        Individual second = parent("1100");
        second.setFitness(84.0);
        Result result = DeterministicCrowding.evolve(population(first, second),
                (a, b) -> new Individual[]{parent("1011"), parent("0110")},
                1, child -> child, MAX_ONES, pairRandom());
        assertSurvivors(result, "1011", "1100");
        assertThat(result.evaluations()).isEqualTo(2);
        assertThat(result.survivors().get(1).getFitness()).isEqualTo(84.0);
        assertThat(result.survivors().get(1).getRawFitness()).isEqualTo(-2.0);
        assertThat(result.survivors().get(1)).isNotSameAs(second);
    }

    /**
     * Sets misleading adjusted parent scores to verify that each child competes against its matched parent's raw objective; both can win independently, with two evaluations.
     */
    @Test
    void bothChildrenCanWinIndependentlyUsingRawRatherThanAdjustedScores() {
        Individual first = parent("0000");
        Individual second = parent("1110");
        first.setFitness(-100);
        second.setFitness(-100);
        Result result = DeterministicCrowding.evolve(population(first, second),
                (a, b) -> new Individual[]{parent("1000"), parent("1111")},
                1, child -> child, MAX_ONES, pairRandom());
        assertSurvivors(result, "1000", "1111");
        assertThat(result.evaluations()).isEqualTo(2);
        assertThat(result.survivors().get(0).getRawFitness()).isEqualTo(-1);
        assertThat(result.survivors().get(1).getFitness()).isEqualTo(-4);
    }

    /**
     * Uses nine-bit genomes whose padding would reverse the matching if counted; requires logical-bit matching and expected survivors and raw scores, preserving original parent padding.
     */
    @Test
    void nineBitMatchingIgnoresPaddingThatWouldReverseTheAssignment() {
        Individual first = parent("000000000");
        first.getGene()[1] = (byte) 0xfe;
        Individual second = parent("100000001");
        Individual firstChild = parent("010000000");
        Individual secondChild = parent("110000001");
        secondChild.getGene()[1] = (byte) 0xff;
        // Logical direct/crossed costs are 2/6. Counting pad bits would give 16/6.
        Result result = DeterministicCrowding.evolve(population(first, second),
                (a, b) -> new Individual[]{firstChild, secondChild}, 1, child -> child, MAX_ONES, pairRandom());
        assertSurvivors(result, "010000000", "110000001");
        assertThat(result.evaluations()).isEqualTo(2);
        assertThat(result.survivors().get(0).getRawFitness()).isEqualTo(-1);
        assertThat(result.survivors().get(1).getRawFitness()).isEqualTo(-3);
        assertThat(first.getGene()[1]).isEqualTo((byte) 0xfe);
    }

    /**
     * Asserts the exact interleaved shuffle, gate, crossover, mutation and evaluation trace for five parents, four evaluations, and a detached untouched odd-slot record retaining packed byte F2 and its raw and adjusted scores; original members remain unchanged.
     */
    @Test
    void shuffleAndCallbacksFollowExactOrderAndTheOddSlotIsUntouched() {
        List<String> trace = new ArrayList<>();
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(
                new double[]{0.5, 0.1, 0.2, 0.25, 0.3, 0.4}, new int[]{1, 2, 0, 1, 1}) {
            @Override
            public int nextInt(int bound) {
                int value = super.nextInt(bound);
                trace.add("int(" + bound + ")=" + value);
                return value;
            }

            @Override
            public double nextDouble() {
                double value = super.nextDouble();
                trace.add("double=" + value);
                return value;
            }
        };
        Individual odd = parent("0100");
        odd.getGene()[0] |= (byte) 0xf0;
        odd.setFitness(19);
        Population parents = population(parent("0000"), odd, parent("1111"), parent("1000"), parent("0011"));
        Result result = DeterministicCrowding.evolve(parents, (a, b) -> {
            trace.add("cross " + genome(a) + "/" + genome(b));
            random.nextInt(3);
            return new Individual[]{parent("1100"), parent("0111")};
        }, 0.5, child -> {
            trace.add("mutate " + genome(child));
            random.nextDouble();
            return child;
        }, (gene, length) -> {
            trace.add("evaluate " + DebugUtils.toBinaryString(gene, length));
            return MAX_ONES.evaluate(gene, length);
        }, random);

        // Fisher–Yates yields [3,4,0,2,1]. The equality gate skips the first pair's crossover.
        assertThat(trace).containsExactly("int(5)=1", "int(4)=2", "int(3)=0", "int(2)=1",
                "double=0.5", "mutate 1000", "double=0.1", "mutate 0011", "double=0.2",
                "evaluate 1000", "evaluate 0011",
                "double=0.25", "cross 0000/1111", "int(3)=1", "mutate 1100", "double=0.3",
                "mutate 0111", "double=0.4", "evaluate 1100", "evaluate 0111");
        assertSurvivors(result, "1100", "0100", "1111", "1000", "0011");
        assertThat(result.evaluations()).isEqualTo(4);
        Individual retained = result.survivors().get(1);
        assertThat(retained).isNotSameAs(odd);
        assertThat(retained.getGene()).containsExactly((byte) 0xf2);
        assertThat(retained.getGene()).isNotSameAs(odd.getGene());
        assertThat(retained.getFitness()).isEqualTo(19);
        assertThat(retained.getRawFitness()).isEqualTo(-1);
        assertThat(parents.getAll()).extracting(DeterministicCrowdingTest::genome)
                .containsExactly("0000", "0100", "1111", "1000", "0011");
    }

    /**
     * Requires a zero crossover rate still to consume one gate draw, evaluate both unchanged children exactly once, and return clean original-genome survivors.
     */
    @Test
    void zeroRateStillGatesOnceAndEvaluatesUnchangedChildrenExactlyOnceEach() {
        List<String> calls = new ArrayList<>();
        ScriptedRandomGenerator random = new ScriptedRandomGenerator(new double[]{0}, new int[]{1});
        Result result = DeterministicCrowding.evolve(population(parent("1010"), parent("0101")),
                UNEXPECTED_CROSSOVER, 0, child -> child, (gene, length) -> {
                    calls.add(DebugUtils.toBinaryString(gene, length));
                    return MAX_ONES.evaluate(gene, length);
                }, random);
        assertSurvivors(result, "1010", "0101");
        assertThat(calls).containsExactly("1010", "0101");
        assertThat(result.evaluations()).isEqualTo(2);
        random.assertRequestedBounds(2);
        random.assertDoubleConsumption(1);
    }

    /**
     * Uses repeated parent references and reused operator results to require independently owned survivor records and arrays and distinct mutation inputs, with unchanged shared parent and original child.
     */
    @Test
    void repeatedReferencesAndReusedOperatorResultsBecomeIndependentSlots() {
        Individual sharedParent = parent("0000");
        Individual reusable = parent("0000");
        List<Individual> mutationInputs = new ArrayList<>();
        Population parents = population(sharedParent, sharedParent);
        Result result = DeterministicCrowding.evolve(parents, (a, b) -> {
            assertThat(a).isNotSameAs(b).isNotSameAs(sharedParent);
            assertThat(a.getGene()).isNotSameAs(b.getGene()).isNotSameAs(sharedParent.getGene());
            return new Individual[]{a, a};
        }, 1, child -> {
            assertThat(genome(child)).isEqualTo("0000");
            child.flipBit(0);
            mutationInputs.add(child);
            reusable.getGene()[0] = (byte) mutationInputs.size();
            return reusable;
        }, (gene, length) -> {
            double score = MAX_ONES.evaluate(gene, length);
            gene[0] = 0; // The evaluator's staging buffer is isolated from the survivor.
            return score;
        }, pairRandom());
        assertThat(mutationInputs.get(0)).isNotSameAs(mutationInputs.get(1));
        assertSurvivors(result, "1000", "0100");
        assertThat(result.evaluations()).isEqualTo(2);
        assertThat(result.survivors().get(0).getGene()).isNotSameAs(result.survivors().get(1).getGene());
        result.survivors().get(0).flipBit(0);
        reusable.flipBit(2);
        assertThat(genome(result.survivors().get(1))).isEqualTo("0100");
        assertThat(genome(sharedParent)).isEqualTo("0000");
        assertThat(parents.get(0)).isSameAs(parents.get(1));
    }

    /**
     * Requires a singleton to return a detached, byte-identical genome with unchanged raw and adjusted fitness, no objective evaluations and no callbacks.
     */
    @Test
    void singletonReturnsADetachedUnchangedRecordWithoutAnyCalls() {
        Individual member = parent("100");
        member.setFitness(7);
        member.getGene()[0] |= (byte) 0xf8;
        Result result = DeterministicCrowding.evolve(population(member), UNEXPECTED_CROSSOVER, 1,
                UNEXPECTED_MUTATION, UNEXPECTED_OBJECTIVE, noDraws());
        assertThat(result.evaluations()).isZero();
        assertSurvivors(result, "100");
        Individual survivor = result.survivors().get(0);
        assertThat(survivor).isNotSameAs(member);
        assertThat(survivor.getGene()).isNotSameAs(member.getGene()).containsExactly((byte) 0xf9);
        assertThat(survivor.getFitness()).isEqualTo(7);
        assertThat(survivor.getRawFitness()).isEqualTo(-1);
    }

    /**
     * Rejects empty, malformed, inconsistent-width, dirty, nonfinite and null parent inputs and invalid rates before random draws or callback execution.
     */
    @Test
    void invalidParentsAndRatesFailBeforeDrawingOrCallingAnyOperators() {
        Individual clean = parent("0100");
        Individual dirty = parent("0010");
        dirty.setNeedsEvaluation(true);
        Individual badRaw = parent("1010");
        badRaw.setRawFitness(Double.NaN);
        Individual badCurrent = parent("0100");
        badCurrent.setFitness(Double.NEGATIVE_INFINITY);
        Individual badShape = parent("1111");
        badShape.setGene(new byte[2]);
        assertInvalid(population(), 1, "must not be empty");
        assertInvalid(population(new SimpleIndividual()), 1, "greater than zero");
        assertInvalid(population(clean, parent("001")), 1, "genome length and shape");
        assertInvalid(population(clean, badShape), 1, "genome length and shape");
        assertInvalid(population(clean, dirty), 1, "finite evaluated fitness");
        assertInvalid(population(clean, badRaw), 1, "finite evaluated fitness");
        assertInvalid(population(clean, badCurrent), 1, "finite evaluated fitness");
        assertInvalid(population(clean, clean), Double.NaN, "Crossover rate");
        assertInvalid(population(clean, clean), 1.01, "Crossover rate");
        assertThatThrownBy(() -> DeterministicCrowding.evolve(population(clean, null),
                UNEXPECTED_CROSSOVER, 1, UNEXPECTED_MUTATION, UNEXPECTED_OBJECTIVE, noDraws()))
                .isInstanceOf(NullPointerException.class);
    }

    /**
     * Rejects a wrong child count, null child, mutation changing genome width and nonfinite child score; checks the two attempted evaluations in order and unchanged clean original population.
     */
    @Test
    void rejectsInvalidOperatorOutputsAndNonfiniteChildScores() {
        Population input = population(parent("0000"), parent("1111"));
        assertThatThrownBy(() -> DeterministicCrowding.evolve(input, (a, b) -> new Individual[]{a}, 1,
                UNEXPECTED_MUTATION, UNEXPECTED_OBJECTIVE, pairRandom()))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("exactly two");
        assertThatThrownBy(() -> DeterministicCrowding.evolve(input, (a, b) -> new Individual[]{a, null}, 1,
                UNEXPECTED_MUTATION, UNEXPECTED_OBJECTIVE, pairRandom())).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> DeterministicCrowding.evolve(input, (a, b) -> new Individual[]{a, b}, 1,
                child -> parent("111"), UNEXPECTED_OBJECTIVE, pairRandom()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("genome length");
        List<String> evaluated = new ArrayList<>();
        assertThatThrownBy(() -> DeterministicCrowding.evolve(input, (a, b) -> new Individual[]{a, b}, 1,
                child -> child, (gene, length) -> {
                    String genome = DebugUtils.toBinaryString(gene, length);
                    evaluated.add(genome);
                    return "1111".equals(genome) ? Double.POSITIVE_INFINITY : 0;
                }, pairRandom()))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("finite");
        assertThat(evaluated).containsExactly("0000", "1111");
        assertThat(input.getAll()).extracting(DeterministicCrowdingTest::genome).containsExactly("0000", "1111");
        assertThat(input.getAll()).noneMatch(Individual::needsEvaluation);
    }

    /**
     * Runs real one-point crossover and bit-flip mutation with a seed-73 stream under two unrelated global seeds; requires literal four-child evaluation order, four survivors, four evaluations and 41 primitive draws with exact final RNG words, preserving the global stream.
     */
    @Test
    void seededRealCrossoverMutationAndEvaluatorMatchLiteralSurvivorsAndLeaveGlobalRngUntouched() {
        long[] original = RandomUtils.snapshot();
        try {
            for (long unrelatedSeed : new long[]{79, 501}) {
                RandomUtils.initialize(unrelatedSeed);
                RandomUtils.nextGaussian();
                long[] global = RandomUtils.snapshot();
                StatefulRandom random = new StatefulRandom(73);
                Population input = population(parent("0000"), parent("0110"), parent("1110"), parent("1000"));
                List<String> observed = new ArrayList<>();
                Result result = DeterministicCrowding.evolve(input, CrossoverFactory.create("onepoint", 4, random), 1,
                        MutationFactory.create("bitflip", 0.25, 4, false, random), (gene, length) -> {
                            observed.add(DebugUtils.toBinaryString(gene, length));
                            return MAX_ONES.evaluate(gene, length);
                        }, random);
                assertThat(observed).containsExactly("0100", "0010", "0101", "1010");
                assertSurvivors(result, "0101", "0110", "1110", "1010");
                assertThat(result.evaluations()).isEqualTo(4);
                assertThat(random.snapshot()).containsExactly(6260705749512347558L, 41, 0, 0);
                assertThat(RandomUtils.snapshot()).containsExactly(global);
            }
        } finally {
            RandomUtils.restore(original);
        }
        System.out.println("Seed 73: children [0100,0010,0101,1010], survivors [0101,0110,1110,1010], "
                + "4 evaluations, RNG [6260705749512347558,41,0,0]");
    }

    /**
     * Runs a two-parent fixture with prescribed children, identity mutation and a fixed draw script.
     * @param first first parent genome
     * @param second second parent genome
     * @param childOne first child genome
     * @param childTwo second child genome
     * @return crowding result
     */
    private static Result pair(String first, String second, String childOne, String childTwo) {
        return DeterministicCrowding.evolve(population(parent(first), parent(second)),
                (a, b) -> new Individual[]{parent(childOne), parent(childTwo)}, 1, child -> child, MAX_ONES,
                pairRandom());
    }

    /**
     * Requires invalid parent state or rate to throw a descriptive illegal-argument exception without callbacks or draws.
     * @param input population fixture
     * @param rate supplied crossover rate
     * @param message required diagnostic substring
     */
    private static void assertInvalid(Population input, double rate, String message) {
        assertThatThrownBy(() -> DeterministicCrowding.evolve(input, UNEXPECTED_CROSSOVER, rate,
                UNEXPECTED_MUTATION, UNEXPECTED_OBJECTIVE, noDraws())).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining(message);
    }

    /**
     * Checks exact logical genomes in survivor-slot order and absence of dirty evaluation flags.
     * @param result observed result
     * @param genomes expected logical genomes
     */
    private static void assertSurvivors(Result result, String... genomes) {
        assertThat(result.survivors().getAll()).extracting(DeterministicCrowdingTest::genome).containsExactly(genomes);
        assertThat(result.survivors().getAll()).noneMatch(Individual::needsEvaluation);
    }

    /**
     * Wraps supplied individual references in a simple population, retaining intentional aliases in the fixture.
     * @param members members in slot order
     * @return population fixture
     */
    private static Population population(Individual... members) {
        return new SimplePopulation(Arrays.asList(members));
    }

    /**
     * Supplies one bounded shuffle draw of one and one uniform gate of 0.75.
     * @return strict two-parent script
     */
    private static ScriptedRandomGenerator pairRandom() {
        return new ScriptedRandomGenerator(new double[]{0.75}, new int[]{1});
    }

    /**
     * Creates a strict empty draw script for fail-fast paths.
     * @return script with no permitted draws
     */
    private static ScriptedRandomGenerator noDraws() {
        return new ScriptedRandomGenerator(new double[0]);
    }

    /**
     * Packs the supplied logical string in least-significant-bit-first order, assigns negative one-count raw and adjusted scores and marks the record clean.
     * @param bits logical genome
     * @return clean parent fixture
     */
    private static Individual parent(String bits) {
        byte[] gene = new byte[(bits.length() + 7) / Byte.SIZE];
        int score = 0;
        for (int bit = 0; bit < bits.length(); bit++) {
            if (bits.charAt(bit) == '1') {
                gene[bit / Byte.SIZE] |= (byte) (1 << (bit % Byte.SIZE));
                score--;
            }
        }
        Individual parent = new SimpleIndividual(gene, bits.length());
        parent.setRawFitness(score);
        parent.setFitness(score);
        parent.setNeedsEvaluation(false);
        return parent;
    }

    /**
     * Converts the logical genome to a bit string without packed padding.
     * @param individual source individual
     * @return logical genome string
     */
    private static String genome(Individual individual) {
        return DebugUtils.toBinaryString(individual.getGene(), individual.getGeneLength());
    }
}
