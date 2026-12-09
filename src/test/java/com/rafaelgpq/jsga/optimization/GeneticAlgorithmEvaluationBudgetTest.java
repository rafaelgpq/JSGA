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

/**
 * Characterizes the hard direct objective-call budget for the generic generational optimizer, including whole-generation admission, stopping precedence, RNG boundaries, observers and exceptional callbacks. The budget excludes evaluations performed inside user operators.
 */
class GeneticAlgorithmEvaluationBudgetTest {
    /**
     * Minimization direction alias.
     */
    private static final ObjectiveDirection MIN = ObjectiveDirection.MINIMIZE;
    /**
     * Maximization direction alias.
     */
    private static final ObjectiveDirection MAX = ObjectiveDirection.MAXIMIZE;

    /**
     * Checks that the legacy six-argument configuration is equivalent to explicit unlimited budget zero for all settings, and that Long.MAX_VALUE is retained.
     */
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

    /**
     * Rejects negative and positive budgets below population four with the exact diagnostic; checks the original population, generation, tournament and finite probability validation still applies at zero, four and maximum-long budgets.
     */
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

    /**
     * Tests 12 budgets against both directions and four overloads. Requires the literal generation grid 5,0,0,0,1,1,1,2,4,5,5,5 and 4+3g calls; checks mutation, initializations, hard cap, stop reason and observer count.
     */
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

    /**
     * Across both directions, four policies and old/explicit unlimited constructors, requires literal six-parent traces and four frozen next-long sentinels at one generation and seven evaluations.
     */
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

    /**
     * Budget six cannot fund the next three-child generation after four initial calls. Requires no preparation, parents or mutations, one snapshot and the untouched seed-42 RNG sentinel.
     */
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

    /**
     * Compares cap-eight run to unlimited one-generation reference for both directions and all policies. Requires identical terminal metrics except stop reason, preparation/pick counts, events, parent trace, next random value and both snapshots statistical fields.
     */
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

    /**
     * For sizes 2,5,8 and caps 5,12,22, requires respectively 3,1,2 completed generations and 5,9,22 evaluations, demonstrating whole-generation admission at n-1 child calls.
     */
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

    /**
     * An initial score-one solution reports SOLVED at four calls even when the generation cap is zero or the budget exhausted; one initial snapshot and no preparation.
     */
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

    /**
     * With zero generations and budget equal to four initial calls, GENERATION_LIMIT wins an unsolved tie and mutation is not called.
     */
    @Test
    void zeroGenerationLimitPrecedesAnOtherwiseExhaustedBudget() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 0, 4));
        assertResult(result, 1, 0, 4, TerminationReason.GENERATION_LIMIT);
        assertThat(f.mutations).isZero();
    }

    /**
     * For both directions a solved first child must still allow the other two children, complete the generation, emit observation then solved check, and win simultaneous generation and evaluation limits.
     */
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

    /**
     * An unsolved completed generation with exactly seven allowed calls reports GENERATION_LIMIT rather than EVALUATION_BUDGET.
     */
    @Test
    void completedGenerationLimitWinsAnUnsolvedExactBudgetTie() {
        Fixture f = new Fixture(MAX, 1, 2, 3, 4);
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(f, config(4, 1, 7), f::cross,
                f::mutateChild, noDraws(f));
        assertResult(result, 4, 1, 7, TerminationReason.GENERATION_LIMIT);
        assertThat(f.preparations).isEqualTo(1);
    }

    /**
     * Budget ten admits exactly two generations with snapshots at generations 0,1,2 and evaluations 4,7,10; no partial or denied-generation observation.
     */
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

    /**
     * A custom mutation directly calls evaluate once per child in addition to the runner. Result and observer report seven runner evaluations while the fixture counts ten total calls.
     */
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

    /**
     * For observer failure at generation zero or one, requires the exact thrown exception before normal stop processing, the corresponding count of delivered snapshots and 4+3g actual evaluations.
     */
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

    /**
     * Injects NaN on the first child evaluation; requires finite-score diagnostic, only the initial snapshot, five attempted calls and one mutation.
     */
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

    /**
     * With finite extreme scores of both signs, unobserved overloads accept initial result and budget stop; observation statistics may overflow and reject before delivering a snapshot, despite both inputs being finite.
     */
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

    /**
     * Compares budget-limited typed TSP and continuous Rastrigin runs against the same two-generation reference at seeds 42 and 773.
     */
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

    /**
     * Builds seed-42 configuration with full crossover, zero mutation and tournament size min(3,population).
     * @param size population size
     * @param generations generation cap
     * @param cap direct evaluation cap
     * @return configuration
     */
    private static OptimizationConfig config(int size, int generations, long cap) {
        return new OptimizationConfig(size, generations, Math.min(3, size), 1.0, 0.0, 42L, cap);
    }

    /**
     * Dispatches modes zero through three to default, explicit operators, explicit selector and observer overloads.
     * @param f fixture
     * @param config run configuration
     * @param overload overload index
     * @param snapshots destination for observed mode
     * @return optimizer result
     */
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

    /**
     * Checks raw best score bits, completed generations, reported evaluations and termination reason identity.
     * @param result actual result
     * @param fitness expected score
     * @param generations expected generations
     * @param evaluations expected direct calls
     * @param reason expected stop
     */
    private static void assertResult(OptimizationResult<?> result, double fitness, int generations,
            long evaluations, TerminationReason reason) {
        assertThat(Double.doubleToRawLongBits(result.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(fitness));
        assertThat(result.getGenerations()).isEqualTo(generations);
        assertThat(result.getEvaluations()).isEqualTo(evaluations);
        assertThat(result.getTerminationReason()).isSameAs(reason);
    }

    /**
     * Compares solution, raw score bits, generation and evaluation counts without requiring the same termination reason.
     * @param a reference
     * @param b comparison
     */
    private static void assertSameOriginalResult(OptimizationResult<?> a, OptimizationResult<?> b) {
        assertThat(b.getBestSolution()).isEqualTo(a.getBestSolution());
        assertThat(Double.doubleToRawLongBits(b.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(a.getBestFitness()));
        assertThat(b.getGenerations()).isEqualTo(a.getGenerations());
        assertThat(b.getEvaluations()).isEqualTo(a.getEvaluations());
    }

    /**
     * Runs two fresh real-domain instances, population eight, SUS, fixed seed; a budget of 22 admits two generations and matches the unlimited two-generation reference, except stopping reason. Checks direct counts, next RNG value and snapshots at 8,15,22.
     * @param <S> representation
     * @param factory fresh problem supplier
     * @param seed random seed
     */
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
    /**
     * Maps modes 0 through 3 to size-three tournament, roulette, SUS and linear rank respectively. Rejects other fixture indices.
     * @param mode selector index
     * @return fresh selection policy
     */
    private static ParentSelection policy(int mode) {
        return switch (mode) {
            case 0 -> new TournamentParentSelection(3);
            case 1 -> new RouletteParentSelection();
            case 2 -> new StochasticUniversalParentSelection();
            case 3 -> new LinearRankParentSelection();
            default -> throw new AssertionError("Unexpected policy");
        };
    }

    /**
     * Wraps preparation to count P events, check objective direction and require twice the number of nonelite slots as the parent budget. The returned sampler checks the run RNG and records each K event before delegation.
     * @param f instrumented fixture
     * @param policy underlying selector
     * @return recording selector
     */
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

    /**
     * Wraps a sampler that always returns slot zero without consuming a random draw.
     * @param f instrumented fixture
     * @return recording no-draw policy
     */
    private static ParentSelection noDraws(Fixture f) {
        return instrument(f, (scores, direction, count) -> random -> 0);
    }

    /**
     * Captures the caller thread; each delivered snapshot must arrive synchronously on that thread and match the fixture direct evaluation count. Records the O-generation event and snapshot.
     * @param f instrumented fixture
     * @param snapshots ordered observer records
     * @return checking observer
     */
    private static Consumer<ObjectiveStatistics> collect(Fixture f, List<ObjectiveStatistics> snapshots) {
        Thread owner = Thread.currentThread();
        return snapshot -> {
            assertThat(Thread.currentThread()).isSameAs(owner);
            assertThat(snapshot.getEvaluations()).isEqualTo(f.evaluations);
            f.events.add("O" + snapshot.getCompletedGenerations());
            snapshots.add(snapshot);
        };
    }

    /**
     * Immutable test candidate with identity and prescribed score.
     * @param id candidate ID
     * @param score raw objective
     */
    private record Candidate(int id, double score) {}

    /**
     * Scripted optimizer problem with counted callbacks, ordered event trace and optional nonfinite objective injection.
     */
    private static final class Fixture implements OptimizationProblem<Candidate> {
        /**
         * Objective direction, mutable for preflight rejection tests.
         */
        ObjectiveDirection direction;
        /**
         * Initial raw scores in population order.
         */
        final double[] initial;
        /**
         * FIFO of scripted mutants.
         */
        final Deque<Candidate> mutants = new ArrayDeque<>();
        /**
         * Ordered parent identity trace.
         */
        final List<Integer> parents = new ArrayList<>();
        /**
         * Ordered candidate IDs received by mutation.
         */
        final List<Integer> mutationInputs = new ArrayList<>();
        /**
         * Callback trace including I initialization, E evaluation, P preparation, K pick, C crossover, M mutation, O observation and S solved check.
         */
        final List<String> events = new ArrayList<>();
        /**
         * First RNG identity captured during the run.
         */
        Random random;
        /**
         * Counters for initialization, evaluation, mutation, preparation, selection, direction queries and solved checks.
         */
        int initializations, evaluations, mutations, preparations, picks, directionCalls, solvedChecks;
        /**
         * One-based evaluation call at which to return NaN; negative disables injection.
         */
        int nonfiniteAt = -1;
        /**
         * Problem name, mutable for metadata validation.
         */
        String displayName = "observation-fixture";
        /**
         * Raw objective stopping predicate, initially false.
         */
        DoublePredicate solved = score -> false;
        /**
         * Stores direction and initial scores.
         * @param direction configured objective direction
         * @param initial scripted initial values
         */
        Fixture(ObjectiveDirection direction, double... initial) { this.direction = direction; this.initial = initial; }
        /**
         * Queues candidates with IDs starting at 100 plus current queue size.
         * @param values scripted mutant scores
         */
        void addMutants(double... values) {
            for (double value : values) mutants.add(new Candidate(100 + mutants.size(), value));
        }
        /**
         * Captures the first generator and asserts reference identity thereafter.
         * @param value caller-provided RNG
         */
        void use(Random value) {
            if (random == null) random = value;
            assertThat(value).isSameAs(random);
        }
        /**
         * Returns configured display name.
         * @return fixture name
         */
        @Override public String name() { return displayName; }
        /**
         * Counts direction queries and returns configured direction.
         * @return direction
         */
        @Override public ObjectiveDirection objectiveDirection() { directionCalls++; return direction; }
        /**
         * Records I, checks RNG identity and returns next initial score with one-based ID.
         * @param random run RNG
         * @return initial candidate
         */
        @Override public Candidate randomSolution(Random random) {
            use(random); events.add("I");
            int index = initializations++;
            return new Candidate(index + 1, initial[index]);
        }
        /**
         * Records E and increments evaluation count; returns NaN on the designated call, otherwise raw score.
         * @param candidate candidate
         * @return raw objective
         */
        @Override public double evaluate(Candidate candidate) {
            events.add("E"); evaluations++;
            return evaluations == nonfiniteAt ? Double.NaN : candidate.score();
        }
        /**
         * Records C, checks RNG and both parent IDs; returns the first parent unchanged.
         * @param a first parent
         * @param b second parent
         * @param random run RNG
         * @return first parent
         */
        Candidate cross(Candidate a, Candidate b, Random random) {
            use(random); events.add("C"); parents.add(a.id()); parents.add(b.id()); return a;
        }
        /**
         * Records M, checks RNG, records candidate ID and requires zero rate; returns queued mutant or original candidate.
         * @param candidate input
         * @param rate expected zero
         * @param random run RNG
         * @return mutant
         */
        Candidate mutateChild(Candidate candidate, double rate, Random random) {
            use(random); events.add("M"); mutations++; mutationInputs.add(candidate.id());
            assertThat(rate).isZero();
            return mutants.isEmpty() ? candidate : mutants.remove();
        }
        /**
         * Delegates to the instrumented crossover.
         * @param a first parent
         * @param b second parent
         * @param random run RNG
         * @return first parent
         */
        @Override public Candidate crossover(Candidate a, Candidate b, Random random) { return cross(a, b, random); }
        /**
         * Delegates to instrumented mutation.
         * @param candidate input
         * @param rate mutation rate
         * @param random run RNG
         * @return mutant
         */
        @Override public Candidate mutate(Candidate candidate, double rate, Random random) { return mutateChild(candidate, rate, random); }
        /**
         * Records S, increments solved checks and evaluates the configured raw-score predicate.
         * @param score raw objective
         * @return solved flag
         */
        @Override public boolean isSolved(double score) { events.add("S"); solvedChecks++; return solved.test(score); }
    }

    /**
     * Real-domain wrapper that counts direct scoring calls and asserts one RNG instance throughout a run.
     * @param <S> representation
     */
    private static final class DomainTrace<S> implements OptimizationProblem<S> {
        /**
         * Underlying real optimization problem.
         */
        final OptimizationProblem<S> delegate;
        /**
         * Direct objective callback count.
         */
        int calls;
        /**
         * First observed RNG.
         */
        Random random;
        /**
         * Stores delegate problem.
         * @param delegate real problem
         */
        DomainTrace(OptimizationProblem<S> delegate) { this.delegate = delegate; }
        /**
         * Preserves problem label.
         * @return name
         */
        @Override public String name() { return delegate.name(); }
        /**
         * Preserves objective direction.
         * @return direction
         */
        @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        /**
         * Captures or asserts RNG identity.
         * @param value supplied stream
         */
        private void use(Random value) {
            if (random == null) random = value;
            assertThat(value).isSameAs(random);
        }
        /**
         * Checks RNG before delegating initialization.
         * @param random run RNG
         * @return initialized candidate
         */
        @Override public S randomSolution(Random random) { use(random); return delegate.randomSolution(random); }
        /**
         * Counts direct objective call before delegating.
         * @param solution candidate
         * @return raw objective
         */
        @Override public double evaluate(S solution) { calls++; return delegate.evaluate(solution); }
        /**
         * Checks stream and delegates crossover.
         * @param a first parent
         * @param b second parent
         * @param random run RNG
         * @return offspring
         */
        @Override public S crossover(S a, S b, Random random) { use(random); return delegate.crossover(a, b, random); }
        /**
         * Checks stream and delegates mutation.
         * @param solution candidate
         * @param rate mutation probability
         * @param random run RNG
         * @return mutant
         */
        @Override public S mutate(S solution, double rate, Random random) { use(random); return delegate.mutate(solution, rate, random); }
        /**
         * Preserves delegate stopping semantics.
         * @param score raw objective
         * @return solved decision
         */
        @Override public boolean isSolved(double score) { return delegate.isSolved(score); }
    }
}
