import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import com.rafaelgpq.jsga.optimization.TerminationReason;
import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.optimization.problems.ContinuousFunctionProblem;
import com.rafaelgpq.jsga.optimization.problems.NeuralNetworkWeightProblem;
import com.rafaelgpq.jsga.optimization.problems.RealVectorContinuousProblem;
import com.rafaelgpq.jsga.optimization.problems.RealVectorNeuralNetworkProblem;
import com.rafaelgpq.jsga.optimization.replacement.GenerationalReplacement;
import com.rafaelgpq.jsga.optimization.replacement.ReplacementPolicy;
import com.rafaelgpq.jsga.optimization.replacement.SteadyStateReplacement;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.representation.RealVector;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Bounded paired experiment: legacy List&lt;Double&gt; consumers versus typed RealVector consumers
 * through the same GeneticAlgorithm runner. Not a speed certification.
 *
 * <pre>
 * correctness &lt;csv&gt;          exact raw-bit parity and accounting for every configuration
 * timing &lt;fork&gt; &lt;csv&gt;      timed solves (solve plus result extraction) for one fresh JVM
 * </pre>
 */
public final class RealVectorFamilyBenchmark {
    private static final int POPULATION = 32;
    private static final int MAX_CYCLES = 1000;
    private static final int TOURNAMENT = 3;
    private static final double CROSSOVER = 1.0;
    private static final double MUTATION = .25;
    private static final int EVALUATION_CAP = 512;
    private static final int ELITES = 2;
    private static final long[] SEEDS = {42L, 773L, 2026L};
    private static final int WARMUPS = 3;
    private static final int MEASURED = 5;

    private static final double[][] NEURAL_1_IN = {{0}, {1}};
    private static final double[][] NEURAL_1_TARGET = {{.25}, {.75}};
    private static final double[][] NEURAL_2_IN = {{.5, -1}, {-.25, .75}};
    private static final double[][] NEURAL_2_TARGET = {{.2, .8}, {.6, .1}};

    private record Shape(String name, ContinuousFunctionProblem.Function function, int dimensions, int neuralIndex) {
        boolean neural() { return neuralIndex > 0; }
    }

    private static final List<Shape> SHAPES = buildShapes();

    private record Outcome(int generations, long evaluations, TerminationReason reason,
                           long fitnessBits, long coordinateDigest, int length) {}

    private record Config(Shape shape, long seed, String policy) {}

    public static void main(String[] args) throws IOException {
        if (args.length == 2 && args[0].equals("correctness")) {
            correctness(Path.of(args[1]));
        } else if (args.length == 3 && args[0].equals("timing")) {
            timing(Integer.parseInt(args[1]), Path.of(args[2]));
        } else {
            throw new IllegalArgumentException("usage: correctness <csv> | timing <fork> <csv>");
        }
    }

    private static List<Shape> buildShapes() {
        var shapes = new ArrayList<Shape>();
        for (var fn : ContinuousFunctionProblem.Function.values()) {
            if (fn == ContinuousFunctionProblem.Function.SPHERE || fn == ContinuousFunctionProblem.Function.RASTRIGIN
                    || fn == ContinuousFunctionProblem.Function.ROSENBROCK) {
                for (int dims : new int[] {3, 32}) {
                    shapes.add(new Shape("continuous-" + fn.name().toLowerCase(Locale.ROOT) + "-d" + dims, fn, dims, 0));
                }
            }
        }
        shapes.add(new Shape("neural-1-1-1", null, 0, 1));
        shapes.add(new Shape("neural-2-2-2", null, 0, 2));
        return List.copyOf(shapes);
    }

    private static List<Config> configs() {
        var configs = new ArrayList<Config>();
        for (var shape : SHAPES) {
            for (long seed : SEEDS) {
                for (String policy : new String[] {"generational", "steady-state"}) {
                    configs.add(new Config(shape, seed, policy));
                }
            }
        }
        return configs;
    }

    private static void correctness(Path csv) throws IOException {
        int pairs = 0;
        try (var out = new PrintWriter(Files.newBufferedWriter(csv))) {
            out.println("shape,seed,policy,variant,generations,evaluations,termination,fitness_bits,coordinate_digest,length,parity");
            for (var config : configs()) {
                var legacy = legacyJob(config).run();
                var typed = typedJob(config).run();
                boolean parity = legacy.equals(typed);
                check(parity, "parity mismatch for " + label(config));
                check(accountingOk(config, typed), "accounting mismatch for " + label(config) + " " + typed);
                out.println(row(config, "legacy", legacy, parity));
                out.println(row(config, "typed", typed, parity));
                pairs++;
            }
        }
        System.out.println("correctness pairs=" + pairs + " parity=all accounting=ok csv=" + csv);
    }

    private static void timing(int fork, Path csv) throws IOException {
        var configs = configs();
        try (var out = new PrintWriter(Files.newBufferedWriter(csv))) {
            out.println("fork,problem,shape,seed,policy,variant,repetition,order,warmup,population,cap,generations,evaluations,termination,fitness_bits,elapsed_ns");
            for (int c = 0; c < configs.size(); c++) {
                var config = configs.get(c);
                for (int rep = 0; rep < WARMUPS + MEASURED; rep++) {
                    boolean warmup = rep < WARMUPS;
                    int repetition = warmup ? rep : rep - WARMUPS;
                    boolean legacyFirst = ((c + rep + fork) % 2 == 0);
                    String order = legacyFirst ? "legacy-first" : "typed-first";
                    var legacyJob = legacyJob(config);
                    var typedJob = typedJob(config);
                    Timed legacy;
                    Timed typed;
                    if (legacyFirst) {
                        legacy = timed(legacyJob);
                        typed = timed(typedJob);
                    } else {
                        typed = timed(typedJob);
                        legacy = timed(legacyJob);
                    }
                    if (!legacy.outcome().equals(typed.outcome())) {
                        throw new AssertionError("timing parity mismatch " + label(config));
                    }
                    out.println(timingRow(fork, config, "legacy", repetition, order, warmup, legacy));
                    out.println(timingRow(fork, config, "typed", repetition, order, warmup, typed));
                }
            }
        }
        System.out.println("timing fork=" + fork + " configs=" + configs.size() + " csv=" + csv);
    }

    private record Timed(Outcome outcome, long elapsedNs) {}

    private static Timed timed(Job job) {
        long start = System.nanoTime();
        Outcome outcome = job.run();
        return new Timed(outcome, System.nanoTime() - start);
    }
    /** A prebuilt solve; construction happens outside timing, {@link #run()} is the timed region. */
    private interface Job {
        Outcome run();
    }

    private static Job typedJob(Config config) {
        var shape = config.shape();
        if (shape.neural()) {
            var problem = neuralTyped(shape.neuralIndex());
            return () -> runOnce(problem, problem::crossover, problem::mutate, RealVector::toArray, config);
        }
        var problem = new RealVectorContinuousProblem(shape.dimensions(), -2, 2, shape.function());
        return () -> runOnce(problem, problem::crossover, problem::mutate, RealVector::toArray, config);
    }

    private static Job legacyJob(Config config) {
        var shape = config.shape();
        if (shape.neural()) {
            var problem = neuralLegacy(shape.neuralIndex());
            return () -> runOnce(problem, problem::crossover, problem::mutate,
                    RealVectorFamilyBenchmark::toPrimitive, config);
        }
        var problem = new ContinuousFunctionProblem(shape.dimensions(), -2, 2, shape.function());
        return () -> runOnce(problem, problem::crossover, problem::mutate,
                RealVectorFamilyBenchmark::toPrimitive, config);
    }

    private static <S> Outcome runOnce(OptimizationProblem<S> problem, CrossoverOperator<S> crossover,
                                       MutationOperator<S> mutation, Function<S, double[]> coordinates,
                                       Config config) {
        var optimizationConfig = new OptimizationConfig(POPULATION, MAX_CYCLES, TOURNAMENT, CROSSOVER, MUTATION,
                config.seed(), EVALUATION_CAP);
        OptimizationResult<S> result = new GeneticAlgorithm().solveWithReplacement(problem, optimizationConfig,
                crossover, mutation, new TournamentParentSelection(TOURNAMENT), newPolicy(config.policy()));
        double[] values = coordinates.apply(result.getBestSolution());
        return new Outcome(result.getGenerations(), result.getEvaluations(), result.getTerminationReason(),
                Double.doubleToRawLongBits(result.getBestFitness()), digest(values), values.length);
    }

    private static <S> ReplacementPolicy<S> newPolicy(String policy) {
        return policy.equals("generational") ? new GenerationalReplacement<S>(ELITES) : new SteadyStateReplacement<S>();
    }

    private static RealVectorNeuralNetworkProblem neuralTyped(int index) {
        return index == 1 ? new RealVectorNeuralNetworkProblem(NEURAL_1_IN, NEURAL_1_TARGET, 1)
                : new RealVectorNeuralNetworkProblem(NEURAL_2_IN, NEURAL_2_TARGET, 2);
    }

    private static NeuralNetworkWeightProblem neuralLegacy(int index) {
        return index == 1 ? new NeuralNetworkWeightProblem(NEURAL_1_IN, NEURAL_1_TARGET, 1)
                : new NeuralNetworkWeightProblem(NEURAL_2_IN, NEURAL_2_TARGET, 2);
    }

    private static double[] toPrimitive(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).toArray();
    }

    private static long digest(double[] values) {
        long[] bits = new long[values.length];
        for (int i = 0; i < values.length; i++) {
            bits[i] = Double.doubleToRawLongBits(values[i]);
        }
        return Arrays.hashCode(bits);
    }

    private static boolean accountingOk(Config config, Outcome outcome) {
        if (outcome.reason() == TerminationReason.SOLVED || outcome.reason() == TerminationReason.EVALUATION_BUDGET) {
            return outcome.evaluations() <= EVALUATION_CAP;
        }
        long g = outcome.generations();
        long expected = config.policy().equals("generational") ? POPULATION + (POPULATION - ELITES) * g : POPULATION + g;
        return outcome.evaluations() == expected;
    }

    private static String label(Config config) {
        return config.shape().name() + " seed=" + config.seed() + " " + config.policy();
    }

    private static String row(Config config, String variant, Outcome o, boolean parity) {
        return String.join(",", config.shape().name(), Long.toString(config.seed()), config.policy(), variant,
                Integer.toString(o.generations()), Long.toString(o.evaluations()), o.reason().name(),
                Long.toString(o.fitnessBits()), Long.toHexString(o.coordinateDigest()),
                Integer.toString(o.length()), Boolean.toString(parity));
    }

    private static String timingRow(int fork, Config config, String variant, int repetition, String order,
                                    boolean warmup, Timed timed) {
        Outcome o = timed.outcome();
        return String.join(",", Integer.toString(fork), "real-vector-family", config.shape().name(),
                Long.toString(config.seed()), config.policy(), variant, Integer.toString(repetition), order,
                Boolean.toString(warmup), Integer.toString(POPULATION), Integer.toString(EVALUATION_CAP),
                Integer.toString(o.generations()), Long.toString(o.evaluations()), o.reason().name(),
                Long.toString(o.fitnessBits()), Long.toString(timed.elapsedNs()));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
