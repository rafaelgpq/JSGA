package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.optimization.operator.permutation.OrderedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.PartiallyMappedCrossover;
import com.rafaelgpq.jsga.optimization.operator.permutation.SwapMutation;
import com.rafaelgpq.jsga.representation.Permutation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PermutationNQueensProblemTest {

    private static final double EPSILON = 0.0;

    @Test
    void rejectsSizeBelowFourAndNullOperators() {
        assertThatThrownBy(() -> new PermutationNQueensProblem(3)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationNQueensProblem(4, null, new SwapMutation()))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PermutationNQueensProblem(4, new OrderedCrossover(), null))
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void exposesNameDirectionAndExactSolvedPredicate() {
        PermutationNQueensProblem problem = new PermutationNQueensProblem(8);

        assertThat(problem.name()).isEqualTo(new NQueensProblem(8).name());
        assertThat(problem.objectiveDirection()).isEqualTo(new NQueensProblem(8).objectiveDirection());
        assertThat(problem.isSolved(0.0)).isTrue();
        assertThat(problem.isSolved(-0.0)).isTrue();
        assertThat(problem.isSolved(1.0)).isFalse();
        assertThat(problem.isSolved(-1.0)).isFalse();
        assertThat(problem.isSolved(Double.NaN)).isFalse();
        assertThat(problem.isSolved(Double.POSITIVE_INFINITY)).isFalse();
        assertThat(problem.isSolved(Double.NEGATIVE_INFINITY)).isFalse();
    }

    @Test
    void evaluatesFixedRowOraclesAndMatchesLegacyScorer() {
        assertConflicts(4, new int[]{0, 1, 2, 3}, 6.0);
        assertConflicts(4, new int[]{3, 2, 1, 0}, 6.0);
        assertConflicts(4, new int[]{1, 3, 0, 2}, 0.0);
        assertConflicts(4, new int[]{2, 0, 3, 1}, 0.0);
        assertConflicts(4, new int[]{0, 1, 3, 2}, 2.0);
        assertConflicts(4, new int[]{2, 1, 3, 0}, 1.0);
        assertConflicts(4, new int[]{0, 2, 1, 3}, 2.0);
        assertConflicts(8, new int[]{0, 4, 7, 5, 2, 6, 1, 3}, 0.0);

        NQueensProblem legacy = new NQueensProblem(8);
        PermutationNQueensProblem typed = new PermutationNQueensProblem(8);
        Random random = new Random(5L);
        for (int i = 0; i < 20; i++) {
            Permutation candidate = typed.randomSolution(random);
            List<Integer> rows = toList(candidate);
            assertThat(typed.evaluate(candidate)).isEqualTo(legacy.evaluate(rows), withinZero());
        }
    }

    @Test
    void rawInitializationUsesExactBoundsAndSeedOrder() {
        PermutationNQueensProblem problem = new PermutationNQueensProblem(4);
        ScriptedRandom scripted = new ScriptedRandom(new int[]{0, 0, 0}, new double[0]);

        Permutation initial = problem.randomSolution(scripted);

        assertThat(initial.toArray()).containsExactly(1, 2, 3, 0);
        assertThat(scripted.intBounds).containsExactly(4, 3, 2);
        assertExhausted(scripted);

        Permutation seeded = problem.randomSolution(new Random(42L));
        assertThat(seeded.toArray()).containsExactly(3, 1, 0, 2);
    }

    @Test
    void typedOrderedCrossoverProducesExactChildAndDraws() {
        PermutationNQueensProblem problem = new PermutationNQueensProblem(4);
        ScriptedRandom scripted = new ScriptedRandom(new int[]{1, 1}, new double[0]);

        Permutation child = problem.crossover(perm(0, 1, 2, 3), perm(2, 0, 3, 1), scripted);

        assertThat(child.toArray()).containsExactly(0, 1, 3, 2);
        assertThat(problem.evaluate(child)).isEqualTo(2.0, withinZero());
        assertThat(scripted.intBounds).containsExactly(5, 4);
        assertExhausted(scripted);
        assertExhausted(scripted);
    }

    @Test
    void configuredPartiallyMappedCrossoverProducesExactChild() {
        PermutationNQueensProblem problem = new PermutationNQueensProblem(4,
                new PartiallyMappedCrossover(), new SwapMutation());
        ScriptedRandom scripted = new ScriptedRandom(new int[]{1, 1}, new double[0]);

        Permutation child = problem.crossover(perm(0, 1, 2, 3), perm(2, 0, 3, 1), scripted);

        assertThat(child.toArray()).containsExactly(2, 1, 3, 0);
        assertThat(problem.evaluate(child)).isEqualTo(1.0, withinZero());
        assertThat(scripted.intBounds).containsExactly(5, 4);
        assertExhausted(scripted);
    }

    @Test
    void typedSwapMutationProducesExactChildAndEventOrder() {
        PermutationNQueensProblem problem = new PermutationNQueensProblem(4);
        ScriptedRandom scripted = new ScriptedRandom(new int[]{1, 1}, new double[]{0.1});

        Permutation mutated = problem.mutate(perm(0, 1, 2, 3), 1.0, scripted);

        assertThat(mutated.toArray()).containsExactly(0, 2, 1, 3);
        assertThat(problem.evaluate(mutated)).isEqualTo(2.0, withinZero());
        assertThat(scripted.events).containsExactly("D", "I(4)", "I(3)");
        assertExhausted(scripted);
    }

    @Test
    void zeroRateSwapMutationReturnsEqualValueWithoutDraws() {
        PermutationNQueensProblem problem = new PermutationNQueensProblem(4);
        Permutation original = perm(0, 1, 2, 3);

        ScriptedRandom plus = new ScriptedRandom(new int[0], new double[0]);
        Permutation fromPlus = problem.mutate(original, +0.0, plus);
        ScriptedRandom minus = new ScriptedRandom(new int[0], new double[0]);
        Permutation fromMinus = problem.mutate(original, -0.0, minus);

        assertThat(fromPlus).isEqualTo(original);
        assertThat(fromMinus).isEqualTo(original);
        assertThat(plus.events).isEmpty();
        assertThat(minus.events).isEmpty();
    }

    @Test
    void forwardsOriginalObjectsRngAndRateToSuppliedOperators() {
        RecordingCrossover crossover = new RecordingCrossover();
        RecordingMutation mutation = new RecordingMutation();
        PermutationNQueensProblem problem = new PermutationNQueensProblem(4, crossover, mutation);
        Random random = new Random(1L);
        Permutation first = perm(0, 1, 2, 3);
        Permutation second = perm(2, 0, 3, 1);

        problem.crossover(first, second, random);
        assertThat(crossover.calls).isEqualTo(1);
        assertThat(crossover.first).isSameAs(first);
        assertThat(crossover.second).isSameAs(second);
        assertThat(crossover.random).isSameAs(random);

        double[] rates = {0.0, 0.37, -0.0};
        for (int i = 0; i < rates.length; i++) {
            problem.mutate(first, rates[i], random);
            assertThat(mutation.calls).isEqualTo(i + 1);
            assertThat(mutation.solution).isSameAs(first);
            assertThat(Double.doubleToRawLongBits(mutation.rate)).isEqualTo(Double.doubleToRawLongBits(rates[i]));
            assertThat(mutation.random).isSameAs(random);
        }
    }

    @Test
    void validatesInputsBeforeCallingOperators() {
        RecordingCrossover crossover = new RecordingCrossover();
        RecordingMutation mutation = new RecordingMutation();
        PermutationNQueensProblem problem = new PermutationNQueensProblem(4, crossover, mutation);
        Permutation valid = perm(0, 1, 2, 3);
        Permutation otherParent = perm(2, 0, 3, 1);
        ScriptedRandom strict = new ScriptedRandom(new int[0], new double[0]);

        assertThatThrownBy(() -> problem.randomSolution(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.crossover(null, valid, strict)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.crossover(valid, null, strict)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.crossover(valid, valid, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.crossover(perm(0, 1, 2), valid, strict))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> problem.mutate(null, 0.5, strict)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.mutate(valid, 0.5, null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.evaluate(null)).isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> problem.evaluate(perm(0, 1, 2))).isInstanceOf(IllegalArgumentException.class);

        int[][] invalidRows = {{0, 1, 2}, {0, 1, 2, 4}, {0, 1, 2, -1}, {1, 2, 3, 4}};
        for (int[] rows : invalidRows) {
            Permutation invalid = perm(rows);
            assertThatThrownBy(() -> problem.evaluate(invalid)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.crossover(invalid, otherParent, strict))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.crossover(valid, invalid, strict))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.mutate(invalid, 0.5, strict))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        for (double rate : new double[]{Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -0.1, 1.1}) {
            assertThatThrownBy(() -> problem.mutate(valid, rate, strict)).isInstanceOf(IllegalArgumentException.class);
        }

        assertThat(crossover.calls).isZero();
        assertThat(mutation.calls).isZero();
        assertThat(strict.events).isEmpty();
    }

    @Test
    void validatesOperatorOutputsIncludingZeroRateMutation() {
        assertCrossoverOutputRejected(null, NullPointerException.class);
        assertCrossoverOutputRejected(perm(0, 1, 2), IllegalArgumentException.class);
        assertCrossoverOutputRejected(perm(0, 1, 2, 4), IllegalArgumentException.class);
        assertCrossoverOutputRejected(perm(0, 1, 2, -1), IllegalArgumentException.class);

        assertMutationOutputRejected(null, NullPointerException.class);
        assertMutationOutputRejected(perm(0, 1, 2), IllegalArgumentException.class);
        assertMutationOutputRejected(perm(0, 1, 2, 4), IllegalArgumentException.class);
        assertMutationOutputRejected(perm(0, 1, 2, -1), IllegalArgumentException.class);
    }

    private static void assertCrossoverOutputRejected(Permutation output, Class<? extends Throwable> type) {
        ScriptedRandom strict = new ScriptedRandom(new int[0], new double[0]);
        PermutationNQueensProblem problem = new PermutationNQueensProblem(4, (a, b, r) -> output, new SwapMutation());

        assertThatThrownBy(() -> problem.crossover(perm(0, 1, 2, 3), perm(2, 0, 3, 1), strict))
                .isInstanceOf(type);
        assertThat(strict.events).isEmpty();
    }

    private static void assertMutationOutputRejected(Permutation output, Class<? extends Throwable> type) {
        ScriptedRandom strict = new ScriptedRandom(new int[0], new double[0]);
        PermutationNQueensProblem problem = new PermutationNQueensProblem(4, new OrderedCrossover(), (s, rate, r) -> output);

        assertThatThrownBy(() -> problem.mutate(perm(0, 1, 2, 3), 0.0, strict)).isInstanceOf(type);
        assertThat(strict.events).isEmpty();
    }

    @Test
    void exportedArraysCannotChangeParentsOrFutureResults() {
        Permutation parent = perm(0, 1, 2, 3);
        int hashBefore = parent.hashCode();
        parent.toArray()[0] = 3;

        assertThat(parent.toArray()).containsExactly(0, 1, 2, 3);
        assertThat(parent.hashCode()).isEqualTo(hashBefore);
    }

    @Test
    void solvedDuringInitializationSkipsVariation() {
        CountingCrossover crossover = new CountingCrossover();
        CountingMutation mutation = new CountingMutation();
        ObservedProblem observed = new ObservedProblem(new PermutationNQueensProblem(4, crossover, mutation));

        OptimizationResult<Permutation> result = new GeneticAlgorithm()
                .solve(observed, new OptimizationConfig(8, 5, 3, 1.0, 0.25, 8L));

        assertThat(result.getGenerations()).isZero();
        assertThat(result.getEvaluations()).isEqualTo(8L);
        assertThat(observed.initializations).isEqualTo(8);
        assertThat(observed.evaluations).isEqualTo(result.getEvaluations());
        assertThat(result.getBestFitness()).isEqualTo(0.0, withinZero());
        assertThat(crossover.calls).isZero();
        assertThat(mutation.calls).isZero();
    }

    @Test
    void fullBudgetRunWithoutVariationUsesExactCounts() {
        CountingCrossover crossover = new CountingCrossover();
        CountingMutation mutation = new CountingMutation();
        ObservedProblem observed = new ObservedProblem(new PermutationNQueensProblem(8, crossover, mutation));

        OptimizationResult<Permutation> result = new GeneticAlgorithm()
                .solve(observed, new OptimizationConfig(8, 5, 3, 0.0, 0.0, 73L));

        assertThat(result.getGenerations()).isEqualTo(5);
        assertThat(result.getEvaluations()).isEqualTo(43L);
        assertThat(observed.initializations).isEqualTo(8);
        assertThat(observed.evaluations).isEqualTo(result.getEvaluations());
        assertThat(result.getBestFitness()).isEqualTo(4.0, withinZero());
        assertThat(crossover.calls).isZero();
        assertThat(mutation.calls).isEqualTo(35);
    }

    @Test
    void activeRunsWithOxAndPmxReplayAndStayConsistent() {
        for (boolean pmx : new boolean[]{false, true}) {
            CrossoverOperator<Permutation> crossover = pmx ? new PartiallyMappedCrossover() : new OrderedCrossover();
            PermutationNQueensProblem problem = new PermutationNQueensProblem(8, crossover, new SwapMutation());
            OptimizationConfig config = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);

            OptimizationResult<Permutation> first = new GeneticAlgorithm().solve(problem, config);
            OptimizationResult<Permutation> second = new GeneticAlgorithm().solve(problem, config);

            assertThat(first.getBestSolution()).isEqualTo(second.getBestSolution());
            assertThat(first.getBestFitness()).isEqualTo(second.getBestFitness(), withinZero());
            assertThat(first.getGenerations()).isEqualTo(second.getGenerations());
            assertThat(first.getEvaluations()).isEqualTo(second.getEvaluations());
            assertThat(first.getEvaluations()).isEqualTo(8L + 7L * first.getGenerations());
            assertThat(first.getGenerations()).isBetween(1, 5);
            if (first.getGenerations() < 5) {
                assertThat(problem.isSolved(first.getBestFitness())).isTrue();
            }
            assertThat(problem.evaluate(first.getBestSolution())).isEqualTo(first.getBestFitness(), withinZero());
        }
    }

    @Test
    void sharedRngIsPassedToInitializationAndBothOperators() {
        for (boolean pmx : new boolean[]{false, true}) {
            ObservedRun first = runObserved(pmx);
            ObservedRun replay = runObserved(pmx);

            assertSameResult(first.result(), replay.result());
            assertThat(replay.random()).isNotSameAs(first.random());
        }
    }

    @Test
    void configuredRunMatchesRawFourArgumentSolveAndExplicitDelegation() {
        PermutationNQueensProblem problem = new PermutationNQueensProblem(8,
                new PartiallyMappedCrossover(), new SwapMutation());
        OptimizationConfig config = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);

        OptimizationResult<Permutation> configured = new GeneticAlgorithm().solve(problem, config);
        OptimizationResult<Permutation> raw = new GeneticAlgorithm().solve(problem, config,
                new PartiallyMappedCrossover(), new SwapMutation());
        OptimizationResult<Permutation> delegated = new GeneticAlgorithm().solve(problem, config,
                problem::crossover, problem::mutate);

        assertSameResult(configured, raw);
        assertSameResult(configured, delegated);
    }

    private static void assertConflicts(int size, int[] rows, double expected) {
        PermutationNQueensProblem problem = new PermutationNQueensProblem(size);
        assertThat(problem.evaluate(perm(rows))).isEqualTo(expected, withinZero());
    }

    private static org.assertj.core.data.Offset<Double> withinZero() {
        return org.assertj.core.data.Offset.offset(EPSILON);
    }

    private static Permutation perm(int... rows) {
        return Permutation.of(rows);
    }

    private static List<Integer> toList(Permutation permutation) {
        List<Integer> rows = new ArrayList<>();
        for (int value : permutation.toArray()) {
            rows.add(value);
        }
        return rows;
    }

    private static final class ScriptedRandom extends Random {
        private final int[] ints;
        private final double[] doubles;
        private int intIndex;
        private int doubleIndex;
        final List<Integer> intBounds = new ArrayList<>();
        final List<String> events = new ArrayList<>();

        ScriptedRandom(int[] ints, double[] doubles) {
            this.ints = ints;
            this.doubles = doubles;
        }

        @Override
        public int nextInt(int bound) {
            intBounds.add(bound);
            int value = ints[intIndex++];
            events.add("I(" + bound + ")");
            return value;
        }

        @Override
        public double nextDouble() {
            events.add("D");
            return doubles[doubleIndex++];
        }

        @Override
        protected int next(int bits) {
            throw new AssertionError("unexpected inherited draw");
        }
    }

    private static final class RecordingCrossover implements CrossoverOperator<Permutation> {
        int calls;
        Permutation first;
        Permutation second;
        Random random;

        @Override
        public Permutation crossover(Permutation first, Permutation second, Random random) {
            calls++;
            this.first = first;
            this.second = second;
            this.random = random;
            return first;
        }
    }

    private static final class RecordingMutation implements MutationOperator<Permutation> {
        int calls;
        Permutation solution;
        double rate;
        Random random;

        @Override
        public Permutation mutate(Permutation solution, double rate, Random random) {
            calls++;
            this.solution = solution;
            this.rate = rate;
            this.random = random;
            return solution;
        }
    }

    private static final class CountingCrossover implements CrossoverOperator<Permutation> {
        int calls;

        @Override
        public Permutation crossover(Permutation first, Permutation second, Random random) {
            calls++;
            return first;
        }
    }

    private static final class CountingMutation implements MutationOperator<Permutation> {
        int calls;

        @Override
        public Permutation mutate(Permutation solution, double rate, Random random) {
            calls++;
            return solution;
        }
    }

    private static void assertExhausted(ScriptedRandom random) {
        assertThat(random.intIndex).isEqualTo(random.ints.length);
        assertThat(random.doubleIndex).isEqualTo(random.doubles.length);
    }

    private static ObservedRun runObserved(boolean pmx) {
        Set<Random> crossoverRandoms = Collections.newSetFromMap(new IdentityHashMap<>());
        Set<Random> mutationRandoms = Collections.newSetFromMap(new IdentityHashMap<>());
        CrossoverOperator<Permutation> realCrossover = pmx
                ? new PartiallyMappedCrossover() : new OrderedCrossover();
        SwapMutation realMutation = new SwapMutation();
        int[] calls = {0, 0};
        CrossoverOperator<Permutation> crossover = (first, second, random) -> {
            calls[0]++;
            crossoverRandoms.add(random);
            int[] firstRows = first.toArray();
            int[] secondRows = second.toArray();
            int firstHash = first.hashCode();
            int secondHash = second.hashCode();
            Permutation child = realCrossover.crossover(first, second, random);
            assertThat(first.toArray()).containsExactly(firstRows);
            assertThat(second.toArray()).containsExactly(secondRows);
            assertThat(first.hashCode()).isEqualTo(firstHash);
            assertThat(second.hashCode()).isEqualTo(secondHash);
            return child;
        };
        MutationOperator<Permutation> mutation = (solution, rate, random) -> {
            calls[1]++;
            mutationRandoms.add(random);
            int[] rows = solution.toArray();
            int hash = solution.hashCode();
            Permutation mutant = realMutation.mutate(solution, rate, random);
            assertThat(solution.toArray()).containsExactly(rows);
            assertThat(solution.hashCode()).isEqualTo(hash);
            return mutant;
        };
        ObservedProblem observed = new ObservedProblem(
                new PermutationNQueensProblem(8, crossover, mutation));
        OptimizationResult<Permutation> result = new GeneticAlgorithm().solve(observed,
                new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L));

        assertThat(result.getGenerations()).isBetween(1, 5);
        assertThat(observed.initializations).isEqualTo(8);
        assertThat(observed.evaluations).isEqualTo(result.getEvaluations());
        assertThat(result.getEvaluations()).isEqualTo(8L + 7L * result.getGenerations());
        assertThat(calls[0]).isEqualTo(7 * result.getGenerations());
        assertThat(calls[1]).isEqualTo(7 * result.getGenerations());
        assertThat(observed.initializationRandoms).hasSize(1);
        Random owned = observed.initializationRandoms.iterator().next();
        assertThat(crossoverRandoms).hasSize(1);
        assertThat(mutationRandoms).hasSize(1);
        assertThat(crossoverRandoms.iterator().next()).isSameAs(owned);
        assertThat(mutationRandoms.iterator().next()).isSameAs(owned);
        assertThat(Arrays.stream(result.getBestSolution().toArray()).sorted().toArray())
                .containsExactly(0, 1, 2, 3, 4, 5, 6, 7);
        assertThat(new PermutationNQueensProblem(8).evaluate(result.getBestSolution()))
                .isEqualTo(result.getBestFitness(), withinZero());
        if (result.getGenerations() < 5) {
            assertThat(observed.isSolved(result.getBestFitness())).isTrue();
        }
        return new ObservedRun(result, owned);
    }

    private static void assertSameResult(OptimizationResult<Permutation> expected,
                                         OptimizationResult<Permutation> actual) {
        assertThat(actual.getBestSolution()).isEqualTo(expected.getBestSolution());
        assertThat(actual.getBestFitness()).isEqualTo(expected.getBestFitness(), withinZero());
        assertThat(actual.getGenerations()).isEqualTo(expected.getGenerations());
        assertThat(actual.getEvaluations()).isEqualTo(expected.getEvaluations());
    }

    private record ObservedRun(OptimizationResult<Permutation> result, Random random) { }

    private static final class ObservedProblem implements OptimizationProblem<Permutation> {
        private final PermutationNQueensProblem delegate;
        private final Set<Random> initializationRandoms =
                Collections.newSetFromMap(new IdentityHashMap<>());
        private int initializations;
        private long evaluations;

        private ObservedProblem(PermutationNQueensProblem delegate) {
            this.delegate = delegate;
        }

        @Override
        public String name() {
            return delegate.name();
        }

        @Override
        public ObjectiveDirection objectiveDirection() {
            return delegate.objectiveDirection();
        }

        @Override
        public boolean isSolved(double fitness) {
            return delegate.isSolved(fitness);
        }

        @Override
        public Permutation randomSolution(Random random) {
            initializations++;
            initializationRandoms.add(random);
            return delegate.randomSolution(random);
        }

        @Override
        public double evaluate(Permutation solution) {
            evaluations++;
            return delegate.evaluate(solution);
        }

        @Override
        public Permutation crossover(Permutation first, Permutation second, Random random) {
            return delegate.crossover(first, second, random);
        }

        @Override
        public Permutation mutate(Permutation solution, double rate, Random random) {
            return delegate.mutate(solution, rate, random);
        }
    }
}
