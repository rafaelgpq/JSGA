package com.rafaelgpq.jsga.optimization;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import com.rafaelgpq.jsga.optimization.problems.ContinuousFunctionProblem;
import com.rafaelgpq.jsga.optimization.problems.PermutationTspProblem;
import com.rafaelgpq.jsga.optimization.problems.TspProblem;
import com.rafaelgpq.jsga.optimization.replacement.GenerationalReplacement;
import com.rafaelgpq.jsga.optimization.replacement.ReplacementPolicy;
import com.rafaelgpq.jsga.optimization.selection.LinearRankParentSelection;
import com.rafaelgpq.jsga.optimization.selection.ParentSampler;
import com.rafaelgpq.jsga.optimization.selection.ParentSelection;
import com.rafaelgpq.jsga.optimization.selection.RouletteParentSelection;
import com.rafaelgpq.jsga.optimization.selection.StochasticUniversalParentSelection;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.DoublePredicate;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * Tests pluggable replacement contracts at the optimizer boundary: whole-batch planning, survivor identity, cached evaluation accounting, best-ever tracking, observations, RNG replay and failure ordering. Includes scripted and real-domain fixtures.
 */
class GeneticAlgorithmReplacementTest {
    /**
     * Minimization direction alias.
     */
    private static final ObjectiveDirection MIN = ObjectiveDirection.MINIMIZE;
    /**
     * Maximization direction alias.
     */
    private static final ObjectiveDirection MAX = ObjectiveDirection.MAXIMIZE;

    /**
     * Across both directions and four legacy solve overloads, compares the explicit default one-elite replacement to the legacy route: exact results, parent trace, next RNG draw, ten calls and observer presence.
     */
    @Test
    void allLegacySolveFormsMatchAnExplicitOneEliteReplacement() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int overload = 0; overload < 4; overload++) {
                Fixture old = new Fixture(direction, 1, 2, 3, 4), explicit = new Fixture(direction, 1, 2, 3, 4);
                OptimizationConfig config = config(4, 2, 0);
                GeneticAlgorithm ga = new GeneticAlgorithm();
                List<ObjectiveStatistics> a = new ArrayList<>(), b = new ArrayList<>();
                OptimizationResult<Candidate> x = switch (overload) {
                    case 0 -> ga.solve(old, config);
                    case 1 -> ga.solve(old, config, old::cross, old::mutateChild);
                    case 2 -> ga.solve(old, config, old::cross, old::mutateChild, instrument(old, policy(0)));
                    case 3 -> ga.solve(old, config, old::cross, old::mutateChild, instrument(old, policy(0)), collect(old, a));
                    default -> throw new AssertionError();
                };
                OptimizationResult<Candidate> y = overload == 3
                        ? ga.solveWithReplacement(explicit, config, explicit::cross, explicit::mutateChild,
                                instrument(explicit, policy(0)), track(explicit, new GenerationalReplacement<>()), collect(explicit, b))
                        : ga.solveWithReplacement(explicit, config, explicit::cross, explicit::mutateChild,
                                instrument(explicit, policy(0)), track(explicit, new GenerationalReplacement<>()));
                sameResult(x, y);
                assertThat(explicit.parents).containsExactlyElementsOf(old.parents);
                assertThat(explicit.random.nextLong()).isEqualTo(old.random.nextLong());
                assertThat(explicit.evaluations).isEqualTo(10);
                assertThat(b).hasSize(overload == 3 ? 3 : 0);
            }
        }
    }

    /**
     * For both directions, four selectors and observed/plain variants, pins literal parent traces and four next-long sentinels for one-elite replacement at seven evaluations.
     */
    @Test
    void explicitDefaultKeepsAllFourPoliciesLiteralTracesAndRngSentinels() {
        List<List<Integer>> minParents = List.of(List.of(1, 1, 1, 2, 2, 1), List.of(2, 2, 1, 2, 1, 1),
                List.of(1, 1, 1, 2, 2, 3), List.of(3, 2, 1, 2, 1, 1));
        List<List<Integer>> maxParents = List.of(List.of(3, 4, 4, 2, 4, 4), List.of(4, 4, 3, 4, 3, 3),
                List.of(2, 3, 3, 4, 4, 4), List.of(4, 4, 2, 4, 3, 2));
        long[] sentinels = {-4613416830416070574L, -4004755535478349341L,
                -6169532649852302182L, -4004755535478349341L};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int mode = 0; mode < 4; mode++) {
                for (boolean observed : new boolean[] {false, true}) {
                    Fixture f = new Fixture(direction, 1, 2, 3, 4);
                    List<ObjectiveStatistics> snapshots = new ArrayList<>();
                    GeneticAlgorithm ga = new GeneticAlgorithm();
                    ParentSelection selection = instrument(f, policy(mode));
                    ReplacementPolicy<Candidate> replacement = track(f, new GenerationalReplacement<>());
                    OptimizationResult<Candidate> result = observed
                            ? ga.solveWithReplacement(f, config(4, 1, 0), f::cross, f::mutateChild, selection, replacement, collect(f, snapshots))
                            : ga.solveWithReplacement(f, config(4, 1, 0), f::cross, f::mutateChild, selection, replacement);
                    result(result, direction == MIN ? 1 : 4, 1, 7, TerminationReason.GENERATION_LIMIT);
                    assertThat(f.parents).containsExactlyElementsOf((direction == MIN ? minParents : maxParents).get(mode));
                    assertThat(f.random.nextLong()).isEqualTo(sentinels[mode]);
                    assertThat(snapshots).hasSize(observed ? 2 : 0);
                }
            }
        }
    }

    /**
     * For elite counts 0 through 3, requires each planned batch to contain 4-elite children, twice as many parent picks, two batches, exact call totals and three snapshots.
     */
    @Test
    void eachEliteCountDeterminesTheActualEvaluationAndMatingBudgets() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int elite = 0; elite < 4; elite++) {
                Fixture f = new Fixture(direction, 1, 2, 3, 4);
                List<ObjectiveStatistics> snapshots = new ArrayList<>();
                OptimizationResult<Candidate> result = solve(f, config(4, 2, 0), new GenerationalReplacement<>(elite), snapshots);
                int m = 4 - elite;
                result(result, direction == MIN ? 1 : 4, 2, 4L + 2L * m, TerminationReason.GENERATION_LIMIT);
                assertThat(f.plans).containsExactly(m, m);
                assertThat(f.parentBudgets).containsExactly(2L * m, 2L * m);
                assertThat(f.childCounts).containsExactly(m, m);
                assertThat(f.mutations).isEqualTo(2 * m);
                assertThat(snapshots).hasSize(3);
                for (int g = 0; g <= 2; g++) assertThat(snapshots.get(g).getEvaluations()).isEqualTo(4L + (long) g * m);
            }
        }
    }

    /**
     * Plans 1,3,2,1 with cap ten; admits first three and denies fourth, requiring 2,6,4 parent picks and snapshot evaluations 4,5,8,10.
     */
    @Test
    void variablePlansAreCalledOnceAndTheDeniedNextPlanDoesNoGenerationWork() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        Deque<Integer> counts = new ArrayDeque<>(List.of(1, 3, 2, 1));
        ReplacementPolicy<Candidate> variable = custom(n -> counts.remove(), (parents, children, direction, random) -> parents);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<Candidate> result = solve(f, config(4, 10, 10), variable, snapshots);
        result(result, 1, 3, 10, TerminationReason.EVALUATION_BUDGET);
        assertThat(f.plans).containsExactly(1, 3, 2, 1);
        assertThat(f.parentBudgets).containsExactly(2L, 6L, 4L);
        assertThat(f.childCounts).containsExactly(1, 3, 2);
        assertThat(snapshots).hasSize(4);
        assertThat(snapshots.stream().map(ObjectiveStatistics::getEvaluations).toList()).containsExactly(4L, 5L, 8L, 10L);
    }

    /**
     * Tests two budget grids for zero and two elites, using batch size 4-elite instead of assuming three offspring. Pins generation counts, hard-cap compliance, planning count and observer count.
     */
    @Test
    void literalBudgetGridsUsePlannedChildrenInsteadOfTheOldPopulationMinusOne() {
        long[][] caps = {{4, 7, 8, 11, 12, 23, 24}, {4, 5, 6, 7, 8, 13, 14}};
        int[] elites = {0, 2};
        int[] generations = {0, 0, 1, 1, 2, 4, 5};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int row = 0; row < caps.length; row++) {
                for (int i = 0; i < generations.length; i++) {
                    Fixture f = new Fixture(direction, 1, 2, 3, 4);
                    List<ObjectiveStatistics> snapshots = new ArrayList<>();
                    OptimizationResult<Candidate> result = solve(f, config(4, 5, caps[row][i]), new GenerationalReplacement<>(elites[row]), snapshots);
                    int g = generations[i], m = 4 - elites[row];
                    result(result, direction == MIN ? 1 : 4, g, 4L + (long) g * m,
                            g == 5 ? TerminationReason.GENERATION_LIMIT : TerminationReason.EVALUATION_BUDGET);
                    assertThat(result.getEvaluations()).isLessThanOrEqualTo(caps[row][i]);
                    assertThat(f.plans).hasSize(g == 5 ? g : g + 1);
                    assertThat(f.childCounts).hasSize(g);
                    assertThat(snapshots).hasSize(g + 1);
                }
            }
        }
    }

    /**
     * Integer.MAX_VALUE planned children with budget exhausted at initialization is denied before offspring allocation or mating. Requires untouched RNG sentinel and one initial snapshot.
     */
    @Test
    void hugePositivePlanIsDeniedBeforeOffspringAllocationOrMating() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        ReplacementPolicy<Candidate> huge = custom(n -> Integer.MAX_VALUE, (p, c, d, r) -> { throw new AssertionError("Denied generation"); });
        OptimizationResult<Candidate> result = solve(f, config(4, 5, 4), huge, snapshots);
        result(result, 1, 0, 4, TerminationReason.EVALUATION_BUDGET);
        assertThat(f.plans).containsExactly(Integer.MAX_VALUE);
        assertThat(f.parentBudgets).isEmpty();
        assertThat(f.mutations).isZero();
        assertThat(f.random.nextLong()).isEqualTo(-5025562857975149833L);
        assertThat(snapshots).hasSize(1);
    }

    /**
     * Custom replacement chooses one parent randomly and appends three children. Two fresh runs must share deterministic parent/replacement pick traces and next random value, with distinct stream objects and final R,O2,S ordering.
     */
    @Test
    void replacementReceivesTheSameRunRngAndItsDocumentedDrawsReplay() {
        Fixture a = new Fixture(MIN, 1, 2, 3, 4), b = new Fixture(MIN, 1, 2, 3, 4);
        for (Fixture f : List.of(a, b)) {
            ReplacementPolicy<Candidate> randomPolicy = custom(n -> 3, (parents, children, direction, random) -> {
                int pick = random.nextInt(parents.size()); f.replacementPicks.add(pick);
                List<EvaluatedSolution<Candidate>> out = new ArrayList<>(); out.add(parents.get(pick)); out.addAll(children); return out;
            });
            result(solve(f, config(4, 2, 0), randomPolicy, new ArrayList<>()), 1, 2, 10, TerminationReason.GENERATION_LIMIT);
        }
        assertThat(a.random).isNotSameAs(b.random);
        assertThat(a.replacementPicks).hasSize(2).containsExactlyElementsOf(b.replacementPicks);
        assertThat(a.parents).containsExactlyElementsOf(b.parents);
        assertThat(a.random.nextLong()).isEqualTo(b.random.nextLong());
        assertThat(a.events.subList(a.events.size() - 3, a.events.size())).containsExactly("R", "O2", "S");
    }

    /**
     * For two elites, first survivors [1,2,9,8] must be the next mating score order. Requires best one, worst nine, mean five and sample deviation sqrt(50/3) at first replacement, with eight total calls.
     */
    @Test
    void observationsAndNextMatingScoresUseTheExactSurvivorOrder() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); f.addMutants(9, 8, 7, 6);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        result(solve(f, config(4, 2, 0), new GenerationalReplacement<>(2), snapshots), 1, 2, 8, TerminationReason.GENERATION_LIMIT);
        assertThat(f.matingScores).containsExactly(List.of(1.0, 2.0, 3.0, 4.0), List.of(1.0, 2.0, 9.0, 8.0));
        assertThat(snapshots).hasSize(3);
        ObjectiveStatistics first = snapshots.get(1);
        assertThat(first.getBestFitness()).isEqualTo(1);
        assertThat(first.getWorstFitness()).isEqualTo(9);
        assertThat(first.getMeanFitness()).isEqualTo(5);
        assertThat(first.getSampleStandardDeviation()).isCloseTo(Math.sqrt(50.0 / 3.0), within(8.0 * Math.ulp(Math.sqrt(50.0 / 3.0))));
        assertThat(f.evaluations).isEqualTo(8);
    }

    /**
     * Zero elites can replace all initial best candidates by worse offspring. The population snapshot best changes to ten or -10, but the result retains the original best ID and score.
     */
    @Test
    void zeroElitesCanLoseThePopulationBestWithoutLosingTheResultIncumbent() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            Fixture f = new Fixture(direction, 1, 2, 3, 4);
            f.addMutants(direction == MIN ? new double[] {10, 20, 30, 40} : new double[] {-10, -20, -30, -40});
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            OptimizationResult<Candidate> result = solve(f, config(4, 1, 8), new GenerationalReplacement<>(0), snapshots);
            result(result, direction == MIN ? 1 : 4, 1, 8, TerminationReason.GENERATION_LIMIT);
            assertThat(snapshots.get(1).getBestFitness()).isEqualTo(direction == MIN ? 10 : -10);
            assertThat(result.getBestSolution().id()).isEqualTo(direction == MIN ? 1 : 4);
        }
    }

    /**
     * Custom policy discards all five children including a solved first child of score -100 or 100. Requires complete batch, ten parent picks, nine calls, SOLVED and best-ever ID 100 despite unchanged survivor population best.
     */
    @Test
    void aDiscardedSolvedChildRemainsBestEverAndStillCompletesThePlannedBatch() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            Fixture f = new Fixture(direction, 1, 2, 3, 4);
            f.addMutants(direction == MIN ? new double[] {-100, 10, 20, 30, 40} : new double[] {100, -10, -20, -30, -40});
            f.solved = score -> direction == MIN ? score == -100 : score == 100;
            ReplacementPolicy<Candidate> discardAll = custom(n -> 5, (parents, children, d, random) -> parents);
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            OptimizationResult<Candidate> result = solve(f, config(4, 1, 9), discardAll, snapshots);
            result(result, direction == MIN ? -100 : 100, 1, 9, TerminationReason.SOLVED);
            assertThat(result.getBestSolution().id()).isEqualTo(100);
            assertThat(f.mutations).isEqualTo(5);
            assertThat(f.parentBudgets).containsExactly(10L);
            assertThat(snapshots.get(1).getBestFitness()).isEqualTo(direction == MIN ? 1 : 4);
            assertThat(f.childCounts).containsExactly(5);
        }
    }

    /**
     * Parent and child lists presented to replacement are unmodifiable. A return list containing repeated references to one supplied slot is allowed and copied; clearing that list after observation must not alter next mating scores or population size.
     */
    @Test
    void repeatedSurvivorSlotsAndLaterReturnListEditsDoNotCorruptThePopulation() {
        Fixture f = new Fixture(MAX, 1, 2, 3, 4);
        List<List<EvaluatedSolution<Candidate>>> returned = new ArrayList<>();
        ReplacementPolicy<Candidate> duplicates = custom(n -> 1, (parents, children, d, random) -> {
            assertThatThrownBy(() -> parents.clear()).isInstanceOf(UnsupportedOperationException.class);
            assertThatThrownBy(() -> children.clear()).isInstanceOf(UnsupportedOperationException.class);
            List<EvaluatedSolution<Candidate>> list = new ArrayList<>(Collections.nCopies(parents.size(), parents.get(0)));
            returned.add(list); return list;
        });
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solveWithReplacement(f, config(4, 2, 0), f::cross, f::mutateChild,
                instrument(f, noDrawPolicy()), track(f, duplicates), s -> {
                    snapshots.add(s);
                    if (s.getCompletedGenerations() > 0) returned.get(returned.size() - 1).clear();
                });
        result(result, 4, 2, 6, TerminationReason.GENERATION_LIMIT);
        assertThat(f.matingScores).containsExactly(List.of(1.0, 2.0, 3.0, 4.0), List.of(1.0, 1.0, 1.0, 1.0));
        assertThat(snapshots).hasSize(3);
        assertThat(snapshots.get(2).getPopulationSize()).isEqualTo(4);
    }

    /**
     * Null replacement, observer, variation, selector, config or problem must fail before any initialization or evaluation.
     */
    @Test
    void replacementAndObserverAndOtherCollaboratorsAreRequiredBeforeInitialization() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig cfg = config(4, 0, 4);
        ParentSelection selection = noDrawPolicy(); ReplacementPolicy<Candidate> replacement = new GenerationalReplacement<>();
        assertThatThrownBy(() -> ga.solveWithReplacement(f, cfg, f::cross, f::mutateChild, selection, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ga.solveWithReplacement(f, cfg, f::cross, f::mutateChild, selection, replacement, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ga.solveWithReplacement(f, cfg, null, f::mutateChild, selection, replacement)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ga.solveWithReplacement(f, cfg, f::cross, null, selection, replacement)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ga.solveWithReplacement(f, cfg, f::cross, f::mutateChild, null, replacement)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ga.solveWithReplacement(f, null, f::cross, f::mutateChild, selection, replacement)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ga.solveWithReplacement(null, cfg, f::cross, f::mutateChild, selection, replacement)).isInstanceOf(NullPointerException.class);
        assertThat(f.initializations).isZero(); assertThat(f.evaluations).isZero();
    }

    /**
     * Plans zero, -1 and minimum int fail with the positive-offspring diagnostic after initial observation but before mating or additional evaluations.
     */
    @Test
    void nonpositivePlansFailAfterTheInitialSnapshotAndBeforeAnyMating() {
        for (int bad : new int[] {0, -1, Integer.MIN_VALUE}) {
            Fixture f = new Fixture(MIN, 1, 2, 3, 4); List<ObjectiveStatistics> snapshots = new ArrayList<>();
            assertThatThrownBy(() -> solve(f, config(4, 1, 4), custom(n -> bad, (p, c, d, r) -> p), snapshots))
                    .isInstanceOf(IllegalArgumentException.class).hasMessage("Replacement offspring count must be positive.");
            assertThat(f.evaluations).isEqualTo(4); assertThat(f.parentBudgets).isEmpty();
            assertThat(f.childCounts).isEmpty(); assertThat(snapshots).hasSize(1);
        }
    }

    /**
     * Initial solved and zero-generation routes require only initial observation and four calls, never planning or replacement.
     */
    @Test
    void noGenerationOrInitialSolvedSkipsPlanningAndReplacement() {
        for (boolean solved : new boolean[] {false, true}) {
            Fixture f = new Fixture(MIN, 1, 2, 3, 4); f.solved = score -> solved;
            ReplacementPolicy<Candidate> unused = custom(n -> { throw new AssertionError("No planning"); }, (p, c, d, r) -> { throw new AssertionError("No replacement"); });
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            result(solve(f, config(4, solved ? 5 : 0, 4), unused, snapshots), 1, 0, 4,
                    solved ? TerminationReason.SOLVED : TerminationReason.GENERATION_LIMIT);
            assertThat(f.plans).isEmpty(); assertThat(snapshots).hasSize(1);
        }
    }

    /**
     * Exception from offspring planning propagates as the same object with four initial calls and no mating.
     */
    @Test
    void planningExceptionsPropagateWithoutSelectionOrAdditionalEvaluation() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); RuntimeException failure = new IllegalStateException("plan failed");
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> solve(f, config(4, 1, 0), custom(n -> { throw failure; }, (p, c, d, r) -> p), snapshots)).isSameAs(failure);
        assertThat(f.evaluations).isEqualTo(4); assertThat(f.parentBudgets).isEmpty(); assertThat(snapshots).hasSize(1);
    }

    /**
     * A null survivor list fails with the exact diagnostic after all three children were evaluated and only the initial snapshot was delivered.
     */
    @Test
    void nullReplacementPopulationReturnsNoPartialGenerationSnapshot() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> solve(f, config(4, 1, 0), custom(n -> 3, (p, c, d, r) -> null), snapshots))
                .isInstanceOf(NullPointerException.class).hasMessage("Replacement policy returned a null population.");
        assertThat(f.evaluations).isEqualTo(7); assertThat(snapshots).hasSize(1);
    }

    /**
     * Exception from replacement propagates unchanged after two child evaluations, with six total calls and no completed-generation observation.
     */
    @Test
    void replacementExceptionsPropagateAfterAllChildrenButBeforePublication() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); List<ObjectiveStatistics> snapshots = new ArrayList<>();
        RuntimeException failure = new IllegalArgumentException("replacement failed");
        assertThatThrownBy(() -> solve(f, config(4, 1, 0), custom(n -> 2, (p, c, d, r) -> { throw failure; }), snapshots)).isSameAs(failure);
        assertThat(f.evaluations).isEqualTo(6); assertThat(f.mutations).isEqualTo(2); assertThat(snapshots).hasSize(1);
    }

    /**
     * Rejects return sizes zero, three and five instead of configured four, and rejects null slots. Initial observation is the only delivered snapshot.
     */
    @Test
    void wrongSizesAndNullSurvivorSlotsAreRejected() {
        for (int size : new int[] {0, 3, 5}) {
            Fixture f = new Fixture(MIN, 1, 2, 3, 4); List<ObjectiveStatistics> snapshots = new ArrayList<>();
            assertThatThrownBy(() -> solve(f, config(4, 1, 0), custom(n -> 1,
                    (parents, children, d, r) -> Collections.nCopies(size, parents.get(0))), snapshots))
                    .isInstanceOf(IllegalArgumentException.class).hasMessage("Replacement population size must equal configured population size.");
            assertThat(f.evaluations).isEqualTo(5); assertThat(snapshots).hasSize(1);
        }
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> solve(f, config(4, 1, 0), custom(n -> 1, (p, c, d, r) -> {
            List<EvaluatedSolution<Candidate>> out = new ArrayList<>(p); out.set(2, null); return out;
        }), snapshots)).isInstanceOf(NullPointerException.class);
        assertThat(snapshots).hasSize(1);
    }

    /**
     * Rejects foreign evaluated slots and newly wrapped slots with identical solution and score; survivor authorization is by object identity, not value equality.
     */
    @Test
    void foreignAndEqualButRewrappedSurvivorsAreRejectedByIdentity() {
        for (boolean foreign : new boolean[] {false, true}) {
            Fixture f = new Fixture(MIN, 1, 2, 3, 4); List<ObjectiveStatistics> snapshots = new ArrayList<>();
            assertThatThrownBy(() -> solve(f, config(4, 1, 0), custom(n -> 1, (parents, children, d, r) -> {
                List<EvaluatedSolution<Candidate>> out = new ArrayList<>(parents);
                out.set(0, foreign ? new EvaluatedSolution<>(new Candidate(999, -999), -999)
                        : new EvaluatedSolution<>(parents.get(0).solution(), parents.get(0).fitness())); return out;
            }), snapshots)).isInstanceOf(IllegalArgumentException.class).hasMessage("Replacement survivors must be supplied evaluated slots.");
            assertThat(f.evaluations).isEqualTo(5); assertThat(snapshots).hasSize(1);
        }
    }

    /**
     * NaN first child prevents replacement and observation. Observer failure after an admitted two-child batch propagates without planning another batch; total calls six.
     */
    @Test
    void observerAndChildFailuresDoNotPublishPartialResultsOrAdvanceAnotherPlan() {
        Fixture child = new Fixture(MIN, 1, 2, 3, 4); child.nonfiniteAt = 5;
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> solve(child, config(4, 1, 0), new GenerationalReplacement<>(2), snapshots))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("finite");
        assertThat(child.childCounts).isEmpty(); assertThat(snapshots).hasSize(1);
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); RuntimeException failure = new IllegalStateException("observer failed");
        assertThatThrownBy(() -> new GeneticAlgorithm().solveWithReplacement(f, config(4, 5, 6), f::cross, f::mutateChild,
                instrument(f, noDrawPolicy()), track(f, new GenerationalReplacement<>(2)), s -> {
                    if (s.getCompletedGenerations() == 1) throw failure;
                })).isSameAs(failure);
        assertThat(f.plans).containsExactly(2); assertThat(f.evaluations).isEqualTo(6);
    }

    /**
     * Unobserved replacement accepts finite extreme scores, while observed initial statistics may be unrepresentable and fail before any plan or snapshot.
     */
    @Test
    void unobservedReplacementRetainsLegacyFiniteScoreAcceptance() {
        Fixture unobserved = new Fixture(MIN, -Double.MAX_VALUE, Double.MAX_VALUE);
        OptimizationResult<Candidate> result = new GeneticAlgorithm().solveWithReplacement(unobserved, config(2, 1, 3),
                unobserved::cross, unobserved::mutateChild, instrument(unobserved, noDrawPolicy()), track(unobserved, new GenerationalReplacement<>()));
        result(result, -Double.MAX_VALUE, 1, 3, TerminationReason.GENERATION_LIMIT);
        Fixture observed = new Fixture(MIN, -Double.MAX_VALUE, Double.MAX_VALUE); List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> solve(observed, config(2, 1, 3), new GenerationalReplacement<>(), snapshots)).isInstanceOf(IllegalArgumentException.class);
        assertThat(observed.plans).isEmpty(); assertThat(snapshots).isEmpty(); assertThat(observed.evaluations).isEqualTo(2);
    }

    /**
     * Uses opaque candidates whose equality, hashing and string conversion throw, proving the tested runner path uses supplied evaluated-slot identity without inspecting domain methods.
     */
    @Test
    void opaqueSolutionsDoNotNeedEqualityHashingOrStringInspection() {
        OpaqueProblem f = new OpaqueProblem();
        ReplacementPolicy<Opaque> keepParents = new ReplacementPolicy<>() {
            @Override public int offspringCount(int n) { return 1; }
            @Override public List<EvaluatedSolution<Opaque>> replace(List<EvaluatedSolution<Opaque>> p,
                    List<EvaluatedSolution<Opaque>> c, ObjectiveDirection d, Random random) { return p; }
        };
        OptimizationResult<Opaque> result = new GeneticAlgorithm().solveWithReplacement(f, config(4, 2, 6),
                (a, b, random) -> a, (a, rate, random) -> a, noDrawPolicy(), keepParents);
        assertThat(result.getBestSolution()).isSameAs(f.first);
        result(result, 1, 2, 6, TerminationReason.GENERATION_LIMIT);
    }

    /**
     * Across elite counts 0,2,7, four selectors and two seeds, compares observed/plain typed TSP and continuous Rastrigin runs using exact two-batch budgets.
     */
    @Test
    void typedDomainsReplayAcrossEliteCountsPoliciesSeedsAndObservationModes() {
        for (int elite : new int[] {0, 2, 7}) {
            for (int mode = 0; mode < 4; mode++) {
                for (long seed : new long[] {42L, 773L}) {
                    assertDomain(() -> new PermutationTspProblem(List.of(new TspProblem.City(0, 0), new TspProblem.City(2, 0),
                            new TspProblem.City(3, 2), new TspProblem.City(1, 4), new TspProblem.City(-1, 2)), TspProblem.LocalSearch.NONE), elite, mode, seed);
                    assertDomain(() -> new ContinuousFunctionProblem(3, -2, 3, ContinuousFunctionProblem.Function.RASTRIGIN), elite, mode, seed);
                }
            }
        }
    }

    /**
     * Builds seed-42 full crossover, zero mutation configuration with tournament size min(3,size).
     * @param size population size
     * @param generations generation cap
     * @param cap evaluation cap
     * @return configuration
     */
    private static OptimizationConfig config(int size, int generations, long cap) {
        return new OptimizationConfig(size, generations, Math.min(3, size), 1, 0, 42L, cap);
    }
    /**
     * Maps 0 to tournament size three, 1 to roulette, 2 to SUS and 3 to linear rank.
     * @param mode selection index
     * @return fresh selection policy
     */
    private static ParentSelection policy(int mode) {
        return switch (mode) {
            case 0 -> new TournamentParentSelection(3); case 1 -> new RouletteParentSelection();
            case 2 -> new StochasticUniversalParentSelection(); case 3 -> new LinearRankParentSelection();
            default -> throw new AssertionError();
        };
    }
    /**
     * Creates sampler always returning slot zero without random draws.
     * @return no-draw selection
     */
    private static ParentSelection noDrawPolicy() { return (scores, direction, count) -> random -> 0; }
    /**
     * Records P event, requested parent count and mating scores; checks count is twice planned children and stream identity before each delegated K pick.
     * @param f fixture
     * @param policy wrapped selection
     * @return recording selector
     */
    private static ParentSelection instrument(Fixture f, ParentSelection policy) {
        return (scores, direction, count) -> {
            f.events.add("P"); f.parentBudgets.add(count); f.matingScores.add(scores);
            assertThat(count).isEqualTo(2L * f.lastPlanned);
            ParentSampler sampler = policy.prepare(scores, direction, count);
            return random -> { f.use(random); f.events.add("K"); return sampler.select(random); };
        };
    }
    /**
     * Records L plan and its count, R replacement and actual child count. Checks direction, plan size and RNG identity before delegating.
     * @param f fixture
     * @param delegate wrapped replacement
     * @return recording policy
     */
    private static ReplacementPolicy<Candidate> track(Fixture f, ReplacementPolicy<Candidate> delegate) {
        return new ReplacementPolicy<>() {
            @Override public int offspringCount(int n) {
                f.events.add("L"); int count = delegate.offspringCount(n); f.plans.add(count); f.lastPlanned = count; return count;
            }
            @Override public List<EvaluatedSolution<Candidate>> replace(List<EvaluatedSolution<Candidate>> p,
                    List<EvaluatedSolution<Candidate>> c, ObjectiveDirection d, Random random) {
                f.use(random); f.events.add("R"); f.childCounts.add(c.size());
                assertThat(d).isSameAs(f.direction); assertThat(c).hasSize(f.lastPlanned);
                return delegate.replace(p, c, d, random);
            }
        };
    }
    /**
     * Builds replacement from independent supplied planning and survivor functions.
     * @param plan offspring count function
     * @param rule survivor rule
     * @return custom policy
     */
    private static ReplacementPolicy<Candidate> custom(IntUnaryOperator plan, SurvivorRule rule) {
        return new ReplacementPolicy<>() {
            @Override public int offspringCount(int n) { return plan.applyAsInt(n); }
            @Override public List<EvaluatedSolution<Candidate>> replace(List<EvaluatedSolution<Candidate>> p,
                    List<EvaluatedSolution<Candidate>> c, ObjectiveDirection d, Random r) { return rule.apply(p, c, d, r); }
        };
    }
    /**
     * Runs fixture with instrumented no-draw selector, replacement and observer.
     * @param f fixture
     * @param cfg configuration
     * @param replacement replacement policy
     * @param snapshots observer records
     * @return optimizer result
     */
    private static OptimizationResult<Candidate> solve(Fixture f, OptimizationConfig cfg,
            ReplacementPolicy<Candidate> replacement, List<ObjectiveStatistics> snapshots) {
        return new GeneticAlgorithm().solveWithReplacement(f, cfg, f::cross, f::mutateChild,
                instrument(f, noDrawPolicy()), track(f, replacement), collect(f, snapshots));
    }
    /**
     * Checks observed evaluations equal direct fixture calls, then records O-generation and snapshot.
     * @param f fixture
     * @param snapshots destination
     * @return observer
     */
    private static Consumer<ObjectiveStatistics> collect(Fixture f, List<ObjectiveStatistics> snapshots) {
        return s -> { assertThat(s.getEvaluations()).isEqualTo(f.evaluations); f.events.add("O" + s.getCompletedGenerations()); snapshots.add(s); };
    }
    /**
     * Checks raw score bits, generations, evaluation count and stop reason identity.
     * @param r result
     * @param fitness expected score
     * @param generations expected generations
     * @param evaluations expected calls
     * @param reason expected stop
     */
    private static void result(OptimizationResult<?> r, double fitness, int generations, long evaluations, TerminationReason reason) {
        assertThat(Double.doubleToRawLongBits(r.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(fitness));
        assertThat(r.getGenerations()).isEqualTo(generations); assertThat(r.getEvaluations()).isEqualTo(evaluations);
        assertThat(r.getTerminationReason()).isSameAs(reason);
    }
    /**
     * Requires equal best candidates and terminal metrics.
     * @param a reference run
     * @param b comparison run
     */
    private static void sameResult(OptimizationResult<?> a, OptimizationResult<?> b) {
        assertThat(b.getBestSolution()).isEqualTo(a.getBestSolution());
        result(b, a.getBestFitness(), a.getGenerations(), a.getEvaluations(), a.getTerminationReason());
    }
    /**
     * Runs two fresh domain fixtures with population eight and budget 8+2(8-elite). Requires two batches, identical results and next RNG value, distinct streams, matching direct counts and three snapshots.
     * @param <S> candidate representation
     * @param factory fresh problem supplier
     * @param elite survivor count
     * @param mode selector index
     * @param seed seed
     */
    private static <S> void assertDomain(Supplier<OptimizationProblem<S>> factory, int elite, int mode, long seed) {
        DomainTrace<S> a = new DomainTrace<>(factory.get()), b = new DomainTrace<>(factory.get());
        long budget = 8L + 2L * (8 - elite);
        OptimizationConfig cfg = new OptimizationConfig(8, 5, 3, 0.8, 0.4, seed, budget);
        GeneticAlgorithm ga = new GeneticAlgorithm(); List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<S> x = ga.solveWithReplacement(a, cfg, a::crossover, a::mutate, policy(mode), new GenerationalReplacement<>(elite));
        OptimizationResult<S> y = ga.solveWithReplacement(b, cfg, b::crossover, b::mutate, policy(mode), new GenerationalReplacement<>(elite), snapshots::add);
        sameResult(x, y); assertThat(x.getGenerations()).isEqualTo(2); assertThat(x.getEvaluations()).isEqualTo(budget);
        assertThat(x.getTerminationReason()).isSameAs(TerminationReason.EVALUATION_BUDGET);
        assertThat(a.calls).isEqualTo(budget); assertThat(b.calls).isEqualTo(budget);
        assertThat(a.random).isNotSameAs(b.random); assertThat(a.random.nextLong()).isEqualTo(b.random.nextLong());
        assertThat(snapshots).hasSize(3);
        for (int g = 0; g <= 2; g++) assertThat(snapshots.get(g).getEvaluations()).isEqualTo(8L + (long) g * (8 - elite));
    }
    /**
     * Functional fixture for a supplied survivor selection rule.
     */
    @FunctionalInterface private interface SurvivorRule {
        /**
         * Receives the exact evaluated parent and child slots, direction and run stream.
         * @param parents evaluated parents
         * @param children evaluated children
         * @param direction objective direction
         * @param random run RNG
         * @return survivor list
         */
        List<EvaluatedSolution<Candidate>> apply(List<EvaluatedSolution<Candidate>> parents,
                List<EvaluatedSolution<Candidate>> children, ObjectiveDirection direction, Random random);
    }
    /**
     * Immutable candidate ID and prescribed raw score.
     * @param id identity
     * @param score objective
     */
    private record Candidate(int id, double score) {}
    /**
     * Scripted problem recording planning, mating, variation, evaluation, replacement and observation events.
     */
    private static final class Fixture implements OptimizationProblem<Candidate> {
        /**
         * Objective direction.
         */
        final ObjectiveDirection direction; /**
  * Initial scores in order.
  */
    final double[] initial;
        /**
         * Queued mutant candidates.
         */
        final Deque<Candidate> mutants = new ArrayDeque<>(); /**
  * Parent identity trace.
  */
    final List<Integer> parents = new ArrayList<>();
        /**
         * Planned child counts, actual batch sizes and replacement-specific random picks.
         */
        final List<Integer> plans = new ArrayList<>(), childCounts = new ArrayList<>(), replacementPicks = new ArrayList<>();
        /**
         * Requested parent-pick counts.
         */
        final List<Long> parentBudgets = new ArrayList<>(); /**
  * Score snapshots passed to selection.
  */
    final List<List<Double>> matingScores = new ArrayList<>();
        /**
         * Ordered callback event log.
         */
        final List<String> events = new ArrayList<>(); /**
  * First RNG identity observed.
  */
    Random random;
        /**
         * Initialization, evaluation and mutation counters, last planned batch size and optional nonfinite-call index.
         */
        int initializations, evaluations, mutations, lastPlanned, nonfiniteAt = -1;
        /**
         * Raw-score stopping predicate.
         */
        DoublePredicate solved = score -> false;
        /**
         * Stores direction, scores and default last plan of n-1.
         * @param direction objective direction
         * @param scores initial objectives
         */
        Fixture(ObjectiveDirection direction, double... scores) { this.direction = direction; initial = scores; lastPlanned = scores.length - 1; }
        /**
         * Captures first RNG and checks identity thereafter.
         * @param value random source
         */
        void use(Random value) { if (random == null) random = value; assertThat(value).isSameAs(random); }
        /**
         * Queues mutants with IDs beginning at 100 plus queue size.
         * @param values raw scores
         */
        void addMutants(double... values) { for (double value : values) mutants.add(new Candidate(100 + mutants.size(), value)); }
        /**
         * Returns fixture name.
         * @return label
         */
        @Override public String name() { return "replacement-fixture"; }
        /**
         * Returns configured direction.
         * @return direction
         */
        @Override public ObjectiveDirection objectiveDirection() { return direction; }
        /**
         * Checks RNG and creates next one-based candidate, recording I.
         * @param random source
         * @return initial candidate
         */
        @Override public Candidate randomSolution(Random random) { use(random); int index = initializations++; events.add("I"); return new Candidate(index + 1, initial[index]); }
        /**
         * Records E and increments count; optionally injects NaN at designated call.
         * @param candidate candidate
         * @return raw score
         */
        @Override public double evaluate(Candidate candidate) { events.add("E"); evaluations++; return evaluations == nonfiniteAt ? Double.NaN : candidate.score(); }
        /**
         * Checks stream, records C and parent IDs, returns first parent.
         * @param a first parent
         * @param b second parent
         * @param random source
         * @return first parent
         */
        Candidate cross(Candidate a, Candidate b, Random random) { use(random); events.add("C"); parents.add(a.id()); parents.add(b.id()); return a; }
        /**
         * Checks stream, records M, counts callback and asserts zero rate; returns queued child or identity.
         * @param candidate input
         * @param rate expected zero
         * @param random source
         * @return mutant
         */
        Candidate mutateChild(Candidate candidate, double rate, Random random) { use(random); events.add("M"); mutations++; assertThat(rate).isZero(); return mutants.isEmpty() ? candidate : mutants.remove(); }
        /**
         * Delegates to instrumented crossover.
         * @param a first parent
         * @param b second parent
         * @param random source
         * @return first parent
         */
        @Override public Candidate crossover(Candidate a, Candidate b, Random random) { return cross(a, b, random); }
        /**
         * Delegates to instrumented mutation.
         * @param candidate input
         * @param rate mutation rate
         * @param random source
         * @return mutant
         */
        @Override public Candidate mutate(Candidate candidate, double rate, Random random) { return mutateChild(candidate, rate, random); }
        /**
         * Records S and applies raw-score stopping predicate.
         * @param fitness raw objective
         * @return solved flag
         */
        @Override public boolean isSolved(double fitness) { events.add("S"); return solved.test(fitness); }
    }
    /**
     * Wrapper for real domains preserving objective and variation while counting direct calls and checking one stream.
     * @param <S> representation
     */
    private static final class DomainTrace<S> implements OptimizationProblem<S> {
        /**
         * Underlying domain.
         */
        final OptimizationProblem<S> delegate; /**
  * First observed RNG.
  */
    Random random; /**
  * Direct evaluation count.
  */
    int calls;
        /**
         * Stores domain delegate.
         * @param delegate domain
         */
        DomainTrace(OptimizationProblem<S> delegate) { this.delegate = delegate; }
        /**
         * Captures or checks RNG identity.
         * @param value RNG
         */
        void use(Random value) { if (random == null) random = value; assertThat(value).isSameAs(random); }
        /**
         * Preserves name.
         * @return label
         */
        @Override public String name() { return delegate.name(); }
        /**
         * Preserves objective direction.
         * @return direction
         */
        @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        /**
         * Checks stream and delegates initialization.
         * @param r RNG
         * @return initial solution
         */
        @Override public S randomSolution(Random r) { use(r); return delegate.randomSolution(r); }
        /**
         * Counts scoring callback and delegates.
         * @param solution candidate
         * @return score
         */
        @Override public double evaluate(S solution) { calls++; return delegate.evaluate(solution); }
        /**
         * Checks stream and delegates crossover.
         * @param a first parent
         * @param b second parent
         * @param r RNG
         * @return child
         */
        @Override public S crossover(S a, S b, Random r) { use(r); return delegate.crossover(a, b, r); }
        /**
         * Checks stream and delegates mutation.
         * @param solution candidate
         * @param rate probability
         * @param r RNG
         * @return mutant
         */
        @Override public S mutate(S solution, double rate, Random r) { use(r); return delegate.mutate(solution, rate, r); }
        /**
         * Delegates solved predicate.
         * @param score raw objective
         * @return solved decision
         */
        @Override public boolean isSolved(double score) { return delegate.isSolved(score); }
    }
    /**
     * Opaque candidate intentionally rejecting equality, hashing and formatting to detect inappropriate inspection.
     */
    private static final class Opaque {
        /**
         * Prescribed score.
         */
        final double score; /**
  * Stores raw score.
  * @param score prescribed objective
  */
    Opaque(double score) { this.score = score; }
        /**
         * Fails if domain equality is inspected.
         * @param o other object
         * @return never returns
         */
        @Override public boolean equals(Object o) { throw new AssertionError("Do not inspect domain equality"); }
        /**
         * Fails if domain hashing is inspected.
         * @return never returns
         */
        @Override public int hashCode() { throw new AssertionError("Do not inspect domain hashing"); }
        /**
         * Fails if domain formatting is inspected.
         * @return never returns
         */
        @Override public String toString() { throw new AssertionError("Do not inspect domain formatting"); }
    }
    /**
     * Opaque problem requiring explicit variation callbacks.
     */
    private static final class OpaqueProblem implements OptimizationProblem<Opaque> {
        /**
         * Number of generated initial candidates.
         */
        int initialized; /**
  * Reference to first initial candidate.
  */
    Opaque first;
        /**
         * Returns fixed fixture label.
         * @return name
         */
        @Override public String name() { return "opaque"; }
        /**
         * Creates a candidate with increasing score, remembering the first reference.
         * @param r unused RNG
         * @return initial candidate
         */
        @Override public Opaque randomSolution(Random r) { Opaque row = new Opaque(++initialized); if (first == null) first = row; return row; }
        /**
         * Returns stored objective without inspecting equality or formatting.
         * @param row candidate
         * @return raw score
         */
        @Override public double evaluate(Opaque row) { return row.score; }
        /**
         * Rejects legacy crossover invocation.
         * @param a first parent
         * @param b second parent
         * @param random RNG
         * @return never returns
         */
        @Override public Opaque crossover(Opaque a, Opaque b, Random random) { throw new AssertionError("Explicit crossover required"); }
        /**
         * Rejects legacy mutation invocation.
         * @param row candidate
         * @param rate probability
         * @param random RNG
         * @return never returns
         */
        @Override public Opaque mutate(Opaque row, double rate, Random random) { throw new AssertionError("Explicit mutation required"); }
    }
}
