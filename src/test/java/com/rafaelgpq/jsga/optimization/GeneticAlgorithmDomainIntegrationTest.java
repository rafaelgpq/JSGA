package com.rafaelgpq.jsga.optimization;

import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.optimization.problems.ContinuousFunctionProblem;
import com.rafaelgpq.jsga.optimization.problems.TspProblem;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * End-to-end generic optimization tests for immutable list-based TSP and bounded continuous domains, including explicit versus default variation parity, direct objective recomputation and per-run RNG identity.
 */
class GeneticAlgorithmDomainIntegrationTest {

    /**
     * Fixed seeded configuration: population eight, five generations, tournament three, crossover one and mutation 0.25.
     */
    private static final OptimizationConfig CONFIG = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);

    /**
     * Optimizer reused across independent test runs.
     */
    private final GeneticAlgorithm ga = new GeneticAlgorithm();

    /**
     * Compares default TSP variation with two explicit domain-delegate runs, verifying exact results, immutable parents, valid tours, identical parent traces and different run RNG objects.
     */
    @Test
    void tspDefaultAndExplicitOperatorsPreserveImmutableParents() {
        OptimizationResult<List<Integer>> defaults = ga.solve(tspDomain(), CONFIG);

        Run<Integer> first = tspExplicitRun();
        Run<Integer> second = tspExplicitRun();

        assertSameResult(first.result, defaults);
        assertSameResult(second.result, defaults);
        assertRunInvariants(first, tspDomain(), GeneticAlgorithmDomainIntegrationTest::assertValidTour);
        assertRunInvariants(second, tspDomain(), GeneticAlgorithmDomainIntegrationTest::assertValidTour);
        assertThat(second.trace.parentValues).isEqualTo(first.trace.parentValues);
        assertThat(second.random()).isNotSameAs(first.random());
    }

    /**
     * Repeats the default/explicit parity and ownership checks for a three-dimensional bounded Rastrigin domain.
     */
    @Test
    void realVectorDefaultAndExplicitOperatorsPreserveImmutableParents() {
        OptimizationResult<List<Double>> defaults = ga.solve(vectorDomain(), CONFIG);

        Run<Double> first = vectorExplicitRun();
        Run<Double> second = vectorExplicitRun();

        assertSameResult(first.result, defaults);
        assertSameResult(second.result, defaults);
        assertRunInvariants(first, vectorDomain(), GeneticAlgorithmDomainIntegrationTest::assertValidVector);
        assertRunInvariants(second, vectorDomain(), GeneticAlgorithmDomainIntegrationTest::assertValidVector);
        assertThat(second.trace.parentValues).isEqualTo(first.trace.parentValues);
        assertThat(second.random()).isNotSameAs(first.random());
    }

    /**
     * Uses standalone ordered crossover and swap mutation utilities instead of the TSP domain's variation; verifies valid solutions, deterministic parent traces and fresh per-run RNG ownership.
     */
    @Test
    void tspUtilityOperatorsRunIndependentlyOfProblemVariation() {
        Run<Integer> first = runExplicit(tspDomain(), OptimizationUtils::orderedCrossover,
                OptimizationUtils::swapMutation);
        Run<Integer> second = runExplicit(tspDomain(), OptimizationUtils::orderedCrossover,
                OptimizationUtils::swapMutation);

        assertRunInvariants(first, tspDomain(), GeneticAlgorithmDomainIntegrationTest::assertValidTour);
        assertRunInvariants(second, tspDomain(), GeneticAlgorithmDomainIntegrationTest::assertValidTour);
        assertSameResult(second.result, first.result);
        assertThat(second.trace.parentValues).isEqualTo(first.trace.parentValues);
        assertThat(second.random()).isNotSameAs(first.random());
    }

    /**
     * Builds independent TSP observer and variation delegate domains for the explicit path.
     * @return result and collected trace
     */
    private Run<Integer> tspExplicitRun() {
        TspProblem observedDomain = tspDomain();
        TspProblem delegate = tspDomain();
        return runExplicit(observedDomain, delegate::crossover, delegate::mutate);
    }

    /**
     * Builds separate continuous observer and variation delegate domains.
     * @return result and collected trace
     */
    private Run<Double> vectorExplicitRun() {
        ContinuousFunctionProblem observedDomain = vectorDomain();
        ContinuousFunctionProblem delegate = vectorDomain();
        return runExplicit(observedDomain, delegate::crossover, delegate::mutate);
    }

    /**
     * Wraps the supplied domain and explicit operators with tracing and runs the fixed configuration.
     * @param <T> coordinate or identifier type
     * @param domain objective domain
     * @param crossover explicit crossover
     * @param mutation explicit mutation
     * @return optimization result and trace
     */
    private <T> Run<T> runExplicit(OptimizationProblem<List<T>> domain,
                                   CrossoverOperator<List<T>> crossover,
                                   MutationOperator<List<T>> mutation) {
        ObservedProblem<T> observed = new ObservedProblem<>(domain, crossover, mutation);
        OptimizationResult<List<T>> result = ga.solve(observed, CONFIG,
                observed::observedCrossover, observed::observedMutation);
        return new Run<>(result, observed.trace);
    }

    /**
     * Constructs the fixed five-city Euclidean tour instance.
     * @return fresh TSP domain
     */
    private static TspProblem tspDomain() {
        return new TspProblem(List.of(
                new TspProblem.City(0, 0),
                new TspProblem.City(2, 0),
                new TspProblem.City(3, 2),
                new TspProblem.City(1, 4),
                new TspProblem.City(-1, 2)));
    }

    /**
     * Creates three-dimensional Rastrigin with inclusive coordinate bounds minus two and three.
     * @return fresh continuous domain
     */
    private static ContinuousFunctionProblem vectorDomain() {
        return new ContinuousFunctionProblem(3, -2.0, 3.0, ContinuousFunctionProblem.Function.RASTRIGIN);
    }

    /**
     * Checks eight initial candidates, 35 crossover and mutation calls each, 43 evaluations, valid immutable candidate values, independently recomputed finite scores and an exact five-generation result.
     * @param <T> solution element type
     * @param run observed run
     * @param domain independent scoring domain
     * @param validator domain validity oracle
     */
    private static <T> void assertRunInvariants(Run<T> run, OptimizationProblem<List<T>> domain,
                                                Consumer<List<T>> validator) {
        Trace<T> trace = run.trace;
        assertThat(trace.initialSolutions).hasSize(8);
        assertThat(trace.crossoverCalls).isEqualTo(35);
        assertThat(trace.mutationCalls).isEqualTo(35);
        assertThat(trace.evaluateCalls).isEqualTo(43);
        assertThat(trace.mutationRates).hasSize(35).containsOnly(0.25);
        run.random();

        for (int i = 0; i < trace.initialSolutions.size(); i++) {
            assertThat(trace.initialSolutions.get(i)).isEqualTo(trace.initialSnapshots.get(i));
        }
        trace.initialSolutions.forEach(validator);
        trace.crossoverResults.forEach(validator);
        trace.mutationResults.forEach(validator);
        for (int i = 0; i < trace.evaluatedSolutions.size(); i++) {
            List<T> solution = trace.evaluatedSolutions.get(i);
            validator.accept(solution);
            assertThat(trace.evaluatedScores.get(i)).isFinite()
                    .isEqualTo(domain.evaluate(solution));
        }

        OptimizationResult<List<T>> result = run.result;
        assertThat(result.getGenerations()).isEqualTo(5);
        assertThat(result.getEvaluations()).isEqualTo(43L);
        validator.accept(result.getBestSolution());
        assertUnmodifiable(result.getBestSolution());
        assertThat(domain.evaluate(result.getBestSolution())).isEqualTo(result.getBestFitness());
    }

    /**
     * Checks exact best solution, best fitness, completed generations and evaluation count.
     * @param <T> solution element type
     * @param actual observed result
     * @param expected reference result
     */
    private static <T> void assertSameResult(OptimizationResult<List<T>> actual,
                                             OptimizationResult<List<T>> expected) {
        assertThat(actual.getBestSolution()).isEqualTo(expected.getBestSolution());
        assertThat(actual.getBestFitness()).isEqualTo(expected.getBestFitness());
        assertThat(actual.getGenerations()).isEqualTo(expected.getGenerations());
        assertThat(actual.getEvaluations()).isEqualTo(expected.getEvaluations());
    }

    /**
     * Requires a nonnull five-element tour containing every city identifier zero through four exactly once.
     * @param tour candidate tour
     */
    private static void assertValidTour(List<Integer> tour) {
        assertThat(tour).hasSize(5).doesNotContainNull();
        assertThat(tour).allSatisfy(city -> assertThat(city).isInstanceOf(Integer.class));
        assertThat(tour).containsExactlyInAnyOrder(0, 1, 2, 3, 4);
    }

    /**
     * Requires three finite Double coordinates within the configured inclusive bounds.
     * @param values continuous candidate
     */
    private static void assertValidVector(List<Double> values) {
        assertThat(values).hasSize(3).doesNotContainNull();
        assertThat(values).allSatisfy(value -> {
            assertThat(value).isInstanceOf(Double.class);
            assertThat(value).isFinite().isBetween(-2.0, 3.0);
        });
    }

    /**
     * Checks a nonempty list rejects even an assignment of the same value to slot zero.
     * @param <E> element type
     * @param values candidate list
     */
    private static <E> void assertUnmodifiable(List<E> values) {
        assertThat(values).isNotNull().isNotEmpty();
        assertThatThrownBy(() -> values.set(0, values.get(0)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    /**
     * Creates a set comparing Random objects by reference identity, not equality.
     * @return empty identity-based set
     */
    private static Set<Random> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    /**
     * Collects invocation traces, independent snapshots and random-object identities for one optimization run.
     * @param <T> solution element type
     */
    private static final class Trace<T> {
        /**
         * Random object identities observed during initialization.
         */
        final Set<Random> initializationRandoms = identitySet();
        /**
         * Random object identities observed during crossover.
         */
        final Set<Random> crossoverRandoms = identitySet();
        /**
         * Random object identities observed during mutation.
         */
        final Set<Random> mutationRandoms = identitySet();
        /**
         * Original initial solution references.
         */
        final List<List<T>> initialSolutions = new ArrayList<>();
        /**
         * Detached snapshots of the initial solution values.
         */
        final List<List<T>> initialSnapshots = new ArrayList<>();
        /**
         * Candidate references submitted for objective evaluation.
         */
        final List<List<T>> evaluatedSolutions = new ArrayList<>();
        /**
         * Raw objective values in evaluation order.
         */
        final List<Double> evaluatedScores = new ArrayList<>();
        /**
         * Detached parent values in pair-selection order.
         */
        final List<List<T>> parentValues = new ArrayList<>();
        /**
         * Validated immutable crossover results.
         */
        final List<List<T>> crossoverResults = new ArrayList<>();
        /**
         * Validated immutable mutation results.
         */
        final List<List<T>> mutationResults = new ArrayList<>();
        /**
         * Recorded mutation probabilities.
         */
        final List<Double> mutationRates = new ArrayList<>();
        /**
         * Number of explicit crossover calls.
         */
        int crossoverCalls;
        /**
         * Number of explicit mutation calls.
         */
        int mutationCalls;
        /**
         * Number of direct objective calls.
         */
        int evaluateCalls;
    }

    /**
     * Pairs a completed result with its collected trace.
     * @param <T> solution element type
     */
    private static final class Run<T> {
        /**
         * Completed optimizer result.
         */
        final OptimizationResult<List<T>> result;
        /**
         * Trace from the same run.
         */
        final Trace<T> trace;

        /**
         * Associates result and trace without copying.
         * @param result completed result
         * @param trace matching trace
         */
        Run(OptimizationResult<List<T>> result, Trace<T> trace) {
            this.result = result;
            this.trace = trace;
        }

        /**
         * Requires one identical Random object to be shared by initialization, crossover and mutation within this run.
         * @return observed run RNG
         */
        Random random() {
            assertThat(trace.initializationRandoms).hasSize(1);
            assertThat(trace.crossoverRandoms).hasSize(1);
            assertThat(trace.mutationRandoms).hasSize(1);
            Random random = trace.initializationRandoms.iterator().next();
            assertThat(trace.crossoverRandoms.iterator().next()).isSameAs(random);
            assertThat(trace.mutationRandoms.iterator().next()).isSameAs(random);
            return random;
        }
    }

    /**
     * Domain wrapper delegating objective behavior and instrumenting explicit variation; legacy variation hooks deliberately fail.
     * @param <T> solution element type
     */
    private static final class ObservedProblem<T> implements OptimizationProblem<List<T>> {
        /**
         * Underlying scoring and initialization domain.
         */
        private final OptimizationProblem<List<T>> domain;
        /**
         * Supplied explicit crossover delegate.
         */
        private final CrossoverOperator<List<T>> crossoverDelegate;
        /**
         * Supplied explicit mutation delegate.
         */
        private final MutationOperator<List<T>> mutationDelegate;
        /**
         * Per-wrapper trace, initially empty.
         */
        final Trace<T> trace = new Trace<>();

        /**
         * Stores domain and variation delegates.
         * @param domain objective domain
         * @param crossoverDelegate explicit crossover
         * @param mutationDelegate explicit mutation
         */
        ObservedProblem(OptimizationProblem<List<T>> domain, CrossoverOperator<List<T>> crossoverDelegate,
                        MutationOperator<List<T>> mutationDelegate) {
            this.domain = domain;
            this.crossoverDelegate = crossoverDelegate;
            this.mutationDelegate = mutationDelegate;
        }

        /**
         * Delegates the display name.
         * @return underlying domain name
         */
        @Override
        public String name() {
            return domain.name();
        }

        /**
         * Records RNG identity, validates immutability and stores both initial reference and detached value snapshot.
         * @param random run-owned source
         * @return initialized candidate
         */
        @Override
        public List<T> randomSolution(Random random) {
            trace.initializationRandoms.add(random);
            List<T> solution = domain.randomSolution(random);
            assertUnmodifiable(solution);
            trace.initialSolutions.add(solution);
            trace.initialSnapshots.add(new ArrayList<>(solution));
            return solution;
        }

        /**
         * Counts objective calls and records the candidate and returned score.
         * @param solution candidate to evaluate
         * @return raw objective score
         */
        @Override
        public double evaluate(List<T> solution) {
            trace.evaluateCalls++;
            double score = domain.evaluate(solution);
            trace.evaluatedSolutions.add(solution);
            trace.evaluatedScores.add(score);
            return score;
        }

        /**
         * Delegates objective direction.
         * @return underlying domain direction
         */
        @Override
        public ObjectiveDirection objectiveDirection() {
            return domain.objectiveDirection();
        }

        /**
         * Delegates the domain stopping predicate.
         * @param fitness raw score
         * @return stopping decision
         */
        @Override
        public boolean isSolved(double fitness) {
            return domain.isSolved(fitness);
        }

        /**
         * Rejects legacy crossover because the test uses explicit variation.
         * @param first unused parent
         * @param second unused parent
         * @param random unused source
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override
        public List<T> crossover(List<T> first, List<T> second, Random random) {
            throw new AssertionError("Explicit path must not call the legacy crossover.");
        }

        /**
         * Rejects legacy mutation because the test uses explicit variation.
         * @param solution unused candidate
         * @param mutationRate unused rate
         * @param random unused source
         * @return never returns normally
         * @throws AssertionError always
         */
        @Override
        public List<T> mutate(List<T> solution, double mutationRate, Random random) {
            throw new AssertionError("Explicit path must not call the legacy mutate.");
        }

        /**
         * Records parent snapshots, requires unmodifiable parents, delegates crossover and checks the parents remain unchanged and child immutable.
         * @param first first parent
         * @param second second parent
         * @param random run-owned source
         * @return delegated child
         */
        List<T> observedCrossover(List<T> first, List<T> second, Random random) {
            trace.crossoverCalls++;
            trace.crossoverRandoms.add(random);
            trace.parentValues.add(new ArrayList<>(first));
            trace.parentValues.add(new ArrayList<>(second));
            List<T> firstBefore = new ArrayList<>(first);
            List<T> secondBefore = new ArrayList<>(second);
            assertUnmodifiable(first);
            assertUnmodifiable(second);

            List<T> child = crossoverDelegate.crossover(first, second, random);

            assertThat(first).isEqualTo(firstBefore);
            assertThat(second).isEqualTo(secondBefore);
            assertUnmodifiable(child);
            trace.crossoverResults.add(child);
            return child;
        }

        /**
         * Records rate and RNG, requires immutable input, invokes mutation and checks that the input values are unchanged and output immutable.
         * @param solution candidate to mutate
         * @param mutationRate configured probability
         * @param random run-owned source
         * @return delegated mutant
         */
        List<T> observedMutation(List<T> solution, double mutationRate, Random random) {
            trace.mutationCalls++;
            trace.mutationRandoms.add(random);
            trace.mutationRates.add(mutationRate);
            List<T> inputBefore = new ArrayList<>(solution);
            assertUnmodifiable(solution);

            List<T> mutant = mutationDelegate.mutate(solution, mutationRate, random);

            assertThat(solution).isEqualTo(inputBefore);
            assertUnmodifiable(mutant);
            trace.mutationResults.add(mutant);
            return mutant;
        }
    }
}
