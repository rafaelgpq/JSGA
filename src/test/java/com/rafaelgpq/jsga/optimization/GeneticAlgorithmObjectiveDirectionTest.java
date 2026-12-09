package com.rafaelgpq.jsga.optimization;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import java.util.function.DoublePredicate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests objective-direction propagation through initialization, tournament selection, best-ever tracking and termination. Uses explicit candidate scores and deterministic seeds rather than inferring correctness from final optimization quality.
 */
class GeneticAlgorithmObjectiveDirectionTest {

    /**
     * Seed-42 fixture: population four, one generation, tournament size three, crossover probability one and mutation rate zero.
     */
    private static final OptimizationConfig TOURNAMENT_CONFIG = new OptimizationConfig(4, 1, 3, 1.0, 0.0, 42L);

    /**
     * With scores 3, -2, 7 and 1 and zero generations, requires the default and explicit minimization to return -2, maximization to return 7, and each run to consume four evaluations.
     */
    @Test
    void initialBestHonorsDefaultExplicitMinimizeAndMaximize() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig config = new OptimizationConfig(4, 0, 1, 0.0, 0.0, 1L);

        Scripted defaulted = Scripted.withoutOverride(initial(3, -2, 7, 1));
        OptimizationResult<Candidate> defaultResult = ga.solve(defaulted, config);
        assertBest(defaultResult, -2.0, 0, 4);

        OptimizationResult<Candidate> minimize = ga.solve(
                Scripted.withDirection(ObjectiveDirection.MINIMIZE, initial(3, -2, 7, 1)), config);
        assertBest(minimize, -2.0, 0, 4);

        OptimizationResult<Candidate> maximize = ga.solve(
                Scripted.withDirection(ObjectiveDirection.MAXIMIZE, initial(3, -2, 7, 1)), config);
        assertBest(maximize, 7.0, 0, 4);
    }

    /**
     * Requires the default and explicit minimization parent trace 1, 1, 1, 2, 2, 1, and maximization trace 3, 4, 4, 2, 4, 4; checks best score 1 or 4 respectively, one generation and seven evaluations.
     */
    @Test
    void tournamentSelectionUsesTheResolvedDirectionForSeededParents() {
        GeneticAlgorithm ga = new GeneticAlgorithm();

        Scripted defaulted = Scripted.withoutOverride(initial(1, 2, 3, 4));
        OptimizationResult<Candidate> defaultResult = ga.solve(defaulted, TOURNAMENT_CONFIG);
        assertThat(defaulted.parentIds).containsExactly(1, 1, 1, 2, 2, 1);
        assertBest(defaultResult, 1.0, 1, 7);

        Scripted minimize = Scripted.withDirection(ObjectiveDirection.MINIMIZE, initial(1, 2, 3, 4));
        OptimizationResult<Candidate> minimizeResult = ga.solve(minimize, TOURNAMENT_CONFIG);
        assertThat(minimize.parentIds).containsExactly(1, 1, 1, 2, 2, 1);
        assertBest(minimizeResult, 1.0, 1, 7);

        Scripted maximize = Scripted.withDirection(ObjectiveDirection.MAXIMIZE, initial(1, 2, 3, 4));
        OptimizationResult<Candidate> maximizeResult = ga.solve(maximize, TOURNAMENT_CONFIG);
        assertThat(maximize.parentIds).containsExactly(3, 4, 4, 2, 4, 4);
        assertBest(maximizeResult, 4.0, 1, 7);
    }

    /**
     * Scripts three improved offspring followed by three score-zero offspring; after two generations and ten evaluations requires the first improved candidate (ID 100) and raw score -10 for minimization or 10 for maximization.
     */
    @Test
    void generationBestAndBestEverUpdatesRetainImprovedSolution() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig config = new OptimizationConfig(4, 2, 1, 1.0, 0.0, 7L);

        Scripted minimize = Scripted.withDirection(ObjectiveDirection.MINIMIZE, initial(1, 2, 3, 4));
        minimize.mutants.addAll(List.of(
                new Candidate(100, -10.0), new Candidate(101, -10.0), new Candidate(102, -10.0),
                new Candidate(103, 0.0), new Candidate(104, 0.0), new Candidate(105, 0.0)));
        OptimizationResult<Candidate> minResult = ga.solve(minimize, config);
        assertThat(minResult.getBestSolution().id).isEqualTo(100);
        assertBest(minResult, -10.0, 2, 10);

        Scripted maximize = Scripted.withDirection(ObjectiveDirection.MAXIMIZE, initial(1, 2, 3, 4));
        maximize.mutants.addAll(List.of(
                new Candidate(100, 10.0), new Candidate(101, 10.0), new Candidate(102, 10.0),
                new Candidate(103, 0.0), new Candidate(104, 0.0), new Candidate(105, 0.0)));
        OptimizationResult<Candidate> maxResult = ga.solve(maximize, config);
        assertThat(maxResult.getBestSolution().id).isEqualTo(100);
        assertBest(maxResult, 10.0, 2, 10);
    }

    /**
     * For both objective directions and ties at negative zero, positive zero and five, requires the initial candidate ID one to remain best and preserves the exact raw score bits.
     */
    @Test
    void equalScoresNeverReplaceTheFirstIncumbent() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig config = new OptimizationConfig(3, 1, 1, 1.0, 0.0, 3L);
        double[] tieValues = {-0.0, 0.0, 5.0};
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            for (double tie : tieValues) {
                Scripted problem = Scripted.withDirection(direction, List.of(
                        new Candidate(1, tie), new Candidate(2, tie), new Candidate(3, tie)));
                problem.mutants.addAll(List.of(
                        new Candidate(4, tie), new Candidate(5, tie), new Candidate(6, tie)));
                OptimizationResult<Candidate> result = ga.solve(problem, config);
                assertThat(result.getBestSolution().id).isEqualTo(1);
                assertThat(Double.doubleToRawLongBits(result.getBestFitness()))
                        .isEqualTo(Double.doubleToRawLongBits(tie));
            }
        }
    }

    /**
     * With a positive-zero initial incumbent and later negative-zero scores, requires the first candidate and the positive-zero bit pattern to remain unchanged under minimization.
     */
    @Test
    void negativeSignedZeroDoesNotReplaceFirstPositiveZeroIncumbent() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig config = new OptimizationConfig(2, 1, 1, 1.0, 0.0, 9L);
        Scripted problem = Scripted.withDirection(ObjectiveDirection.MINIMIZE, List.of(
                new Candidate(1, 0.0), new Candidate(2, -0.0)));
        problem.mutants.addAll(List.of(new Candidate(3, -0.0), new Candidate(4, -0.0)));

        OptimizationResult<Candidate> result = ga.solve(problem, config);

        assertThat(result.getBestSolution().id).isEqualTo(1);
        assertThat(Double.doubleToRawLongBits(result.getBestFitness()))
                .isEqualTo(Double.doubleToRawLongBits(0.0));
    }

    /**
     * Sets a natural maximization threshold of ten and scripts a score-ten offspring; requires ID ten, raw score ten, one generation and seven evaluations rather than negating the objective.
     */
    @Test
    void maximizationStopsOnNaturalPositiveTargetWithRawScore() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig config = new OptimizationConfig(4, 5, 1, 1.0, 0.0, 11L);
        Scripted problem = Scripted.withDirection(ObjectiveDirection.MAXIMIZE, initial(1, 2, 3, 4));
        problem.solvedWhen = score -> score >= 10.0;
        problem.mutants.addAll(List.of(new Candidate(10, 10.0), new Candidate(11, 0.0), new Candidate(12, 0.0)));

        OptimizationResult<Candidate> result = ga.solve(problem, config);

        assertBest(result, 10.0, 1, 7);
        assertThat(result.getBestSolution().id).isEqualTo(10);
    }

    /**
     * Requires a null objective direction to raise NullPointerException with a direction diagnostic before initialization or evaluation callbacks.
     */
    @Test
    void nullDirectionIsRejectedBeforeAnyCandidateIsGenerated() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        Scripted problem = Scripted.withDirection(null, initial(1, 2, 3, 4));

        assertThatThrownBy(() -> ga.solve(problem, TOURNAMENT_CONFIG))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("direction");
        assertThat(problem.randomSolutionCalls).isZero();
        assertThat(problem.evaluateCalls).isZero();
    }

    /**
     * For each direction, runs two fresh random-backed fixtures with identical configuration and seed 2024; compares parent traces, best ID and score, generations and evaluations. This checks repeatability, not distributional quality.
     */
    @Test
    void sameSeedProducesIdenticalParentTracesAndResults() {
        GeneticAlgorithm ga = new GeneticAlgorithm();
        OptimizationConfig config = new OptimizationConfig(6, 3, 2, 0.8, 0.5, 2024L);
        for (ObjectiveDirection direction : ObjectiveDirection.values()) {
            RandomScripted first = new RandomScripted(direction);
            RandomScripted second = new RandomScripted(direction);

            OptimizationResult<Candidate> firstResult = ga.solve(first, config);
            OptimizationResult<Candidate> secondResult = ga.solve(second, config);

            assertThat(second.parentIds).isEqualTo(first.parentIds);
            assertThat(secondResult.getBestSolution().id).isEqualTo(firstResult.getBestSolution().id);
            assertThat(secondResult.getBestFitness()).isEqualTo(firstResult.getBestFitness());
            assertThat(secondResult.getGenerations()).isEqualTo(firstResult.getGenerations());
            assertThat(secondResult.getEvaluations()).isEqualTo(firstResult.getEvaluations());
        }
    }

    /**
     * Checks the three result metrics against literal expected values.
     * @param result optimizer result
     * @param score expected raw best fitness
     * @param generations expected completed generations
     * @param evaluations expected objective calls
     */
    private static void assertBest(OptimizationResult<Candidate> result, double score,
                                   int generations, long evaluations) {
        assertThat(result.getBestFitness()).isEqualTo(score);
        assertThat(result.getGenerations()).isEqualTo(generations);
        assertThat(result.getEvaluations()).isEqualTo(evaluations);
    }

    /**
     * Builds candidates in input-score order with one-based identifiers.
     * @param scores scripted raw scores
     * @return mutable list of immutable candidate fixtures
     */
    private static List<Candidate> initial(double... scores) {
        List<Candidate> candidates = new ArrayList<>();
        for (int i = 0; i < scores.length; i++) {
            candidates.add(new Candidate(i + 1, scores[i]));
        }
        return candidates;
    }

    /**
     * Immutable test candidate carrying a stable identity and a prescribed objective value.
     */
    private static final class Candidate {
        /**
         * Candidate identity used in parent and best-solution assertions.
         */
        final int id;
        /**
         * Raw objective value, including signed zero when scripted.
         */
        final double score;

        /**
         * Stores the two supplied fixture attributes without transformation.
         * @param id candidate identifier
         * @param score raw objective value
         */
        Candidate(int id, double score) {
            this.id = id;
            this.score = score;
        }
    }

    /**
     * Script-backed optimization problem with independent initialization and mutation queues, a parent trace, counters and configurable stopping predicate. Crossover returns its first parent.
     */
    private static class Scripted implements OptimizationProblem<Candidate> {
        /**
         * Whether the fixture should explicitly supply an objective direction instead of using the interface default.
         */
        private final boolean overridesDirection;
        /**
         * Explicit direction, including null for the rejection test.
         */
        private final ObjectiveDirection direction;
        /**
         * FIFO of candidates returned during initialization.
         */
        private final Deque<Candidate> initial = new ArrayDeque<>();
        /**
         * FIFO of replacement candidates returned during mutation; empty queue means identity mutation.
         */
        final Deque<Candidate> mutants = new ArrayDeque<>();
        /**
         * Ordered identities of both parents passed to each crossover call.
         */
        final List<Integer> parentIds = new ArrayList<>();
        /**
         * Number of initialization callback invocations.
         */
        int randomSolutionCalls;
        /**
         * Number of objective evaluation callback invocations.
         */
        int evaluateCalls;
        /**
         * Raw-score stopping predicate; initially always false.
         */
        DoublePredicate solvedWhen = score -> false;

        /**
         * Stores direction configuration and copies the initialization references into a FIFO.
         * @param overridesDirection whether to use explicit direction
         * @param direction explicit direction or null
         * @param initial initial candidate sequence
         */
        private Scripted(boolean overridesDirection, ObjectiveDirection direction, List<Candidate> initial) {
            this.overridesDirection = overridesDirection;
            this.direction = direction;
            this.initial.addAll(initial);
        }

        /**
         * Creates a fixture that delegates objective direction to the interface default.
         * @param initial initial candidates
         * @return default-direction fixture
         */
        static Scripted withoutOverride(List<Candidate> initial) {
            return new Scripted(false, null, initial);
        }

        /**
         * Creates a fixture that returns the supplied direction even if null.
         * @param direction explicit direction
         * @param initial initial candidates
         * @return explicit-direction fixture
         */
        static Scripted withDirection(ObjectiveDirection direction, List<Candidate> initial) {
            return new Scripted(true, direction, initial);
        }

        /**
         * Returns the fixed scripted fixture label.
         * @return fixture name
         */
        @Override
        public String name() {
            return "scripted";
        }

        /**
         * Returns the explicit direction when configured, otherwise invokes the interface default.
         * @return configured or default direction
         */
        @Override
        public ObjectiveDirection objectiveDirection() {
            return overridesDirection ? direction : OptimizationProblem.super.objectiveDirection();
        }

        /**
         * Increments the initialization count and removes the first scripted candidate; does not consume RNG draws.
         * @param random unused random source
         * @return next initial candidate
         */
        @Override
        public Candidate randomSolution(Random random) {
            randomSolutionCalls++;
            return initial.removeFirst();
        }

        /**
         * Increments the evaluation count and returns the stored objective without transformation.
         * @param solution candidate
         * @return raw score
         */
        @Override
        public double evaluate(Candidate solution) {
            evaluateCalls++;
            return solution.score;
        }

        /**
         * Records both parent identities in order and returns the first parent unchanged; no RNG draw.
         * @param first first parent
         * @param second second parent
         * @param random unused random source
         * @return first parent
         */
        @Override
        public Candidate crossover(Candidate first, Candidate second, Random random) {
            parentIds.add(first.id);
            parentIds.add(second.id);
            return first;
        }

        /**
         * Returns the next scripted mutant if available, otherwise the incoming candidate; ignores rate and RNG.
         * @param solution incoming candidate
         * @param mutationRate unused rate
         * @param random unused random source
         * @return scripted or unchanged candidate
         */
        @Override
        public Candidate mutate(Candidate solution, double mutationRate, Random random) {
            return mutants.isEmpty() ? solution : mutants.removeFirst();
        }

        /**
         * Applies the configured stopping predicate to the raw objective.
         * @param fitness raw score
         * @return predicate result
         */
        @Override
        public boolean isSolved(double fitness) {
            return solvedWhen.test(fitness);
        }
    }

    /**
     * Random-backed fixture for same-seed comparison; all random draws use the supplied generator and crossover records parent identities.
     */
    private static final class RandomScripted implements OptimizationProblem<Candidate> {
        /**
         * Direction returned to the optimizer.
         */
        private final ObjectiveDirection direction;
        /**
         * Ordered parent identifiers for all crossover invocations.
         */
        final List<Integer> parentIds = new ArrayList<>();

        /**
         * Stores the objective direction.
         * @param direction direction for this run
         */
        RandomScripted(ObjectiveDirection direction) {
            this.direction = direction;
        }

        /**
         * Returns the fixed random-scripted fixture label.
         * @return fixture name
         */
        @Override
        public String name() {
            return "random-scripted";
        }

        /**
         * Supplies the configured direction.
         * @return objective direction
         */
        @Override
        public ObjectiveDirection objectiveDirection() {
            return direction;
        }

        /**
         * Draws an integer with bound 1000 and uses it as both identity and score.
         * @param random caller-provided random source
         * @return new candidate
         */
        @Override
        public Candidate randomSolution(Random random) {
            int value = random.nextInt(1000);
            return new Candidate(value, value);
        }

        /**
         * Returns the stored score without changing the candidate.
         * @param solution candidate
         * @return raw score
         */
        @Override
        public double evaluate(Candidate solution) {
            return solution.score;
        }

        /**
         * Records both identities and chooses one parent with a Boolean draw.
         * @param first first parent
         * @param second second parent
         * @param random caller-provided random source
         * @return selected parent
         */
        @Override
        public Candidate crossover(Candidate first, Candidate second, Random random) {
            parentIds.add(first.id);
            parentIds.add(second.id);
            return random.nextBoolean() ? first : second;
        }

        /**
         * Draws a new integer with bound 1000 regardless of rate and uses it as identity and score.
         * @param solution unused incoming candidate
         * @param mutationRate unused rate
         * @param random caller-provided random source
         * @return new candidate
         */
        @Override
        public Candidate mutate(Candidate solution, double mutationRate, Random random) {
            int value = random.nextInt(1000);
            return new Candidate(value, value);
        }
    }
}
