import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import com.rafaelgpq.jsga.optimization.TerminationReason;
import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.optimization.problems.BinPackingProblem;
import com.rafaelgpq.jsga.optimization.problems.GraphColoringProblem;
import com.rafaelgpq.jsga.optimization.problems.IntegerAssignmentBinPackingProblem;
import com.rafaelgpq.jsga.optimization.problems.IntegerAssignmentGraphColoringProblem;
import com.rafaelgpq.jsga.optimization.selection.ParentSelection;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;
import com.rafaelgpq.jsga.representation.IntegerAssignment;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Function;

/**
 * Correctness and timing harness for the integer assignment family. Correctness mode runs each
 * scenario through legacy and typed consumers and writes full ordered traces. Timing mode runs
 * paired timed solves without observers and prints raw nanosecond rows. Comparison against the
 * sealed expectations is performed by external Python tooling, not in this class.
 */
public final class IntegerAssignmentFamilyBenchmark {
    private static final int[] BIN_WEIGHTS = {7, 5, 9, 3, 6, 4, 8, 2, 5, 6};
    private static final int BIN_CAPACITY = 15;
    private static final int POPULATION = 30;
    private static final int TOURNAMENT = 3;
    private static final double CROSSOVER_RATE = 0.8;
    private static final double MUTATION_RATE = 0.1;
    private static final int[] SEEDS = {42, 2026, 987654321};
    private static final String[] POLICY_NAMES = {"default-60-unlimited", "zero-generation-unlimited", "budget-60-cap100"};
    private static final int[] POLICY_GENERATIONS = {60, 0, 60};
    private static final long[] POLICY_CAP = {0L, 0L, 100L};
    private static final String[] PROBLEMS = {"graph-coloring", "bin-packing"};
    private static final int WARMUP_PAIRS = 3;
    private static final int MEASURED_PAIRS = 5;

    private IntegerAssignmentFamilyBenchmark() {
    }

    private static final class CountingProblem<S> implements OptimizationProblem<S> {
        private final OptimizationProblem<S> delegate;
        long directEvaluations;

        CountingProblem(OptimizationProblem<S> delegate) {
            this.delegate = delegate;
        }

        @Override public String name() { return delegate.name(); }
        @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
        @Override public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }
        @Override public S randomSolution(Random random) { return delegate.randomSolution(random); }

        @Override
        public double evaluate(S solution) {
            directEvaluations++;
            return delegate.evaluate(solution);
        }

        @Override public S crossover(S first, S second, Random random) { return delegate.crossover(first, second, random); }
        @Override public S mutate(S solution, double rate, Random random) { return delegate.mutate(solution, rate, random); }
    }

    private static final class Outcome {
        final String variant;
        final String bits;
        final int generations;
        final long evaluations;
        final TerminationReason reason;
        final List<Integer> solution;
        final long directCalls;
        final List<String> trace;
        final long nanos;

        Outcome(String variant, String bits, int generations, long evaluations, TerminationReason reason,
                List<Integer> solution, long directCalls, List<String> trace, long nanos) {
            this.variant = variant;
            this.bits = bits;
            this.generations = generations;
            this.evaluations = evaluations;
            this.reason = reason;
            this.solution = solution;
            this.directCalls = directCalls;
            this.trace = trace;
            this.nanos = nanos;
        }
    }

    public static void main(String[] args) throws IOException, NoSuchAlgorithmException {
        if (args.length < 2) {
            throw new IllegalArgumentException("usage: correctness <outDir> | timing <forkId>");
        }
        System.out.println("locale=" + java.util.Locale.getDefault());
        System.out.println("java.version=" + System.getProperty("java.version"));
        if ("correctness".equals(args[0])) {
            correctness(Paths.get(args[1]));
        } else if ("timing".equals(args[0])) {
            timing(args[1]);
        } else {
            throw new IllegalArgumentException("unknown mode: " + args[0]);
        }
    }

    private static void correctness(Path outDir) throws IOException, NoSuchAlgorithmException {
        Files.createDirectories(outDir);
        System.out.println("problem\tvariant\tseed\tpolicy\tbits\tgenerations\tevaluations\treason\tsolution\tdirect_calls\ttrace_rows\ttrace_sha256");
        for (String problem : PROBLEMS) {
            for (int seed : SEEDS) {
                for (int policy = 0; policy < POLICY_NAMES.length; policy++) {
                    for (String variant : new String[] {"typed", "legacy"}) {
                        boolean graph = "graph-coloring".equals(problem);
                        Outcome o;
                        if ("typed".equals(variant)) {
                            o = graph
                                    ? correctnessRun("typed", seed, policy, typedGraph(), IntegerAssignment::toList)
                                    : correctnessRun("typed", seed, policy, typedBins(), IntegerAssignment::toList);
                        } else {
                            o = graph
                                    ? correctnessRun("legacy", seed, policy, legacyGraph(), x -> x)
                                    : correctnessRun("legacy", seed, policy, legacyBins(), x -> x);
                        }
                        String joined = String.join("\n", o.trace);
                        Files.write(outDir.resolve(problem + "-" + variant + "-" + seed + "-" + POLICY_NAMES[policy] + ".trace"),
                                joined.getBytes(StandardCharsets.UTF_8));
                        System.out.println(problem + "\t" + variant + "\t" + seed + "\t" + POLICY_NAMES[policy] + "\t"
                                + o.bits + "\t" + o.generations + "\t" + o.evaluations + "\t" + o.reason + "\t"
                                + o.solution + "\t" + o.directCalls + "\t" + o.trace.size() + "\t" + sha256(joined));
                    }
                }
            }
        }
    }

    private static <S> Outcome correctnessRun(String variant, int seed, int policy, OptimizationProblem<S> base,
            Function<S, List<Integer>> toList) {
        CountingProblem<S> problem = new CountingProblem<>(base);
        OptimizationConfig config = new OptimizationConfig(POPULATION, POLICY_GENERATIONS[policy], TOURNAMENT,
                CROSSOVER_RATE, MUTATION_RATE, seed, POLICY_CAP[policy]);
        List<String> trace = new ArrayList<>();
        OptimizationResult<S> result = new GeneticAlgorithm().solve(problem, config,
                (CrossoverOperator<S>) problem::crossover, (MutationOperator<S>) problem::mutate,
                new TournamentParentSelection(TOURNAMENT),
                (ObjectiveStatistics s) -> trace.add(s.getCompletedGenerations() + "," + s.getEvaluations() + ","
                        + bits(s.getBestFitness()) + "," + bits(s.getWorstFitness()) + ","
                        + bits(s.getMeanFitness()) + "," + bits(s.getSampleStandardDeviation())));
        if (problem.directEvaluations != result.getEvaluations()) {
            throw new AssertionError(variant + " direct evaluation count mismatch");
        }
        return new Outcome(variant, bits(result.getBestFitness()), result.getGenerations(), result.getEvaluations(),
                result.getTerminationReason(), toList.apply(result.getBestSolution()), problem.directEvaluations, trace, 0L);
    }

    private static void timing(String forkId) {
        System.out.println("fork\tphase\tproblem\tseed\tpair\torder\tvariant\tnanos\tbits\tgenerations\tevaluations\treason");
        for (String problem : PROBLEMS) {
            boolean graph = "graph-coloring".equals(problem);
            for (int seed : SEEDS) {
                OptimizationConfig config = new OptimizationConfig(POPULATION, 60, TOURNAMENT, CROSSOVER_RATE,
                        MUTATION_RATE, seed, 100L);
                for (int pair = 0; pair < WARMUP_PAIRS + MEASURED_PAIRS; pair++) {
                    boolean typedFirst = pair % 2 == 0;
                    String phase = pair < WARMUP_PAIRS ? "warmup" : "measured";
                    Outcome typed;
                    Outcome legacy;
                    if (typedFirst) {
                        typed = graph ? timedTypedGraph(config) : timedTypedBins(config);
                        legacy = graph ? timedLegacyGraph(config) : timedLegacyBins(config);
                    } else {
                        legacy = graph ? timedLegacyGraph(config) : timedLegacyBins(config);
                        typed = graph ? timedTypedGraph(config) : timedTypedBins(config);
                    }
                    if (!typed.bits.equals(legacy.bits) || typed.evaluations != legacy.evaluations
                            || typed.generations != legacy.generations || typed.reason != legacy.reason
                            || !typed.solution.equals(legacy.solution)) {
                        throw new AssertionError("result parity failed for " + problem + " seed " + seed + " pair " + pair);
                    }
                    String order = typedFirst ? "typed-first" : "legacy-first";
                    Outcome first = typedFirst ? typed : legacy;
                    Outcome second = typedFirst ? legacy : typed;
                    printTiming(forkId, phase, problem, seed, pair, order, first);
                    printTiming(forkId, phase, problem, seed, pair, order, second);
                }
            }
        }
    }

    private static void printTiming(String forkId, String phase, String problem, int seed, int pair, String order, Outcome o) {
        System.out.println(forkId + "\t" + phase + "\t" + problem + "\t" + seed + "\t" + pair + "\t" + order + "\t"
                + o.variant + "\t" + o.nanos + "\t" + o.bits + "\t" + o.generations + "\t" + o.evaluations + "\t" + o.reason);
    }

    private static Outcome timedTypedGraph(OptimizationConfig config) {
        return timedSolve("typed", new IntegerAssignmentGraphColoringProblem(12, k3333Edges()), config, IntegerAssignment::toList);
    }

    private static Outcome timedTypedBins(OptimizationConfig config) {
        return timedSolve("typed", new IntegerAssignmentBinPackingProblem(BIN_WEIGHTS, BIN_CAPACITY), config, IntegerAssignment::toList);
    }

    private static Outcome timedLegacyGraph(OptimizationConfig config) {
        return timedSolve("legacy", new GraphColoringProblem(12, k3333Edges()), config, x -> x);
    }

    private static Outcome timedLegacyBins(OptimizationConfig config) {
        return timedSolve("legacy", new BinPackingProblem(BIN_WEIGHTS, BIN_CAPACITY), config, x -> x);
    }

    /** Only solve and result extraction are inside the timer; the problem is constructed beforehand and no observer is attached. */
    private static <S> Outcome timedSolve(String variant, OptimizationProblem<S> problem, OptimizationConfig config,
            Function<S, List<Integer>> toList) {
        CrossoverOperator<S> crossover = problem::crossover;
        MutationOperator<S> mutation = problem::mutate;
        ParentSelection selection = new TournamentParentSelection(TOURNAMENT);
        GeneticAlgorithm ga = new GeneticAlgorithm();
        long start = System.nanoTime();
        OptimizationResult<S> result = ga.solve(problem, config, crossover, mutation, selection);
        List<Integer> solution = toList.apply(result.getBestSolution());
        String bits = bits(result.getBestFitness());
        int generations = result.getGenerations();
        long evaluations = result.getEvaluations();
        TerminationReason reason = result.getTerminationReason();
        long nanos = System.nanoTime() - start;
        return new Outcome(variant, bits, generations, evaluations, reason, solution, -1L, null, nanos);
    }

    private static IntegerAssignmentGraphColoringProblem typedGraph() {
        return new IntegerAssignmentGraphColoringProblem(12, k3333Edges());
    }

    private static IntegerAssignmentBinPackingProblem typedBins() {
        return new IntegerAssignmentBinPackingProblem(BIN_WEIGHTS, BIN_CAPACITY);
    }

    private static GraphColoringProblem legacyGraph() {
        return new GraphColoringProblem(12, k3333Edges());
    }

    private static BinPackingProblem legacyBins() {
        return new BinPackingProblem(BIN_WEIGHTS, BIN_CAPACITY);
    }

    private static List<GraphColoringProblem.Edge> k3333Edges() {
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

    private static String bits(double value) {
        return Long.toHexString(Double.doubleToRawLongBits(value));
    }

    private static String sha256(String text) throws NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] hash = digest.digest(text.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : hash) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }
}
