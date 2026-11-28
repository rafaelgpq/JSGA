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
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/*
 * Seeded end-to-end characterization of GeneticAlgorithm over the two List<Integer> assignment
 * consumers. Expected values were captured from the frozen production implementation (P8-F
 * capture runs) and are pinned as literals; they are never derived from the code under test.
 * Fitness and statistics are compared as raw IEEE-754 bit patterns.
 */
class IntegerAssignmentRunCharacterizationTest {

    private static final int[] SEEDS = {42, 2026, 987654321};

    /** Fresh instances per execution: no problem state is shared between runs. */
    private static GraphColoringProblem graph() {
        return new GraphColoringProblem(12, completeMultipartiteK3333());
    }

    private static BinPackingProblem bins() {
        return new BinPackingProblem(new int[] {7, 5, 9, 3, 6, 4, 8, 2, 5, 6}, 15);
    }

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
        // Each call builds its own configuration, observer list and seeded Random inside GeneticAlgorithm.solve.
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

    // Ordered observer traces. Each row: completedGen,evaluations,best,worst,mean,sampleStd as raw IEEE-754 bits.
    // Recovered from the sealed P8-F capture log and verified by a fresh external capture (P8-F-R1).
    // Row count is always generations + 1.
    private static final String[] GRAPH_DEFAULT_42 = {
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
            "10,320,4010000000000000,4064000000000000,4058666666666666,404104bfac9d7993",
    };

    private static final String[] GRAPH_ZERO_GENERATION_42 = {
            "0,30,405e400000000000,4071400000000000,4065744444444444,404366cf54ea9d5f",
    };

    private static final String[] GRAPH_BUDGET_42 = {
            "0,30,405e400000000000,4071400000000000,4065744444444444,404366cf54ea9d5f",
            "1,59,4057c00000000000,4074800000000000,4064e77777777777,40451da02a9e5a3c",
            "2,88,4057c00000000000,406f400000000000,40639dddddddddde,403b201ba3fc78e0",
    };

    private static final String[] BIN_DEFAULT_42 = {
            "0,30,4014000000000000,4061200000000000,4042777777777777,40451421f475f142",
            "1,59,4014000000000000,4057400000000000,4032f77777777777,403840f024076da0",
            "2,88,4014000000000000,4057000000000000,4031ddddddddddde,403886856e78c857",
            "3,117,4014000000000000,405f400000000000,403ab33333333333,4040f368b208cb97",
            "4,146,4014000000000000,405a000000000000,403a5dddddddddde,403c98b18aa13572",
            "5,175,4014000000000000,4051c00000000000,402e777777777777,40319a2ef6bacc17",
            "6,204,4014000000000000,4054800000000000,4034000000000000,4035af2b4ed584f2",
            "7,233,4014000000000000,4057800000000000,4030ddddddddddde,40362b76443bd6b9",
            "8,262,4014000000000000,4062800000000000,402cbbbbbbbbbbbc,403b158a1ee032d7",
            "9,291,4014000000000000,4057400000000000,4033000000000000,40380b6448f11794",
            "10,320,4014000000000000,4054c00000000000,4031f77777777777,4036ad470f0f17c9",
            "11,349,4014000000000000,4063c00000000000,4037cccccccccccd,4043cccf152af8d5",
            "12,378,4014000000000000,4051800000000000,403219999999999a,4034c7bc059bb7f7",
            "13,407,4014000000000000,4063e00000000000,4040088888888889,40459ec0a220d3e4",
            "14,436,4014000000000000,4061200000000000,4031444444444444,403a7b1aacaeb31c",
            "15,465,4014000000000000,405f800000000000,40306eeeeeeeeeef,403a93fa1d1186ad",
            "16,494,4014000000000000,4057400000000000,4031000000000000,403792e4af18ee23",
            "17,523,4014000000000000,4049000000000000,4028000000000000,40276203c8ba12ae",
            "18,552,4014000000000000,4051c00000000000,4030bbbbbbbbbbbc,4032241df09e59ef",
            "19,581,4014000000000000,404e800000000000,402faaaaaaaaaaab,40313f31eb3df778",
            "20,610,4014000000000000,4051c00000000000,402eddddddddddde,40334d108417d352",
            "21,639,4014000000000000,4054400000000000,403499999999999a,40370fc0e157b3ad",
            "22,668,4014000000000000,4051800000000000,402ecccccccccccd,4033f850717720da",
            "23,697,4014000000000000,405cc00000000000,4031e66666666666,40397a045a32d4b8",
            "24,726,4014000000000000,4057400000000000,4029111111111111,403426940ded8df1",
            "25,755,4014000000000000,404e000000000000,402a99999999999a,4030b9aaf4457075",
            "26,784,4010000000000000,4057800000000000,40332aaaaaaaaaab,403b160f9e0864a7",
    };

    private static final String[] BIN_ZERO_GENERATION_42 = {
            "0,30,4014000000000000,4061200000000000,4042777777777777,40451421f475f142",
    };

    private static final String[] BIN_BUDGET_42 = {
            "0,30,4014000000000000,4061200000000000,4042777777777777,40451421f475f142",
            "1,59,4014000000000000,4057400000000000,4032f77777777777,403840f024076da0",
            "2,88,4014000000000000,4057000000000000,4031ddddddddddde,403886856e78c857",
    };

    private static final String[] GRAPH_DEFAULT_2026 = {
            "0,30,405e400000000000,406f400000000000,4065fccccccccccd,4040251f16d4652d",
            "1,59,405b000000000000,406a800000000000,4063e44444444444,403cc0ca8ed3074b",
            "2,88,405b000000000000,406f400000000000,4063d44444444444,403fc3c626025922",
            "3,117,405b000000000000,406da00000000000,4062cccccccccccd,403ae91bc39a2e20",
            "4,146,4054800000000000,406a800000000000,4062a55555555555,403ebdd360e5ceb4",
            "5,175,4054800000000000,406a800000000000,406339999999999a,40416b6260d8cee4",
            "6,204,4054800000000000,406a800000000000,4062255555555555,404196b729d58cfc",
            "7,233,4054800000000000,406dc00000000000,405fa88888888889,403edae3bb402929",
            "8,262,4054800000000000,4064000000000000,405e400000000000,4036a54c63aa5ecf",
            "9,291,4054800000000000,4067400000000000,405e933333333333,403e0683d2f76339",
            "10,320,4051400000000000,4068e00000000000,405deccccccccccd,403c0475aea9e0da",
            "11,349,4045800000000000,4065a00000000000,405bddddddddddde,403f767f1f4aed48",
            "12,378,4045800000000000,406f600000000000,405a911111111111,40442d9534d5d196",
            "13,407,4010000000000000,406dc00000000000,4058f11111111111,4048967edab7d305",
    };

    private static final String[] GRAPH_ZERO_GENERATION_2026 = {
            "0,30,405e400000000000,406f400000000000,4065fccccccccccd,4040251f16d4652d",
    };

    private static final String[] GRAPH_BUDGET_2026 = {
            "0,30,405e400000000000,406f400000000000,4065fccccccccccd,4040251f16d4652d",
            "1,59,405b000000000000,406a800000000000,4063e44444444444,403cc0ca8ed3074b",
            "2,88,405b000000000000,406f400000000000,4063d44444444444,403fc3c626025922",
    };

    private static final String[] BIN_DEFAULT_2026 = {
            "0,30,4018000000000000,4055000000000000,40342aaaaaaaaaab,40372f9f9d80d9c7",
            "1,59,4014000000000000,405a800000000000,4035aaaaaaaaaaab,403ca9e9f492deb7",
            "2,88,4014000000000000,4054800000000000,4030c44444444444,4033b6f3f3fc2f3c",
            "3,117,4014000000000000,405cc00000000000,4035d55555555555,403b6c89fe5185cd",
            "4,146,4014000000000000,4054c00000000000,4036777777777777,40394fbd784bdc89",
            "5,175,4014000000000000,405fc00000000000,4037e66666666666,403f1cf338f6aa44",
            "6,204,4010000000000000,4054800000000000,4033c44444444444,403834fd054457df",
    };

    private static final String[] BIN_ZERO_GENERATION_2026 = {
            "0,30,4018000000000000,4055000000000000,40342aaaaaaaaaab,40372f9f9d80d9c7",
    };

    private static final String[] BIN_BUDGET_2026 = {
            "0,30,4018000000000000,4055000000000000,40342aaaaaaaaaab,40372f9f9d80d9c7",
            "1,59,4014000000000000,405a800000000000,4035aaaaaaaaaaab,403ca9e9f492deb7",
            "2,88,4014000000000000,4054800000000000,4030c44444444444,4033b6f3f3fc2f3c",
    };

    private static final String[] GRAPH_DEFAULT_987654321 = {
            "0,30,405b000000000000,4072e00000000000,4065c22222222222,4047d1efa66d8cae",
            "1,59,4054800000000000,406a800000000000,4063211111111111,404011af04bfe3b7",
            "2,88,4054800000000000,406c200000000000,40626ccccccccccd,4041a8cfdb2c383b",
            "3,117,404c000000000000,406a800000000000,405f377777777777,404286b413bc9e84",
            "4,146,4045800000000000,406c200000000000,405bddddddddddde,40433b4f4e0df2af",
            "5,175,4010000000000000,406a600000000000,4059955555555555,40474851c9cb4044",
    };

    private static final String[] GRAPH_ZERO_GENERATION_987654321 = {
            "0,30,405b000000000000,4072e00000000000,4065c22222222222,4047d1efa66d8cae",
    };

    private static final String[] GRAPH_BUDGET_987654321 = {
            "0,30,405b000000000000,4072e00000000000,4065c22222222222,4047d1efa66d8cae",
            "1,59,4054800000000000,406a800000000000,4063211111111111,404011af04bfe3b7",
            "2,88,4054800000000000,406c200000000000,40626ccccccccccd,4041a8cfdb2c383b",
    };

    private static final String[] BIN_DEFAULT_987654321 = {
            "0,30,4018000000000000,405d000000000000,403e4ccccccccccd,404024af1ae0b5e9",
            "1,59,4014000000000000,4055000000000000,4039eeeeeeeeeeef,40375a0e6b6b1475",
            "2,88,4014000000000000,4060000000000000,403a088888888889,403e293a1aaa45e6",
            "3,117,4014000000000000,4063e00000000000,403a800000000000,4043c37a0d101ed1",
            "4,146,4014000000000000,4052000000000000,40363bbbbbbbbbbc,4035b3ec62b35123",
            "5,175,4014000000000000,4054400000000000,4036ddddddddddde,4038aac52220265b",
            "6,204,4014000000000000,405cc00000000000,4039eeeeeeeeeeef,403e6d8b418493a9",
            "7,233,4014000000000000,4052400000000000,4034aaaaaaaaaaab,4038ff96894fec38",
            "8,262,4014000000000000,405d000000000000,403f99999999999a,4040ea7997303015",
            "9,291,4014000000000000,4051c00000000000,4034800000000000,4035bb44617cda37",
            "10,320,4010000000000000,4054400000000000,4029eeeeeeeeeeef,40333c7ae9af0640",
    };

    private static final String[] BIN_ZERO_GENERATION_987654321 = {
            "0,30,4018000000000000,405d000000000000,403e4ccccccccccd,404024af1ae0b5e9",
    };

    private static final String[] BIN_BUDGET_987654321 = {
            "0,30,4018000000000000,405d000000000000,403e4ccccccccccd,404024af1ae0b5e9",
            "1,59,4014000000000000,4055000000000000,4039eeeeeeeeeeef,40375a0e6b6b1475",
            "2,88,4014000000000000,4060000000000000,403a088888888889,403e293a1aaa45e6",
    };

    /**
     * Runs one scenario twice, each with fresh problem, runner, configuration, observer and random state,
     * and checks both repetitions against the full pinned ordered observer trace and against each other.
     */
    private static void assertRepeatedTrace(Supplier<OptimizationProblem<List<Integer>>> factory, int seed,
            int maxGenerations, long maxEvaluations, String[] expectedTrace) {
        Run first = run(factory.get(), seed, maxGenerations, maxEvaluations);
        Run second = run(factory.get(), seed, maxGenerations, maxEvaluations);
        assertEquals(expectedTrace.length, first.result.getGenerations() + 1,
                "one observer row per completed generation plus the initial population");
        assertEquals(List.of(expectedTrace), first.stats);
        assertEquals(List.of(expectedTrace), second.stats);
        assertEquals(first.result.getBestSolution(), second.result.getBestSolution());
        assertEquals(bits(first.result.getBestFitness()), bits(second.result.getBestFitness()));
        assertEquals(first.result.getGenerations(), second.result.getGenerations());
        assertEquals(first.result.getEvaluations(), second.result.getEvaluations());
        assertEquals(first.directEvaluations, second.directEvaluations);
        assertEquals(first.result.getTerminationReason(), second.result.getTerminationReason());
    }

    @Test
    void graphDefaultRunSeed42IsPinnedWithOrderedStatistics() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 42, 60, 0, GRAPH_DEFAULT_42);
        Run run = run(graph(), 42, 60, 0);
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
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 42, 60, 100, GRAPH_BUDGET_42);
        Run run = run(graph(), 42, 60, 100);
        assertRun(run, List.of(1, 1, 1, 0, 3, 0, 3, 0, 3, 0, 2, 2), "4057c00000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
        assertEquals(List.of(
                "0,30,405e400000000000,4071400000000000,4065744444444444,404366cf54ea9d5f",
                "1,59,4057c00000000000,4074800000000000,4064e77777777777,40451da02a9e5a3c",
                "2,88,4057c00000000000,406f400000000000,40639dddddddddde,403b201ba3fc78e0"), run.stats);
    }

    @Test
    void graphZeroGenerationRunsReturnInitialPopulationBest() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 42, 0, 0, GRAPH_ZERO_GENERATION_42);
        assertRun(run(graph(), 42, 0, 0), List.of(0, 1, 1, 0, 3, 0, 1, 3, 3, 0, 2, 2), "405e400000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 2026, 0, 0, GRAPH_ZERO_GENERATION_2026);
        assertRun(run(graph(), 2026, 0, 0), List.of(2, 3, 2, 3, 0, 0, 1, 3, 1, 2, 1, 0), "405e400000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 987654321, 0, 0,
                GRAPH_ZERO_GENERATION_987654321);
        assertRun(run(graph(), 987654321, 0, 0), List.of(0, 0, 1, 3, 3, 3, 1, 1, 2, 1, 0, 2), "405b000000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
    }

    @Test
    void graphDefaultAndBudgetRunsForSeeds2026And987654321ArePinned() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 2026, 60, 0, GRAPH_DEFAULT_2026);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 2026, 60, 100, GRAPH_BUDGET_2026);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 987654321, 60, 0,
                GRAPH_DEFAULT_987654321);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 987654321, 60, 100,
                GRAPH_BUDGET_987654321);
        assertRun(run(graph(), 2026, 60, 0), List.of(3, 3, 3, 2, 2, 2, 1, 1, 1, 0, 0, 0), "4010000000000000", 13, 407,
                TerminationReason.SOLVED);
        assertRun(run(graph(), 2026, 60, 100), List.of(3, 3, 3, 2, 3, 2, 0, 0, 1, 2, 2, 1), "405b000000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
        assertRun(run(graph(), 987654321, 60, 0), List.of(0, 0, 0, 3, 3, 3, 2, 2, 2, 1, 1, 1), "4010000000000000", 5, 175,
                TerminationReason.SOLVED);
        assertRun(run(graph(), 987654321, 60, 100), List.of(0, 0, 0, 0, 2, 3, 3, 2, 2, 1, 1, 1), "4054800000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
    }

    @Test
    void binPackingDefaultRunsArePinned() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 42, 60, 0, BIN_DEFAULT_42);
        assertRun(run(bins(), 42, 60, 0), List.of(8, 8, 6, 8, 6, 3, 1, 3, 3, 1), "4010000000000000", 26, 784,
                TerminationReason.SOLVED);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 2026, 60, 0, BIN_DEFAULT_2026);
        assertRun(run(bins(), 2026, 60, 0), List.of(6, 5, 9, 5, 1, 9, 6, 5, 5, 1), "4010000000000000", 6, 204,
                TerminationReason.SOLVED);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 987654321, 60, 0, BIN_DEFAULT_987654321);
        assertRun(run(bins(), 987654321, 60, 0), List.of(5, 3, 0, 5, 9, 3, 9, 3, 5, 0), "4010000000000000", 10, 320,
                TerminationReason.SOLVED);
    }

    @Test
    void binPackingZeroGenerationAndBudgetRunsArePinned() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 42, 0, 0, BIN_ZERO_GENERATION_42);
        assertRun(run(bins(), 42, 0, 0), List.of(8, 3, 6, 8, 6, 9, 9, 3, 3, 4), "4014000000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 2026, 0, 0, BIN_ZERO_GENERATION_2026);
        assertRun(run(bins(), 2026, 0, 0), List.of(6, 2, 3, 8, 1, 7, 8, 6, 1, 7), "4018000000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 987654321, 0, 0,
                BIN_ZERO_GENERATION_987654321);
        assertRun(run(bins(), 987654321, 0, 0), List.of(0, 7, 3, 7, 0, 6, 6, 2, 3, 5), "4018000000000000", 0, 30,
                TerminationReason.GENERATION_LIMIT);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 42, 60, 100, BIN_BUDGET_42);
        assertRun(run(bins(), 42, 60, 100), List.of(8, 3, 6, 8, 6, 9, 9, 3, 3, 4), "4014000000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 2026, 60, 100, BIN_BUDGET_2026);
        assertRun(run(bins(), 2026, 60, 100), List.of(4, 5, 9, 5, 1, 1, 6, 5, 6, 4), "4014000000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 987654321, 60, 100, BIN_BUDGET_987654321);
        assertRun(run(bins(), 987654321, 60, 100), List.of(0, 5, 2, 2, 4, 6, 5, 6, 6, 4), "4014000000000000", 2, 88,
                TerminationReason.EVALUATION_BUDGET);
    }

    @Test
    void repeatedRunsWithFreshStateAreIdentical() {
        for (int seed : SEEDS) {
            Run first = run(bins(), seed, 60, 0);
            Run second = run(bins(), seed, 60, 0);
            assertEquals(first.result.getBestSolution(), second.result.getBestSolution());
            assertEquals(bits(first.result.getBestFitness()), bits(second.result.getBestFitness()));
            assertEquals(first.result.getEvaluations(), second.result.getEvaluations());
            assertEquals(first.stats, second.stats);
        }
    }
}
