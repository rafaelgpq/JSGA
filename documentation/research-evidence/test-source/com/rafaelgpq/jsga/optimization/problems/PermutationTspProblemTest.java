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

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PermutationTspProblemTest {

    private static final TspProblem.LocalSearch NONE = TspProblem.LocalSearch.NONE;
    private static final TspProblem.LocalSearch TWO_OPT = TspProblem.LocalSearch.TWO_OPT;

    private static final List<TspProblem.City> RECTANGLE = List.of(
            new TspProblem.City(0, 0), new TspProblem.City(4, 0),
            new TspProblem.City(4, 3), new TspProblem.City(0, 3));
    private static final Permutation CROSSING = Permutation.of(0, 2, 1, 3);
    private static final Permutation PERIMETER = Permutation.of(0, 1, 2, 3);
    private static final Permutation SECOND = Permutation.of(2, 0, 3, 1);
    private static final OptimizationConfig CONFIG = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);

    @Test
    void constructorDefaultsUseTypedOxAndNoLocalSearch() {
        assertCrossover(new PermutationTspProblem(RECTANGLE), Permutation.of(0, 1, 3, 2));
        assertCrossover(new PermutationTspProblem(RECTANGLE, NONE), Permutation.of(0, 1, 3, 2));
        assertCrossover(new PermutationTspProblem(RECTANGLE, TWO_OPT), Permutation.of(1, 0, 3, 2));
    }

    @Test
    void nullArgumentsAndInvalidCitiesAreRejectedAtConstruction() {
        OrderedCrossover ox = new OrderedCrossover();
        SwapMutation swap = new SwapMutation();
        assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE, NONE, null, swap))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE, NONE, ox, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new PermutationTspProblem(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE.subList(0, 2), TWO_OPT))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new PermutationTspProblem(
                Arrays.asList(RECTANGLE.get(0), null, RECTANGLE.get(2)), NONE, ox, swap))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructionCopiesCityListForEachPolicy() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            List<TspProblem.City> cities = new ArrayList<>(RECTANGLE);
            PermutationTspProblem problem = new PermutationTspProblem(cities, policy);
            cities.set(2, new TspProblem.City(0, 0));
            cities.clear();
            assertThat(problem.evaluate(CROSSING)).isEqualTo(16.0);
            assertThat(problem.evaluate(PERIMETER)).isEqualTo(14.0);
        }
    }

    @Test
    void scoringMatchesFixturesAndDoesNotImprove() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, policy);
            assertThat(problem.evaluate(CROSSING)).isEqualTo(16.0);
            assertThat(problem.evaluate(PERIMETER)).isEqualTo(14.0);
        }
    }

    @Test
    void initializationUsesRawShuffleWithoutLocalSearch() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, policy);
            ScriptedRandom scripted = new ScriptedRandom(List.of(), List.of(0, 0, 0));
            assertThat(problem.randomSolution(scripted)).isEqualTo(Permutation.of(1, 2, 3, 0));
            assertThat(scripted.bounds).containsExactly(4, 3, 2);
            scripted.assertExhausted();
            assertThat(problem.randomSolution(new Random(42))).isEqualTo(Permutation.of(3, 1, 0, 2));
        }
    }

    @Test
    void initializationReturnsCompleteUniverseAndFreshExports() {
        PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, TWO_OPT);
        Permutation initial = problem.randomSolution(new Random(7));
        assertThat(initial.size()).isEqualTo(4);
        assertThat(Arrays.stream(initial.toArray()).sorted().toArray()).containsExactly(0, 1, 2, 3);
        int[] exported = initial.toArray();
        exported[0] = 99;
        assertThat(initial.get(0)).isNotEqualTo(99);
    }

    @Test
    void defaultsAndNameDelegateToTspProblem() {
        PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, NONE);
        assertThat(problem.name()).isEqualTo(new TspProblem(RECTANGLE).name());
        assertThat(problem.objectiveDirection()).isEqualTo(ObjectiveDirection.MINIMIZE);
        assertThat(problem.isSolved(0.0)).isFalse();
    }

    @Test
    void typedCrossoverRowsMatchExactChildrenAndDistances() {
        assertCrossoverRow(new OrderedCrossover(), NONE, Permutation.of(0, 1, 3, 2), 18.0);
        assertCrossoverRow(new OrderedCrossover(), TWO_OPT, Permutation.of(1, 0, 3, 2), 14.0);
        assertCrossoverRow(new PartiallyMappedCrossover(), NONE, Permutation.of(2, 1, 3, 0), 16.0);
        assertCrossoverRow(new PartiallyMappedCrossover(), TWO_OPT, Permutation.of(1, 2, 3, 0), 14.0);
    }

    @Test
    void typedSwapMutationHonorsZeroAndOneRateContracts() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, policy);
            Permutation zeroExpected = policy == TWO_OPT ? PERIMETER : CROSSING;
            for (double zeroRate : new double[]{0.0, -0.0}) {
                ScriptedRandom noDraws = new ScriptedRandom(List.of(), List.of());
                assertThat(problem.mutate(CROSSING, zeroRate, noDraws)).isEqualTo(zeroExpected);
                noDraws.assertExhausted();
            }
            ScriptedRandom swap = new ScriptedRandom(List.of(0.1), List.of(1, 1));
            assertThat(problem.mutate(CROSSING, 1.0, swap)).isEqualTo(PERIMETER);
            assertThat(swap.doubleCalls).isEqualTo(1);
            assertThat(swap.bounds).containsExactly(4, 3);
            swap.assertExhausted();
        }
    }

    @Test
    void callbacksReceiveOriginalParentsExactRandomAndRateOnce() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            RecordingCrossover crossover = new RecordingCrossover(new OrderedCrossover());
            RecordingMutation mutation = new RecordingMutation(new SwapMutation());
            PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, policy, crossover, mutation);

            ScriptedRandom crossRandom = new ScriptedRandom(List.of(), List.of(1, 1));
            problem.crossover(CROSSING, SECOND, crossRandom);
            assertThat(crossover.calls).isEqualTo(1);
            assertThat(crossover.first).isSameAs(CROSSING);
            assertThat(crossover.second).isSameAs(SECOND);
            assertThat(crossover.random).isSameAs(crossRandom);
            crossRandom.assertExhausted();

            ScriptedRandom zeroRandom = new ScriptedRandom(List.of(), List.of());
            problem.mutate(CROSSING, 0.0, zeroRandom);
            assertThat(mutation.calls).isEqualTo(1);
            assertThat(mutation.solution).isSameAs(CROSSING);
            assertThat(mutation.rate).isEqualTo(0.0);
            assertThat(mutation.random).isSameAs(zeroRandom);

            ScriptedRandom gateRandom = new ScriptedRandom(List.of(0.9), List.of());
            problem.mutate(CROSSING, 0.35, gateRandom);
            assertThat(mutation.calls).isEqualTo(2);
            assertThat(mutation.rate).isEqualTo(0.35);
            assertThat(gateRandom.doubleCalls).isEqualTo(1);
        }
    }

    @Test
    void invalidInputsAreRejectedBeforeCallbacksOrDraws() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            RecordingCrossover crossover = new RecordingCrossover(new OrderedCrossover());
            RecordingMutation mutation = new RecordingMutation(new SwapMutation());
            PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, policy, crossover, mutation);
            ScriptedRandom noDraws = new ScriptedRandom(List.of(), List.of());
            Permutation wrongSize = Permutation.of(0, 1, 2);
            Permutation wrongIndex = Permutation.of(0, 1, 2, 4);
            Permutation negative = Permutation.of(0, 1, 2, -1);

            assertThatThrownBy(() -> problem.randomSolution(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> problem.evaluate(null)).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> problem.evaluate(wrongSize)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.evaluate(wrongIndex)).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.crossover(null, SECOND, noDraws))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> problem.crossover(PERIMETER, null, noDraws))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> problem.crossover(PERIMETER, SECOND, null))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> problem.crossover(wrongSize, SECOND, noDraws))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.crossover(PERIMETER, wrongIndex, noDraws))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.mutate(null, 0.5, noDraws))
                    .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> problem.mutate(negative, 0.5, noDraws))
                    .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> problem.mutate(CROSSING, 0.5, null))
                    .isInstanceOf(NullPointerException.class);
            for (double rate : new double[]{Double.NaN, Double.POSITIVE_INFINITY,
                    Double.NEGATIVE_INFINITY, -0.1, Math.nextUp(1.0)}) {
                assertThatThrownBy(() -> problem.mutate(CROSSING, rate, noDraws))
                        .isInstanceOf(IllegalArgumentException.class);
            }
            assertThat(crossover.calls).isZero();
            assertThat(mutation.calls).isZero();
            noDraws.assertExhausted();
        }
    }

    @Test
    void invalidCallbackResultsAreRejectedUnderEveryPolicyIncludingZeroRate() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            CrossoverOperator<Permutation> nullChild = (a, b, r) -> null;
            CrossoverOperator<Permutation> shortChild = (a, b, r) -> Permutation.of(0, 1, 2);
            CrossoverOperator<Permutation> badIndexChild = (a, b, r) -> Permutation.of(0, 1, 2, 4);
            assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE, policy, nullChild, new SwapMutation())
                    .crossover(PERIMETER, SECOND, new Random(1))).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE, policy, shortChild, new SwapMutation())
                    .crossover(PERIMETER, SECOND, new Random(1))).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE, policy, badIndexChild, new SwapMutation())
                    .crossover(PERIMETER, SECOND, new Random(1))).isInstanceOf(IllegalArgumentException.class);

            MutationOperator<Permutation> nullMutant = (s, rate, r) -> null;
            MutationOperator<Permutation> shortMutant = (s, rate, r) -> Permutation.of(0, 1, 2);
            MutationOperator<Permutation> badIndexMutant = (s, rate, r) -> Permutation.of(0, 1, 2, 4);
            assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE, policy, new OrderedCrossover(), nullMutant)
                    .mutate(CROSSING, 0.0, new Random(1))).isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE, policy, new OrderedCrossover(), shortMutant)
                    .mutate(CROSSING, 0.0, new Random(1))).isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> new PermutationTspProblem(RECTANGLE, policy, new OrderedCrossover(), badIndexMutant)
                    .mutate(CROSSING, 0.0, new Random(1))).isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Test
    void endToEndRunsAreDomainValidReplayableAndCountConsistent() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            for (boolean pmx : new boolean[]{false, true}) {
                OptimizationResult<Permutation> first = runOnce(policy, pmx);
                OptimizationResult<Permutation> replay = runOnce(policy, pmx);
                Permutation best = first.getBestSolution();

                assertThat(first.getGenerations()).isEqualTo(5);
                assertThat(first.getEvaluations()).isEqualTo(43);
                assertThat(Double.isFinite(first.getBestFitness())).isTrue();
                assertThat(first.getBestFitness())
                        .isEqualTo(new TspProblem(RECTANGLE, policy).evaluate(toList(best)));
                assertThat(Arrays.stream(best.toArray()).sorted().toArray()).containsExactly(0, 1, 2, 3);
                assertSameResult(first, replay);
            }
        }
    }

    @Test
    void runnerCallbackCountsAndSharedRngIdentityAreExact() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            Set<Random> identities = Collections.newSetFromMap(new IdentityHashMap<>());
            ObservedProblem observed = new ObservedProblem(new PermutationTspProblem(RECTANGLE, policy,
                    new RecordingCrossover(new OrderedCrossover(), identities),
                    new RecordingMutation(new SwapMutation(), identities)), identities);
            OptimizationResult<Permutation> result = new GeneticAlgorithm().solve(observed, CONFIG);

            assertThat(observed.initializations).isEqualTo(8);
            assertThat(observed.evaluations).isEqualTo(43);
            assertThat(result.getEvaluations()).isEqualTo(43);
            assertThat(observed.crossoverCalls).isEqualTo(35);
            assertThat(observed.mutationCalls).isEqualTo(35);
            assertThat(identities).hasSize(1);

            Set<Random> otherIdentities = Collections.newSetFromMap(new IdentityHashMap<>());
            ObservedProblem other = new ObservedProblem(new PermutationTspProblem(RECTANGLE, policy,
                    new RecordingCrossover(new OrderedCrossover(), otherIdentities),
                    new RecordingMutation(new SwapMutation(), otherIdentities)), otherIdentities);
            new GeneticAlgorithm().solve(other, CONFIG);
            assertThat(otherIdentities).hasSize(1);
            assertThat(otherIdentities.iterator().next()).isNotSameAs(identities.iterator().next());
        }
    }

    @Test
    void configuredOperatorsMatchFourArgumentRunnerWithRawOperatorsUnderNone() {
        OptimizationResult<Permutation> configured = new GeneticAlgorithm().solve(
                new PermutationTspProblem(RECTANGLE, NONE, new PartiallyMappedCrossover(), new SwapMutation()),
                CONFIG);
        OptimizationResult<Permutation> raw = new GeneticAlgorithm().solve(
                new PermutationTspProblem(RECTANGLE, NONE), CONFIG,
                new PartiallyMappedCrossover(), new SwapMutation());
        assertSameResult(configured, raw);
    }

    @Test
    void twoArgumentSolveMatchesExplicitDelegationUnderTwoOpt() {
        PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, TWO_OPT,
                new PartiallyMappedCrossover(), new SwapMutation());
        OptimizationResult<Permutation> implicit = new GeneticAlgorithm().solve(problem, CONFIG);
        OptimizationResult<Permutation> explicit = new GeneticAlgorithm().solve(
                problem, CONFIG, problem::crossover, problem::mutate);
        assertSameResult(implicit, explicit);
    }

    private static OptimizationResult<Permutation> runOnce(TspProblem.LocalSearch policy, boolean pmx) {
        CrossoverOperator<Permutation> crossover = pmx ? new PartiallyMappedCrossover() : new OrderedCrossover();
        return new GeneticAlgorithm().solve(
                new PermutationTspProblem(RECTANGLE, policy, crossover, new SwapMutation()), CONFIG);
    }

    private static void assertSameResult(OptimizationResult<Permutation> expected,
                                         OptimizationResult<Permutation> actual) {
        assertThat(actual.getBestSolution()).isEqualTo(expected.getBestSolution());
        assertThat(actual.getBestFitness()).isEqualTo(expected.getBestFitness());
        assertThat(actual.getGenerations()).isEqualTo(expected.getGenerations());
        assertThat(actual.getEvaluations()).isEqualTo(expected.getEvaluations());
    }

    private static void assertCrossover(PermutationTspProblem problem, Permutation expected) {
        ScriptedRandom random = new ScriptedRandom(List.of(), List.of(1, 1));
        assertThat(problem.crossover(PERIMETER, SECOND, random)).isEqualTo(expected);
        assertThat(random.bounds).containsExactly(5, 4);
        random.assertExhausted();
    }

    private static void assertCrossoverRow(CrossoverOperator<Permutation> operator,
                                           TspProblem.LocalSearch policy,
                                           Permutation expected, double distance) {
        PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, policy, operator, new SwapMutation());
        ScriptedRandom random = new ScriptedRandom(List.of(), List.of(1, 1));
        Permutation child = problem.crossover(PERIMETER, SECOND, random);
        assertThat(child).isEqualTo(expected);
        assertThat(problem.evaluate(child)).isEqualTo(distance);
        assertThat(random.bounds).containsExactly(5, 4);
        random.assertExhausted();
    }

    private static List<Integer> toList(Permutation tour) {
        return Arrays.stream(tour.toArray()).boxed().toList();
    }

    private static final class RecordingCrossover implements CrossoverOperator<Permutation> {
        private final CrossoverOperator<Permutation> delegate;
        private final Set<Random> identities;
        private int calls;
        private Permutation first;
        private Permutation second;
        private Random random;

        RecordingCrossover(CrossoverOperator<Permutation> delegate) {
            this(delegate, null);
        }

        RecordingCrossover(CrossoverOperator<Permutation> delegate, Set<Random> identities) {
            this.delegate = delegate;
            this.identities = identities;
        }

        @Override
        public Permutation crossover(Permutation first, Permutation second, Random random) {
            calls++;
            this.first = first;
            this.second = second;
            this.random = random;
            if (identities != null) identities.add(random);
            return delegate.crossover(first, second, random);
        }
    }

    private static final class RecordingMutation implements MutationOperator<Permutation> {
        private final MutationOperator<Permutation> delegate;
        private final Set<Random> identities;
        private int calls;
        private Permutation solution;
        private double rate;
        private Random random;

        RecordingMutation(MutationOperator<Permutation> delegate) {
            this(delegate, null);
        }

        RecordingMutation(MutationOperator<Permutation> delegate, Set<Random> identities) {
            this.delegate = delegate;
            this.identities = identities;
        }

        @Override
        public Permutation mutate(Permutation solution, double rate, Random random) {
            calls++;
            this.solution = solution;
            this.rate = rate;
            this.random = random;
            if (identities != null) identities.add(random);
            return delegate.mutate(solution, rate, random);
        }
    }

    private static final class ObservedProblem implements OptimizationProblem<Permutation> {
        private final OptimizationProblem<Permutation> delegate;
        private final Set<Random> identities;
        private int initializations;
        private int evaluations;
        private int crossoverCalls;
        private int mutationCalls;

        ObservedProblem(OptimizationProblem<Permutation> delegate, Set<Random> identities) {
            this.delegate = delegate;
            this.identities = identities;
        }

        @Override
        public String name() {
            return delegate.name();
        }

        @Override
        public Permutation randomSolution(Random random) {
            initializations++;
            identities.add(random);
            return delegate.randomSolution(random);
        }

        @Override
        public double evaluate(Permutation solution) {
            evaluations++;
            return delegate.evaluate(solution);
        }

        @Override
        public Permutation crossover(Permutation first, Permutation second, Random random) {
            crossoverCalls++;
            return delegate.crossover(first, second, random);
        }

        @Override
        public Permutation mutate(Permutation solution, double mutationRate, Random random) {
            mutationCalls++;
            return delegate.mutate(solution, mutationRate, random);
        }

        @Override
        public ObjectiveDirection objectiveDirection() {
            return delegate.objectiveDirection();
        }

        @Override
        public boolean isSolved(double fitness) {
            return delegate.isSolved(fitness);
        }
    }

    private static final class ScriptedRandom extends Random {
        private final Deque<Double> doubles;
        private final Deque<Integer> ints;
        private final List<Integer> bounds = new ArrayList<>();
        private int doubleCalls;

        ScriptedRandom(List<Double> doubles, List<Integer> ints) {
            super(0L);
            this.doubles = new ArrayDeque<>(doubles);
            this.ints = new ArrayDeque<>(ints);
        }

        @Override
        public double nextDouble() {
            doubleCalls++;
            if (doubles.isEmpty()) throw new AssertionError("unexpected nextDouble()");
            return doubles.removeFirst();
        }

        @Override
        public int nextInt(int bound) {
            bounds.add(bound);
            if (ints.isEmpty()) throw new AssertionError("unexpected nextInt(" + bound + ")");
            int value = ints.removeFirst();
            if (value < 0 || value >= bound) throw new AssertionError("scripted value " + value + " outside " + bound);
            return value;
        }

        @Override
        protected int next(int bits) {
            throw new AssertionError("unexpected next(" + bits + ")");
        }

        void assertExhausted() {
            assertThat(doubles).isEmpty();
            assertThat(ints).isEmpty();
        }
    }
}
