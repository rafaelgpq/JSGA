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

/**
 * Tests the typed TSP adapter across NONE and TWO_OPT policies: literal tour lengths, exact operator results, ownership and validation, run callback counts and seeded equivalence. Local search is checked separately from the raw evaluation objective.
 */
class PermutationTspProblemTest {

    /**
     * No-local-search policy alias.
     */
    private static final TspProblem.LocalSearch NONE = TspProblem.LocalSearch.NONE;
    /**
     * Deterministic 2-opt policy alias.
     */
    private static final TspProblem.LocalSearch TWO_OPT = TspProblem.LocalSearch.TWO_OPT;

    /**
     * Four-city 4-by-3 rectangle with perimeter 14.
     */
    private static final List<TspProblem.City> RECTANGLE = List.of(
            new TspProblem.City(0, 0), new TspProblem.City(4, 0),
            new TspProblem.City(4, 3), new TspProblem.City(0, 3));
    /**
     * Crossing tour used to distinguish evaluation and improvement.
     */
    private static final Permutation CROSSING = Permutation.of(0, 2, 1, 3);
    /**
     * Perimeter tour with known length 14.
     */
    private static final Permutation PERIMETER = Permutation.of(0, 1, 2, 3);
    /**
     * Second parent permutation used in literal crossover fixtures.
     */
    private static final Permutation SECOND = Permutation.of(2, 0, 3, 1);
    /**
     * Fixed seed-73 configuration: population eight, five generations, tournament three, full crossover and .25 mutation.
     */
    private static final OptimizationConfig CONFIG = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);

    /**
     * Default and NONE produce OX child [0,1,3,2]; TWO_OPT improves the same child to [1,0,3,2].
     */
    @Test
    void constructorDefaultsUseTypedOxAndNoLocalSearch() {
        assertCrossover(new PermutationTspProblem(RECTANGLE), Permutation.of(0, 1, 3, 2));
        assertCrossover(new PermutationTspProblem(RECTANGLE, NONE), Permutation.of(0, 1, 3, 2));
        assertCrossover(new PermutationTspProblem(RECTANGLE, TWO_OPT), Permutation.of(1, 0, 3, 2));
    }

    /**
     * Rejects null policy/operator and invalid city lists including too few cities and null elements.
     */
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

    /**
     * For each policy, edits and clears source city list after construction; crossing and perimeter scores remain 16 and 14.
     */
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

    /**
     * Both policies score crossing 16 and perimeter 14 without modifying the evaluated tour; local improvement is not part of evaluate.
     */
    @Test
    void scoringMatchesFixturesAndDoesNotImprove() {
        for (TspProblem.LocalSearch policy : TspProblem.LocalSearch.values()) {
            PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, policy);
            assertThat(problem.evaluate(CROSSING)).isEqualTo(16.0);
            assertThat(problem.evaluate(PERIMETER)).isEqualTo(14.0);
        }
    }

    /**
     * Under both policies, raw shuffle consumes bounds 4,3,2 and yields [1,2,3,0]; seed 42 yields [3,1,0,2] without local search.
     */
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

    /**
     * Checks initial tour has all four identifiers once, and edits to an exported array cannot mutate it.
     */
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

    /**
     * Checks legacy name, MINIMIZE direction and false solved predicate at zero.
     */
    @Test
    void defaultsAndNameDelegateToTspProblem() {
        PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, NONE);
        assertThat(problem.name()).isEqualTo(new TspProblem(RECTANGLE).name());
        assertThat(problem.objectiveDirection()).isEqualTo(ObjectiveDirection.MINIMIZE);
        assertThat(problem.isSolved(0.0)).isFalse();
    }

    /**
     * Pins OX under NONE at length 18 and TWO_OPT at 14; PMX under NONE at 16 and TWO_OPT at 14, with literal child permutations and exact scripted draws.
     */
    @Test
    void typedCrossoverRowsMatchExactChildrenAndDistances() {
        assertCrossoverRow(new OrderedCrossover(), NONE, Permutation.of(0, 1, 3, 2), 18.0);
        assertCrossoverRow(new OrderedCrossover(), TWO_OPT, Permutation.of(1, 0, 3, 2), 14.0);
        assertCrossoverRow(new PartiallyMappedCrossover(), NONE, Permutation.of(2, 1, 3, 0), 16.0);
        assertCrossoverRow(new PartiallyMappedCrossover(), TWO_OPT, Permutation.of(1, 2, 3, 0), 14.0);
    }

    /**
     * For both signed zeros swap draws nothing; NONE retains crossing, TWO_OPT improves it to perimeter. Unit-rate swap produces perimeter with one double and bounds 4,3.
     */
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

    /**
     * For both local policies, checks original parent/input and RNG identities, callback count and exact rates .0 and .35, including one failed mutation gate draw.
     */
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

    /**
     * Requires invalid references, size, identifiers or rates to fail before configured callback or any scripted draw under either local policy.
     */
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

    /**
     * For both policies, requires null, short or wrong-identifier callback outputs to fail, including a supplied mutation called at rate zero.
     */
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

    /**
     * For both policies and both crossovers, repeats seed-73 runs; requires five generations, 43 calls, legal best tour, finite score matching the legacy evaluator and equal results.
     */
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

    /**
     * Instrumented run requires eight initializations, 43 evaluations and 35 calls to both variation operators. All callbacks share one run RNG, distinct across runs.
     */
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

    /**
     * Under NONE, configured PMX/swap and raw explicit PMX/swap produce identical seeded results.
     */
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

    /**
     * Under TWO_OPT, the two-argument solve and explicit problem method delegation produce identical results; raw operators alone would bypass the consumer improvement.
     */
    @Test
    void twoArgumentSolveMatchesExplicitDelegationUnderTwoOpt() {
        PermutationTspProblem problem = new PermutationTspProblem(RECTANGLE, TWO_OPT,
                new PartiallyMappedCrossover(), new SwapMutation());
        OptimizationResult<Permutation> implicit = new GeneticAlgorithm().solve(problem, CONFIG);
        OptimizationResult<Permutation> explicit = new GeneticAlgorithm().solve(
                problem, CONFIG, problem::crossover, problem::mutate);
        assertSameResult(implicit, explicit);
    }

    /**
     * Runs the rectangle with selected local policy and crossover at fixed configuration.
     * @param policy local search policy
     * @param pmx select PMX rather than OX
     * @return optimizer result
     */
    private static OptimizationResult<Permutation> runOnce(TspProblem.LocalSearch policy, boolean pmx) {
        CrossoverOperator<Permutation> crossover = pmx ? new PartiallyMappedCrossover() : new OrderedCrossover();
        return new GeneticAlgorithm().solve(
                new PermutationTspProblem(RECTANGLE, policy, crossover, new SwapMutation()), CONFIG);
    }

    /**
     * Compares best permutation, exact raw fitness, completed generations and evaluation count.
     * @param expected reference run
     * @param actual comparison run
     */
    private static void assertSameResult(OptimizationResult<Permutation> expected,
                                         OptimizationResult<Permutation> actual) {
        assertThat(actual.getBestSolution()).isEqualTo(expected.getBestSolution());
        assertThat(actual.getBestFitness()).isEqualTo(expected.getBestFitness());
        assertThat(actual.getGenerations()).isEqualTo(expected.getGenerations());
        assertThat(actual.getEvaluations()).isEqualTo(expected.getEvaluations());
    }

    /**
     * Uses integer draws 1,1 to require literal child and bounds 5,4.
     * @param problem configured TSP
     * @param expected expected child
     */
    private static void assertCrossover(PermutationTspProblem problem, Permutation expected) {
        ScriptedRandom random = new ScriptedRandom(List.of(), List.of(1, 1));
        assertThat(problem.crossover(PERIMETER, SECOND, random)).isEqualTo(expected);
        assertThat(random.bounds).containsExactly(5, 4);
        random.assertExhausted();
    }

    /**
     * Constructs the selected operator/policy combination, checks exact child, exact distance, bounds 5,4 and exhausted script.
     * @param operator configured crossover
     * @param policy local search
     * @param expected expected permutation
     * @param distance expected tour length
     */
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

    /**
     * Boxes a detached tour array for legacy scorer comparison.
     * @param tour permutation
     * @return ordered coordinate identifiers
     */
    private static List<Integer> toList(Permutation tour) {
        return Arrays.stream(tour.toArray()).boxed().toList();
    }

    /**
     * Recording crossover wrapper forwarding calls to an actual permutation operator.
     */
    private static final class RecordingCrossover implements CrossoverOperator<Permutation> {
        /**
         * Underlying crossover.
         */
        private final CrossoverOperator<Permutation> delegate;
        /**
         * Optional identity set receiving observed generators.
         */
        private final Set<Random> identities;
        /**
         * Invocation count.
         */
        private int calls;
        /**
         * Last first parent reference.
         */
        private Permutation first;
        /**
         * Last second parent reference.
         */
        private Permutation second;
        /**
         * Last random source reference.
         */
        private Random random;

        /**
         * Wraps the operator without collecting identities into a shared set.
         * @param delegate actual operator
         */
        RecordingCrossover(CrossoverOperator<Permutation> delegate) {
            this(delegate, null);
        }

        /**
         * Stores delegate and optional identity set.
         * @param delegate actual operator
         * @param identities optional shared stream identity set
         */
        RecordingCrossover(CrossoverOperator<Permutation> delegate, Set<Random> identities) {
            this.delegate = delegate;
            this.identities = identities;
        }

        /**
         * Records invocation and references, optionally adds RNG to shared set, and delegates unchanged.
         * @param first first parent
         * @param second second parent
         * @param random caller RNG
         * @return delegated offspring
         */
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

    /**
     * Recording mutation wrapper forwarding calls to an actual permutation operator.
     */
    private static final class RecordingMutation implements MutationOperator<Permutation> {
        /**
         * Underlying mutation.
         */
        private final MutationOperator<Permutation> delegate;
        /**
         * Optional shared RNG identity set.
         */
        private final Set<Random> identities;
        /**
         * Invocation count.
         */
        private int calls;
        /**
         * Last solution reference.
         */
        private Permutation solution;
        /**
         * Last mutation probability.
         */
        private double rate;
        /**
         * Last RNG reference.
         */
        private Random random;

        /**
         * Wraps mutation without shared identity collection.
         * @param delegate actual mutation
         */
        RecordingMutation(MutationOperator<Permutation> delegate) {
            this(delegate, null);
        }

        /**
         * Stores mutation and optional shared RNG set.
         * @param delegate actual mutation
         * @param identities optional identity set
         */
        RecordingMutation(MutationOperator<Permutation> delegate, Set<Random> identities) {
            this.delegate = delegate;
            this.identities = identities;
        }

        /**
         * Records call, candidate, rate and RNG before delegation; adds RNG to optional shared set.
         * @param solution input
         * @param rate probability
         * @param random caller RNG
         * @return delegated mutant
         */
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

    /**
     * Domain wrapper that counts initialization, evaluation and variation calls and contributes initialization RNG identities to the shared set.
     */
    private static final class ObservedProblem implements OptimizationProblem<Permutation> {
        /**
         * Underlying permutation problem.
         */
        private final OptimizationProblem<Permutation> delegate;
        /**
         * Shared identity set.
         */
        private final Set<Random> identities;
        /**
         * Initialization callback count.
         */
        private int initializations;
        /**
         * Direct evaluation count.
         */
        private int evaluations;
        /**
         * Crossover callback count.
         */
        private int crossoverCalls;
        /**
         * Mutation callback count.
         */
        private int mutationCalls;

        /**
         * Stores delegate and shared identity set.
         * @param delegate problem
         * @param identities shared RNG identity set
         */
        ObservedProblem(OptimizationProblem<Permutation> delegate, Set<Random> identities) {
            this.delegate = delegate;
            this.identities = identities;
        }

        /**
         * Preserves problem name.
         * @return name
         */
        @Override
        public String name() {
            return delegate.name();
        }

        /**
         * Counts initialization and records RNG before delegation.
         * @param random run RNG
         * @return initial candidate
         */
        @Override
        public Permutation randomSolution(Random random) {
            initializations++;
            identities.add(random);
            return delegate.randomSolution(random);
        }

        /**
         * Counts objective call and delegates.
         * @param solution candidate
         * @return raw objective
         */
        @Override
        public double evaluate(Permutation solution) {
            evaluations++;
            return delegate.evaluate(solution);
        }

        /**
         * Counts callback and forwards crossover.
         * @param first first parent
         * @param second second parent
         * @param random run RNG
         * @return child
         */
        @Override
        public Permutation crossover(Permutation first, Permutation second, Random random) {
            crossoverCalls++;
            return delegate.crossover(first, second, random);
        }

        /**
         * Counts callback and forwards mutation.
         * @param solution candidate
         * @param mutationRate probability
         * @param random run RNG
         * @return mutant
         */
        @Override
        public Permutation mutate(Permutation solution, double mutationRate, Random random) {
            mutationCalls++;
            return delegate.mutate(solution, mutationRate, random);
        }

        /**
         * Preserves objective direction.
         * @return direction
         */
        @Override
        public ObjectiveDirection objectiveDirection() {
            return delegate.objectiveDirection();
        }

        /**
         * Preserves stopping predicate.
         * @param fitness raw objective
         * @return solved decision
         */
        @Override
        public boolean isSolved(double fitness) {
            return delegate.isSolved(fitness);
        }
    }

    /**
     * Deque-backed scripted RNG with strict exhaustion and integer-bound checking.
     */
    private static final class ScriptedRandom extends Random {
        /**
         * Remaining uniform draws.
         */
        private final Deque<Double> doubles;
        /**
         * Remaining bounded integer draws.
         */
        private final Deque<Integer> ints;
        /**
         * Requested integer bounds in order.
         */
        private final List<Integer> bounds = new ArrayList<>();
        /**
         * Number of uniform calls.
         */
        private int doubleCalls;

        /**
         * Copies the scripts into independent queues and seeds unused superclass state with zero.
         * @param doubles uniform script
         * @param ints integer script
         */
        ScriptedRandom(List<Double> doubles, List<Integer> ints) {
            super(0L);
            this.doubles = new ArrayDeque<>(doubles);
            this.ints = new ArrayDeque<>(ints);
        }

        /**
         * Counts and removes next uniform; fails on an unexpected draw.
         * @return scripted double
         */
        @Override
        public double nextDouble() {
            doubleCalls++;
            if (doubles.isEmpty()) throw new AssertionError("unexpected nextDouble()");
            return doubles.removeFirst();
        }

        /**
         * Records bound, removes next integer and verifies it is in range; fails on exhaustion.
         * @param bound exclusive upper bound
         * @return scripted integer
         */
        @Override
        public int nextInt(int bound) {
            bounds.add(bound);
            if (ints.isEmpty()) throw new AssertionError("unexpected nextInt(" + bound + ")");
            int value = ints.removeFirst();
            if (value < 0 || value >= bound) throw new AssertionError("scripted value " + value + " outside " + bound);
            return value;
        }

        /**
         * Rejects inherited primitive draws.
         * @param bits requested bit count
         * @return never returns
         */
        @Override
        protected int next(int bits) {
            throw new AssertionError("unexpected next(" + bits + ")");
        }

        /**
         * Requires both scripts empty.
         */
        void assertExhausted() {
            assertThat(doubles).isEmpty();
            assertThat(ints).isEmpty();
        }
    }
}
