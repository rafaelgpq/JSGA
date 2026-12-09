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

/**
 * Verifies explicit operator injection, default overload equivalence, validation order, RNG ownership and incumbent identity under ties. Uses literal parent sequences and objective values rather than inferred stochastic performance.
 */
class GeneticAlgorithmOperatorContractTest {

    /**
     * Seed-42 single-generation fixture: population four, tournament three, full crossover and mutation rate .25.
     */
    private static final OptimizationConfig TOURNAMENT_CONFIG = new OptimizationConfig(4, 1, 3, 1.0, 0.25, 42L);

    /**
     * Runs default and explicit problem-method overloads at seed 2024 with equal configuration; compares nonempty parent traces and best ID, score, generations and evaluations.
     */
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

    /**
     * Pins explicit-operator parent traces for minimization (1,1,1,2,2,1) and maximization (3,4,4,2,4,4), with improved scores -10 and 10.
     */
    @Test
    void explicitOperatorsOverrideLegacyProblemVariationInBothDirections() {
        GeneticAlgorithm ga = new GeneticAlgorithm();

        assertOverride(ObjectiveDirection.MINIMIZE, List.of(1, 1, 1, 2, 2, 1), -10.0);
        assertOverride(ObjectiveDirection.MAXIMIZE, List.of(3, 4, 4, 2, 4, 4), 10.0);
    }

    /**
     * Installs supplied operators that record alternating C and M events, while the legacy callbacks would fail. Requires three .25 mutation rates, first tied improved mutant ID 100, one generation and seven calls.
     * @param direction objective direction
     * @param expectedParents frozen parent trace
     * @param expectedScore expected best raw score
     */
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

    /**
     * With both operator rates zero, pins selected first-parent scores 1,1,2 for minimization and 3,4,4 for maximization; mutation still receives each candidate.
     */
    @Test
    void zeroCrossoverRateStillDrawsTournamentsAndGateAndCallsMutationWithZeroRate() {
        assertZeroRate(ObjectiveDirection.MINIMIZE, List.of(1.0, 1.0, 2.0), 1.0);
        assertZeroRate(ObjectiveDirection.MAXIMIZE, List.of(3.0, 4.0, 4.0), 4.0);
    }

    /**
     * Prohibits crossover at zero rate and records mutation input scores and rates. Requires three zero-rate calls, expected final fitness, one generation and seven evaluations.
     * @param direction objective direction
     * @param expectedMutationInputs expected parent scores
     * @param expectedFinal expected best score
     */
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

    /**
     * Runs two fresh same-seed fixtures; requires exactly one RNG identity shared by initialization and both operators within each run, distinct across runs, and identical parent traces and result metrics.
     */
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

    /**
     * Wraps problem crossover to capture the RNG identity before delegation.
     * @param problem fixture
     * @param seen identity set
     * @return recording operator
     */
    private static CrossoverOperator<Candidate> recordingCrossover(RandomFixture problem, Set<Random> seen) {
        return (first, second, random) -> {
            seen.add(random);
            return problem.crossover(first, second, random);
        };
    }

    /**
     * Wraps mutation to capture RNG identity before forwarding rate and candidate.
     * @param problem fixture
     * @param seen identity set
     * @return recording operator
     */
    private static MutationOperator<Candidate> recordingMutation(RandomFixture problem, Set<Random> seen) {
        return (solution, rate, random) -> {
            seen.add(random);
            return problem.mutate(solution, rate, random);
        };
    }

    /**
     * Even with both rates zero, null crossover or mutation must raise NullPointerException with the corresponding diagnostic before any initialization or evaluation.
     */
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

    /**
     * A full-rate crossover returning null must raise the null crossover result diagnostic before the mutation callback is invoked.
     */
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

    /**
     * A null mutant must fail with the expected diagnostic after the four initial evaluations and before evaluating a child.
     */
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

    /**
     * A supplied mutation returning a NaN-scored candidate must run once and then fail with the non-finite fitness diagnostic.
     */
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

    /**
     * All initial candidates score two; identity operators must retain the first incumbent by reference, call mutation three times and report seven evaluations.
     */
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

    /**
     * Creates a set using reference identity rather than equals to compare random generators.
     * @return empty identity set
     */
    private static Set<Random> identitySet() {
        return Collections.newSetFromMap(new IdentityHashMap<>());
    }

    /**
     * Immutable fixture holding a stable candidate ID and raw objective.
     */
    private static final class Candidate {
        /**
         * Candidate identity for parent and result assertions.
         */
        final int id;
        /**
         * Prescribed raw objective value.
         */
        final double score;

        /**
         * Stores the supplied candidate attributes.
         * @param id candidate identity
         * @param score raw objective
         */
        Candidate(int id, double score) {
            this.id = id;
            this.score = score;
        }
    }

    /**
     * Scripted problem that throws on accidental legacy variation calls, exposing use of explicit operators.
     */
    private static final class ScriptedFixture implements OptimizationProblem<Candidate> {
        /**
         * Configured objective direction.
         */
        private final ObjectiveDirection direction;
        /**
         * FIFO of initial candidates.
         */
        private final Deque<Candidate> initial = new ArrayDeque<>();
        /**
         * Initialization callback count.
         */
        int randomSolutionCalls;
        /**
         * Objective callback count.
         */
        int evaluateCalls;

        /**
         * Creates the default four candidates with IDs and scores one through four.
         * @param direction objective direction
         */
        ScriptedFixture(ObjectiveDirection direction) {
            this(direction, new Candidate(1, 1.0), new Candidate(2, 2.0),
                    new Candidate(3, 3.0), new Candidate(4, 4.0));
        }

        /**
         * Stores direction and inserts candidate references in supplied order.
         * @param direction objective direction
         * @param candidates initial sequence
         */
        ScriptedFixture(ObjectiveDirection direction, Candidate... candidates) {
            this.direction = direction;
            Collections.addAll(initial, candidates);
        }

        /**
         * Returns the fixture label.
         * @return name
         */
        @Override
        public String name() {
            return "scripted-operators";
        }

        /**
         * Returns the configured direction.
         * @return objective direction
         */
        @Override
        public ObjectiveDirection objectiveDirection() {
            return direction;
        }

        /**
         * Counts initialization and removes the next scripted candidate without drawing randomness.
         * @param random unused stream
         * @return next candidate
         */
        @Override
        public Candidate randomSolution(Random random) {
            randomSolutionCalls++;
            return initial.removeFirst();
        }

        /**
         * Counts and returns the prescribed raw score.
         * @param solution candidate
         * @return raw score
         */
        @Override
        public double evaluate(Candidate solution) {
            evaluateCalls++;
            return solution.score;
        }

        /**
         * Fails immediately if the explicit path uses legacy crossover.
         * @param first first parent
         * @param second second parent
         * @param random stream
         * @return never returns
         */
        @Override
        public Candidate crossover(Candidate first, Candidate second, Random random) {
            throw new AssertionError("Legacy crossover must not run on the explicit path.");
        }

        /**
         * Fails immediately if the explicit path uses legacy mutation.
         * @param solution candidate
         * @param mutationRate rate
         * @param random stream
         * @return never returns
         */
        @Override
        public Candidate mutate(Candidate solution, double mutationRate, Random random) {
            throw new AssertionError("Legacy mutate must not run on the explicit path.");
        }
    }

    /**
     * Random-backed fixture for same-seed equivalence tests; records parent IDs and initialization stream identities.
     */
    private static final class RandomFixture implements OptimizationProblem<Candidate> {
        /**
         * Ordered parent identity trace.
         */
        final List<Integer> parentIds = new ArrayList<>();
        /**
         * Identity set of initialization streams.
         */
        final Set<Random> initializationRandoms = identitySet();
        /**
         * Monotonic candidate identifier counter.
         */
        private int nextId;

        /**
         * Returns the fixture label.
         * @return name
         */
        @Override
        public String name() {
            return "random-operators";
        }

        /**
         * Records the stream and allocates a new ID with a score drawn from [0,1000).
         * @param random supplied stream
         * @return initialized candidate
         */
        @Override
        public Candidate randomSolution(Random random) {
            initializationRandoms.add(random);
            return new Candidate(++nextId, random.nextInt(1000));
        }

        /**
         * Returns prescribed score without a draw.
         * @param solution candidate
         * @return raw score
         */
        @Override
        public double evaluate(Candidate solution) {
            return solution.score;
        }

        /**
         * Records both parent IDs, then draws a Boolean to choose one parent.
         * @param first first parent
         * @param second second parent
         * @param random supplied stream
         * @return chosen parent
         */
        @Override
        public Candidate crossover(Candidate first, Candidate second, Random random) {
            parentIds.add(first.id);
            parentIds.add(second.id);
            return random.nextBoolean() ? first : second;
        }

        /**
         * Allocates a new ID and draws a bounded integer score irrespective of the supplied mutation rate.
         * @param solution unused input
         * @param mutationRate unused rate
         * @param random supplied stream
         * @return new candidate
         */
        @Override
        public Candidate mutate(Candidate solution, double mutationRate, Random random) {
            return new Candidate(++nextId, random.nextInt(1000));
        }
    }
}
