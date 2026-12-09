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

class GeneticAlgorithmDomainIntegrationTest {

    private static final OptimizationConfig CONFIG = new OptimizationConfig(8, 5, 3, 1.0, 0.25, 73L);

    private final GeneticAlgorithm ga = new GeneticAlgorithm();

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

    private Run<Integer> tspExplicitRun() {
        TspProblem observedDomain = tspDomain();
        TspProblem delegate = tspDomain();
        return runExplicit(observedDomain, delegate::crossover, delegate::mutate);
    }

    private Run<Double> vectorExplicitRun() {
        ContinuousFunctionProblem observedDomain = vectorDomain();
        ContinuousFunctionProblem delegate = vectorDomain();
        return runExplicit(observedDomain, delegate::crossover, delegate::mutate);
    }

    private <T> Run<T> runExplicit(OptimizationProblem<List<T>> domain,
                                   CrossoverOperator<List<T>> crossover,
                                   MutationOperator<List<T>> mutation) {
        ObservedProblem<T> observed = new ObservedProblem<>(domain, crossover, mutation);
        OptimizationResult<List<T>> result = ga.solve(observed, CONFIG,
                observed::observedCrossover, observed::observedMutation);
        return new Run<>(result, observed.trace);
    }

    private static TspProblem tspDomain() {
        return new TspProblem(List.of(
                new TspProblem.City(0, 0),
                new TspProblem.City(2, 0),
                new TspProblem.City(3, 2),
                new TspProblem.City(1, 4),
                new TspProblem.City(-1, 2)));
    }

    private static ContinuousFunctionProblem vectorDomain() {
        return new ContinuousFunctionProblem(3, -2.0, 3.0, ContinuousFunctionProblem.Function.RASTRIGIN);
    }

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

    private static <T> void assertSameResult(OptimizationResult<List<T>> actual,
                                             OptimizationResult<List<T>> expected) {
        assertThat(actual.getBestSolution()).isEqualTo(expected.getBestSolution());
        assertThat(actual.getBestFitness()).isEqualTo(expected.getBestFitness());
        assertThat(actual.getGenerations()).isEqualTo(expected.getGenerations());
        assertThat(actual.getEvaluations()).isEqualTo(expected.getEvaluations());
    }

    private static void assertValidTour(List<Integer> tour) {
        assertThat(tour).hasSize(5).doesNotContainNull();
        assertThat(tour).allSatisfy(city -> assertThat(city).isInstanceOf(Integer.class));
        assertThat(tour).containsExactlyInAnyOrder(0, 1, 2, 3, 4);
    }

    private static void assertValidVector(List<Double> values) {
        assertThat(values).hasSize(3).doesNotContainNull();
        assertThat(values).allSatisfy(value -> {
            assertThat(value).isInstanceOf(Double.class);
            assertThat(value).isFinite().isBetween(-2.0, 3.0);
        });
    }

    private static <E> void assertUnmodifiable(List<E> values) {
        assertThat(values).isNotNull().isNotEmpty();
        assertThatThrownBy(() -> values.set(0, values.get(0)))
                .isInstanceOf(UnsupportedOperationException.class);
    }

    private static Set<Random> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    /** Records the engine's calls and the RNG identities supplied to each role. */
    private static final class Trace<T> {
        final Set<Random> initializationRandoms = identitySet();
        final Set<Random> crossoverRandoms = identitySet();
        final Set<Random> mutationRandoms = identitySet();
        final List<List<T>> initialSolutions = new ArrayList<>();
        final List<List<T>> initialSnapshots = new ArrayList<>();
        final List<List<T>> evaluatedSolutions = new ArrayList<>();
        final List<Double> evaluatedScores = new ArrayList<>();
        final List<List<T>> parentValues = new ArrayList<>();
        final List<List<T>> crossoverResults = new ArrayList<>();
        final List<List<T>> mutationResults = new ArrayList<>();
        final List<Double> mutationRates = new ArrayList<>();
        int crossoverCalls;
        int mutationCalls;
        int evaluateCalls;
    }

    private static final class Run<T> {
        final OptimizationResult<List<T>> result;
        final Trace<T> trace;

        Run(OptimizationResult<List<T>> result, Trace<T> trace) {
            this.result = result;
            this.trace = trace;
        }

        /** Returns the one RNG shared by initialization, crossover, and mutation in this run. */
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
     * Wraps a real domain. Initialization and evaluation delegate to it. Its legacy variation methods
     * throw, so explicit operators must be the only variation path.
     */
    private static final class ObservedProblem<T> implements OptimizationProblem<List<T>> {
        private final OptimizationProblem<List<T>> domain;
        private final CrossoverOperator<List<T>> crossoverDelegate;
        private final MutationOperator<List<T>> mutationDelegate;
        final Trace<T> trace = new Trace<>();

        ObservedProblem(OptimizationProblem<List<T>> domain, CrossoverOperator<List<T>> crossoverDelegate,
                        MutationOperator<List<T>> mutationDelegate) {
            this.domain = domain;
            this.crossoverDelegate = crossoverDelegate;
            this.mutationDelegate = mutationDelegate;
        }

        @Override
        public String name() {
            return domain.name();
        }

        @Override
        public List<T> randomSolution(Random random) {
            trace.initializationRandoms.add(random);
            List<T> solution = domain.randomSolution(random);
            assertUnmodifiable(solution);
            trace.initialSolutions.add(solution);
            trace.initialSnapshots.add(new ArrayList<>(solution));
            return solution;
        }

        @Override
        public double evaluate(List<T> solution) {
            trace.evaluateCalls++;
            double score = domain.evaluate(solution);
            trace.evaluatedSolutions.add(solution);
            trace.evaluatedScores.add(score);
            return score;
        }

        @Override
        public ObjectiveDirection objectiveDirection() {
            return domain.objectiveDirection();
        }

        @Override
        public boolean isSolved(double fitness) {
            return domain.isSolved(fitness);
        }

        @Override
        public List<T> crossover(List<T> first, List<T> second, Random random) {
            throw new AssertionError("Explicit path must not call the legacy crossover.");
        }

        @Override
        public List<T> mutate(List<T> solution, double mutationRate, Random random) {
            throw new AssertionError("Explicit path must not call the legacy mutate.");
        }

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
