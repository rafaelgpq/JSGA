package com.rafaelgpq.jsga.optimization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.rafaelgpq.jsga.optimization.selection.ParentSampler;
import com.rafaelgpq.jsga.optimization.selection.ParentSelection;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Tests the optimizer parent-selection injection boundary, immutable fitness snapshots, lazy selection, random-stream ownership and failure propagation using literal seeded traces.
 */
class GeneticAlgorithmParentSelectionTest {
    /**
     * Scripted zero-based parent indices for three offspring, reset on each preparation.
     */
    private static final int[] PICKS = {3, 0, 2, 1, 3, 2};

    /**
     * Creates a seed-42, four-member, size-three tournament configuration with zero mutation rate.
     * @param generations generation limit
     * @param crossover crossover probability
     * @return fixture configuration
     */
    private static OptimizationConfig config(int generations, double crossover) {
        return new OptimizationConfig(4, generations, 3, crossover, 0.0, 42L);
    }

    /**
     * For both objective directions and three solve overloads, pins parent IDs, one generation, seven evaluations and next RNG long -4613416830416070574. This detects unintended changes in default selection or draw order.
     */
    @Test
    void allOverloadsPreserveTheLiteralDefaultTraceAndRandomSentinel() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int mode = 0; mode < 3; mode++) {
                Fixture f = new Fixture(direction);
                OptimizationResult<Candidate> result;
                if (mode == 0) {
                    result = new GeneticAlgorithm().solve(f, config(1, 1.0));
                } else if (mode == 1) {
                    result = new GeneticAlgorithm().solve(f, config(1, 1.0), f::cross, f::mutateChild);
                } else {
                    result = new GeneticAlgorithm().solve(f, config(1, 1.0), f::cross, f::mutateChild,
                            new TournamentParentSelection(3));
                }
                assertThat(f.parents).containsExactlyElementsOf(direction == ObjectiveDirection.MINIMIZE
                        ? List.of(1, 1, 1, 2, 2, 1) : List.of(3, 4, 4, 2, 4, 4));
                assertThat(f.random().nextLong()).isEqualTo(-4613416830416070574L);
                assertResult(result, direction == ObjectiveDirection.MINIMIZE ? 1 : 4, 1, 7);
            }
        }
    }

    /**
     * Explicit selection and variation must produce parents 4,1,3,2,4,3 and one prepare followed by three select-select-cross-mutate sequences. Checks raw score snapshot, six picks, three zero rates, result and next-long sentinel 5111195811822994797.
     */
    @Test
    void suppliedSelectionAndVariationOverrideDefaultsWithLazyEvents() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            Fixture f = new Fixture(direction);
            f.rejectLegacy = true;
            List<List<Double>> snapshots = new ArrayList<>();
            List<Long> counts = new ArrayList<>();
            OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(
                    f, config(1, 1.0), f::cross, f::mutateChild, scripted(f, snapshots, counts));
            assertThat(f.parents).containsExactly(4, 1, 3, 2, 4, 3);
            assertThat(f.events).containsExactly("P", "S", "S", "C", "M", "S", "S", "C", "M", "S", "S", "C", "M");
            assertThat(snapshots).containsExactly(List.of(1.0, 2.0, 3.0, 4.0));
            assertThat(counts).containsExactly(6L);
            assertThat(f.mutationRates).containsExactly(0.0, 0.0, 0.0);
            assertResult(result, direction == ObjectiveDirection.MINIMIZE ? 1 : 4, 1, 7);
            assertThat(f.random().nextLong()).isEqualTo(5111195811822994797L);
        }
    }

    /**
     * At zero crossover, the supplied crossover must not run; mutation inputs remain 4,3,4. Requires one prepare and three select-select-mutate sequences, seven calls and the unchanged three-gate RNG sentinel.
     */
    @Test
    void zeroCrossoverStillSamplesBothParentsAndDrawsEachGate() {
        Fixture f = new Fixture(ObjectiveDirection.MINIMIZE);
        f.rejectLegacy = true;
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(1, 0.0),
                (a, b, r) -> {
                    throw new AssertionError("Crossover called at rate zero");
                },
                f::mutateChild, scripted(f, new ArrayList<>(), new ArrayList<>()));
        assertThat(f.parents).isEmpty();
        assertThat(f.mutationInputs).containsExactly(4, 3, 4);
        assertThat(f.mutationRates).containsExactly(0.0, 0.0, 0.0);
        assertThat(f.events).containsExactly("P", "S", "S", "M", "S", "S", "M", "S", "S", "M");
        assertThat(f.random().nextLong()).isEqualTo(5111195811822994797L);
        assertResult(result, 1, 1, 7);
    }

    /**
     * For both directions and two generations, requires fresh snapshots [1,2,3,4] then [elite,10,11,12], immutable first snapshot, two six-pick budgets, 12 selects, two prepares and ten evaluations.
     */
    @Test
    void preparesOncePerGenerationWithFreshRawSnapshotsAndBudgets() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            Fixture f = new Fixture(direction);
            f.mutants.addAll(List.of(
                    new Candidate(10, 10.0), new Candidate(11, 11.0), new Candidate(12, 12.0),
                    new Candidate(13, 13.0), new Candidate(14, 14.0), new Candidate(15, 15.0)));
            List<List<Double>> snapshots = new ArrayList<>();
            List<Long> counts = new ArrayList<>();
            OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(2, 1.0),
                    f::cross, f::mutateChild, scripted(f, snapshots, counts));
            assertThat(snapshots).hasSize(2);
            assertThat(snapshots.get(0)).containsExactly(1.0, 2.0, 3.0, 4.0);
            assertThat(snapshots.get(1)).containsExactly(
                    direction == ObjectiveDirection.MINIMIZE ? 1.0 : 4.0, 10.0, 11.0, 12.0);
            assertThatThrownBy(() -> snapshots.get(0).set(0, 99.0))
                    .isInstanceOf(UnsupportedOperationException.class);
            assertThat(counts).containsExactly(6L, 6L);
            assertThat(f.events.stream().filter("S"::equals).count()).isEqualTo(12);
            assertThat(f.events.stream().filter("P"::equals).count()).isEqualTo(2);
            assertThat(f.evaluationCalls).isEqualTo(10);
            assertResult(result, direction == ObjectiveDirection.MINIMIZE ? 1 : 15, 2, 10);
        }
    }

    /**
     * Zero-generation and initially solved runs must evaluate the initial four candidates but never prepare a parent sampler or perform variation.
     */
    @Test
    void zeroGenerationsAndInitiallySolvedRunsNeverPrepare() {
        for (boolean solved : new boolean[] {false, true}) {
            Fixture f = new Fixture(ObjectiveDirection.MINIMIZE);
            f.solved = solved;
            OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f,
                    config(solved ? 5 : 0, 1.0), f::cross, f::mutateChild,
                    (scores, direction, count) -> {
                        throw new AssertionError("Unexpected prepare");
                    });
            assertResult(result, 1, 0, 4);
            assertThat(f.events).isEmpty();
        }
    }

    /**
     * Requires null parent-selection policy to fail before initialization or evaluation even with zero generations.
     */
    @Test
    void nullSelectionIsRejectedBeforeInitializationEvenWithNoGenerations() {
        Fixture f = new Fixture(ObjectiveDirection.MINIMIZE);
        assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(0, 1.0),
                f::cross, f::mutateChild, null)).isInstanceOf(NullPointerException.class);
        assertThat(f.initialCalls).isZero();
        assertThat(f.evaluationCalls).isZero();
    }

    /**
     * Null prepared sampler fails after four initial evaluations but before variation; next RNG long equals an untouched seed-42 generator.
     */
    @Test
    void nullPreparedSamplerFailsAfterInitializationBeforeAnyVariation() {
        Fixture f = new Fixture(ObjectiveDirection.MINIMIZE);
        assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(1, 1.0),
                f::cross, f::mutateChild, (scores, direction, count) -> null))
                .isInstanceOf(NullPointerException.class).hasMessageContaining("sampler");
        assertThat(f.initialCalls).isEqualTo(4);
        assertThat(f.evaluationCalls).isEqualTo(4);
        assertThat(f.events).isEmpty();
        assertThat(f.random().nextLong()).isEqualTo(new Random(42L).nextLong());
    }

    /**
     * Tests invalid indices -1 and 4 in both pick positions. Failure occurs on the offending call before gate or variation; initial four evaluations and untouched RNG sentinel are required.
     */
    @Test
    void rejectsInvalidFirstOrSecondIndexBeforeGateOrVariation() {
        for (int invalid : new int[] {-1, 4}) {
            for (int failureAt : new int[] {0, 1}) {
                Fixture f = new Fixture(ObjectiveDirection.MINIMIZE);
                int[] calls = {0};
                ParentSelection policy = (scores, direction, count) -> random -> {
                    f.bind(random);
                    return calls[0]++ == failureAt ? invalid : 0;
                };
                assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(1, 1.0),
                        f::cross, f::mutateChild, policy))
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessageContaining("index");
                assertThat(calls[0]).isEqualTo(failureAt + 1);
                assertThat(f.initialCalls).isEqualTo(4);
                assertThat(f.evaluationCalls).isEqualTo(4);
                assertThat(f.events).isEmpty();
                assertThat(f.random().nextLong()).isEqualTo(new Random(42L).nextLong());
            }
        }
    }

    /**
     * Throws a literal exception from prepare or select and requires the same object, exact callback sequence, four initial evaluations and no random advancement or variation.
     */
    @Test
    void callbackExceptionsPropagateWithoutRetryOrWrapping() {
        for (boolean failPrepare : new boolean[] {true, false}) {
            Fixture f = new Fixture(ObjectiveDirection.MINIMIZE);
            RuntimeException expected = new IllegalStateException("policy failure");
            List<String> calls = new ArrayList<>();
            ParentSelection policy = (scores, direction, count) -> {
                calls.add("prepare");
                if (failPrepare) {
                    throw expected;
                }
                return random -> {
                    calls.add("select");
                    throw expected;
                };
            };
            assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(1, 1.0),
                    f::cross, f::mutateChild, policy)).isSameAs(expected);
            assertThat(calls).containsExactlyElementsOf(failPrepare
                    ? List.of("prepare") : List.of("prepare", "select"));
            assertThat(f.initialCalls).isEqualTo(4);
            assertThat(f.evaluationCalls).isEqualTo(4);
            assertThat(f.events).isEmpty();
            assertThat(f.random().nextLong()).isEqualTo(new Random(42L).nextLong());
        }
    }

    /**
     * Reuses a tournament policy across two fresh solves. Requires six sampler references and ten fixture references per run to be the same local RNG, different between runs; pins parent IDs and exact next-long sentinel.
     */
    @Test
    void rngOwnershipAndFreshSolvesReproduceTheLiteralTrace() {
        List<List<Random>> sampledSources = new ArrayList<>();
        ParentSelection shared = (fitness, direction, count) -> {
            ParentSampler delegate = new TournamentParentSelection(3).prepare(fitness, direction, count);
            List<Random> sources = new ArrayList<>();
            sampledSources.add(sources);
            return random -> {
                sources.add(random);
                return delegate.select(random);
            };
        };
        Fixture first = new Fixture(ObjectiveDirection.MINIMIZE);
        Fixture second = new Fixture(ObjectiveDirection.MINIMIZE);
        OptimizationResult<Candidate> firstResult = new GeneticAlgorithm().solve(first, config(1, 1.0),
                first::cross, first::mutateChild, shared);
        OptimizationResult<Candidate> secondResult = new GeneticAlgorithm().solve(second, config(1, 1.0),
                second::cross, second::mutateChild, shared);

        assertThat(sampledSources).hasSize(2);
        for (int i = 0; i < 2; i++) {
            Fixture f = i == 0 ? first : second;
            assertThat(f.rngSeen).hasSize(10);
            assertThat(sampledSources.get(i)).hasSize(6);
            for (Random seen : f.rngSeen) {
                assertThat(seen).isSameAs(f.random());
            }
            for (Random seen : sampledSources.get(i)) {
                assertThat(seen).isSameAs(f.random());
            }
            assertThat(f.parents).containsExactly(1, 1, 1, 2, 2, 1);
            assertThat(f.random().nextLong()).isEqualTo(-4613416830416070574L);
        }
        assertThat(second.random()).isNotSameAs(first.random());
        assertThat(second.parents).isEqualTo(first.parents);
        assertThat(second.events).isEqualTo(first.events);
        assertResult(firstResult, 1, 1, 7);
        assertResult(secondResult, 1, 1, 7);
    }

    /**
     * Records preparation, raw snapshot and requested count, asserts direction, and returns a sampler that emits the six scripted picks with no RNG draw.
     * @param f instrumented fixture
     * @param snapshots recorded fitness snapshots
     * @param counts recorded parent budgets
     * @return scripted policy
     */
    private static ParentSelection scripted(Fixture f, List<List<Double>> snapshots, List<Long> counts) {
        return (fitness, direction, parentCount) -> {
            f.events.add("P");
            assertThat(direction).isSameAs(f.direction);
            snapshots.add(fitness);
            counts.add(parentCount);
            return new ParentSampler() {
                private int calls;

                @Override
                public int select(Random random) {
                    f.bind(random);
                    f.events.add("S");
                    if (calls >= PICKS.length) {
                        throw new AssertionError("Unexpected extra parent pick");
                    }
                    return PICKS[calls++];
                }
            };
        };
    }

    /**
     * Checks raw best fitness, completed generations and evaluation count.
     * @param result actual run
     * @param bestFitness expected score
     * @param generations expected generations
     * @param evaluations expected calls
     */
    private static void assertResult(OptimizationResult<Candidate> result, double bestFitness,
                                     int generations, long evaluations) {
        assertThat(result.getBestFitness()).isEqualTo(bestFitness);
        assertThat(result.getGenerations()).isEqualTo(generations);
        assertThat(result.getEvaluations()).isEqualTo(evaluations);
    }

    /**
     * Immutable fixture holding a stable candidate ID and raw objective.
     */
    private static final class Candidate {
        /**
         * Candidate identity for parent and result assertions.
         */
        final int id;
        /**
         * Prescribed raw objective value.
         */
        final double score;

        /**
         * Stores the supplied candidate attributes.
         * @param id candidate identity
         * @param score raw objective
         */
        Candidate(int id, double score) {
            this.id = id;
            this.score = score;
        }
    }

    /**
     * Instrumented four-member problem with scripted mutants and recorded parent, event and stream traces.
     */
    private static final class Fixture implements OptimizationProblem<Candidate> {
        /**
         * Configured objective direction.
         */
        private final ObjectiveDirection direction;
        /**
         * Fixed initial IDs and raw scores one through four.
         */
        private final List<Candidate> initial = List.of(
                new Candidate(1, 1.0), new Candidate(2, 2.0), new Candidate(3, 3.0), new Candidate(4, 4.0));
        /**
         * FIFO of optional scripted mutant candidates.
         */
        final Deque<Candidate> mutants = new ArrayDeque<>();
        /**
         * Ordered parent IDs from explicit crossover.
         */
        final List<Integer> parents = new ArrayList<>();
        /**
         * Ordered P, S, C and M events.
         */
        final List<String> events = new ArrayList<>();
        /**
         * IDs passed to mutation.
         */
        final List<Integer> mutationInputs = new ArrayList<>();
        /**
         * Mutation rates received.
         */
        final List<Double> mutationRates = new ArrayList<>();
        /**
         * RNG references seen by initialization, selection or variation.
         */
        final List<Random> rngSeen = new ArrayList<>();
        /**
         * Whether legacy variation must fail.
         */
        boolean rejectLegacy;
        /**
         * Whether the problem reports solved immediately.
         */
        boolean solved;
        /**
         * Initialization call count.
         */
        int initialCalls;
        /**
         * Objective evaluation call count.
         */
        int evaluationCalls;

        /**
         * Stores objective direction.
         * @param direction configured direction
         */
        Fixture(ObjectiveDirection direction) {
            this.direction = direction;
        }

        /**
         * Retrieves first recorded generator for identity and sentinel checks.
         * @return run RNG
         */
        Random random() {
            return rngSeen.get(0);
        }

        /**
         * Appends the given reference to the stream trace.
         * @param random caller stream
         */
        void bind(Random random) {
            rngSeen.add(random);
        }

        /**
         * Returns fixture label.
         * @return name
         */
        @Override
        public String name() {
            return "parent-selection-fixture";
        }

        /**
         * Returns configured direction.
         * @return objective direction
         */
        @Override
        public ObjectiveDirection objectiveDirection() {
            return direction;
        }

        /**
         * Records RNG and returns the next fixed initial candidate.
         * @param random caller stream
         * @return candidate
         */
        @Override
        public Candidate randomSolution(Random random) {
            bind(random);
            return initial.get(initialCalls++);
        }

        /**
         * Counts call and returns raw score.
         * @param solution candidate
         * @return raw objective
         */
        @Override
        public double evaluate(Candidate solution) {
            evaluationCalls++;
            return solution.score;
        }

        /**
         * Rejects legacy callback if configured, otherwise delegates to recording crossover.
         * @param first first parent
         * @param second second parent
         * @param random stream
         * @return first parent
         */
        @Override
        public Candidate crossover(Candidate first, Candidate second, Random random) {
            if (rejectLegacy) {
                throw new AssertionError("Legacy crossover must not be used");
            }
            return cross(first, second, random);
        }

        /**
         * Rejects legacy callback if configured, otherwise delegates to recording mutation.
         * @param solution input
         * @param mutationRate probability
         * @param random stream
         * @return scripted or identity mutant
         */
        @Override
        public Candidate mutate(Candidate solution, double mutationRate, Random random) {
            if (rejectLegacy) {
                throw new AssertionError("Legacy mutation must not be used");
            }
            return mutateChild(solution, mutationRate, random);
        }

        /**
         * Records RNG, parent identities and C event, returning the first parent.
         * @param first first parent
         * @param second second parent
         * @param random stream
         * @return first parent
         */
        Candidate cross(Candidate first, Candidate second, Random random) {
            bind(random);
            parents.add(first.id);
            parents.add(second.id);
            events.add("C");
            return first;
        }

        /**
         * Records RNG, M event, input ID and rate; returns next queued mutant or identity if none.
         * @param solution input
         * @param mutationRate probability
         * @param random stream
         * @return scripted or unchanged candidate
         */
        Candidate mutateChild(Candidate solution, double mutationRate, Random random) {
            bind(random);
            events.add("M");
            mutationInputs.add(solution.id);
            mutationRates.add(mutationRate);
            return mutants.isEmpty() ? solution : mutants.removeFirst();
        }

        /**
         * Returns the fixture solved flag independent of score.
         * @param fitness unused score
         * @return configured flag
         */
        @Override
        public boolean isSolved(double fitness) {
            return solved;
        }
    }
}
