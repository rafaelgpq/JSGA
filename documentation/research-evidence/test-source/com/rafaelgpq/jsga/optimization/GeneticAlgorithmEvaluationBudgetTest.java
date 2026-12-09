package com.rafaelgpq.jsga.optimization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

class GeneticAlgorithmEvaluationBudgetTest {
    private static final ObjectiveDirection MIN = ObjectiveDirection.MINIMIZE;
    private static final ObjectiveDirection MAX = ObjectiveDirection.MAXIMIZE;

    @Test
    void oldConstructorDefaultsToUnlimitedAndPreservesEverySetting() {
        OptimizationConfig old = new OptimizationConfig(4, 5, 3, 0.25, 0.75, 42L);
        OptimizationConfig explicit = new OptimizationConfig(4, 5, 3, 0.25, 0.75, 42L, 0L);
        assertThat(old.getMaxEvaluations()).isZero();
        assertThat(explicit.getMaxEvaluations()).isZero();
        assertThat(old.getPopulationSize()).isEqualTo(explicit.getPopulationSize()).isEqualTo(4);
        assertThat(old.getMaxGenerations()).isEqualTo(explicit.getMaxGenerations()).isEqualTo(5);
        assertThat(old.getTournamentSize()).isEqualTo(explicit.getTournamentSize()).isEqualTo(3);
        assertThat(old.getCrossoverRate()).isEqualTo(explicit.getCrossoverRate()).isEqualTo(0.25);
        assertThat(old.getMutationRate()).isEqualTo(explicit.getMutationRate()).isEqualTo(0.75);
        assertThat(old.getSeed()).isEqualTo(explicit.getSeed()).isEqualTo(42L);
        assertThat(config(4, 5, Long.MAX_VALUE).getMaxEvaluations()).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    void invalidBudgetsAndOriginalConfigurationErrorsAreRejected() {
        for (long limit : new long[] {-1, Long.MIN_VALUE, 1, 2, 3}) {
            assertThatThrownBy(() -> config(4, 5, limit)).isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Maximum evaluations must be zero or at least the population size.");
        }
        for (long limit : new long[] {0, 4, Long.MAX_VALUE}) {
            assertThatThrownBy(() -> new OptimizationConfig(1, 5, 1, 1, 0, 42, limit))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Population size");
            assertThatThrownBy(() -> new OptimizationConfig(4, -1, 3, 1, 0, 42, limit))
                    .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Maximum generations");
            for (int tournament : new int[] {0, 5}) {
                assertThatThrownBy(() -> new OptimizationConfig(4, 5, tournament, 1, 0, 42, limit))
                        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Tournament size");
            }
            for (double rate : new double[] {Double.NaN, Double.POSITIVE_INFINITY, -0.1, 1.1}) {
                assertThatThrownBy(() -> new OptimizationConfig(4, 5, 3, rate, 0, 42, limit))
                        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Crossover rate");
                assertThatThrownBy(() -> new OptimizationConfig(4, 5, 3, 1, rate, 42, limit))
                        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("Mutation rate");
            }
        }
    }

    @Test
    void literalBudgetGridAppliesToBothDirectionsAndEverySolveOverload() {
        long[] budgets = {0, 4, 5, 6, 7, 8, 9, 10, 18, 19, 20, Long.MAX_VALUE};
        int[] generations = {5, 0, 0, 0, 1, 1, 1, 2, 4, 5, 5, 5};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int overload = 0; overload < 4; overload++) {
                for (int i = 0; i < budgets.length; i++) {
                    Fixture f = new Fixture(direction, 1, 2, 3, 4);
                    List<ObjectiveStatistics> snapshots = new ArrayList<>();
                    OptimizationResult<Candidate> result = run(f, config(4, 5, budgets[i]), overload, snapshots);
                    TerminationReason reason = generations[i] == 5 ? TerminationReason.GENERATION_LIMIT
                            : TerminationReason.EVALUATION_BUDGET;
                    assertResult(result, direction == MIN ? 1 : 4, generations[i], 4L + 3L * generations[i], reason);
                    assertThat(f.evaluations).isEqualTo((int) result.getEvaluations());
                    assertThat(f.initializations).isEqualTo(4);
                    assertThat(f.mutations).isEqualTo(3 * generations[i]);
                    if (budgets[i] > 0) assertThat(result.getEvaluations()).isLessThanOrEqualTo(budgets[i]);
                    assertThat(snapshots).hasSize(overload == 3 ? generations[i] + 1 : 0);
                }
            }
        }
    }

    @Test
    void unlimitedRunsKeepAllPoliciesLiteralTracesAndRandomSentinels() {
        List<List<Integer>> minParents = List.of(List.of(1, 1, 1, 2, 2, 1), List.of(2, 2, 1, 2, 1, 1),
                List.of(1, 1, 1, 2, 2, 3), List.of(3, 2, 1, 2, 1, 1));
        List<List<Integer>> maxParents = List.of(List.of(3, 4, 4, 2, 4, 4), List.of(4, 4, 3, 4, 3, 3),
                List.of(2, 3, 3, 4, 4, 4), List.of(4, 4, 2, 4, 3, 2));
        long[] sentinels = {-4613416830416070574L, -4004755535478349341L,
                -6169532649852302182L, -4004755535478349341L};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int mode = 0; mode < 4; mode++) {
                for (boolean oldConstructor : new boolean[] {true, false}) {
                    Fixture f = new Fixture(direction, 1, 2, 3, 4);
                    OptimizationConfig config = oldConstructor
                            ? new OptimizationConfig(4, 1, 3, 1, 0, 42L) : config(4, 1, 0);
                    OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config, f::cross,
                            f::mutateChild, instrument(f, policy(mode)));
                    assertResult(result, direction == MIN ? 1 : 4, 1, 7, TerminationReason.GENERATION_LIMIT);
                    assertThat(f.parents).containsExactlyElementsOf((direction == MIN ? minParents : maxParents).get(mode));
                    assertThat(f.random.nextLong()).isEqualTo(sentinels[mode]);
                }
            }
        }
    }

    @Test
    void insufficientRemainderStopsBeforePreparationSamplingOrAnyGateDraw() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 5, 6), f::cross,
                f::mutateChild, (scores, direction, count) -> { throw new AssertionError("No generation admitted"); },
                collect(f, snapshots));
        assertResult(result, 1, 0, 4, TerminationReason.EVALUATION_BUDGET);
        assertThat(f.mutations).isZero();
        assertThat(f.parents).isEmpty();
        assertThat(snapshots).hasSize(1);
        assertThat(f.random.nextLong()).isEqualTo(-5025562857975149833L);
    }

    @Test
    void deniedNextGenerationLeavesEveryPolicyAtTheSameRngAndPopulationBoundary() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int mode = 0; mode < 4; mode++) {
                Fixture limited = new Fixture(direction, 1, 2, 3, 4);
                Fixture reference = new Fixture(direction, 1, 2, 3, 4);
                List<ObjectiveStatistics> a = new ArrayList<>(), b = new ArrayList<>();
                GeneticAlgorithm ga = new GeneticAlgorithm();
                OptimizationResult<Candidate> x = ga.solve(limited, config(4, 10, 8), limited::cross,
                        limited::mutateChild, instrument(limited, policy(mode)), collect(limited, a));
                OptimizationResult<Candidate> y = ga.solve(reference, config(4, 1, 0), reference::cross,
                        reference::mutateChild, instrument(reference, policy(mode)), collect(reference, b));
                assertSameOriginalResult(x, y);
                assertThat(x.getTerminationReason()).isSameAs(TerminationReason.EVALUATION_BUDGET);
                assertThat(y.getTerminationReason()).isSameAs(TerminationReason.GENERATION_LIMIT);
                assertThat(limited.preparations).isEqualTo(1);
                assertThat(limited.picks).isEqualTo(6);
                assertThat(limited.events).containsExactlyElementsOf(reference.events);
                assertThat(limited.parents).containsExactlyElementsOf(reference.parents);
                assertThat(limited.random.nextLong()).isEqualTo(reference.random.nextLong());
                assertThat(a).hasSize(2);
                for (int i = 0; i < a.size(); i++) {
                    assertThat(a.get(i).getBestFitness()).isEqualTo(b.get(i).getBestFitness());
                    assertThat(a.get(i).getWorstFitness()).isEqualTo(b.get(i).getWorstFitness());
                    assertThat(a.get(i).getMeanFitness()).isEqualTo(b.get(i).getMeanFitness());
                    assertThat(a.get(i).getSampleStandardDeviation()).isEqualTo(b.get(i).getSampleStandardDeviation());
                }
            }
        }
    }

    @Test
    void wholeGenerationAdmissionUsesPopulationMinusOneForDifferentSizes() {
        int[] sizes = {2, 5, 8};
        long[] caps = {5, 12, 22};
        int[] expectedGenerations = {3, 1, 2};
        long[] expectedEvaluations = {5, 9, 22};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int i = 0; i < sizes.length; i++) {
                double[] scores = new double[sizes[i]];
                for (int j = 0; j < scores.length; j++) scores[j] = j + 1;
                Fixture f = new Fixture(direction, scores);
                OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f,
                        config(sizes[i], 10, caps[i]), f::cross, f::mutateChild, noDraws(f));
                assertResult(result, direction == MIN ? 1 : sizes[i], expectedGenerations[i],
                        expectedEvaluations[i], TerminationReason.EVALUATION_BUDGET);
                assertThat(f.preparations).isEqualTo(expectedGenerations[i]);
            }
        }
    }

    @Test
    void initialSolvedTakesPrecedenceOverBothLimits() {
        for (int generations : new int[] {0, 5}) {
            Fixture f = new Fixture(MIN, 1, 2, 3, 4);
            f.solved = score -> score == 1;
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, generations, 4),
                    f::cross, f::mutateChild, noDraws(f), collect(f, snapshots));
            assertResult(result, 1, 0, 4, TerminationReason.SOLVED);
            assertThat(snapshots).hasSize(1);
            assertThat(f.preparations).isZero();
        }
    }

    @Test
    void zeroGenerationLimitPrecedesAnOtherwiseExhaustedBudget() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 0, 4));
        assertResult(result, 1, 0, 4, TerminationReason.GENERATION_LIMIT);
        assertThat(f.mutations).isZero();
    }

    @Test
    void solvedFirstChildStillCompletesGenerationAndWinsBothLimitTies() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            Fixture f = new Fixture(direction, 1, 2, 3, 4);
            f.addMutants(direction == MIN ? new double[] {-10, 5, 6} : new double[] {10, 0, 1});
            f.solved = score -> direction == MIN ? score <= -10 : score >= 10;
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 1, 7), f::cross,
                    f::mutateChild, noDraws(f), collect(f, snapshots));
            assertResult(result, direction == MIN ? -10 : 10, 1, 7, TerminationReason.SOLVED);
            assertThat(f.mutations).isEqualTo(3);
            assertThat(snapshots).hasSize(2);
            assertThat(snapshots.get(1).getEvaluations()).isEqualTo(7);
            assertThat(f.events.subList(f.events.size() - 2, f.events.size())).containsExactly("O1", "S");
        }
    }

    @Test
    void completedGenerationLimitWinsAnUnsolvedExactBudgetTie() {
        Fixture f = new Fixture(MAX, 1, 2, 3, 4);
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 1, 7), f::cross,
                f::mutateChild, noDraws(f));
        assertResult(result, 4, 1, 7, TerminationReason.GENERATION_LIMIT);
        assertThat(f.preparations).isEqualTo(1);
    }

    @Test
    void budgetStopPublishesOnlyTheInitialAndCompletedGenerationSnapshots() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 10, 10), f::cross,
                f::mutateChild, noDraws(f), collect(f, snapshots));
        assertResult(result, 1, 2, 10, TerminationReason.EVALUATION_BUDGET);
        assertThat(snapshots).hasSize(3);
        for (int i = 0; i < 3; i++) {
            assertThat(snapshots.get(i).getCompletedGenerations()).isEqualTo(i);
            assertThat(snapshots.get(i).getEvaluations()).isEqualTo(4L + 3L * i);
            assertThat(snapshots.get(i).getPopulationSize()).isEqualTo(4);
        }
        assertThat(f.evaluations).isEqualTo(10);
    }

    @Test
    void objectiveCallsInsideCustomOperatorsAreOutsideTheDirectRunnerBudget() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 10, 7), f::cross,
                (candidate, rate, random) -> { f.evaluate(candidate); return f.mutateChild(candidate, rate, random); },
                noDraws(f), snapshots::add);
        assertResult(result, 1, 1, 7, TerminationReason.EVALUATION_BUDGET);
        assertThat(f.evaluations).isEqualTo(10);
        assertThat(snapshots).hasSize(2);
        assertThat(snapshots.get(1).getEvaluations()).isEqualTo(7);
    }

    @Test
    void observerFailurePropagatesBeforeBudgetOrGenerationTermination() {
        for (int failingGeneration : new int[] {0, 1}) {
            Fixture f = new Fixture(MIN, 1, 2, 3, 4);
            RuntimeException failure = new IllegalStateException("observer failed");
            List<ObjectiveStatistics> delivered = new ArrayList<>();
            long cap = failingGeneration == 0 ? 4 : 7;
            assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(4, failingGeneration, cap), f::cross,
                    f::mutateChild, noDraws(f), snapshot -> {
                        delivered.add(snapshot);
                        if (snapshot.getCompletedGenerations() == failingGeneration) throw failure;
                    })).isSameAs(failure);
            assertThat(delivered).hasSize(failingGeneration + 1);
            assertThat(f.evaluations).isEqualTo(4 + 3 * failingGeneration);
            assertThat(f.solvedChecks).isEqualTo(failingGeneration);
        }
    }

    @Test
    void failedChildEvaluationReturnsNoPartialResultOrSnapshot() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        f.nonfiniteAt = 5;
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> new GeneticAlgorithm().solve(f, config(4, 5, 7), f::cross,
                f::mutateChild, noDraws(f), snapshots::add)).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("finite");
        assertThat(snapshots).hasSize(1);
        assertThat(snapshots.get(0).getEvaluations()).isEqualTo(4);
        assertThat(f.evaluations).isEqualTo(5);
        assertThat(f.mutations).isEqualTo(1);
    }

    @Test
    void finiteExtremeLegacyScoresRemainAcceptedWhileObservedStatisticsCanFail() {
        for (int overload = 0; overload < 3; overload++) {
            Fixture f = new Fixture(MIN, -Double.MAX_VALUE, Double.MAX_VALUE);
            OptimizationResult<Candidate> result = run(f, config(2, 5, 2), overload, new ArrayList<>());
            assertResult(result, -Double.MAX_VALUE, 0, 2, TerminationReason.EVALUATION_BUDGET);
        }
        Fixture f = new Fixture(MIN, -Double.MAX_VALUE, Double.MAX_VALUE);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> run(f, config(2, 5, 2), 3, snapshots)).isInstanceOf(IllegalArgumentException.class);
        assertThat(snapshots).isEmpty();
        assertThat(f.evaluations).isEqualTo(2);
    }

    @Test
    void budgetedTspAndContinuousRunsReplayAgainstTheSameCompletedGenerationReference() {
        for (long seed : new long[] {42L, 773L}) {
            assertDomainReplay(() -> new PermutationTspProblem(List.of(new TspProblem.City(0, 0),
                    new TspProblem.City(2, 0), new TspProblem.City(3, 2),
                    new TspProblem.City(1, 4), new TspProblem.City(-1, 2)), TspProblem.LocalSearch.NONE), seed);
            assertDomainReplay(() -> new ContinuousFunctionProblem(3, -2, 3,
                    ContinuousFunctionProblem.Function.RASTRIGIN), seed);
        }
    }

    private static OptimizationConfig config(int size, int generations, long cap) {
        return new OptimizationConfig(size, generations, Math.min(3, size), 1.0, 0.0, 42L, cap);
    }

    private static OptimizationResult<Candidate> run(Fixture f, OptimizationConfig config, int overload,
            List<ObjectiveStatistics> snapshots) {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        return switch (overload) {
            case 0 -> ga.solve(f, config);
            case 1 -> ga.solve(f, config, f::cross, f::mutateChild);
            case 2 -> ga.solve(f, config, f::cross, f::mutateChild, noDraws(f));
            case 3 -> ga.solve(f, config, f::cross, f::mutateChild, noDraws(f), collect(f, snapshots));
            default -> throw new AssertionError("Unexpected overload");
        };
    }

    private static void assertResult(OptimizationResult<?> result, double fitness, int generations,
            long evaluations, TerminationReason reason) {
        assertThat(Double.doubleToRawLongBits(result.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(fitness));
        assertThat(result.getGenerations()).isEqualTo(generations);
        assertThat(result.getEvaluations()).isEqualTo(evaluations);
        assertThat(result.getTerminationReason()).isSameAs(reason);
    }

    private static void assertSameOriginalResult(OptimizationResult<?> a, OptimizationResult<?> b) {
        assertThat(b.getBestSolution()).isEqualTo(a.getBestSolution());
        assertThat(Double.doubleToRawLongBits(b.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(a.getBestFitness()));
        assertThat(b.getGenerations()).isEqualTo(a.getGenerations());
        assertThat(b.getEvaluations()).isEqualTo(a.getEvaluations());
    }

    private static <S> void assertDomainReplay(Supplier<OptimizationProblem<S>> factory, long seed) {
        DomainTrace<S> limited = new DomainTrace<>(factory.get());
        DomainTrace<S> reference = new DomainTrace<>(factory.get());
        GeneticAlgorithm ga = new GeneticAlgorithm();
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<S> a = ga.solve(limited, new OptimizationConfig(8, 5, 3, 0.8, 0.4, seed, 22),
                limited::crossover, limited::mutate, new StochasticUniversalParentSelection(), snapshots::add);
        OptimizationResult<S> b = ga.solve(reference, new OptimizationConfig(8, 2, 3, 0.8, 0.4, seed),
                reference::crossover, reference::mutate, new StochasticUniversalParentSelection());
        assertSameOriginalResult(a, b);
        assertThat(a.getTerminationReason()).isSameAs(TerminationReason.EVALUATION_BUDGET);
        assertThat(b.getTerminationReason()).isSameAs(TerminationReason.GENERATION_LIMIT);
        assertThat(a.getGenerations()).isEqualTo(2);
        assertThat(limited.calls).isEqualTo(22);
        assertThat(reference.calls).isEqualTo(22);
        assertThat(limited.random.nextLong()).isEqualTo(reference.random.nextLong());
        assertThat(snapshots).hasSize(3);
        for (int i = 0; i < 3; i++) {
            assertThat(snapshots.get(i).getCompletedGenerations()).isEqualTo(i);
            assertThat(snapshots.get(i).getEvaluations()).isEqualTo(8L + 7L * i);
        }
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
