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
/**
 * Pins legacy graph-coloring and bin-packing seeded execution to captured P8-F oracles. Uses literal solutions, raw score bits, full ordered observer traces and direct evaluator counts, including generation-zero and budget termination. This is a regression characterization, not a new effectiveness study.
 */
class IntegerAssignmentRunCharacterizationTest {

    /**
     * Three fixed seeds used in repeatability comparisons.
     */
    private static final int[] SEEDS = {42, 2026, 987654321};

    /**
     * Creates a 12-vertex complete four-partite graph with parts of size three.
     * @return fresh graph problem
     */
    private static GraphColoringProblem graph() {
        return new GraphColoringProblem(12, completeMultipartiteK3333());
    }

    /**
     * Creates a ten-item packing instance with capacity 15.
     * @return fresh bin-packing problem
     */
    private static BinPackingProblem bins() {
        return new BinPackingProblem(new int[] {7, 5, 9, 3, 6, 4, 8, 2, 5, 6}, 15);
    }

    /**
     * Enumerates each unordered vertex pair once and includes it only when the vertices belong to different three-vertex parts.
     * @return edge list for K(3,3,3,3)
     */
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

    /**
     * Wrapper counting direct objective evaluations without changing the underlying list-based problem semantics.
     */
    private static final class CountingProblem implements OptimizationProblem<List<Integer>> {
        /**
         * Wrapped optimization problem.
         */
        private final OptimizationProblem<List<Integer>> delegate;
        /**
         * Number of direct calls to the evaluation wrapper.
         */
        long directEvaluations;

        /**
         * Stores the delegate.
         * @param delegate problem under test
         */
        CountingProblem(OptimizationProblem<List<Integer>> delegate) {
            this.delegate = delegate;
        }

        /**
         * Preserves problem label.
         * @return delegate name
         */
        @Override
        public String name() {
            return delegate.name();
        }

        /**
         * Delegates initialization using the supplied generator.
         * @param random random source
         * @return initial candidate
         */
        @Override
        public List<Integer> randomSolution(Random random) {
            return delegate.randomSolution(random);
        }

        /**
         * Increments direct call count and forwards scoring.
         * @param solution candidate
         * @return raw objective
         */
        @Override
        public double evaluate(List<Integer> solution) {
            directEvaluations++;
            return delegate.evaluate(solution);
        }

        /**
         * Delegates crossover unchanged.
         * @param a first parent
         * @param b second parent
         * @param random random source
         * @return child
         */
        @Override
        public List<Integer> crossover(List<Integer> a, List<Integer> b, Random random) {
            return delegate.crossover(a, b, random);
        }

        /**
         * Delegates mutation unchanged.
         * @param solution candidate
         * @param rate mutation probability
         * @param random random source
         * @return mutant
         */
        @Override
        public List<Integer> mutate(List<Integer> solution, double rate, Random random) {
            return delegate.mutate(solution, rate, random);
        }

        /**
         * Preserves objective direction.
         * @return delegate direction
         */
        @Override
        public ObjectiveDirection objectiveDirection() {
            return delegate.objectiveDirection();
        }

        /**
         * Forwards raw stopping decision.
         * @param fitness objective
         * @return delegate decision
         */
        @Override
        public boolean isSolved(double fitness) {
            return delegate.isSolved(fitness);
        }
    }

    /**
     * Captured run result plus independent direct-call count and serialized observation sequence.
     */
    private static final class Run {
        /**
         * Optimizer result.
         */
        final OptimizationResult<List<Integer>> result;
        /**
         * Direct evaluation count recorded by wrapper.
         */
        final long directEvaluations;
        /**
         * Ordered generation/evaluation and raw fitness-statistic bit strings.
         */
        final List<String> stats;

        /**
         * Stores the captured result, count and trace references.
         * @param result optimizer result
         * @param directEvaluations direct callback count
         * @param stats ordered trace
         */
        Run(OptimizationResult<List<Integer>> result, long directEvaluations, List<String> stats) {
            this.result = result;
            this.directEvaluations = directEvaluations;
            this.stats = stats;
        }
    }

    /**
     * Converts a double to raw IEEE-754 bits in hexadecimal, preserving signed zero.
     * @param value raw numeric value
     * @return hexadecimal representation
     */
    private static String bits(double value) {
        return Long.toHexString(Double.doubleToRawLongBits(value));
    }

    /**
     * Creates a fresh counting wrapper, configuration and observer; population 30, tournament 3, crossover .8 and mutation .1. Captures each observation including generation zero as raw-bit fields.
     * @param base problem
     * @param seed random seed
     * @param maxGenerations generation cap
     * @param maxEvaluations objective-call budget (zero disables)
     * @return captured run
     */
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

    /**
     * Requires literal best assignment and score bits, generations, reported and direct evaluations and termination reason.
     * @param run actual execution
     * @param solution expected best assignment
     * @param fitnessBits expected raw score bits
     * @param generations expected generations
     * @param evaluations expected objective calls
     * @param reason expected termination reason
     */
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
    /**
     * Frozen ordered observation rows for graph coloring, seed 42, default mode (unlimited evaluations, at most 60 generations). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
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

    /**
     * Frozen ordered observation rows for graph coloring, seed 42, zero-generation mode (only the initial population). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] GRAPH_ZERO_GENERATION_42 = {
            "0,30,405e400000000000,4071400000000000,4065744444444444,404366cf54ea9d5f",
    };

    /**
     * Frozen ordered observation rows for graph coloring, seed 42, budget mode (100-call budget, two generations and 88 calls). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] GRAPH_BUDGET_42 = {
            "0,30,405e400000000000,4071400000000000,4065744444444444,404366cf54ea9d5f",
            "1,59,4057c00000000000,4074800000000000,4064e77777777777,40451da02a9e5a3c",
            "2,88,4057c00000000000,406f400000000000,40639dddddddddde,403b201ba3fc78e0",
    };

    /**
     * Frozen ordered observation rows for bin packing, seed 42, default mode (unlimited evaluations, at most 60 generations). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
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

    /**
     * Frozen ordered observation rows for bin packing, seed 42, zero-generation mode (only the initial population). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] BIN_ZERO_GENERATION_42 = {
            "0,30,4014000000000000,4061200000000000,4042777777777777,40451421f475f142",
    };

    /**
     * Frozen ordered observation rows for bin packing, seed 42, budget mode (100-call budget, two generations and 88 calls). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] BIN_BUDGET_42 = {
            "0,30,4014000000000000,4061200000000000,4042777777777777,40451421f475f142",
            "1,59,4014000000000000,4057400000000000,4032f77777777777,403840f024076da0",
            "2,88,4014000000000000,4057000000000000,4031ddddddddddde,403886856e78c857",
    };

    /**
     * Frozen ordered observation rows for graph coloring, seed 2026, default mode (unlimited evaluations, at most 60 generations). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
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

    /**
     * Frozen ordered observation rows for graph coloring, seed 2026, zero-generation mode (only the initial population). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] GRAPH_ZERO_GENERATION_2026 = {
            "0,30,405e400000000000,406f400000000000,4065fccccccccccd,4040251f16d4652d",
    };

    /**
     * Frozen ordered observation rows for graph coloring, seed 2026, budget mode (100-call budget, two generations and 88 calls). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] GRAPH_BUDGET_2026 = {
            "0,30,405e400000000000,406f400000000000,4065fccccccccccd,4040251f16d4652d",
            "1,59,405b000000000000,406a800000000000,4063e44444444444,403cc0ca8ed3074b",
            "2,88,405b000000000000,406f400000000000,4063d44444444444,403fc3c626025922",
    };

    /**
     * Frozen ordered observation rows for bin packing, seed 2026, default mode (unlimited evaluations, at most 60 generations). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] BIN_DEFAULT_2026 = {
            "0,30,4018000000000000,4055000000000000,40342aaaaaaaaaab,40372f9f9d80d9c7",
            "1,59,4014000000000000,405a800000000000,4035aaaaaaaaaaab,403ca9e9f492deb7",
            "2,88,4014000000000000,4054800000000000,4030c44444444444,4033b6f3f3fc2f3c",
            "3,117,4014000000000000,405cc00000000000,4035d55555555555,403b6c89fe5185cd",
            "4,146,4014000000000000,4054c00000000000,4036777777777777,40394fbd784bdc89",
            "5,175,4014000000000000,405fc00000000000,4037e66666666666,403f1cf338f6aa44",
            "6,204,4010000000000000,4054800000000000,4033c44444444444,403834fd054457df",
    };

    /**
     * Frozen ordered observation rows for bin packing, seed 2026, zero-generation mode (only the initial population). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] BIN_ZERO_GENERATION_2026 = {
            "0,30,4018000000000000,4055000000000000,40342aaaaaaaaaab,40372f9f9d80d9c7",
    };

    /**
     * Frozen ordered observation rows for bin packing, seed 2026, budget mode (100-call budget, two generations and 88 calls). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] BIN_BUDGET_2026 = {
            "0,30,4018000000000000,4055000000000000,40342aaaaaaaaaab,40372f9f9d80d9c7",
            "1,59,4014000000000000,405a800000000000,4035aaaaaaaaaaab,403ca9e9f492deb7",
            "2,88,4014000000000000,4054800000000000,4030c44444444444,4033b6f3f3fc2f3c",
    };

    /**
     * Frozen ordered observation rows for graph coloring, seed 987654321, default mode (unlimited evaluations, at most 60 generations). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] GRAPH_DEFAULT_987654321 = {
            "0,30,405b000000000000,4072e00000000000,4065c22222222222,4047d1efa66d8cae",
            "1,59,4054800000000000,406a800000000000,4063211111111111,404011af04bfe3b7",
            "2,88,4054800000000000,406c200000000000,40626ccccccccccd,4041a8cfdb2c383b",
            "3,117,404c000000000000,406a800000000000,405f377777777777,404286b413bc9e84",
            "4,146,4045800000000000,406c200000000000,405bddddddddddde,40433b4f4e0df2af",
            "5,175,4010000000000000,406a600000000000,4059955555555555,40474851c9cb4044",
    };

    /**
     * Frozen ordered observation rows for graph coloring, seed 987654321, zero-generation mode (only the initial population). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] GRAPH_ZERO_GENERATION_987654321 = {
            "0,30,405b000000000000,4072e00000000000,4065c22222222222,4047d1efa66d8cae",
    };

    /**
     * Frozen ordered observation rows for graph coloring, seed 987654321, budget mode (100-call budget, two generations and 88 calls). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] GRAPH_BUDGET_987654321 = {
            "0,30,405b000000000000,4072e00000000000,4065c22222222222,4047d1efa66d8cae",
            "1,59,4054800000000000,406a800000000000,4063211111111111,404011af04bfe3b7",
            "2,88,4054800000000000,406c200000000000,40626ccccccccccd,4041a8cfdb2c383b",
    };

    /**
     * Frozen ordered observation rows for bin packing, seed 987654321, default mode (unlimited evaluations, at most 60 generations). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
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

    /**
     * Frozen ordered observation rows for bin packing, seed 987654321, zero-generation mode (only the initial population). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] BIN_ZERO_GENERATION_987654321 = {
            "0,30,4018000000000000,405d000000000000,403e4ccccccccccd,404024af1ae0b5e9",
    };

    /**
     * Frozen ordered observation rows for bin packing, seed 987654321, budget mode (100-call budget, two generations and 88 calls). Each row holds generation, evaluations and raw hexadecimal bits of best, worst, mean and sample standard deviation.
     */
    private static final String[] BIN_BUDGET_987654321 = {
            "0,30,4018000000000000,405d000000000000,403e4ccccccccccd,404024af1ae0b5e9",
            "1,59,4014000000000000,4055000000000000,4039eeeeeeeeeeef,40375a0e6b6b1475",
            "2,88,4014000000000000,4060000000000000,403a088888888889,403e293a1aaa45e6",
    };

    /**
     * Expected terminal tuple for a frozen run.
     */
    private static final class Expected {
        /**
         * Expected best assignment.
         */
        final List<Integer> solution;
        /**
         * Expected hexadecimal objective bits.
         */
        final String fitnessBits;
        /**
         * Expected completed generations.
         */
        final int generations;
        /**
         * Expected direct and reported evaluation count.
         */
        final long evaluations;
        /**
         * Expected stopping reason.
         */
        final TerminationReason reason;

        /**
         * Stores the supplied literal oracle.
         * @param solution expected best assignment
         * @param fitnessBits raw score bits
         * @param generations completed generations
         * @param evaluations objective calls
         * @param reason stopping reason
         */
        Expected(List<Integer> solution, String fitnessBits, int generations, long evaluations,
                TerminationReason reason) {
            this.solution = solution;
            this.fitnessBits = fitnessBits;
            this.generations = generations;
            this.evaluations = evaluations;
            this.reason = reason;
        }
    }

    /**
     * Executes two fresh runs and requires each to match the terminal tuple and full ordered observer trace. Checks generation count plus one rows, 30 initial plus 29 calls per generation, and 12 unused calls for the 100-call cases. Then directly compares both results and traces.
     * @param factory fresh problem supplier
     * @param seed fixed seed
     * @param maxGenerations generation cap
     * @param maxEvaluations evaluation cap
     * @param expected frozen terminal tuple
     * @param expectedTrace frozen observations
     */
    private static void assertRepeatedTrace(Supplier<OptimizationProblem<List<Integer>>> factory, int seed,
            int maxGenerations, long maxEvaluations, Expected expected, String[] expectedTrace) {
        Run first = run(factory.get(), seed, maxGenerations, maxEvaluations);
        Run second = run(factory.get(), seed, maxGenerations, maxEvaluations);
        for (Run run : List.of(first, second)) {
            assertRun(run, expected.solution, expected.fitnessBits, expected.generations, expected.evaluations,
                    expected.reason);
            assertEquals(expectedTrace.length, run.result.getGenerations() + 1,
                    "one observer row per completed generation plus the initial population");
            assertEquals(List.of(expectedTrace), run.stats);
            assertEquals(30 + 29L * expected.generations, expected.evaluations,
                    "population 30 plus 29 evaluated offspring per completed generation");
            if (maxEvaluations > 0) {
                assertEquals(12L, maxEvaluations - run.result.getEvaluations(),
                        "budget remainder: 100 minus 88 evaluations");
            }
        }
        assertEquals(first.result.getBestSolution(), second.result.getBestSolution());
        assertEquals(bits(first.result.getBestFitness()), bits(second.result.getBestFitness()));
        assertEquals(first.result.getGenerations(), second.result.getGenerations());
        assertEquals(first.result.getEvaluations(), second.result.getEvaluations());
        assertEquals(first.directEvaluations, second.directEvaluations);
        assertEquals(first.result.getTerminationReason(), second.result.getTerminationReason());
        assertEquals(first.stats, second.stats);
    }

    /**
     * Seed 42 graph default run must reach the pinned four-color assignment with score four, 10 generations and 320 evaluations, reporting SOLVED.
     */
    @Test
    void graphDefaultRunSeed42IsPinnedWithOrderedStatistics() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 42, 60, 0,
                new Expected(List.of(1, 1, 1, 0, 0, 0, 3, 3, 3, 2, 2, 2), "4010000000000000", 10, 320,
                        TerminationReason.SOLVED), GRAPH_DEFAULT_42);
    }

    /**
     * Seed 42 graph budget run must return the pinned score-95 assignment after two generations and 88 evaluations, reporting EVALUATION_BUDGET.
     */
    @Test
    void graphBudgetRunSeed42IsPinnedWithOrderedStatistics() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 42, 60, 100,
                new Expected(List.of(1, 1, 1, 0, 3, 0, 3, 0, 3, 0, 2, 2), "4057c00000000000", 2, 88,
                        TerminationReason.EVALUATION_BUDGET), GRAPH_BUDGET_42);
    }

    /**
     * For seeds 42, 2026 and 987654321, pins initial-only best assignments, scores 121,121,108, 30 calls and GENERATION_LIMIT.
     */
    @Test
    void graphZeroGenerationRunsReturnInitialPopulationBest() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 42, 0, 0,
                new Expected(List.of(0, 1, 1, 0, 3, 0, 1, 3, 3, 0, 2, 2), "405e400000000000", 0, 30,
                        TerminationReason.GENERATION_LIMIT), GRAPH_ZERO_GENERATION_42);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 2026, 0, 0,
                new Expected(List.of(2, 3, 2, 3, 0, 0, 1, 3, 1, 2, 1, 0), "405e400000000000", 0, 30,
                        TerminationReason.GENERATION_LIMIT), GRAPH_ZERO_GENERATION_2026);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 987654321, 0, 0,
                new Expected(List.of(0, 0, 1, 3, 3, 3, 1, 1, 2, 1, 0, 2), "405b000000000000", 0, 30,
                        TerminationReason.GENERATION_LIMIT), GRAPH_ZERO_GENERATION_987654321);
    }

    /**
     * Pins the default graph runs for seeds 2026 and 987654321 to score four after 13 and five generations (407 and 175 calls). Budget variants stop after two generations and 88 calls at scores 108 and 82.
     */
    @Test
    void graphDefaultAndBudgetRunsForSeeds2026And987654321ArePinned() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 2026, 60, 0,
                new Expected(List.of(3, 3, 3, 2, 2, 2, 1, 1, 1, 0, 0, 0), "4010000000000000", 13, 407,
                        TerminationReason.SOLVED), GRAPH_DEFAULT_2026);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 2026, 60, 100,
                new Expected(List.of(3, 3, 3, 2, 3, 2, 0, 0, 1, 2, 2, 1), "405b000000000000", 2, 88,
                        TerminationReason.EVALUATION_BUDGET), GRAPH_BUDGET_2026);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 987654321, 60, 0,
                new Expected(List.of(0, 0, 0, 3, 3, 3, 2, 2, 2, 1, 1, 1), "4010000000000000", 5, 175,
                        TerminationReason.SOLVED), GRAPH_DEFAULT_987654321);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::graph, 987654321, 60, 100,
                new Expected(List.of(0, 0, 0, 0, 2, 3, 3, 2, 2, 1, 1, 1), "4054800000000000", 2, 88,
                        TerminationReason.EVALUATION_BUDGET), GRAPH_BUDGET_987654321);
    }

    /**
     * Pins default bin-packing runs for all three seeds to four bins, SOLVED, at 26,6,10 generations and 784,204,320 evaluations respectively.
     */
    @Test
    void binPackingDefaultRunsArePinned() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 42, 60, 0,
                new Expected(List.of(8, 8, 6, 8, 6, 3, 1, 3, 3, 1), "4010000000000000", 26, 784,
                        TerminationReason.SOLVED), BIN_DEFAULT_42);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 2026, 60, 0,
                new Expected(List.of(6, 5, 9, 5, 1, 9, 6, 5, 5, 1), "4010000000000000", 6, 204,
                        TerminationReason.SOLVED), BIN_DEFAULT_2026);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 987654321, 60, 0,
                new Expected(List.of(5, 3, 0, 5, 9, 3, 9, 3, 5, 0), "4010000000000000", 10, 320,
                        TerminationReason.SOLVED), BIN_DEFAULT_987654321);
    }

    /**
     * Pins generation-zero bin scores 5,6,6 with 30 calls and budget scores five with 88 calls; checks exact assignments and traces for all three seeds.
     */
    @Test
    void binPackingZeroGenerationAndBudgetRunsArePinned() {
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 42, 0, 0,
                new Expected(List.of(8, 3, 6, 8, 6, 9, 9, 3, 3, 4), "4014000000000000", 0, 30,
                        TerminationReason.GENERATION_LIMIT), BIN_ZERO_GENERATION_42);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 2026, 0, 0,
                new Expected(List.of(6, 2, 3, 8, 1, 7, 8, 6, 1, 7), "4018000000000000", 0, 30,
                        TerminationReason.GENERATION_LIMIT), BIN_ZERO_GENERATION_2026);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 987654321, 0, 0,
                new Expected(List.of(0, 7, 3, 7, 0, 6, 6, 2, 3, 5), "4018000000000000", 0, 30,
                        TerminationReason.GENERATION_LIMIT), BIN_ZERO_GENERATION_987654321);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 42, 60, 100,
                new Expected(List.of(8, 3, 6, 8, 6, 9, 9, 3, 3, 4), "4014000000000000", 2, 88,
                        TerminationReason.EVALUATION_BUDGET), BIN_BUDGET_42);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 2026, 60, 100,
                new Expected(List.of(4, 5, 9, 5, 1, 1, 6, 5, 6, 4), "4014000000000000", 2, 88,
                        TerminationReason.EVALUATION_BUDGET), BIN_BUDGET_2026);
        assertRepeatedTrace(IntegerAssignmentRunCharacterizationTest::bins, 987654321, 60, 100,
                new Expected(List.of(0, 5, 2, 2, 4, 6, 5, 6, 6, 4), "4014000000000000", 2, 88,
                        TerminationReason.EVALUATION_BUDGET), BIN_BUDGET_987654321);
    }

    /**
     * Repeats unlimited bin runs at all three seeds with fresh state; compares best assignments, raw bits, evaluation counts and full traces and independently checks direct call accounting.
     */
    @Test
    void repeatedRunsWithFreshStateAreIdentical() {
        for (int seed : SEEDS) {
            Run first = run(bins(), seed, 60, 0);
            Run second = run(bins(), seed, 60, 0);
            assertEquals(first.result.getBestSolution(), second.result.getBestSolution());
            assertEquals(bits(first.result.getBestFitness()), bits(second.result.getBestFitness()));
            assertEquals(first.result.getEvaluations(), second.result.getEvaluations());
            assertEquals(first.stats, second.stats);
            assertEquals(first.result.getEvaluations(), first.directEvaluations);
            assertEquals(second.result.getEvaluations(), second.directEvaluations);
        }
    }
}
