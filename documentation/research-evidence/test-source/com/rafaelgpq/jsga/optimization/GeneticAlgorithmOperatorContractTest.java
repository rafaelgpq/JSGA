package com.rafaelgpq.jsga.optimization;

import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeneticAlgorithmOperatorContractTest {

    private static final OptimizationConfig TOURNAMENT_CONFIG = new OptimizationConfig(4, 1, 3, 1.0, 0.25, 42L);

    @Test
    void twoArgumentSolveMatchesExplicitProblemOperatorsForSameSeed() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig config = new OptimizationConfig(6, 3, 2, 0.8, 0.5, 2024L);

        RandomFixture defaulted = new RandomFixture();
        RandomFixture explicit = new RandomFixture();
        OptimizationResult<Candidate> defaultResult = ga.solve(defaulted, config);
        OptimizationResult<Candidate> explicitResult = ga.solve(explicit, config, explicit::crossover, explicit::mutate);

        assertThat(explicit.parentIds).isNotEmpty().isEqualTo(defaulted.parentIds);
        assertThat(explicitResult.getBestSolution().id).isEqualTo(defaultResult.getBestSolution().id);
        assertThat(explicitResult.getBestFitness()).isEqualTo(defaultResult.getBestFitness());
        assertThat(explicitResult.getGenerations()).isEqualTo(defaultResult.getGenerations());
        assertThat(explicitResult.getEvaluations()).isEqualTo(defaultResult.getEvaluations());
    }

    @Test
    void explicitOperatorsOverrideLegacyProblemVariationInBothDirections() {
        GeneticAlgorithm ga = new GeneticAlgorithm();

        assertOverride(ObjectiveDirection.MINIMIZE, List.of(1, 1, 1, 2, 2, 1), -10.0);
        assertOverride(ObjectiveDirection.MAXIMIZE, List.of(3, 4, 4, 2, 4, 4), 10.0);
    }

    private static void assertOverride(ObjectiveDirection direction, List<Integer> expectedParents,
                                       double expectedScore) {
        ScriptedFixture problem = new ScriptedFixture(direction);
        List<String> events = new ArrayList<>();
        List<Integer> parents = new ArrayList<>();
        List<Double> rates = new ArrayList<>();
        int[] mutantIds = {100};
        CrossoverOperator<Candidate> crossover = (first, second, random) -> {
            events.add("C");
            parents.add(first.id);
            parents.add(second.id);
            return first;
        };
        MutationOperator<Candidate> mutation = (solution, rate, random) -> {
            events.add("M");
            rates.add(rate);
            return new Candidate(mutantIds[0]++, direction == ObjectiveDirection.MAXIMIZE ? 10.0 : -10.0);
        };

        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(problem, TOURNAMENT_CONFIG,
                crossover, mutation);

        assertThat(parents).isEqualTo(expectedParents);
        assertThat(events).containsExactly("C", "M", "C", "M", "C", "M");
        assertThat(rates).containsExactly(0.25, 0.25, 0.25);
        assertThat(result.getBestFitness()).isEqualTo(expectedScore);
        assertThat(result.getBestSolution().id).isEqualTo(100);
        assertThat(result.getGenerations()).isEqualTo(1);
        assertThat(result.getEvaluations()).isEqualTo(7);
    }

    @Test
    void zeroCrossoverRateStillDrawsTournamentsAndGateAndCallsMutationWithZeroRate() {
        assertZeroRate(ObjectiveDirection.MINIMIZE, List.of(1.0, 1.0, 2.0), 1.0);
        assertZeroRate(ObjectiveDirection.MAXIMIZE, List.of(3.0, 4.0, 4.0), 4.0);
    }

    private static void assertZeroRate(ObjectiveDirection direction, List<Double> expectedMutationInputs,
                                       double expectedFinal) {
        ScriptedFixture problem = new ScriptedFixture(direction);
        List<Double> inputs = new ArrayList<>();
        List<Double> rates = new ArrayList<>();
        CrossoverOperator<Candidate> crossover = (first, second, random) -> {
            throw new AssertionError("Crossover must not run at rate 0.");
        };
        MutationOperator<Candidate> mutation = (solution, rate, random) -> {
            inputs.add(solution.score);
            rates.add(rate);
            return solution;
        };

        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(problem,
                new OptimizationConfig(4, 1, 3, 0.0, 0.0, 42L), crossover, mutation);

        assertThat(inputs).isEqualTo(expectedMutationInputs);
        assertThat(rates).containsExactly(0.0, 0.0, 0.0);
        assertThat(result.getBestFitness()).isEqualTo(expectedFinal);
        assertThat(result.getGenerations()).isEqualTo(1);
        assertThat(result.getEvaluations()).isEqualTo(7);
    }

    @Test
    void oneOwnedRandomInstanceIsSuppliedToInitializationAndBothOperators() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig config = new OptimizationConfig(6, 3, 2, 0.8, 0.5, 2024L);

        RandomFixture firstProblem = new RandomFixture();
        Set<Random> firstSeen = identitySet();
        OptimizationResult<Candidate> first = ga.solve(firstProblem, config,
                recordingCrossover(firstProblem, firstSeen), recordingMutation(firstProblem, firstSeen));

        RandomFixture secondProblem = new RandomFixture();
        Set<Random> secondSeen = identitySet();
        OptimizationResult<Candidate> second = ga.solve(secondProblem, config,
                recordingCrossover(secondProblem, secondSeen), recordingMutation(secondProblem, secondSeen));

        assertThat(firstSeen).hasSize(1);
        assertThat(secondSeen).hasSize(1);
        assertThat(firstProblem.initializationRandoms).hasSize(1);
        assertThat(secondProblem.initializationRandoms).hasSize(1);
        assertThat(firstSeen.iterator().next())
                .isSameAs(firstProblem.initializationRandoms.iterator().next());
        assertThat(secondSeen.iterator().next())
                .isSameAs(secondProblem.initializationRandoms.iterator().next());
        assertThat(firstProblem.parentIds).isNotEmpty();
        assertThat(firstSeen.iterator().next()).isNotSameAs(secondSeen.iterator().next());
        assertThat(secondProblem.parentIds).isEqualTo(firstProblem.parentIds);
        assertThat(second.getBestSolution().id).isEqualTo(first.getBestSolution().id);
        assertThat(second.getBestFitness()).isEqualTo(first.getBestFitness());
        assertThat(second.getEvaluations()).isEqualTo(first.getEvaluations());
    }

    private static CrossoverOperator<Candidate> recordingCrossover(RandomFixture problem, Set<Random> seen) {
        return (first, second, random) -> {
            seen.add(random);
            return problem.crossover(first, second, random);
        };
    }

    private static MutationOperator<Candidate> recordingMutation(RandomFixture problem, Set<Random> seen) {
        return (solution, rate, random) -> {
            seen.add(random);
            return problem.mutate(solution, rate, random);
        };
    }

    @Test
    void nullOperatorsAreRejectedBeforeAnyProblemCallEvenAtZeroRate() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig zeroRate = new OptimizationConfig(4, 1, 3, 0.0, 0.0, 42L);
        CrossoverOperator<Candidate> crossover = (first, second, random) -> first;
        MutationOperator<Candidate> mutation = (solution, rate, random) -> solution;

        ScriptedFixture noCrossover = new ScriptedFixture(ObjectiveDirection.MINIMIZE);
        assertThatThrownBy(() -> ga.solve(noCrossover, zeroRate, null, mutation))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Crossover operator");
        assertThat(noCrossover.randomSolutionCalls).isZero();
        assertThat(noCrossover.evaluateCalls).isZero();

        ScriptedFixture noMutation = new ScriptedFixture(ObjectiveDirection.MINIMIZE);
        assertThatThrownBy(() -> ga.solve(noMutation, zeroRate, crossover, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("Mutation operator");
        assertThat(noMutation.randomSolutionCalls).isZero();
        assertThat(noMutation.evaluateCalls).isZero();
    }

    @Test
    void nullCrossoverResultFailsBeforeMutationAtFullRate() {
        int[] mutationCalls = {0};
        CrossoverOperator<Candidate> crossover = (first, second, random) -> null;
        MutationOperator<Candidate> mutation = (solution, rate, random) -> {
            mutationCalls[0]++;
            return solution;
        };
        ScriptedFixture problem = new ScriptedFixture(ObjectiveDirection.MINIMIZE);

        assertThatThrownBy(() -> new GeneticAlgorithm().solve(problem, TOURNAMENT_CONFIG, crossover, mutation))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("null crossover result");
        assertThat(mutationCalls[0]).isZero();
    }

    @Test
    void nullMutationResultFailsBeforeChildEvaluation() {
        CrossoverOperator<Candidate> crossover = (first, second, random) -> first;
        MutationOperator<Candidate> mutation = (solution, rate, random) -> null;
        ScriptedFixture problem = new ScriptedFixture(ObjectiveDirection.MINIMIZE);

        assertThatThrownBy(() -> new GeneticAlgorithm().solve(problem, TOURNAMENT_CONFIG, crossover, mutation))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("null mutant");
        assertThat(problem.evaluateCalls).isEqualTo(4);
    }

    @Test
    void nonfiniteScoreFromSuppliedMutationIsRejectedAfterCallbackRuns() {
        int[] mutationCalls = {0};
        CrossoverOperator<Candidate> crossover = (first, second, random) -> first;
        MutationOperator<Candidate> mutation = (solution, rate, random) -> {
            mutationCalls[0]++;
            return new Candidate(99, Double.NaN);
        };
        ScriptedFixture problem = new ScriptedFixture(ObjectiveDirection.MINIMIZE);

        assertThatThrownBy(() -> new GeneticAlgorithm().solve(problem, TOURNAMENT_CONFIG, crossover, mutation))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non-finite fitness");
        assertThat(mutationCalls[0]).isEqualTo(1);
    }

    @Test
    void identityNoOpOperatorsRetainTheFirstIncumbentOnTies() {
        Candidate[] initial = {new Candidate(1, 2.0), new Candidate(2, 2.0),
                new Candidate(3, 2.0), new Candidate(4, 2.0)};
        ScriptedFixture problem = new ScriptedFixture(ObjectiveDirection.MINIMIZE, initial);
        int[] mutationCalls = {0};
        CrossoverOperator<Candidate> crossover = (first, second, random) -> first;
        MutationOperator<Candidate> mutation = (solution, rate, random) -> {
            mutationCalls[0]++;
            return solution;
        };

        OptimizationResult<Candidate> result = new GeneticAlgorithm().solve(problem, TOURNAMENT_CONFIG,
                crossover, mutation);

        assertThat(result.getBestSolution()).isSameAs(initial[0]);
        assertThat(result.getBestFitness()).isEqualTo(2.0);
        assertThat(mutationCalls[0]).isEqualTo(3);
        assertThat(result.getEvaluations()).isEqualTo(7);
        assertThat(initial[0].score).isEqualTo(2.0);
    }

    private static Set<Random> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    /** Immutable test solution: an identity plus its objective score. */
    private static final class Candidate {
        final int id;
        final double score;

        Candidate(int id, double score) {
            this.id = id;
            this.score = score;
        }
    }

    /** Problem whose legacy variation throws, so tests prove explicit operators replaced it. */
    private static final class ScriptedFixture implements OptimizationProblem<Candidate> {
        private final ObjectiveDirection direction;
        private final Deque<Candidate> initial = new ArrayDeque<>();
        int randomSolutionCalls;
        int evaluateCalls;

        ScriptedFixture(ObjectiveDirection direction) {
            this(direction, new Candidate(1, 1.0), new Candidate(2, 2.0),
                    new Candidate(3, 3.0), new Candidate(4, 4.0));
        }

        ScriptedFixture(ObjectiveDirection direction, Candidate... candidates) {
            this.direction = direction;
            Collections.addAll(initial, candidates);
        }

        @Override
        public String name() {
            return "scripted-operators";
        }

        @Override
        public ObjectiveDirection objectiveDirection() {
            return direction;
        }

        @Override
        public Candidate randomSolution(Random random) {
            randomSolutionCalls++;
            return initial.removeFirst();
        }

        @Override
        public double evaluate(Candidate solution) {
            evaluateCalls++;
            return solution.score;
        }

        @Override
        public Candidate crossover(Candidate first, Candidate second, Random random) {
            throw new AssertionError("Legacy crossover must not run on the explicit path.");
        }

        @Override
        public Candidate mutate(Candidate solution, double mutationRate, Random random) {
            throw new AssertionError("Legacy mutate must not run on the explicit path.");
        }
    }

    /** Problem whose legacy operators consume the seeded RNG; used for default-path comparison. */
    private static final class RandomFixture implements OptimizationProblem<Candidate> {
        final List<Integer> parentIds = new ArrayList<>();
        final Set<Random> initializationRandoms = identitySet();
        private int nextId;

        @Override
        public String name() {
            return "random-operators";
        }

        @Override
        public Candidate randomSolution(Random random) {
            initializationRandoms.add(random);
            return new Candidate(++nextId, random.nextInt(1000));
        }

        @Override
        public double evaluate(Candidate solution) {
            return solution.score;
        }

        @Override
        public Candidate crossover(Candidate first, Candidate second, Random random) {
            parentIds.add(first.id);
            parentIds.add(second.id);
            return random.nextBoolean() ? first : second;
        }

        @Override
        public Candidate mutate(Candidate solution, double mutationRate, Random random) {
            return new Candidate(++nextId, random.nextInt(1000));
        }
    }
}
