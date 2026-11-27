package com.rafaelgpq.jsga.optimization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.rafaelgpq.jsga.optimization.problems.ContinuousFunctionProblem;
import com.rafaelgpq.jsga.optimization.problems.PermutationTspProblem;
import com.rafaelgpq.jsga.optimization.problems.TspProblem;
import com.rafaelgpq.jsga.optimization.selection.LinearRankParentSelection;
import com.rafaelgpq.jsga.optimization.selection.ParentSampler;
import com.rafaelgpq.jsga.optimization.selection.ParentSelection;
import com.rafaelgpq.jsga.optimization.selection.RouletteParentSelection;
import com.rafaelgpq.jsga.optimization.selection.StochasticUniversalParentSelection;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.DoublePredicate;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class GeneticAlgorithmObservationTest {
    private static final ObjectiveDirection MIN = ObjectiveDirection.MINIMIZE;
    private static final ObjectiveDirection MAX = ObjectiveDirection.MAXIMIZE;

    @Test
    void allPoliciesKeepLiteralParentsResultsAndRandomSentinelsWithObservation() {
        List<List<Integer>> minParents = List.of(List.of(1, 1, 1, 2, 2, 1), List.of(2, 2, 1, 2, 1, 1),
                List.of(1, 1, 1, 2, 2, 3), List.of(3, 2, 1, 2, 1, 1));
        List<List<Integer>> maxParents = List.of(List.of(3, 4, 4, 2, 4, 4), List.of(4, 4, 3, 4, 3, 3),
                List.of(2, 3, 3, 4, 4, 4), List.of(4, 4, 2, 4, 3, 2));
        long[] sentinels = {-4613416830416070574L, -4004755535478349341L,
                -6169532649852302182L, -4004755535478349341L};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int mode = 0; mode < 4; mode++) {
                Fixture baseline = new Fixture(direction, 1, 2, 3, 4);
                Fixture observed = new Fixture(direction, 1, 2, 3, 4);
                List<ObjectiveStatistics> snapshots = new ArrayList<>();
                GeneticAlgorithm ga = new GeneticAlgorithm();
                OptimizationResult<Candidate> a = ga.solve(baseline, config(4, 1, 1.0),
                        baseline::cross, baseline::mutateChild, instrument(baseline, policy(mode)));
                OptimizationResult<Candidate> b = ga.solve(observed, config(4, 1, 1.0),
                        observed::cross, observed::mutateChild, instrument(observed, policy(mode)), collect(observed, snapshots));
                List<Integer> expected = (direction == MIN ? minParents : maxParents).get(mode);
                assertThat(baseline.parents).containsExactlyElementsOf(expected);
                assertThat(observed.parents).containsExactlyElementsOf(expected);
                assertThat(baseline.random.nextLong()).isEqualTo(sentinels[mode]);
                assertThat(observed.random.nextLong()).isEqualTo(sentinels[mode]);
                assertSameResult(a, b);
                assertResult(b, direction == MIN ? 1 : 4, 1, 7L);
                assertThat(observed.evaluations).isEqualTo(7);
                assertThat(observed.directionCalls).isEqualTo(1);
                assertThat(observed.preparations).isEqualTo(1);
                assertThat(observed.picks).isEqualTo(6);
                assertThat(observed.events.stream().filter(e -> !e.startsWith("O")).toList())
                        .containsExactlyElementsOf(baseline.events);
                assertThat(snapshots).hasSize(2);
                assertSnapshot(snapshots.get(0), 0, 4, direction, direction == MIN ? 1 : 4,
                        direction == MIN ? 4 : 1, 2.5, Math.sqrt(5.0 / 3.0));
                assertThat(snapshots.get(1).getEvaluations()).isEqualTo(7L);
                assertThat(snapshots.get(1).getCompletedGenerations()).isEqualTo(1);
            }
        }
    }

    @Test
    void threeLegacyOverloadsDoNotComputeAnUnrepresentableOptionalSummary() {
        for (int mode = 0; mode < 3; mode++) {
            Fixture f = new Fixture(MIN, -Double.MAX_VALUE, Double.MAX_VALUE);
            GeneticAlgorithm ga = new GeneticAlgorithm();
            OptimizationResult<Candidate> result;
            if (mode == 0) result = ga.solve(f, config(2, 0, 1.0));
            else if (mode == 1) result = ga.solve(f, config(2, 0, 1.0), f::cross, f::mutateChild);
            else result = ga.solve(f, config(2, 0, 1.0), f::cross, f::mutateChild, noDraws(f));
            assertResult(result, -Double.MAX_VALUE, 0, 2L);
            assertThat(f.evaluations).isEqualTo(2);
            assertThat(f.preparations).isZero();
        }
    }

    @Test
    void snapshotsDescribeWholePopulationsAndRemainStableAcrossGenerations() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            Fixture f = new Fixture(direction, 4, 8, 12, 16);
            f.addMutants(-2, 2, 6, 10, 14, 18);
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 2, 1.0),
                    f::cross, f::mutateChild, noDraws(f), collect(f, snapshots));
            assertThat(snapshots).hasSize(3);
            assertSnapshot(snapshots.get(0), 0, 4, direction, direction == MIN ? 4 : 16,
                    direction == MIN ? 16 : 4, 10, Math.sqrt(80.0 / 3.0));
            assertSnapshot(snapshots.get(1), 1, 7, direction, direction == MIN ? -2 : 16,
                    direction == MIN ? 6 : -2, direction == MIN ? 2.5 : 5.5,
                    Math.sqrt(direction == MIN ? 35.0 / 3.0 : 179.0 / 3.0));
            assertSnapshot(snapshots.get(2), 2, 10, direction, direction == MIN ? -2 : 18,
                    direction == MIN ? 18 : 10, direction == MIN ? 10 : 14.5,
                    Math.sqrt(direction == MIN ? 224.0 / 3.0 : 35.0 / 3.0));
            assertThat(snapshots.get(0)).isNotSameAs(snapshots.get(1));
            assertThat(snapshots.get(1)).isNotSameAs(snapshots.get(2));
            assertThat(f.evaluations).isEqualTo(10);
            assertThat(f.preparations).isEqualTo(2);
            assertThat(f.picks).isEqualTo(12);
            assertThat(f.directionCalls).isEqualTo(1);
            for (int generation = 0; generation < 3; generation++) {
                assertThat(f.events.get(f.events.indexOf("O" + generation) + 1)).isEqualTo("S");
            }
            assertResult(result, direction == MIN ? -2 : 18, 2, 10L);
        }
    }

    @Test
    void zeroGenerationsAndInitiallySolvedRunsEmitOneFullInitialSnapshot() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (boolean initiallySolved : new boolean[] {false, true}) {
                Fixture f = new Fixture(direction, 1, 2, 3, 4);
                f.solved = score -> initiallySolved;
                List<ObjectiveStatistics> snapshots = new ArrayList<>();
                OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f,
                        config(4, initiallySolved ? 5 : 0, 1.0), f::cross, f::mutateChild,
                        (scores, d, count) -> { throw new AssertionError("Unexpected selection preparation"); },
                        collect(f, snapshots));
                assertThat(snapshots).hasSize(1);
                assertSnapshot(snapshots.get(0), 0, 4, direction, direction == MIN ? 1 : 4,
                        direction == MIN ? 4 : 1, 2.5, Math.sqrt(5.0 / 3.0));
                assertThat(f.events).containsExactly("I", "E", "I", "E", "I", "E", "I", "E", "O0", "S");
                assertThat(f.initializations).isEqualTo(4);
                assertThat(f.evaluations).isEqualTo(4);
                assertResult(result, direction == MIN ? 1 : 4, 0, 4L);
            }
        }
    }

    @Test
    void firstSolvedChildStillCompletesTheGenerationBeforeObservationAndStopping() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            Fixture f = new Fixture(direction, 1, 2, 3, 4);
            f.addMutants(direction == MIN ? new double[] {-10, 5, 6} : new double[] {10, 0, 1});
            double target = direction == MIN ? -10 : 10;
            f.solved = score -> score == target;
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 5, 1.0),
                    f::cross, f::mutateChild, noDraws(f), collect(f, snapshots));
            assertThat(snapshots).hasSize(2);
            assertSnapshot(snapshots.get(1), 1, 7, direction, target, direction == MIN ? 6 : 0,
                    direction == MIN ? 0.5 : 3.75, direction == MIN ? Math.sqrt(161.0 / 3.0) : 4.5);
            assertThat(f.events).containsExactly("I", "E", "I", "E", "I", "E", "I", "E", "O0", "S", "P",
                    "K", "K", "C", "M", "E", "K", "K", "C", "M", "E", "K", "K", "C", "M", "E", "O1", "S");
            assertThat(f.mutations).isEqualTo(3);
            assertThat(f.preparations).isEqualTo(1);
            assertResult(result, target, 1, 7L);
        }
    }

    @Test
    void nullCollaboratorsAndInvalidProblemMetadataFailBeforeInitialization() {
        assertPreflight(f -> new GeneticAlgorithm().solve(f, config(4, 0, 0), f::cross, f::mutateChild,
                noDraws(f), null), NullPointerException.class);
        assertPreflight(f -> new GeneticAlgorithm().solve(null, config(4, 0, 0), f::cross, f::mutateChild,
                noDraws(f), s -> {}), NullPointerException.class);
        assertPreflight(f -> new GeneticAlgorithm().solve(f, null, f::cross, f::mutateChild,
                noDraws(f), s -> {}), NullPointerException.class);
        assertPreflight(f -> new GeneticAlgorithm().solve(f, config(4, 0, 0), null, f::mutateChild,
                noDraws(f), s -> {}), NullPointerException.class);
        assertPreflight(f -> new GeneticAlgorithm().solve(f, config(4, 0, 0), f::cross, null,
                noDraws(f), s -> {}), NullPointerException.class);
        assertPreflight(f -> new GeneticAlgorithm().solve(f, config(4, 0, 0), f::cross, f::mutateChild,
                null, s -> {}), NullPointerException.class);
        assertPreflight(f -> {
            f.direction = null;
            new GeneticAlgorithm().solve(f, config(4, 0, 0), f::cross, f::mutateChild, noDraws(f), s -> {});
        }, NullPointerException.class);
        assertPreflight(f -> {
            f.displayName = " ";
            new GeneticAlgorithm().solve(f, config(4, 0, 0), f::cross, f::mutateChild, noDraws(f), s -> {});
        }, IllegalArgumentException.class);
    }

    @Test
    void observerExceptionsPropagateUnchangedAndPreventFurtherWork() {
        for (int failAt : new int[] {0, 1}) {
            Fixture f = new Fixture(MIN, 1, 2, 3, 4);
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            IllegalStateException failure = new IllegalStateException("observer failure");
            Consumer<ObjectiveStatistics> recorder = collect(f, snapshots);
            assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(4, 3, 1.0), f::cross,
                    f::mutateChild, noDraws(f), s -> {
                        recorder.accept(s);
                        if (s.getCompletedGenerations() == failAt) throw failure;
                    })).isSameAs(failure);
            assertThat(snapshots).hasSize(failAt + 1);
            assertThat(f.evaluations).isEqualTo(failAt == 0 ? 4 : 7);
            assertThat(f.mutations).isEqualTo(failAt == 0 ? 0 : 3);
            assertThat(f.solvedChecks).isEqualTo(failAt);
            assertThat(f.preparations).isEqualTo(failAt);
        }
    }

    @Test
    void invalidInitialSnapshotIsRejectedBeforeDeliveryOrSelection() {
        Fixture f = new Fixture(MIN, -Double.MAX_VALUE, Double.MAX_VALUE);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(2, 0, 1.0), f::cross,
                f::mutateChild, noDraws(f), collect(f, snapshots))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite numeric range");
        assertThat(snapshots).isEmpty();
        assertThat(f.evaluations).isEqualTo(2);
        assertThat(f.solvedChecks).isZero();
        assertThat(f.preparations).isZero();
    }

    @Test
    void failedGenerationSnapshotLeavesThePriorSnapshotAsTheOnlyDeliveredOne() {
        Fixture f = new Fixture(MIN, -Double.MAX_VALUE, -Double.MAX_VALUE);
        f.addMutants(Double.MAX_VALUE);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(2, 1, 1.0), f::cross,
                f::mutateChild, noDraws(f), collect(f, snapshots))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite numeric range");
        assertThat(snapshots).hasSize(1);
        assertThat(snapshots.get(0).getCompletedGenerations()).isZero();
        assertThat(snapshots.get(0).getEvaluations()).isEqualTo(2L);
        assertThat(snapshots.get(0).getMeanFitness()).isEqualTo(-Double.MAX_VALUE);
        assertThat(f.evaluations).isEqualTo(3);
        assertThat(f.mutations).isEqualTo(1);
        assertThat(f.solvedChecks).isEqualTo(1);
    }

    @Test
    void failedChildObjectiveDoesNotPublishAPartialGeneration() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        f.nonfiniteAt = 5;
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(4, 2, 1.0), f::cross,
                f::mutateChild, noDraws(f), collect(f, snapshots))).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-finite");
        assertThat(snapshots).hasSize(1);
        assertThat(snapshots.get(0).getEvaluations()).isEqualTo(4L);
        assertThat(f.evaluations).isEqualTo(5);
        assertThat(f.mutations).isEqualTo(1);
        assertThat(f.picks).isEqualTo(2);
        assertThat(f.solvedChecks).isEqualTo(1);
    }

    @Test
    void zeroRatesKeepMutationCallsChildEvaluationsAndLazyParentDraws() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            Fixture f = new Fixture(direction, 1, 2, 3, 4);
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 1, 0.0),
                    (a, b, random) -> { throw new AssertionError("Unexpected zero-rate crossover"); },
                    f::mutateChild, noDraws(f), collect(f, snapshots));
            assertThat(snapshots).hasSize(2);
            assertSnapshot(snapshots.get(1), 1, 7, direction, direction == MIN ? 1 : 4, 1,
                    direction == MIN ? 1 : 1.75, direction == MIN ? 0 : 1.5);
            assertThat(f.mutationInputs).containsExactly(1, 1, 1);
            assertThat(f.mutations).isEqualTo(3);
            assertThat(f.evaluations).isEqualTo(7);
            assertThat(f.picks).isEqualTo(6);
            assertThat(f.random.nextLong()).isEqualTo(5111195811822994797L);
            assertResult(result, direction == MIN ? 1 : 4, 1, 7L);
        }
    }

    @Test
    void signedZeroSnapshotsRespectPopulationOrderAndResolvedDirection() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (double first : new double[] {0.0, -0.0}) {
                Fixture f = new Fixture(direction, first, -first);
                List<ObjectiveStatistics> snapshots = new ArrayList<>();
                OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(2, 0, 1.0),
                        f::cross, f::mutateChild, noDraws(f), collect(f, snapshots));
                assertThat(snapshots).hasSize(1);
                ObjectiveStatistics s = snapshots.get(0);
                assertThat(Double.doubleToRawLongBits(s.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(first));
                assertThat(Double.doubleToRawLongBits(s.getWorstFitness())).isEqualTo(Double.doubleToRawLongBits(first));
                assertThat(Double.doubleToRawLongBits(result.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(first));
                assertThat(s.getObjectiveDirection()).isSameAs(direction);
                assertThat(f.directionCalls).isEqualTo(1);
            }
        }
    }

    @Test
    void callbacksAreSynchronousAndRunScopedDuringAReentrantSolve() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        Fixture outer = new Fixture(MIN, 1, 2, 3, 4);
        Fixture inner = new Fixture(MAX, 1, 2, 3, 4);
        List<ObjectiveStatistics> outside = new ArrayList<>();
        List<ObjectiveStatistics> inside = new ArrayList<>();
        Thread owner = Thread.currentThread();
        OptimizationResult<Candidate> result = ga.solve(outer, config(4, 1, 1.0), outer::cross,
                outer::mutateChild, instrument(outer, new TournamentParentSelection(3)), s -> {
                    assertThat(Thread.currentThread()).isSameAs(owner);
                    outside.add(s);
                    if (s.getCompletedGenerations() == 0) {
                        OptimizationResult<Candidate> nested = ga.solve(inner, config(4, 1, 1.0), inner::cross,
                                inner::mutateChild, instrument(inner, new TournamentParentSelection(3)),
                                collect(inner, inside));
                        assertResult(nested, 4, 1, 7L);
                        assertThat(inner.random).isNotSameAs(outer.random);
                    }
                });
        assertResult(result, 1, 1, 7L);
        assertThat(outside).hasSize(2);
        assertThat(inside).hasSize(2);
        assertThat(outside.get(0)).isNotSameAs(inside.get(0));
        assertThat(outside.get(0).getObjectiveDirection()).isSameAs(MIN);
        assertThat(inside.get(0).getObjectiveDirection()).isSameAs(MAX);
        assertThat(outer.parents).containsExactly(1, 1, 1, 2, 2, 1);
        assertThat(inner.parents).containsExactly(3, 4, 4, 2, 4, 4);
        assertThat(outer.random.nextLong()).isEqualTo(-4613416830416070574L);
        assertThat(inner.random.nextLong()).isEqualTo(-4613416830416070574L);
    }

    @Test
    void permutationTspAndRealVectorRunsReplayWithAnObserver() {
        for (long seed : new long[] {42L, 773L}) {
            assertDomainReplay(() -> new PermutationTspProblem(List.of(new TspProblem.City(0, 0),
                    new TspProblem.City(2, 0), new TspProblem.City(3, 2),
                    new TspProblem.City(1, 4), new TspProblem.City(-1, 2)), TspProblem.LocalSearch.NONE), seed);
            assertDomainReplay(() -> new ContinuousFunctionProblem(3, -2, 3,
                    ContinuousFunctionProblem.Function.RASTRIGIN), seed);
        }
    }

    private static OptimizationConfig config(int size, int generations, double crossover) {
        return new OptimizationConfig(size, generations, Math.min(3, size), crossover, 0.0, 42L);
    }

    private static ParentSelection policy(int mode) {
        return switch (mode) {
            case 0 -> new TournamentParentSelection(3);
            case 1 -> new RouletteParentSelection();
            case 2 -> new StochasticUniversalParentSelection();
            case 3 -> new LinearRankParentSelection();
            default -> throw new AssertionError("Unexpected policy");
        };
    }

    private static ParentSelection instrument(Fixture f, ParentSelection policy) {
        return (scores, direction, count) -> {
            f.preparations++;
            f.events.add("P");
            assertThat(direction).isSameAs(f.direction);
            assertThat(count).isEqualTo(2L * (scores.size() - 1));
            ParentSampler sampler = policy.prepare(scores, direction, count);
            return random -> {
                f.use(random);
                f.picks++;
                f.events.add("K");
                return sampler.select(random);
            };
        };
    }

    private static ParentSelection noDraws(Fixture f) {
        return instrument(f, (scores, direction, count) -> random -> 0);
    }

    private static Consumer<ObjectiveStatistics> collect(Fixture f, List<ObjectiveStatistics> snapshots) {
        Thread owner = Thread.currentThread();
        return snapshot -> {
            assertThat(Thread.currentThread()).isSameAs(owner);
            assertThat(snapshot.getEvaluations()).isEqualTo(f.evaluations);
            f.events.add("O" + snapshot.getCompletedGenerations());
            snapshots.add(snapshot);
        };
    }

    private static void assertPreflight(Consumer<Fixture> call, Class<? extends Throwable> failure) {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        assertThatThrownBy(() -> call.accept(f)).isInstanceOf(failure);
        assertThat(f.initializations).isZero();
        assertThat(f.evaluations).isZero();
    }

    private static void assertResult(OptimizationResult<?> result, double fitness, int generations, long evaluations) {
        assertThat(Double.doubleToRawLongBits(result.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(fitness));
        assertThat(result.getGenerations()).isEqualTo(generations);
        assertThat(result.getEvaluations()).isEqualTo(evaluations);
    }

    private static void assertSameResult(OptimizationResult<?> a, OptimizationResult<?> b) {
        assertThat(b.getBestSolution()).isEqualTo(a.getBestSolution());
        assertResult(b, a.getBestFitness(), a.getGenerations(), a.getEvaluations());
    }

    private static void assertSnapshot(ObjectiveStatistics s, int generations, long evaluations,
            ObjectiveDirection direction, double best, double worst, double mean, double deviation) {
        assertThat(s.getCompletedGenerations()).isEqualTo(generations);
        assertThat(s.getEvaluations()).isEqualTo(evaluations);
        assertThat(s.getPopulationSize()).isEqualTo(4);
        assertThat(s.getObjectiveDirection()).isSameAs(direction);
        assertThat(s.getBestFitness()).isEqualTo(best);
        assertThat(s.getWorstFitness()).isEqualTo(worst);
        assertThat(s.getMeanFitness()).isCloseTo(mean, within(8.0 * Math.ulp(mean)));
        assertThat(s.getSampleStandardDeviation()).isCloseTo(deviation, within(8.0 * Math.ulp(deviation)));
    }

    private static <S> void assertDomainReplay(Supplier<OptimizationProblem<S>> factory, long seed) {
        DomainTrace<S> baseline = new DomainTrace<>(factory.get());
        DomainTrace<S> observed = new DomainTrace<>(factory.get());
        OptimizationConfig config = new OptimizationConfig(8, 3, 3, 0.8, 0.4, seed);
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationResult<S> a = ga.solve(baseline, config);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<S> b = ga.solve(observed, config, observed::crossover, observed::mutate,
                new TournamentParentSelection(3), snapshot -> {
                    assertThat(snapshot.getEvaluations()).isEqualTo(observed.calls);
                    snapshots.add(snapshot);
                });
        assertSameResult(a, b);
        assertThat(b.getGenerations()).isEqualTo(3);
        assertThat(baseline.calls).isEqualTo(29);
        assertThat(observed.calls).isEqualTo(29);
        assertThat(observed.random.nextLong()).isEqualTo(baseline.random.nextLong());
        assertThat(snapshots).hasSize(4);
        for (int generation = 0; generation < snapshots.size(); generation++) {
            ObjectiveStatistics snapshot = snapshots.get(generation);
            assertThat(snapshot.getCompletedGenerations()).isEqualTo(generation);
            assertThat(snapshot.getEvaluations()).isEqualTo(8L + 7L * generation);
            assertThat(snapshot.getPopulationSize()).isEqualTo(8);
        }
        assertThat(snapshots.get(3).getBestFitness()).isEqualTo(b.getBestFitness());
    }

    private record Candidate(int id, double score) {}

    private static final class Fixture implements OptimizationProblem<Candidate> {
        ObjectiveDirection direction;
        final double[] initial;
        final Deque<Candidate> mutants = new ArrayDeque<>();
        final List<Integer> parents = new ArrayList<>();
        final List<Integer> mutationInputs = new ArrayList<>();
        final List<String> events = new ArrayList<>();
        Random random;
        int initializations, evaluations, mutations, preparations, picks, directionCalls, solvedChecks;
        int nonfiniteAt = -1;
        String displayName = "observation-fixture";
        DoublePredicate solved = score -> false;
        Fixture(ObjectiveDirection direction, double... initial) { this.direction = direction; this.initial = initial; }
        void addMutants(double... values) {
            for (double value : values) mutants.add(new Candidate(100 + mutants.size(), value));
        }
        void use(Random value) {
            if (random == null) random = value;
            assertThat(value).isSameAs(random);
        }
        @Override public String name() { return displayName; }
        @Override public ObjectiveDirection objectiveDirection() { directionCalls++; return direction; }
        @Override public Candidate randomSolution(Random random) {
            use(random); events.add("I");
            int index = initializations++;
            return new Candidate(index + 1, initial[index]);
        }
        @Override public double evaluate(Candidate candidate) {
            events.add("E"); evaluations++;
            return evaluations == nonfiniteAt ? Double.NaN : candidate.score();
        }
        Candidate cross(Candidate a, Candidate b, Random random) {
            use(random); events.add("C"); parents.add(a.id()); parents.add(b.id()); return a;
        }
        Candidate mutateChild(Candidate candidate, double rate, Random random) {
            use(random); events.add("M"); mutations++; mutationInputs.add(candidate.id());
            assertThat(rate).isZero();
            return mutants.isEmpty() ? candidate : mutants.remove();
        }
        @Override public Candidate crossover(Candidate a, Candidate b, Random random) { return cross(a, b, random); }
        @Override public Candidate mutate(Candidate candidate, double rate, Random random) { return mutateChild(candidate, rate, random); }
        @Override public boolean isSolved(double score) { events.add("S"); solvedChecks++; return solved.test(score); }
    }

    private static final class DomainTrace<S> implements OptimizationProblem<S> {
        final OptimizationProblem<S> delegate;
        int calls;
        Random random;
        DomainTrace(OptimizationProblem<S> delegate) { this.delegate = delegate; }
        @Override public String name() { return delegate.name(); }
        @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        private void use(Random value) {
            if (random == null) random = value;
            assertThat(value).isSameAs(random);
        }
        @Override public S randomSolution(Random random) { use(random); return delegate.randomSolution(random); }
        @Override public double evaluate(S solution) { calls++; return delegate.evaluate(solution); }
        @Override public S crossover(S a, S b, Random random) { use(random); return delegate.crossover(a, b, random); }
        @Override public S mutate(S solution, double rate, Random random) { use(random); return delegate.mutate(solution, rate, random); }
        @Override public boolean isSolved(double score) { return delegate.isSolved(score); }
    }
}
