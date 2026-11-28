package com.rafaelgpq.jsga.optimization.problems;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import com.rafaelgpq.jsga.optimization.TerminationReason;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

/*
 * Seeded end-to-end characterization of GeneticAlgorithm over the two List<Integer> assignment
 * consumers. Expected values were captured from the frozen production implementation (P8-F
 * capture runs) and are pinned as literals; they are never derived from the code under test.
 * Fitness and statistics are compared as raw IEEE-754 bit patterns.
 */
class IntegerAssignmentRunCharacterizationTest {

    private static final int[] SEEDS = {42, 2026, 987654321};

    private static final GraphColoringProblem GRAPH = new GraphColoringProblem(12, completeMultipartiteK3333());
    private static final BinPackingProblem BINS =
            new BinPackingProblem(new int[] {7, 5, 9, 3, 6, 4, 8, 2, 5, 6}, 15);

    private static List<GraphColoringProblem.Edge> completeMultipartiteK3333() {
        List<GraphColoringProblem.Edge> edges = new ArrayList<>();
        for (int a = 0; a < 12; a++) {
            for (int b = a + 1; b < 12; b++) {
                if (a / 3 != b / 3) {
                    edges.add(new GraphColoringProblem.Edge(a, b));
                }
            }
        }
        return edges;
    }

    /** Counts direct evaluate calls and otherwise delegates unchanged. */
    private static final class CountingProblem implements OptimizationProblem<List<Integer>> {
        private final OptimizationProblem<List<Integer>> delegate;
        long directEvaluations;

        CountingProblem(OptimizationProblem<List<Integer>> delegate) {
            this.delegate = delegate;
        }

        @Override
        public String name() {
            return delegate.name();
        }

        @Override
        public List<Integer> randomSolution(Random random) {
            return delegate.randomSolution(random);
        }

        @Override
        public double evaluate(List<Integer> solution) {
            directEvaluations++;
            return delegate.evaluate(solution);
        }

        @Override
        public List<Integer> crossover(List<Integer> a, List<Integer> b, Random random) {
            return delegate.crossover(a, b, random);
        }

        @Override
        public List<Integer> mutate(List<Integer> solution, double rate, Random random) {
            return delegate.mutate(solution, rate, random);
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

    private static final class Run {
        final OptimizationResult<List<Integer>> result;
        final long directEvaluations;
        final List<String> stats;

        Run(OptimizationResult<List<Integer>> result, long directEvaluations, List<String> stats) {
            this.result = result;
            this.directEvaluations = directEvaluations;
            this.stats = stats;
        }
    }

    private static String bits(double value) {
        return Long.toHexString(Double.doubleToRawLongBits(value));
    }

    private static Run run(OptimizationProblem<List<Integer>> base, int seed, int maxGenerations, long maxEvaluations) {
        CountingProblem problem = new CountingProblem(base);
        OptimizationConfig config = new OptimizationConfig(30, maxGenerations, 3, 0.8, 0.1, seed, maxEvaluations);
        List<String> stats = new ArrayList<>();
        OptimizationResult<List<Integer>> result = new GeneticAlgorithm().solve(problem, config,
                problem::crossover, problem::mutate, new TournamentParentSelection(3),
                (ObjectiveStatistics s) -> stats.add(s.getCompletedGenerations() + "," + s.getEvaluations() + ","
                        + bits(s.getBestFitness()) + "," + bits(s.getWorstFitness()) + ","
                        + bits(s.getMeanFitness()) + "," + bits(s.getSampleStandardDeviation())));
        return new Run(result, problem.directEvaluations, stats);
    }

    private static void assertRun(Run run, List<Integer> solution, String fitnessBits, int generations,
            long evaluations, TerminationReason reason) {
        assertEquals(solution, run.result.getBestSolution());
        assertEquals(fitnessBits, bits(run.result.getBestFitness()));
        assertEquals(generations, run.result.getGenerations());
        assertEquals(evaluations, run.result.getEvaluations());
        assertEquals(evaluations, run.directEvaluations, "direct evaluate calls must match result accounting");
        assertEquals(reason, run.result.getTerminationReason());
    }

    // Fitness bit patterns: 4.0=4010000000000000, 5.0=4014000000000000, 6.0=4018000000000000,
    // 82.0=4054800000000000, 95.0=4057c00000000000, 108.0=405b000000000000, 121.0=405e400000000000.

    @Test
    void graphDefaultRunSeed42IsPinnedWithOrderedStatistics() {
        Run run = run(GRAPH, 42, 60, 0);
        assertRun(run, List.of(1, 1, 1, 0, 0, 0, 3, 3, 3, 2, 2, 2), "4010000000000000", 10, 320,
                TerminationReason.SOLVED);
        assertEquals(List.of(
                "0,30,405e400000000000,4071400000000000,4065744444444444,404366cf54ea9d5f",
                "1,59,4057c00000000000,4074800000000000,4064e77777777777,40451da02a9e5a3c",
                "2,88,4057c00000000000,406f400000000000,40639dddddddddde,403b201ba3fc78e0",
                "3,117,4057c00000000000,406a800000000000,4062c11111111111,403f0b17da3c87bc",
                "4,146,4057c00000000000,4067400000000000,4061200000000000,403a1b1b4aa5dae1",
                "5,175,4054800000000000,4068e00000000000,40612eeeeeeeeeef,403fa5c63ef1ce43",
                "6,204,4051400000000000,406a800000000000,4060877777777777,4042f52620b80fcd",
                "7,233,4045800000000000,406dc00000000000,405ae44444444444,40465a6d5f7f053d",
                "8,262,4045800000000000,4062600000000000,4058b9999999999a,4039cf0c2db909e1",
                "9,291,4045800000000000,4060c00000000000,4056c66666666666,403d65d6a7b568c5",
                "10,320,4010000000000000,4064000000000000,4058666666666666,404104bfac9d7993"), run.stats);
    }

    @Test
    void graphBudgetRunSeed42IsPinnedWithOrderedStatistics() {
        Run run = run(GRAPH, 42, 60, 100);
        assertRun(run, List.of(1, 1, 1, 0, 3, 0, 3, 0, 3, 0, 2, 2), "4057c00000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
        assertEquals(List.of(
                "0,30,405e400000000000,4071400000000000,4065744444444444,404366cf54ea9d5f",
                "1,59,4057c00000000000,4074800000000000,4064e77777777777,40451da02a9e5a3c",
                "2,88,4057c00000000000,406f400000000000,40639dddddddddde,403b201ba3fc78e0"), run.stats);
    }

    @Test
    void graphZeroGenerationRunsReturnInitialPopulationBest() {
        assertRun(run(GRAPH, 42, 0, 0), List.of(0, 1, 1, 0, 3, 0, 1, 3, 3, 0, 2, 2), "405e400000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRun(run(GRAPH, 2026, 0, 0), List.of(2, 3, 2, 3, 0, 0, 1, 3, 1, 2, 1, 0), "405e400000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRun(run(GRAPH, 987654321, 0, 0), List.of(0, 0, 1, 3, 3, 3, 1, 1, 2, 1, 0, 2), "405b000000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
    }

    @Test
    void graphDefaultAndBudgetRunsForSeeds2026And987654321ArePinned() {
        assertRun(run(GRAPH, 2026, 60, 0), List.of(3, 3, 3, 2, 2, 2, 1, 1, 1, 0, 0, 0), "4010000000000000", 13, 407,
                TerminationReason.SOLVED);
        assertRun(run(GRAPH, 2026, 60, 100), List.of(3, 3, 3, 2, 3, 2, 0, 0, 1, 2, 2, 1), "405b000000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
        assertRun(run(GRAPH, 987654321, 60, 0), List.of(0, 0, 0, 3, 3, 3, 2, 2, 2, 1, 1, 1), "4010000000000000", 5, 175,
                TerminationReason.SOLVED);
        assertRun(run(GRAPH, 987654321, 60, 100), List.of(0, 0, 0, 0, 2, 3, 3, 2, 2, 1, 1, 1), "4054800000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
    }

    @Test
    void binPackingDefaultRunsArePinned() {
        assertRun(run(BINS, 42, 60, 0), List.of(8, 8, 6, 8, 6, 3, 1, 3, 3, 1), "4010000000000000", 26, 784,
                TerminationReason.SOLVED);
        assertRun(run(BINS, 2026, 60, 0), List.of(6, 5, 9, 5, 1, 9, 6, 5, 5, 1), "4010000000000000", 6, 204,
                TerminationReason.SOLVED);
        assertRun(run(BINS, 987654321, 60, 0), List.of(5, 3, 0, 5, 9, 3, 9, 3, 5, 0), "4010000000000000", 10, 320,
                TerminationReason.SOLVED);
    }

    @Test
    void binPackingZeroGenerationAndBudgetRunsArePinned() {
        assertRun(run(BINS, 42, 0, 0), List.of(8, 3, 6, 8, 6, 9, 9, 3, 3, 4), "4014000000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRun(run(BINS, 2026, 0, 0), List.of(6, 2, 3, 8, 1, 7, 8, 6, 1, 7), "4018000000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRun(run(BINS, 987654321, 0, 0), List.of(0, 7, 3, 7, 0, 6, 6, 2, 3, 5), "4018000000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRun(run(BINS, 42, 60, 100), List.of(8, 3, 6, 8, 6, 9, 9, 3, 3, 4), "4014000000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
        assertRun(run(BINS, 2026, 60, 100), List.of(4, 5, 9, 5, 1, 1, 6, 5, 6, 4), "4014000000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
        assertRun(run(BINS, 987654321, 60, 100), List.of(0, 5, 2, 2, 4, 6, 5, 6, 6, 4), "4014000000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
    }

    @Test
    void repeatedRunsWithFreshStateAreIdentical() {
        for (int seed : SEEDS) {
            Run first = run(BINS, seed, 60, 0);
            Run second = run(BINS, seed, 60, 0);
            assertEquals(first.result.getBestSolution(), second.result.getBestSolution());
            assertEquals(bits(first.result.getBestFitness()), bits(second.result.getBestFitness()));
            assertEquals(first.result.getEvaluations(), second.result.getEvaluations());
            assertEquals(first.stats, second.stats);
        }
    }
}
