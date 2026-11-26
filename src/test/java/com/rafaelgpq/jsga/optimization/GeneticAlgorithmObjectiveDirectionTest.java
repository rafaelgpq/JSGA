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

class GeneticAlgorithmObjectiveDirectionTest {

    private static final OptimizationConfig TOURNAMENT_CONFIG = new OptimizationConfig(4, 1, 3, 1.0, 0.0, 42L);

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

    private static void assertBest(OptimizationResult<Candidate> result, double score,
                                   int generations, long evaluations) {
        assertThat(result.getBestFitness()).isEqualTo(score);
        assertThat(result.getGenerations()).isEqualTo(generations);
        assertThat(result.getEvaluations()).isEqualTo(evaluations);
    }

    private static List<Candidate> initial(double... scores) {
        List<Candidate> candidates = new ArrayList<>();
        for (int i = 0; i < scores.length; i++) {
            candidates.add(new Candidate(i + 1, scores[i]));
        }
        return candidates;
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

    /** Fixture that returns prescribed candidates and records selected crossover parents. */
    private static class Scripted implements OptimizationProblem<Candidate> {
        private final boolean overridesDirection;
        private final ObjectiveDirection direction;
        private final Deque<Candidate> initial = new ArrayDeque<>();
        final Deque<Candidate> mutants = new ArrayDeque<>();
        final List<Integer> parentIds = new ArrayList<>();
        int randomSolutionCalls;
        int evaluateCalls;
        DoublePredicate solvedWhen = score -> false;

        private Scripted(boolean overridesDirection, ObjectiveDirection direction, List<Candidate> initial) {
            this.overridesDirection = overridesDirection;
            this.direction = direction;
            this.initial.addAll(initial);
        }

        static Scripted withoutOverride(List<Candidate> initial) {
            return new Scripted(false, null, initial);
        }

        static Scripted withDirection(ObjectiveDirection direction, List<Candidate> initial) {
            return new Scripted(true, direction, initial);
        }

        @Override
        public String name() {
            return "scripted";
        }

        @Override
        public ObjectiveDirection objectiveDirection() {
            return overridesDirection ? direction : OptimizationProblem.super.objectiveDirection();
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
            parentIds.add(first.id);
            parentIds.add(second.id);
            return first;
        }

        @Override
        public Candidate mutate(Candidate solution, double mutationRate, Random random) {
            return mutants.isEmpty() ? solution : mutants.removeFirst();
        }

        @Override
        public boolean isSolved(double fitness) {
            return solvedWhen.test(fitness);
        }
    }

    /** Fixture whose operators consume the seeded RNG, for repeatability checks. */
    private static final class RandomScripted implements OptimizationProblem<Candidate> {
        private final ObjectiveDirection direction;
        final List<Integer> parentIds = new ArrayList<>();

        RandomScripted(ObjectiveDirection direction) {
            this.direction = direction;
        }

        @Override
        public String name() {
            return "random-scripted";
        }

        @Override
        public ObjectiveDirection objectiveDirection() {
            return direction;
        }

        @Override
        public Candidate randomSolution(Random random) {
            int value = random.nextInt(1000);
            return new Candidate(value, value);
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
            int value = random.nextInt(1000);
            return new Candidate(value, value);
        }
    }
}
