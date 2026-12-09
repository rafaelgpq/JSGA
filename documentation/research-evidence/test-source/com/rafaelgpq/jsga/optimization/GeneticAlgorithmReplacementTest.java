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

class GeneticAlgorithmReplacementTest {
    private static final ObjectiveDirection MIN = ObjectiveDirection.MINIMIZE;
    private static final ObjectiveDirection MAX = ObjectiveDirection.MAXIMIZE;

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

    @Test
    void planningExceptionsPropagateWithoutSelectionOrAdditionalEvaluation() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); RuntimeException failure = new IllegalStateException("plan failed");
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> solve(f, config(4, 1, 0), custom(n -> { throw failure; }, (p, c, d, r) -> p), snapshots)).isSameAs(failure);
        assertThat(f.evaluations).isEqualTo(4); assertThat(f.parentBudgets).isEmpty(); assertThat(snapshots).hasSize(1);
    }

    @Test
    void nullReplacementPopulationReturnsNoPartialGenerationSnapshot() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); List<ObjectiveStatistics> snapshots = new ArrayList<>();
        assertThatThrownBy(() -> solve(f, config(4, 1, 0), custom(n -> 3, (p, c, d, r) -> null), snapshots))
                .isInstanceOf(NullPointerException.class).hasMessage("Replacement policy returned a null population.");
        assertThat(f.evaluations).isEqualTo(7); assertThat(snapshots).hasSize(1);
    }

    @Test
    void replacementExceptionsPropagateAfterAllChildrenButBeforePublication() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); List<ObjectiveStatistics> snapshots = new ArrayList<>();
        RuntimeException failure = new IllegalArgumentException("replacement failed");
        assertThatThrownBy(() -> solve(f, config(4, 1, 0), custom(n -> 2, (p, c, d, r) -> { throw failure; }), snapshots)).isSameAs(failure);
        assertThat(f.evaluations).isEqualTo(6); assertThat(f.mutations).isEqualTo(2); assertThat(snapshots).hasSize(1);
    }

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

    private static OptimizationConfig config(int size, int generations, long cap) {
        return new OptimizationConfig(size, generations, Math.min(3, size), 1, 0, 42L, cap);
    }
    private static ParentSelection policy(int mode) {
        return switch (mode) {
            case 0 -> new TournamentParentSelection(3); case 1 -> new RouletteParentSelection();
            case 2 -> new StochasticUniversalParentSelection(); case 3 -> new LinearRankParentSelection();
            default -> throw new AssertionError();
        };
    }
    private static ParentSelection noDrawPolicy() { return (scores, direction, count) -> random -> 0; }
    private static ParentSelection instrument(Fixture f, ParentSelection policy) {
        return (scores, direction, count) -> {
            f.events.add("P"); f.parentBudgets.add(count); f.matingScores.add(scores);
            assertThat(count).isEqualTo(2L * f.lastPlanned);
            ParentSampler sampler = policy.prepare(scores, direction, count);
            return random -> { f.use(random); f.events.add("K"); return sampler.select(random); };
        };
    }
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
    private static ReplacementPolicy<Candidate> custom(IntUnaryOperator plan, SurvivorRule rule) {
        return new ReplacementPolicy<>() {
            @Override public int offspringCount(int n) { return plan.applyAsInt(n); }
            @Override public List<EvaluatedSolution<Candidate>> replace(List<EvaluatedSolution<Candidate>> p,
                    List<EvaluatedSolution<Candidate>> c, ObjectiveDirection d, Random r) { return rule.apply(p, c, d, r); }
        };
    }
    private static OptimizationResult<Candidate> solve(Fixture f, OptimizationConfig cfg,
            ReplacementPolicy<Candidate> replacement, List<ObjectiveStatistics> snapshots) {
        return new GeneticAlgorithm().solveWithReplacement(f, cfg, f::cross, f::mutateChild,
                instrument(f, noDrawPolicy()), track(f, replacement), collect(f, snapshots));
    }
    private static Consumer<ObjectiveStatistics> collect(Fixture f, List<ObjectiveStatistics> snapshots) {
        return s -> { assertThat(s.getEvaluations()).isEqualTo(f.evaluations); f.events.add("O" + s.getCompletedGenerations()); snapshots.add(s); };
    }
    private static void result(OptimizationResult<?> r, double fitness, int generations, long evaluations, TerminationReason reason) {
        assertThat(Double.doubleToRawLongBits(r.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(fitness));
        assertThat(r.getGenerations()).isEqualTo(generations); assertThat(r.getEvaluations()).isEqualTo(evaluations);
        assertThat(r.getTerminationReason()).isSameAs(reason);
    }
    private static void sameResult(OptimizationResult<?> a, OptimizationResult<?> b) {
        assertThat(b.getBestSolution()).isEqualTo(a.getBestSolution());
        result(b, a.getBestFitness(), a.getGenerations(), a.getEvaluations(), a.getTerminationReason());
    }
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
    @FunctionalInterface private interface SurvivorRule {
        List<EvaluatedSolution<Candidate>> apply(List<EvaluatedSolution<Candidate>> parents,
                List<EvaluatedSolution<Candidate>> children, ObjectiveDirection direction, Random random);
    }
    private record Candidate(int id, double score) {}
    private static final class Fixture implements OptimizationProblem<Candidate> {
        final ObjectiveDirection direction; final double[] initial;
        final Deque<Candidate> mutants = new ArrayDeque<>(); final List<Integer> parents = new ArrayList<>();
        final List<Integer> plans = new ArrayList<>(), childCounts = new ArrayList<>(), replacementPicks = new ArrayList<>();
        final List<Long> parentBudgets = new ArrayList<>(); final List<List<Double>> matingScores = new ArrayList<>();
        final List<String> events = new ArrayList<>(); Random random;
        int initializations, evaluations, mutations, lastPlanned, nonfiniteAt = -1;
        DoublePredicate solved = score -> false;
        Fixture(ObjectiveDirection direction, double... scores) { this.direction = direction; initial = scores; lastPlanned = scores.length - 1; }
        void use(Random value) { if (random == null) random = value; assertThat(value).isSameAs(random); }
        void addMutants(double... values) { for (double value : values) mutants.add(new Candidate(100 + mutants.size(), value)); }
        @Override public String name() { return "replacement-fixture"; }
        @Override public ObjectiveDirection objectiveDirection() { return direction; }
        @Override public Candidate randomSolution(Random random) { use(random); int index = initializations++; events.add("I"); return new Candidate(index + 1, initial[index]); }
        @Override public double evaluate(Candidate candidate) { events.add("E"); evaluations++; return evaluations == nonfiniteAt ? Double.NaN : candidate.score(); }
        Candidate cross(Candidate a, Candidate b, Random random) { use(random); events.add("C"); parents.add(a.id()); parents.add(b.id()); return a; }
        Candidate mutateChild(Candidate candidate, double rate, Random random) { use(random); events.add("M"); mutations++; assertThat(rate).isZero(); return mutants.isEmpty() ? candidate : mutants.remove(); }
        @Override public Candidate crossover(Candidate a, Candidate b, Random random) { return cross(a, b, random); }
        @Override public Candidate mutate(Candidate candidate, double rate, Random random) { return mutateChild(candidate, rate, random); }
        @Override public boolean isSolved(double fitness) { events.add("S"); return solved.test(fitness); }
    }
    private static final class DomainTrace<S> implements OptimizationProblem<S> {
        final OptimizationProblem<S> delegate; Random random; int calls;
        DomainTrace(OptimizationProblem<S> delegate) { this.delegate = delegate; }
        void use(Random value) { if (random == null) random = value; assertThat(value).isSameAs(random); }
        @Override public String name() { return delegate.name(); }
        @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        @Override public S randomSolution(Random r) { use(r); return delegate.randomSolution(r); }
        @Override public double evaluate(S solution) { calls++; return delegate.evaluate(solution); }
        @Override public S crossover(S a, S b, Random r) { use(r); return delegate.crossover(a, b, r); }
        @Override public S mutate(S solution, double rate, Random r) { use(r); return delegate.mutate(solution, rate, r); }
        @Override public boolean isSolved(double score) { return delegate.isSolved(score); }
    }
    private static final class Opaque {
        final double score; Opaque(double score) { this.score = score; }
        @Override public boolean equals(Object o) { throw new AssertionError("Do not inspect domain equality"); }
        @Override public int hashCode() { throw new AssertionError("Do not inspect domain hashing"); }
        @Override public String toString() { throw new AssertionError("Do not inspect domain formatting"); }
    }
    private static final class OpaqueProblem implements OptimizationProblem<Opaque> {
        int initialized; Opaque first;
        @Override public String name() { return "opaque"; }
        @Override public Opaque randomSolution(Random r) { Opaque row = new Opaque(++initialized); if (first == null) first = row; return row; }
        @Override public double evaluate(Opaque row) { return row.score; }
        @Override public Opaque crossover(Opaque a, Opaque b, Random random) { throw new AssertionError("Explicit crossover required"); }
        @Override public Opaque mutate(Opaque row, double rate, Random random) { throw new AssertionError("Explicit mutation required"); }
    }
}
