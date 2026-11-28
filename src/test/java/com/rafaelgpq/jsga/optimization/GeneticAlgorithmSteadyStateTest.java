package com.rafaelgpq.jsga.optimization;

import static org.assertj.core.api.Assertions.assertThat;

import com.rafaelgpq.jsga.optimization.problems.ContinuousFunctionProblem;
import com.rafaelgpq.jsga.optimization.problems.PermutationTspProblem;
import com.rafaelgpq.jsga.optimization.problems.TspProblem;
import com.rafaelgpq.jsga.optimization.replacement.ReplacementPolicy;
import com.rafaelgpq.jsga.optimization.replacement.SteadyStateReplacement;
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
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class GeneticAlgorithmSteadyStateTest {
    private static final ObjectiveDirection MIN = ObjectiveDirection.MINIMIZE;
    private static final ObjectiveDirection MAX = ObjectiveDirection.MAXIMIZE;

    @Test
    void minimizeLiteralCyclesRejectThenReplaceAtTheFirstWorstPosition() {
        Fixture f = new Fixture(MIN, 4, 1, 3, 2); f.children(5, 3, -1);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<Row> result = observed(f, config(4, 3, 0), noDrawPolicy(), new SteadyStateReplacement<>(), snapshots);
        result(result, -1, 3, 7, TerminationReason.GENERATION_LIMIT);
        assertThat(result.getBestSolution().id()).isEqualTo(102);
        assertThat(f.matingScores).containsExactly(List.of(4.0, 1.0, 3.0, 2.0), List.of(4.0, 1.0, 3.0, 2.0), List.of(3.0, 1.0, 3.0, 2.0));
        assertThat(f.parentBudgets).containsExactly(2L, 2L, 2L);
        assertThat(snapshots.stream().map(ObjectiveStatistics::getEvaluations).toList()).containsExactly(4L, 5L, 6L, 7L);
        assertThat(snapshots.stream().map(ObjectiveStatistics::getMeanFitness).toList()).containsExactly(2.5, 2.5, 2.25, 1.25);
        assertThat(f.mutations).isEqualTo(3); assertThat(f.replacements).isEqualTo(3);
        assertThat(f.random.nextLong()).isEqualTo(5111195811822994797L);
    }

    @Test
    void maximizeLiteralCyclesKeepOtherSlotsAndUseOneChildPerCycle() {
        Fixture f = new Fixture(MAX, 1, 4, 2, 3); f.children(0, 2, 5);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        result(observed(f, config(4, 3, 0), noDrawPolicy(), new SteadyStateReplacement<>(), snapshots), 5, 3, 7, TerminationReason.GENERATION_LIMIT);
        assertThat(f.matingScores).containsExactly(List.of(1.0, 4.0, 2.0, 3.0), List.of(1.0, 4.0, 2.0, 3.0), List.of(2.0, 4.0, 2.0, 3.0));
        assertThat(snapshots.stream().map(ObjectiveStatistics::getBestFitness).toList()).containsExactly(4.0, 4.0, 4.0, 5.0);
        assertThat(f.random.nextLong()).isEqualTo(5111195811822994797L);
        assertThat(f.parentBudgets).containsExactly(2L, 2L, 2L);
    }

    @Test
    void literalBudgetGridCountsRejectedOrAcceptedChildrenEqually() {
        long[] caps = {0, 4, 5, 6, 7, 8, 9, Long.MAX_VALUE};
        int[] generations = {5, 0, 1, 2, 3, 4, 5, 5};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int i = 0; i < caps.length; i++) {
                Fixture f = new Fixture(direction, 1, 2, 3, 4); List<ObjectiveStatistics> snapshots = new ArrayList<>();
                int g = generations[i];
                result(observed(f, config(4, 5, caps[i]), noDrawPolicy(), new SteadyStateReplacement<>(), snapshots),
                        direction == MIN ? 1 : 4, g, 4L + g, g == 5 ? TerminationReason.GENERATION_LIMIT : TerminationReason.EVALUATION_BUDGET);
                assertThat(f.plans).isEqualTo(g == 5 ? g : g + 1);
                assertThat(f.mutations).isEqualTo(g); assertThat(f.replacements).isEqualTo(g);
                assertThat(snapshots).hasSize(g + 1);
                for (long budget : f.parentBudgets) assertThat(budget).isEqualTo(2L);
            }
        }
    }

    @Test
    void zeroGenerationInitialSolvedAndSolvedChildKeepTheExistingPrecedence() {
        for (boolean initiallySolved : new boolean[] {false, true}) {
            Fixture f = new Fixture(MIN, 1, 2, 3, 4); f.initiallySolved = initiallySolved;
            List<ObjectiveStatistics> snapshots = new ArrayList<>();
            result(observed(f, config(4, initiallySolved ? 5 : 0, 4), noDrawPolicy(), new SteadyStateReplacement<>(), snapshots),
                    1, 0, 4, initiallySolved ? TerminationReason.SOLVED : TerminationReason.GENERATION_LIMIT);
            assertThat(f.plans).isZero(); assertThat(f.replacements).isZero(); assertThat(snapshots).hasSize(1);
        }
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); f.children(-100); f.solveAt = -100;
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        result(observed(f, config(4, 1, 5), noDrawPolicy(), new SteadyStateReplacement<>(), snapshots), -100, 1, 5, TerminationReason.SOLVED);
        assertThat(f.replacements).isEqualTo(1); assertThat(f.mutations).isEqualTo(1);
        assertThat(snapshots).hasSize(2); assertThat(snapshots.get(1).getBestFitness()).isEqualTo(-100);
    }

    @Test
    void allParentPoliciesAndBothDirectionsReplayWithoutObserverDraws() {
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (int mode = 0; mode < 4; mode++) {
                for (long seed : new long[] {42L, 773L}) {
                    Fixture a = new Fixture(direction, 1, 2, 3, 4), b = new Fixture(direction, 1, 2, 3, 4);
                    OptimizationConfig cfg = new OptimizationConfig(4, 3, 3, 1, 0, seed);
                    SteadyStateReplacement<Row> shared = new SteadyStateReplacement<>(); GeneticAlgorithm ga = new GeneticAlgorithm();
                    OptimizationResult<Row> x = ga.solveWithReplacement(a, cfg, a::cross, a::mutateRow, instrument(a, policy(mode)), track(a, shared));
                    List<ObjectiveStatistics> snapshots = new ArrayList<>();
                    OptimizationResult<Row> y = observed(b, cfg, policy(mode), shared, snapshots);
                    same(x, y); result(x, direction == MIN ? 1 : 4, 3, 7, TerminationReason.GENERATION_LIMIT);
                    assertThat(a.random).isNotSameAs(b.random); assertThat(a.random.nextLong()).isEqualTo(b.random.nextLong());
                    assertThat(a.parents).containsExactlyElementsOf(b.parents); assertThat(snapshots).hasSize(4);
                }
            }
        }
    }

    @Test
    void whollyRejectedCyclesStillAdvanceEvaluationsGenerationsAndMetadata() {
        Fixture f = new Fixture(MIN, 1, 2, 3, 4); f.children(999, 999, 999);
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        result(observed(f, config(4, 10, 7), noDrawPolicy(), new SteadyStateReplacement<>(), snapshots), 1, 3, 7, TerminationReason.EVALUATION_BUDGET);
        assertThat(f.evaluations).isEqualTo(7); assertThat(f.replacements).isEqualTo(3); assertThat(f.plans).isEqualTo(4);
        assertThat(snapshots).hasSize(4);
        for (int g = 0; g <= 3; g++) {
            assertThat(snapshots.get(g).getCompletedGenerations()).isEqualTo(g);
            assertThat(snapshots.get(g).getEvaluations()).isEqualTo(4L + g);
            assertThat(snapshots.get(g).getMeanFitness()).isEqualTo(2.5);
            assertThat(snapshots.get(g).getBestFitness()).isEqualTo(1);
        }
    }

    @Test
    void oneChildAccountingWorksForDifferentPopulationSizes() {
        for (int n : new int[] {2, 5, 8}) {
            double[] values = new double[n]; for (int i = 0; i < n; i++) values[i] = i + 1;
            Fixture f = new Fixture(MIN, values); List<ObjectiveStatistics> snapshots = new ArrayList<>();
            result(observed(f, config(n, 5, n + 2L), noDrawPolicy(), new SteadyStateReplacement<>(), snapshots), 1, 2, n + 2L, TerminationReason.EVALUATION_BUDGET);
            assertThat(f.parentBudgets).containsExactly(2L, 2L);
            assertThat(snapshots).hasSize(3); assertThat(snapshots.get(2).getPopulationSize()).isEqualTo(n);
        }
    }

    @Test
    void typedTspAndContinuousRunsMatchTheirUnobservedSeededReferences() {
        for (int mode = 0; mode < 4; mode++) {
            for (long seed : new long[] {42L, 773L}) {
                domain(() -> new PermutationTspProblem(List.of(new TspProblem.City(0, 0), new TspProblem.City(2, 0),
                        new TspProblem.City(3, 2), new TspProblem.City(1, 4), new TspProblem.City(-1, 2)), TspProblem.LocalSearch.NONE), mode, seed);
                domain(() -> new ContinuousFunctionProblem(3, -2, 3, ContinuousFunctionProblem.Function.RASTRIGIN), mode, seed);
            }
        }
    }

    private static OptimizationConfig config(int n, int g, long cap) { return new OptimizationConfig(n, g, Math.min(3, n), 1, 0, 42L, cap); }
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
            assertThat(count).isEqualTo(2L); f.parentBudgets.add(count); f.matingScores.add(scores);
            ParentSampler sampler = policy.prepare(scores, direction, count);
            return random -> { f.use(random); return sampler.select(random); };
        };
    }
    private static ReplacementPolicy<Row> track(Fixture f, ReplacementPolicy<Row> policy) {
        return new ReplacementPolicy<>() {
            @Override public int offspringCount(int n) { f.plans++; return policy.offspringCount(n); }
            @Override public List<EvaluatedSolution<Row>> replace(List<EvaluatedSolution<Row>> p,
                    List<EvaluatedSolution<Row>> c, ObjectiveDirection d, Random random) {
                f.use(random); f.replacements++; assertThat(c).hasSize(1); return policy.replace(p, c, d, random);
            }
        };
    }
    private static OptimizationResult<Row> observed(Fixture f, OptimizationConfig cfg, ParentSelection selection,
            ReplacementPolicy<Row> policy, List<ObjectiveStatistics> snapshots) {
        return new GeneticAlgorithm().solveWithReplacement(f, cfg, f::cross, f::mutateRow, instrument(f, selection), track(f, policy), s -> {
            assertThat(s.getEvaluations()).isEqualTo(f.evaluations); snapshots.add(s);
        });
    }
    private static void result(OptimizationResult<?> r, double score, int generations, long evaluations, TerminationReason reason) {
        assertThat(Double.doubleToRawLongBits(r.getBestFitness())).isEqualTo(Double.doubleToRawLongBits(score));
        assertThat(r.getGenerations()).isEqualTo(generations); assertThat(r.getEvaluations()).isEqualTo(evaluations);
        assertThat(r.getTerminationReason()).isSameAs(reason);
    }
    private static void same(OptimizationResult<?> a, OptimizationResult<?> b) {
        assertThat(b.getBestSolution()).isEqualTo(a.getBestSolution()); result(b, a.getBestFitness(), a.getGenerations(), a.getEvaluations(), a.getTerminationReason());
    }
    private static <S> void domain(Supplier<OptimizationProblem<S>> factory, int mode, long seed) {
        Domain<S> a = new Domain<>(factory.get()), b = new Domain<>(factory.get()); GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig cfg = new OptimizationConfig(8, 5, 3, 0.8, 0.4, seed, 11);
        OptimizationResult<S> x = ga.solveWithReplacement(a, cfg, a::crossover, a::mutate, policy(mode), new SteadyStateReplacement<>());
        List<ObjectiveStatistics> snapshots = new ArrayList<>();
        OptimizationResult<S> y = ga.solveWithReplacement(b, cfg, b::crossover, b::mutate, policy(mode), new SteadyStateReplacement<>(), snapshots::add);
        same(x, y); assertThat(x.getGenerations()).isEqualTo(3); assertThat(x.getEvaluations()).isEqualTo(11);
        assertThat(x.getTerminationReason()).isSameAs(TerminationReason.EVALUATION_BUDGET);
        assertThat(a.calls).isEqualTo(11); assertThat(b.calls).isEqualTo(11);
        assertThat(a.random).isNotSameAs(b.random); assertThat(a.random.nextLong()).isEqualTo(b.random.nextLong());
        assertThat(snapshots).hasSize(4);
        for (int g = 0; g <= 3; g++) {
            assertThat(snapshots.get(g).getEvaluations()).isEqualTo(8L + g);
            if (g > 0) assertThat(snapshots.get(g).getBestFitness()).isLessThanOrEqualTo(snapshots.get(g - 1).getBestFitness());
        }
    }
    private record Row(int id, double score) {}
    private static final class Fixture implements OptimizationProblem<Row> {
        final ObjectiveDirection direction; final double[] initial; final Deque<Row> children = new ArrayDeque<>();
        final List<List<Double>> matingScores = new ArrayList<>(); final List<Long> parentBudgets = new ArrayList<>();
        final List<Integer> parents = new ArrayList<>(); Random random;
        int initialized, evaluations, mutations, replacements, plans; boolean initiallySolved; double solveAt = Double.NaN;
        Fixture(ObjectiveDirection direction, double... initial) { this.direction = direction; this.initial = initial; }
        void children(double... values) { for (double value : values) children.add(new Row(100 + children.size(), value)); }
        void use(Random value) { if (random == null) random = value; assertThat(value).isSameAs(random); }
        @Override public String name() { return "steady-state-fixture"; }
        @Override public ObjectiveDirection objectiveDirection() { return direction; }
        @Override public Row randomSolution(Random random) { use(random); int index = initialized++; return new Row(index + 1, initial[index]); }
        @Override public double evaluate(Row row) { evaluations++; return row.score(); }
        Row cross(Row a, Row b, Random random) { use(random); parents.add(a.id()); parents.add(b.id()); return a; }
        Row mutateRow(Row row, double rate, Random random) { use(random); mutations++; assertThat(rate).isZero(); return children.isEmpty() ? row : children.remove(); }
        @Override public Row crossover(Row a, Row b, Random random) { return cross(a, b, random); }
        @Override public Row mutate(Row row, double rate, Random random) { return mutateRow(row, rate, random); }
        @Override public boolean isSolved(double score) { return initiallySolved || score == solveAt; }
    }
    private static final class Domain<S> implements OptimizationProblem<S> {
        final OptimizationProblem<S> delegate; Random random; int calls;
        Domain(OptimizationProblem<S> delegate) { this.delegate = delegate; }
        void use(Random value) { if (random == null) random = value; assertThat(value).isSameAs(random); }
        @Override public String name() { return delegate.name(); }
        @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        @Override public S randomSolution(Random random) { use(random); return delegate.randomSolution(random); }
        @Override public double evaluate(S solution) { calls++; return delegate.evaluate(solution); }
        @Override public S crossover(S a, S b, Random random) { use(random); return delegate.crossover(a, b, random); }
        @Override public S mutate(S solution, double rate, Random random) { use(random); return delegate.mutate(solution, rate, random); }
        @Override public boolean isSolved(double score) { return delegate.isSolved(score); }
    }
}
