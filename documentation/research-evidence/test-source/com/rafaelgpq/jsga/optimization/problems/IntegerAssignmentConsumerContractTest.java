package com.rafaelgpq.jsga.optimization.problems;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import com.rafaelgpq.jsga.optimization.TerminationReason;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;
import com.rafaelgpq.jsga.representation.IntegerAssignment;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class IntegerAssignmentConsumerContractTest {

    private static final int VERTICES = 12;
    private static final int[] WEIGHTS = {7, 5, 9, 3, 6, 4, 8, 2, 5, 6};
    private static final int CAPACITY = 15;

    private static List<GraphColoringProblem.Edge> k3333() {
        List<GraphColoringProblem.Edge> edges = new ArrayList<>();
        for (int a = 0; a < VERTICES; a++) {
            for (int b = a + 1; b < VERTICES; b++) {
                if (a / 3 != b / 3) edges.add(new GraphColoringProblem.Edge(a, b));
            }
        }
        return edges;
    }

    private static GraphColoringProblem legacyGraph() {
        return new GraphColoringProblem(VERTICES, k3333());
    }

    private static IntegerAssignmentGraphColoringProblem typedGraph() {
        return new IntegerAssignmentGraphColoringProblem(VERTICES, k3333());
    }

    private static BinPackingProblem legacyBins() {
        return new BinPackingProblem(WEIGHTS.clone(), CAPACITY);
    }

    private static IntegerAssignmentBinPackingProblem typedBins() {
        return new IntegerAssignmentBinPackingProblem(WEIGHTS.clone(), CAPACITY);
    }

    /** Counts every draw made through the Random core, regardless of which public method requested it. */
    private static final class DrawCounter extends Random {
        int draws;

        DrawCounter() {
            super(7L);
        }

        @Override
        protected int next(int bits) {
            draws++;
            return super.next(bits);
        }
    }

    private static IntegerAssignment graphValue(int... values) {
        return IntegerAssignment.of(4, values);
    }

    private static IntegerAssignment binValue(int... values) {
        return IntegerAssignment.of(WEIGHTS.length, values);
    }

    private static String bits(double value) {
        return Long.toHexString(Double.doubleToRawLongBits(value));
    }

    @Test
    void graphRejectsNullValuesRandomAndBadShapesBeforeAnyDraw() {
        IntegerAssignmentGraphColoringProblem problem = typedGraph();
        IntegerAssignment valid = graphValue(new int[VERTICES]);
        DrawCounter counter = new DrawCounter();

        assertThrows(NullPointerException.class, () -> problem.evaluate(null));
        assertThrows(NullPointerException.class, () -> problem.crossover(null, valid, counter));
        assertThrows(NullPointerException.class, () -> problem.crossover(valid, null, counter));
        assertThrows(NullPointerException.class, () -> problem.crossover(valid, valid, null));
        assertThrows(NullPointerException.class, () -> problem.mutate(null, 0.1, counter));
        assertThrows(NullPointerException.class, () -> problem.mutate(valid, 0.1, null));
        assertThrows(NullPointerException.class, () -> problem.randomSolution(null));
        assertThrows(IllegalArgumentException.class, () -> problem.evaluate(IntegerAssignment.of(4, 0, 1)));
        assertThrows(IllegalArgumentException.class, () -> problem.evaluate(IntegerAssignment.of(5, new int[VERTICES])));
        assertThrows(IllegalArgumentException.class, () -> problem.crossover(valid, IntegerAssignment.of(4, 0), counter));
        assertThrows(IllegalArgumentException.class, () -> problem.crossover(IntegerAssignment.of(4, 0), valid, counter));
        assertThrows(IllegalArgumentException.class, () -> problem.mutate(IntegerAssignment.of(6, new int[VERTICES]), 0.1, counter));
        assertEquals(0, counter.draws, "invalid typed input must not consume random draws");
    }

    @Test
    void graphRejectsValidGenesWithIncorrectBound() {
        IntegerAssignmentGraphColoringProblem problem = typedGraph();
        IntegerAssignment fiveColors = IntegerAssignment.of(5, new int[VERTICES]);

        assertThrows(IllegalArgumentException.class, () -> problem.evaluate(fiveColors));
    }

    @Test
    void graphRejectsNonfiniteOrOutOfRangeMutationRatesBeforeDraws() {
        IntegerAssignmentGraphColoringProblem problem = typedGraph();
        IntegerAssignment valid = graphValue(new int[VERTICES]);
        for (double rate : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -0.1, 1.1}) {
            DrawCounter counter = new DrawCounter();
            assertThrows(IllegalArgumentException.class, () -> problem.mutate(valid, rate, counter));
            assertEquals(0, counter.draws, "rate " + rate);
        }
    }

    @Test
    void binRejectsNullValuesRandomAndBadShapesBeforeAnyDraw() {
        IntegerAssignmentBinPackingProblem problem = typedBins();
        IntegerAssignment valid = binValue(new int[WEIGHTS.length]);
        DrawCounter counter = new DrawCounter();

        assertThrows(NullPointerException.class, () -> problem.evaluate(null));
        assertThrows(NullPointerException.class, () -> problem.crossover(null, valid, counter));
        assertThrows(NullPointerException.class, () -> problem.crossover(valid, null, counter));
        assertThrows(NullPointerException.class, () -> problem.crossover(valid, valid, null));
        assertThrows(NullPointerException.class, () -> problem.mutate(null, 0.1, counter));
        assertThrows(NullPointerException.class, () -> problem.mutate(valid, 0.1, null));
        assertThrows(NullPointerException.class, () -> problem.randomSolution(null));
        assertThrows(IllegalArgumentException.class, () -> problem.evaluate(IntegerAssignment.of(WEIGHTS.length, 0, 1)));
        assertThrows(IllegalArgumentException.class, () -> problem.crossover(valid, IntegerAssignment.of(WEIGHTS.length, 0), counter));
        assertThrows(IllegalArgumentException.class, () -> problem.crossover(IntegerAssignment.of(WEIGHTS.length, 0), valid, counter));
        assertThrows(IllegalArgumentException.class, () -> problem.mutate(IntegerAssignment.of(WEIGHTS.length + 1, new int[WEIGHTS.length + 1]), 0.1, counter));
        assertEquals(0, counter.draws, "invalid typed input must not consume random draws");
    }

    @Test
    void binRejectsValidGenesWithIncorrectBound() {
        IntegerAssignmentBinPackingProblem problem = typedBins();

        assertThrows(IllegalArgumentException.class,
                () -> problem.evaluate(IntegerAssignment.of(WEIGHTS.length + 1, new int[WEIGHTS.length])));
    }

    @Test
    void binRejectsNonfiniteOrOutOfRangeMutationRatesBeforeDraws() {
        IntegerAssignmentBinPackingProblem problem = typedBins();
        IntegerAssignment valid = binValue(new int[WEIGHTS.length]);
        for (double rate : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, -0.1, 1.1}) {
            DrawCounter counter = new DrawCounter();
            assertThrows(IllegalArgumentException.class, () -> problem.mutate(valid, rate, counter));
            assertEquals(0, counter.draws, "rate " + rate);
        }
    }

    @Test
    void constructorFailuresMatchLegacyExceptionTypes() {
        assertThrows(IllegalArgumentException.class, () -> new GraphColoringProblem(0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new IntegerAssignmentGraphColoringProblem(0, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new BinPackingProblem(new int[0], 15));
        assertThrows(IllegalArgumentException.class, () -> new IntegerAssignmentBinPackingProblem(new int[0], 15));
    }

    @Test
    void typedGraphMetadataAndObjectiveMatchLegacy() {
        GraphColoringProblem legacy = legacyGraph();
        IntegerAssignmentGraphColoringProblem typed = typedGraph();
        assertEquals(legacy.name(), typed.name());
        assertEquals(legacy.objectiveDirection(), typed.objectiveDirection());

        Random random = new Random(11L);
        for (int i = 0; i < 40; i++) {
            List<Integer> genes = legacy.randomSolution(random);
            assertEquals(bits(legacy.evaluate(genes)), bits(typed.evaluate(IntegerAssignment.copyOf(4, genes))));
        }
        assertEquals(bits(legacy.evaluate(List.of(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0))),
                bits(typed.evaluate(graphValue(new int[VERTICES]))));
        assertEquals(bits(legacy.evaluate(List.of(0, 1, 2, 3, 0, 1, 2, 3, 0, 1, 2, 3))),
                bits(typed.evaluate(graphValue(0, 1, 2, 3, 0, 1, 2, 3, 0, 1, 2, 3))));
    }

    @Test
    void typedGraphSolvedPredicateMatchesLegacyForBoundaryFitness() {
        GraphColoringProblem legacy = legacyGraph();
        IntegerAssignmentGraphColoringProblem typed = typedGraph();
        for (double fitness : new double[] {0.0, -0.0, 0.5, 1.0, 2.0, 3.0, 4.0, 1e-9, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertEquals(legacy.isSolved(fitness), typed.isSolved(fitness), "fitness " + fitness);
        }
    }

    @Test
    void typedBinObjectiveAndSolvedPredicateMatchLegacyIncludingOverflowAndFeasibleNonOptimal() {
        BinPackingProblem legacy = legacyBins();
        IntegerAssignmentBinPackingProblem typed = typedBins();
        assertEquals(legacy.name(), typed.name());
        assertEquals(legacy.objectiveDirection(), typed.objectiveDirection());

        int[][] examples = {
            new int[WEIGHTS.length],
            {0, 1, 2, 3, 4, 5, 6, 7, 8, 9},
            {9, 9, 9, 9, 9, 9, 9, 9, 9, 9},
            {0, 0, 0, 1, 1, 2, 2, 3, 3, 4},
            {8, 8, 6, 8, 6, 3, 1, 3, 3, 1},
        };
        for (int[] example : examples) {
            List<Integer> genes = new ArrayList<>();
            for (int g : example) genes.add(g);
            double expected = legacy.evaluate(genes);
            assertEquals(bits(expected), bits(typed.evaluate(binValue(example))), genes.toString());
            assertEquals(legacy.isSolved(expected), typed.isSolved(expected), genes.toString());
        }
        for (double fitness : new double[] {0.0, 1.0, 2.0, 4.0, 5.0, 6.0, Double.NaN}) {
            assertEquals(legacy.isSolved(fitness), typed.isSolved(fitness), "fitness " + fitness);
        }
    }

    @Test
    void typedRandomSolutionMatchesLegacyForTheSameSeed() {
        List<Integer> legacyGenes = legacyGraph().randomSolution(new Random(3L));
        IntegerAssignment typed = typedGraph().randomSolution(new Random(3L));
        assertEquals(legacyGenes, typed.toList());
        assertEquals(4, typed.upperBoundExclusive());
    }

    // ---- Parity executions: 18 sealed P8-F-R2 scenarios, each run through the legacy and the typed consumer.

    private static final class Expected {
        final List<Integer> solution;
        final String fitnessBits;
        final int generations;
        final long evaluations;
        final TerminationReason reason;
        final long budgetRemainder;

        Expected(List<Integer> solution, String fitnessBits, int generations, long evaluations,
                TerminationReason reason, long budgetRemainder) {
            this.solution = solution;
            this.fitnessBits = fitnessBits;
            this.generations = generations;
            this.evaluations = evaluations;
            this.reason = reason;
            this.budgetRemainder = budgetRemainder;
        }
    }

    /** Counts direct evaluate calls and otherwise delegates unchanged. */
    private static final class CountingProblem<S> implements OptimizationProblem<S> {
        private final OptimizationProblem<S> delegate;
        long directEvaluations;

        CountingProblem(OptimizationProblem<S> delegate) {
            this.delegate = delegate;
        }

        @Override public String name() { return delegate.name(); }
        @Override public S randomSolution(Random random) { return delegate.randomSolution(random); }
        @Override public double evaluate(S solution) {
            directEvaluations++;
            return delegate.evaluate(solution);
        }
        @Override public S crossover(S a, S b, Random random) { return delegate.crossover(a, b, random); }
        @Override public S mutate(S solution, double rate, Random random) { return delegate.mutate(solution, rate, random); }
        @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        @Override public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }
    }

    private static final class Outcome {
        final List<Integer> solution;
        final String fitnessBits;
        final int generations;
        final long evaluations;
        final long directEvaluations;
        final TerminationReason reason;
        final List<String> trace;

        Outcome(List<Integer> solution, String fitnessBits, int generations, long evaluations,
                long directEvaluations, TerminationReason reason, List<String> trace) {
            this.solution = solution;
            this.fitnessBits = fitnessBits;
            this.generations = generations;
            this.evaluations = evaluations;
            this.directEvaluations = directEvaluations;
            this.reason = reason;
            this.trace = trace;
        }
    }

    /** Fresh problem, config, observer list and seeded Random for every call. */
    private static <S> Outcome execute(Supplier<OptimizationProblem<S>> factory, Function<S, List<Integer>> view,
            int seed, int maxGenerations, long maxEvaluations) {
        CountingProblem<S> problem = new CountingProblem<>(factory.get());
        OptimizationConfig config = new OptimizationConfig(30, maxGenerations, 3, 0.8, 0.1, seed, maxEvaluations);
        List<String> trace = new ArrayList<>();
        OptimizationResult<S> result = new GeneticAlgorithm().solve(problem, config,
                problem::crossover, problem::mutate, new TournamentParentSelection(3),
                (ObjectiveStatistics s) -> trace.add(s.getCompletedGenerations() + "," + s.getEvaluations() + ","
                        + bits(s.getBestFitness()) + "," + bits(s.getWorstFitness()) + ","
                        + bits(s.getMeanFitness()) + "," + bits(s.getSampleStandardDeviation())));
        return new Outcome(view.apply(result.getBestSolution()), bits(result.getBestFitness()),
                result.getGenerations(), result.getEvaluations(), problem.directEvaluations,
                result.getTerminationReason(), trace);
    }

    /** SHA-256 over trace rows joined by newline; digests of the sealed P8-F-R2 literal arrays are pinned below. */
    private static String traceSha256(List<String> trace) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(String.join("\n", trace).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void assertScenario(Supplier<OptimizationProblem<List<Integer>>> legacy,
            Supplier<OptimizationProblem<IntegerAssignment>> typed, int seed, int maxGenerations,
            long maxEvaluations, String sealedTraceSha256, Expected expected) {
        Outcome legacyRun = execute(legacy, Function.identity(), seed, maxGenerations, maxEvaluations);
        Outcome typedRun = execute(typed, IntegerAssignment::toList, seed, maxGenerations, maxEvaluations);
        for (Outcome run : List.of(legacyRun, typedRun)) {
            assertEquals(sealedTraceSha256, traceSha256(run.trace), "trace digest matches sealed P8-F-R2 literals");
            assertEquals(expected.solution, run.solution);
            assertEquals(expected.fitnessBits, run.fitnessBits);
            assertEquals(expected.generations, run.generations);
            assertEquals(expected.evaluations, run.evaluations);
            assertEquals(expected.evaluations, run.directEvaluations, "direct evaluate calls match accounting");
            assertEquals(expected.reason, run.reason);
            assertEquals(expected.generations + 1, run.trace.size(), "one row per generation plus initial population");
            assertEquals(30 + 29L * expected.generations, expected.evaluations);
            if (maxEvaluations > 0) {
                assertEquals(expected.budgetRemainder, maxEvaluations - run.evaluations, "budget remainder");
            }
        }
        assertEquals(legacyRun.trace, typedRun.trace, "ordered trace rows identical between consumers");
    }

    private static Supplier<OptimizationProblem<List<Integer>>> legacySupplierGraph() {
        return IntegerAssignmentConsumerContractTest::legacyGraph;
    }

    private static Supplier<OptimizationProblem<IntegerAssignment>> typedSupplierGraph() {
        return IntegerAssignmentConsumerContractTest::typedGraph;
    }

    private static Supplier<OptimizationProblem<List<Integer>>> legacySupplierBins() {
        return IntegerAssignmentConsumerContractTest::legacyBins;
    }

    private static Supplier<OptimizationProblem<IntegerAssignment>> typedSupplierBins() {
        return IntegerAssignmentConsumerContractTest::typedBins;
    }

    @Test
    void graphSeed42DefaultPolicyParity() {
        assertScenario(legacySupplierGraph(), typedSupplierGraph(), 42, 60, 0,
                "901758402fca06db846a01a22aa736d6f4841deab29e580a8d38c66fe5a34f55", new Expected(
                List.of(1, 1, 1, 0, 0, 0, 3, 3, 3, 2, 2, 2), "4010000000000000", 10, 320, TerminationReason.SOLVED, 0));
    }

    @Test
    void graphSeed42ZeroGenerationPolicyParity() {
        assertScenario(legacySupplierGraph(), typedSupplierGraph(), 42, 0, 0,
                "179e385a15653c767c894f3c1f852039a7c54f83ec6b238e31621e711650fa89", new Expected(
                List.of(0, 1, 1, 0, 3, 0, 1, 3, 3, 0, 2, 2), "405e400000000000", 0, 30, TerminationReason.GENERATION_LIMIT, 0));
    }

    @Test
    void graphSeed42BudgetPolicyParity() {
        assertScenario(legacySupplierGraph(), typedSupplierGraph(), 42, 60, 100,
                "4ed80b6f3c1dcc6254b9446d54db63d6178c142d4112f270ac29390a7ab2f554", new Expected(
                List.of(1, 1, 1, 0, 3, 0, 3, 0, 3, 0, 2, 2), "4057c00000000000", 2, 88, TerminationReason.EVALUATION_BUDGET, 12));
    }

    @Test
    void graphSeed2026DefaultPolicyParity() {
        assertScenario(legacySupplierGraph(), typedSupplierGraph(), 2026, 60, 0,
                "3f0131e7fca57274099286a59567ace08068745b43227e598985bba1d6e08504", new Expected(
                List.of(3, 3, 3, 2, 2, 2, 1, 1, 1, 0, 0, 0), "4010000000000000", 13, 407, TerminationReason.SOLVED, 0));
    }

    @Test
    void graphSeed2026ZeroGenerationPolicyParity() {
        assertScenario(legacySupplierGraph(), typedSupplierGraph(), 2026, 0, 0,
                "ab6ac05f72da61152c2e583e42a777c06efe34c7b27cdf6053064642113edeba", new Expected(
                List.of(2, 3, 2, 3, 0, 0, 1, 3, 1, 2, 1, 0), "405e400000000000", 0, 30, TerminationReason.GENERATION_LIMIT, 0));
    }

    @Test
    void graphSeed2026BudgetPolicyParity() {
        assertScenario(legacySupplierGraph(), typedSupplierGraph(), 2026, 60, 100,
                "510e6e9aa7fe226d5b6af15d2a687c8c0877e5682733a6ef6a92bb67534ebdcc", new Expected(
                List.of(3, 3, 3, 2, 3, 2, 0, 0, 1, 2, 2, 1), "405b000000000000", 2, 88, TerminationReason.EVALUATION_BUDGET, 12));
    }

    @Test
    void graphSeed987654321DefaultPolicyParity() {
        assertScenario(legacySupplierGraph(), typedSupplierGraph(), 987654321, 60, 0,
                "7db63946a5236529e3afcbb87e428f1cafba7dccb1a1ca8d8e13af21f15d56d8", new Expected(
                List.of(0, 0, 0, 3, 3, 3, 2, 2, 2, 1, 1, 1), "4010000000000000", 5, 175, TerminationReason.SOLVED, 0));
    }

    @Test
    void graphSeed987654321ZeroGenerationPolicyParity() {
        assertScenario(legacySupplierGraph(), typedSupplierGraph(), 987654321, 0, 0,
                "a19cdaf998645def1516d6f9b2970c960b08435255297fc8daf612e0843e216a", new Expected(
                List.of(0, 0, 1, 3, 3, 3, 1, 1, 2, 1, 0, 2), "405b000000000000", 0, 30, TerminationReason.GENERATION_LIMIT, 0));
    }

    @Test
    void graphSeed987654321BudgetPolicyParity() {
        assertScenario(legacySupplierGraph(), typedSupplierGraph(), 987654321, 60, 100,
                "70b823de05708abce79ffd52f380a9b9a1025b000b8d27611df25e63e55f44fb", new Expected(
                List.of(0, 0, 0, 0, 2, 3, 3, 2, 2, 1, 1, 1), "4054800000000000", 2, 88, TerminationReason.EVALUATION_BUDGET, 12));
    }

    @Test
    void binSeed42DefaultPolicyParity() {
        assertScenario(legacySupplierBins(), typedSupplierBins(), 42, 60, 0,
                "c043b20ce12f9cc4c2d27667723961344919c0bd62bb0539ef02069eacd9a3e3", new Expected(
                List.of(8, 8, 6, 8, 6, 3, 1, 3, 3, 1), "4010000000000000", 26, 784, TerminationReason.SOLVED, 0));
    }

    @Test
    void binSeed42ZeroGenerationPolicyParity() {
        assertScenario(legacySupplierBins(), typedSupplierBins(), 42, 0, 0,
                "4ef338d680282df3fa0d8a663845d8c80a09edd754387ec531818aa7838b734c", new Expected(
                List.of(8, 3, 6, 8, 6, 9, 9, 3, 3, 4), "4014000000000000", 0, 30, TerminationReason.GENERATION_LIMIT, 0));
    }

    @Test
    void binSeed42BudgetPolicyParity() {
        assertScenario(legacySupplierBins(), typedSupplierBins(), 42, 60, 100,
                "8249c4f83234c547cc1b3754f6ebd1039b2fb19fd3b0976e53fe57657ed41f1c", new Expected(
                List.of(8, 3, 6, 8, 6, 9, 9, 3, 3, 4), "4014000000000000", 2, 88, TerminationReason.EVALUATION_BUDGET, 12));
    }

    @Test
    void binSeed2026DefaultPolicyParity() {
        assertScenario(legacySupplierBins(), typedSupplierBins(), 2026, 60, 0,
                "261afdcd502472350802e2153ea0dec9db72b9f9332eef74e7ee13815060607d", new Expected(
                List.of(6, 5, 9, 5, 1, 9, 6, 5, 5, 1), "4010000000000000", 6, 204, TerminationReason.SOLVED, 0));
    }

    @Test
    void binSeed2026ZeroGenerationPolicyParity() {
        assertScenario(legacySupplierBins(), typedSupplierBins(), 2026, 0, 0,
                "d025875e6433c8641c7cdac3d861bda86bb2ed923e7d4ff9f930344b264b6017", new Expected(
                List.of(6, 2, 3, 8, 1, 7, 8, 6, 1, 7), "4018000000000000", 0, 30, TerminationReason.GENERATION_LIMIT, 0));
    }

    @Test
    void binSeed2026BudgetPolicyParity() {
        assertScenario(legacySupplierBins(), typedSupplierBins(), 2026, 60, 100,
                "cf3913cafc4fbabfe1ba87ce93203a5d4cad66b7ad8d4f283697768e735c9945", new Expected(
                List.of(4, 5, 9, 5, 1, 1, 6, 5, 6, 4), "4014000000000000", 2, 88, TerminationReason.EVALUATION_BUDGET, 12));
    }

    @Test
    void binSeed987654321DefaultPolicyParity() {
        assertScenario(legacySupplierBins(), typedSupplierBins(), 987654321, 60, 0,
                "66742f24a180bda391ed41e1f1da30b380674f14a0bff9c44e862fcaa5292571", new Expected(
                List.of(5, 3, 0, 5, 9, 3, 9, 3, 5, 0), "4010000000000000", 10, 320, TerminationReason.SOLVED, 0));
    }

    @Test
    void binSeed987654321ZeroGenerationPolicyParity() {
        assertScenario(legacySupplierBins(), typedSupplierBins(), 987654321, 0, 0,
                "6de1532ef6874f7ff336825715b0c13c0edac51bfdad5872255fb01bff49c55f", new Expected(
                List.of(0, 7, 3, 7, 0, 6, 6, 2, 3, 5), "4018000000000000", 0, 30, TerminationReason.GENERATION_LIMIT, 0));
    }

    @Test
    void binSeed987654321BudgetPolicyParity() {
        assertScenario(legacySupplierBins(), typedSupplierBins(), 987654321, 60, 100,
                "29e83523036c8711ed2ea7fc8184c79f9a79998302382254a09fb3325e36a5d7", new Expected(
                List.of(0, 5, 2, 2, 4, 6, 5, 6, 6, 4), "4014000000000000", 2, 88, TerminationReason.EVALUATION_BUDGET, 12));
    }
}
