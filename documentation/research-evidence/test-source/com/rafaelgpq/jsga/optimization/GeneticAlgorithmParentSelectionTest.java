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

class GeneticAlgorithmParentSelectionTest {
    private static final int[] PICKS = {3, 0, 2, 1, 3, 2};

    private static OptimizationConfig config(int generations, double crossover) {
        return new OptimizationConfig(4, generations, 3, crossover, 0.0, 42L);
    }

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

    @Test
    void nullSelectionIsRejectedBeforeInitializationEvenWithNoGenerations() {
        Fixture f = new Fixture(ObjectiveDirection.MINIMIZE);
        assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(0, 1.0),
                f::cross, f::mutateChild, null)).isInstanceOf(NullPointerException.class);
        assertThat(f.initialCalls).isZero();
        assertThat(f.evaluationCalls).isZero();
    }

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

    private static void assertResult(OptimizationResult<Candidate> result, double bestFitness,
                                     int generations, long evaluations) {
        assertThat(result.getBestFitness()).isEqualTo(bestFitness);
        assertThat(result.getGenerations()).isEqualTo(generations);
        assertThat(result.getEvaluations()).isEqualTo(evaluations);
    }

    /** Immutable test solution: an identity plus its objective score. */
    private static final class Candidate {
        final int id;
        final double score;

        Candidate(int id, double score) {
            this.id = id;
            this.score = score;
        }
    }

    /** Fixture with scripted initial candidates, mutants, and recorded collaborator events. */
    private static final class Fixture implements OptimizationProblem<Candidate> {
        private final ObjectiveDirection direction;
        private final List<Candidate> initial = List.of(
                new Candidate(1, 1.0), new Candidate(2, 2.0), new Candidate(3, 3.0), new Candidate(4, 4.0));
        final Deque<Candidate> mutants = new ArrayDeque<>();
        final List<Integer> parents = new ArrayList<>();
        final List<String> events = new ArrayList<>();
        final List<Integer> mutationInputs = new ArrayList<>();
        final List<Double> mutationRates = new ArrayList<>();
        final List<Random> rngSeen = new ArrayList<>();
        boolean rejectLegacy;
        boolean solved;
        int initialCalls;
        int evaluationCalls;

        Fixture(ObjectiveDirection direction) {
            this.direction = direction;
        }

        Random random() {
            return rngSeen.get(0);
        }

        void bind(Random random) {
            rngSeen.add(random);
        }

        @Override
        public String name() {
            return "parent-selection-fixture";
        }

        @Override
        public ObjectiveDirection objectiveDirection() {
            return direction;
        }

        @Override
        public Candidate randomSolution(Random random) {
            bind(random);
            return initial.get(initialCalls++);
        }

        @Override
        public double evaluate(Candidate solution) {
            evaluationCalls++;
            return solution.score;
        }

        @Override
        public Candidate crossover(Candidate first, Candidate second, Random random) {
            if (rejectLegacy) {
                throw new AssertionError("Legacy crossover must not be used");
            }
            return cross(first, second, random);
        }

        @Override
        public Candidate mutate(Candidate solution, double mutationRate, Random random) {
            if (rejectLegacy) {
                throw new AssertionError("Legacy mutation must not be used");
            }
            return mutateChild(solution, mutationRate, random);
        }

        Candidate cross(Candidate first, Candidate second, Random random) {
            bind(random);
            parents.add(first.id);
            parents.add(second.id);
            events.add("C");
            return first;
        }

        Candidate mutateChild(Candidate solution, double mutationRate, Random random) {
            bind(random);
            events.add("M");
            mutationInputs.add(solution.id);
            mutationRates.add(mutationRate);
            return mutants.isEmpty() ? solution : mutants.removeFirst();
        }

        @Override
        public boolean isSolved(double fitness) {
            return solved;
        }
    }
}
