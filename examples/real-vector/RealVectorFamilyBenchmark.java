import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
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
import com.rafaelgpq.jsga.optimization.statistics.ObjectiveStatistics;
import com.rafaelgpq.jsga.representation.RealVector;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.HexFormat;

/**
 * Bounded paired experiment: legacy List&lt;Double&gt; consumers versus typed RealVector consumers
 * through the same GeneticAlgorithm runner. Not a speed certification.
 *
 * <pre>
 * selfcheck                         harness self-checks: comparisons must reject altered evidence
 * correctness &lt;csv&gt; &lt;trace-dir&gt;     four correctness solves per configuration with traces, accounting, statistics and RNG probes
 * timing &lt;fork&gt; &lt;csv&gt;            solve-only timed region for one fresh JVM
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
    private static final int PROBE_LONGS = 4;
    private static final int PROBE_GAUSSIANS = 2;

    private static final double[][] NEURAL_1_IN = {{0}, {1}};
    private static final double[][] NEURAL_1_TARGET = {{.25}, {.75}};
    private static final double[][] NEURAL_2_IN = {{.5, -1}, {-.25, .75}};
    private static final double[][] NEURAL_2_TARGET = {{.2, .8}, {.6, .1}};

    private record Shape(String name, ContinuousFunctionProblem.Function function, int dimensions, int neuralIndex) {
        boolean neural() { return neuralIndex > 0; }
    }

    private record Config(Shape shape, long seed, String policy) {}

    private record Event(double[] coordinates, long fitnessBits) {}

    private record Outcome(int generations, long evaluations, TerminationReason reason, long fitnessBits,
                           long[] coordinateBits) {}

    private record Counts(long randomSolutions, long evaluations, long crossovers, long mutations,
                          long solvedChecks, long observerCallbacks) {
        boolean equalExceptObserver(Counts other) {
            return randomSolutions == other.randomSolutions && evaluations == other.evaluations
                    && crossovers == other.crossovers && mutations == other.mutations
                    && solvedChecks == other.solvedChecks;
        }
    }

    private record Snapshot(int completedGenerations, long evaluations, int populationSize, String direction,
                            long bestBits, long worstBits, long meanBits, long sampleStdDevBits) {}

    private record Probe(Object source, String algorithm, long[] nextLongs, long[] gaussianBits) {}

    private record Run(String key, String arm, boolean observed, Outcome outcome, List<Event> trace, String traceSha256,
                       Counts counts, List<Snapshot> snapshots, Probe probe) {
        String label() { return key + " " + arm + (observed ? "/observed" : "/unobserved"); }
    }

    private record Timed(Outcome outcome, long elapsedNs) {}

    private record Prepared<S>(GeneticAlgorithm runner, OptimizationProblem<S> problem, OptimizationConfig config,
                               CrossoverOperator<S> crossover, MutationOperator<S> mutation,
                               TournamentParentSelection selection, ReplacementPolicy<S> policy,
                               Function<S, double[]> coordinates) {}

    /** Counts delegated calls, records every evaluation, and captures the run-owned Random. */
    private static final class Recorder {
        final List<Event> trace = new ArrayList<>();
        final List<Snapshot> snapshots = new ArrayList<>();
        long randomSolutions;
        long crossovers;
        long mutations;
        long solvedChecks;
        long observerCallbacks;
        Random probeRandom;

        Random observeRandom(Random random) {
            check(random != null, "null Random supplied to callback");
            if (probeRandom == null) {
                probeRandom = random;
            } else {
                check(probeRandom == random, "Random reference changed within one run");
            }
            return random;
        }

        void observe(ObjectiveStatistics stats) {
            observerCallbacks++;
            snapshots.add(new Snapshot(stats.getCompletedGenerations(), stats.getEvaluations(),
                    stats.getPopulationSize(), String.valueOf(stats.getObjectiveDirection()),
                    Double.doubleToRawLongBits(stats.getBestFitness()),
                    Double.doubleToRawLongBits(stats.getWorstFitness()),
                    Double.doubleToRawLongBits(stats.getMeanFitness()),
                    Double.doubleToRawLongBits(stats.getSampleStandardDeviation())));
        }

        Probe probe() {
            check(probeRandom != null, "RNG probe requested without a captured Random");
            long[] longs = new long[PROBE_LONGS];
            for (int i = 0; i < longs.length; i++) {
                longs[i] = probeRandom.nextLong();
            }
            long[] gaussians = new long[PROBE_GAUSSIANS];
            for (int i = 0; i < gaussians.length; i++) {
                gaussians[i] = Double.doubleToRawLongBits(probeRandom.nextGaussian());
            }
            return new Probe(probeRandom, "java.util.Random nextLong x4 then nextGaussian x2", longs, gaussians);
        }
    }

    /** Delegates exactly once per call; no extra objective evaluations or random draws. */
    private static final class CountingProblem<S> implements OptimizationProblem<S> {
        private final OptimizationProblem<S> delegate;
        private final Function<S, double[]> coordinates;
        private final Recorder recorder;

        CountingProblem(OptimizationProblem<S> delegate, Function<S, double[]> coordinates, Recorder recorder) {
            this.delegate = delegate;
            this.coordinates = coordinates;
            this.recorder = recorder;
        }

        @Override public String name() { return delegate.name(); }

        @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }

        @Override public S randomSolution(Random random) {
            recorder.randomSolutions++;
            return delegate.randomSolution(recorder.observeRandom(random));
        }

        @Override public double evaluate(S solution) {
            double fitness = delegate.evaluate(solution);
            recorder.trace.add(new Event(coordinates.apply(solution).clone(), Double.doubleToRawLongBits(fitness)));
            return fitness;
        }

        @Override public S crossover(S first, S second, Random random) {
            recorder.crossovers++;
            return delegate.crossover(first, second, recorder.observeRandom(random));
        }

        @Override public S mutate(S solution, double mutationRate, Random random) {
            recorder.mutations++;
            return delegate.mutate(solution, mutationRate, recorder.observeRandom(random));
        }

        @Override public boolean isSolved(double fitness) {
            recorder.solvedChecks++;
            return delegate.isSolved(fitness);
        }
    }

    private static final List<Shape> SHAPES = buildShapes();

    public static void main(String[] args) throws IOException {
        Locale.setDefault(Locale.ROOT);
        if (args.length == 1 && args[0].equals("selfcheck")) {
            selfCheck();
        } else if (args.length == 3 && args[0].equals("correctness")) {
            correctness(Path.of(args[1]), Path.of(args[2]));
        } else if (args.length == 3 && args[0].equals("timing")) {
            timing(Integer.parseInt(args[1]), Path.of(args[2]));
        } else {
            throw new IllegalArgumentException("usage: selfcheck | correctness <csv> <trace-dir> | timing <fork> <csv>");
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

    private static String key(Config config) {
        return config.shape().name() + "-seed" + config.seed() + "-" + config.policy();
    }

    private static OptimizationConfig optimizationConfig(Config config) {
        return new OptimizationConfig(POPULATION, MAX_CYCLES, TOURNAMENT, CROSSOVER, MUTATION, config.seed(),
                EVALUATION_CAP);
    }

    private static <S> ReplacementPolicy<S> newPolicy(String policy) {
        return policy.equals("generational") ? new GenerationalReplacement<S>(ELITES) : new SteadyStateReplacement<S>();
    }

    private static double[] toPrimitive(List<Double> values) {
        var result = new double[values.size()];
        for (int i = 0; i < result.length; i++) {
            result[i] = values.get(i);
        }
        return result;
    }

    private static OptimizationProblem<List<Double>> legacyBase(Config config) {
        var shape = config.shape();
        if (shape.neural()) {
            return shape.neuralIndex() == 1
                    ? new NeuralNetworkWeightProblem(NEURAL_1_IN, NEURAL_1_TARGET, 1)
                    : new NeuralNetworkWeightProblem(NEURAL_2_IN, NEURAL_2_TARGET, 2);
        }
        return new ContinuousFunctionProblem(shape.dimensions(), -2, 2, shape.function());
    }

    private static OptimizationProblem<RealVector> typedBase(Config config) {
        var shape = config.shape();
        if (shape.neural()) {
            return shape.neuralIndex() == 1
                    ? new RealVectorNeuralNetworkProblem(NEURAL_1_IN, NEURAL_1_TARGET, 1)
                    : new RealVectorNeuralNetworkProblem(NEURAL_2_IN, NEURAL_2_TARGET, 2);
        }
        return new RealVectorContinuousProblem(shape.dimensions(), -2, 2, shape.function());
    }

    private static <S> Prepared<S> prepare(OptimizationProblem<S> problem, Function<S, double[]> coordinates,
                                           Config config) {
        return new Prepared<>(new GeneticAlgorithm(), problem, optimizationConfig(config), problem::crossover,
                problem::mutate, new TournamentParentSelection(TOURNAMENT), newPolicy(config.policy()), coordinates);
    }

    private static <S> Run correctnessRun(String arm, OptimizationProblem<S> base, Function<S, double[]> coordinates,
                                          Config config, boolean observed, Path traceDir) throws IOException {
        var recorder = new Recorder();
        var counting = new CountingProblem<>(base, coordinates, recorder);
        var p = prepare(counting, coordinates, config);
        OptimizationResult<S> result = observed
                ? p.runner().solveWithReplacement(p.problem(), p.config(), p.crossover(), p.mutation(),
                        p.selection(), p.policy(), recorder::observe)
                : p.runner().solveWithReplacement(p.problem(), p.config(), p.crossover(), p.mutation(),
                        p.selection(), p.policy());
        Outcome outcome = new Outcome(result.getGenerations(), result.getEvaluations(), result.getTerminationReason(),
                Double.doubleToRawLongBits(result.getBestFitness()),
                bits(p.coordinates().apply(result.getBestSolution())));
        byte[] traceBytes = canonicalTrace(recorder.trace);
        String traceSha = sha256Hex(traceBytes);
        if (traceDir != null) {
            Files.write(traceDir.resolve(key(config) + "-" + arm + (observed ? "-observed" : "-unobserved") + ".bin"),
                    traceBytes);
        }
        var counts = new Counts(recorder.randomSolutions, recorder.trace.size(), recorder.crossovers,
                recorder.mutations, recorder.solvedChecks, recorder.observerCallbacks);
        return new Run(key(config), arm, observed, outcome, List.copyOf(recorder.trace), traceSha, counts,
                List.copyOf(recorder.snapshots), recorder.probe());
    }

    private static void correctness(Path csv, Path traceDir) throws IOException {
        Files.createDirectories(traceDir);
        var keys = new HashSet<String>();
        var failures = new ArrayList<String>();
        int solves = 0;
        int groups = 0;
        try (var out = new PrintWriter(Files.newBufferedWriter(csv));
             var stats = new PrintWriter(Files.newBufferedWriter(traceDir.resolve("observed-stats.csv")))) {
            out.println("key,arm,observation,generations,evaluations,termination,fitness_bits,final_coordinate_sha256,"
                    + "trace_count,trace_sha256,random_solution_calls,evaluate_calls,crossover_calls,mutation_calls,"
                    + "solved_checks,observer_callbacks,rng_nextlong_hex,rng_gaussian_bits_hex,accounting,group_parity,"
                    + "final_coordinate_length,final_coordinate_bits_hex,expected_observer_callbacks");
            stats.println("key,arm,observation_index,completed_generations,evaluations,population_size,direction,"
                    + "best_bits_hex,worst_bits_hex,mean_bits_hex,sample_stddev_bits_hex");
            for (var config : configs()) {
                String key = key(config);
                check(keys.add(key), "duplicate configuration key " + key);
                var runs = List.of(
                        correctnessRun("legacy", legacyBase(config), RealVectorFamilyBenchmark::toPrimitive, config, false, traceDir),
                        correctnessRun("typed", typedBase(config), RealVector::toArray, config, false, traceDir),
                        correctnessRun("legacy", legacyBase(config), RealVectorFamilyBenchmark::toPrimitive, config, true, traceDir),
                        correctnessRun("typed", typedBase(config), RealVector::toArray, config, true, traceDir));
                solves += runs.size();
                groups++;
                var groupFailures = new ArrayList<String>();
                var probeSources = Collections.newSetFromMap(new IdentityHashMap<Object, Boolean>());
                for (var run : runs) {
                    probeSources.add(run.probe().source());
                }
                if (probeSources.size() != runs.size()) {
                    groupFailures.add("rng-probe Random not fresh across runs");
                }
                for (int i = 1; i < runs.size(); i++) {
                    for (String d : differences(runs.get(0), runs.get(i))) {
                        groupFailures.add(runs.get(0).label() + " vs " + runs.get(i).label() + ": " + d);
                    }
                }
                check(runs.get(2).observed() && runs.get(3).observed(), "observed variants misconfigured");
                for (String d : differences(runs.get(2), runs.get(3))) {
                    groupFailures.add("observed legacy vs typed: " + d);
                }
                var accountingFailures = new ArrayList<String>();
                for (var run : runs) {
                    accountingFailures.addAll(accounting(config, run));
                }
                failures.addAll(groupFailures);
                failures.addAll(accountingFailures);
                String groupParity = groupFailures.isEmpty() ? "PASS" : "FAIL";
                for (var run : runs) {
                    out.println(row(run, accounting(config, run).isEmpty() ? "PASS" : "FAIL", groupParity));
                }
                for (var run : List.of(runs.get(2), runs.get(3))) {
                    writeStats(stats, run);
                }
            }
            out.flush();
            stats.flush();
            check(!out.checkError(), "correctness CSV writer failed");
            check(!stats.checkError(), "observed-stats writer failed");
        }
        check(keys.size() == 48, "expected 48 configuration keys but found " + keys.size());
        check(solves == 192, "expected 192 correctness solves but ran " + solves);
        check(groups == 48, "expected 48 parity groups but ran " + groups);
        if (!failures.isEmpty()) {
            throw new AssertionError("correctness failures=" + failures.size() + " first=" + failures.get(0));
        }
        System.out.println("correctness keys=" + keys.size() + " solves=" + solves + " groups=" + groups
                + " parity=PASS accounting=PASS csv=" + csv);
    }

    private static void writeStats(PrintWriter stats, Run run) {
        for (int i = 0; i < run.snapshots().size(); i++) {
            Snapshot s = run.snapshots().get(i);
            stats.println(String.join(",", run.key(), run.arm(), Integer.toString(i),
                    Integer.toString(s.completedGenerations()), Long.toString(s.evaluations()),
                    Integer.toString(s.populationSize()), s.direction(), hex16(s.bestBits()),
                    hex16(s.worstBits()), hex16(s.meanBits()), hex16(s.sampleStdDevBits())));
        }
    }

    private static String hex16(long value) {
        return HexFormat.of().toHexDigits(value);
    }

    private static String coordinateBitsHex(long[] values) {
        var joined = new ArrayList<String>();
        for (long v : values) {
            joined.add(hex16(v));
        }
        return String.join(";", joined);
    }

    private static List<String> accounting(Config config, Run run) {
        var failures = new ArrayList<String>();
        Outcome o = run.outcome();
        long g = o.generations();
        long expected = config.policy().equals("generational")
                ? POPULATION + (POPULATION - ELITES) * g : POPULATION + g;
        if (o.evaluations() != expected) {
            failures.add(run.label() + " evaluations expected=" + expected + " actual=" + o.evaluations());
        }
        if (run.trace().size() != o.evaluations()) {
            failures.add(run.label() + " direct evaluate calls=" + run.trace().size() + " reported=" + o.evaluations());
        }
        if (o.evaluations() > EVALUATION_CAP) {
            failures.add(run.label() + " evaluations exceed cap " + EVALUATION_CAP);
        }
        Counts c = run.counts();
        long children = o.evaluations() - POPULATION;
        if (c.randomSolutions() != POPULATION) {
            failures.add(run.label() + " randomSolution expected=" + POPULATION + " actual=" + c.randomSolutions());
        }
        if (c.crossovers() != children || c.mutations() != children) {
            failures.add(run.label() + " crossover/mutation expected=" + children + " actual="
                    + c.crossovers() + "/" + c.mutations());
        }
        if (c.solvedChecks() != g + 1) {
            failures.add(run.label() + " solvedChecks expected=" + (g + 1) + " actual=" + c.solvedChecks());
        }
        long observerExpected = run.observed() ? g + 1 : 0;
        if (c.observerCallbacks() != observerExpected || run.snapshots().size() != observerExpected) {
            failures.add(run.label() + " observer expected=" + observerExpected + " actual=" + c.observerCallbacks());
        }
        return failures;
    }

    private static List<String> differences(Run a, Run b) {
        var d = new ArrayList<String>();
        Outcome x = a.outcome();
        Outcome y = b.outcome();
        if (x.generations() != y.generations()) d.add("generations " + x.generations() + " vs " + y.generations());
        if (x.evaluations() != y.evaluations()) d.add("evaluations " + x.evaluations() + " vs " + y.evaluations());
        if (x.reason() != y.reason()) d.add("termination " + x.reason() + " vs " + y.reason());
        if (x.fitnessBits() != y.fitnessBits()) d.add("final fitness bits differ");
        int c = firstBitDifference(x.coordinateBits(), y.coordinateBits());
        if (c >= 0) d.add("final coordinate index " + c + " bits differ");
        String t = traceDifference(a.trace(), b.trace());
        if (t != null) d.add(t);
        if (!a.traceSha256().equals(b.traceSha256())) d.add("trace sha256 differs");
        if (!a.counts().equalExceptObserver(b.counts())) d.add("non-observer callback counts differ");
        if (a.observed() && b.observed() && !a.snapshots().equals(b.snapshots())) d.add("statistics snapshots differ");
        if (!sameProbe(a.probe(), b.probe())) d.add("RNG probe differs");
        return d;
    }

    private static int firstBitDifference(long[] a, long[] b) {
        int n = Math.min(a.length, b.length);
        for (int i = 0; i < n; i++) {
            if (a[i] != b[i]) return i;
        }
        return a.length == b.length ? -1 : n;
    }

    private static String traceDifference(List<Event> a, List<Event> b) {
        if (a.size() != b.size()) return "trace event count " + a.size() + " vs " + b.size();
        for (int i = 0; i < a.size(); i++) {
            Event x = a.get(i);
            Event y = b.get(i);
            if (x.coordinates().length != y.coordinates().length) return "trace event " + i + " coordinate length differs";
            int j = firstBitDifference(bits(x.coordinates()), bits(y.coordinates()));
            if (j >= 0) return "trace event " + i + " coordinate " + j + " bits differ";
            if (x.fitnessBits() != y.fitnessBits()) return "trace event " + i + " fitness bits differ";
        }
        return null;
    }

    private static boolean sameProbe(Probe a, Probe b) {
        return a.algorithm().equals(b.algorithm()) && java.util.Arrays.equals(a.nextLongs(), b.nextLongs())
                && java.util.Arrays.equals(a.gaussianBits(), b.gaussianBits());
    }

    private static String row(Run run, String accounting, String groupParity) {
        Outcome o = run.outcome();
        Counts c = run.counts();
        return String.join(",", run.key(), run.arm(), run.observed() ? "observed" : "unobserved",
                Integer.toString(o.generations()), Long.toString(o.evaluations()), o.reason().name(),
                Long.toHexString(o.fitnessBits()), sha256Hex(longBytes(o.coordinateBits())),
                Integer.toString(run.trace().size()), run.traceSha256(),
                Long.toString(c.randomSolutions()), Long.toString(c.evaluations()), Long.toString(c.crossovers()),
                Long.toString(c.mutations()), Long.toString(c.solvedChecks()), Long.toString(c.observerCallbacks()),
                hex(run.probe().nextLongs()), hex(run.probe().gaussianBits()), accounting, groupParity,
                Integer.toString(o.coordinateBits().length), coordinateBitsHex(o.coordinateBits()),
                Long.toString(run.observed() ? o.generations() + 1L : 0L));
    }

    private static void timing(int fork, Path csv) throws IOException {
        var configs = configs();
        check(configs.size() == 48, "expected 48 configurations");
        try (var out = new PrintWriter(Files.newBufferedWriter(csv))) {
            out.println("fork,problem,shape,seed,policy,variant,repetition,order,warmup,population,cap,generations,"
                    + "evaluations,termination,fitness_bits,coordinate_length,coordinate_sha256,elapsed_ns");
            for (int c = 0; c < configs.size(); c++) {
                var config = configs.get(c);
                for (int rep = 0; rep < WARMUPS + MEASURED; rep++) {
                    boolean warmup = rep < WARMUPS;
                    int repetition = warmup ? rep : rep - WARMUPS;
                    boolean legacyFirst = ((c + rep + fork) % 2 == 0);
                    String order = legacyFirst ? "legacy-first" : "typed-first";
                    var legacyP = prepare(legacyBase(config), RealVectorFamilyBenchmark::toPrimitive, config);
                    var typedP = prepare(typedBase(config), RealVector::toArray, config);
                    Timed legacy;
                    Timed typed;
                    if (legacyFirst) {
                        legacy = timeOne(legacyP);
                        typed = timeOne(typedP);
                    } else {
                        typed = timeOne(typedP);
                        legacy = timeOne(legacyP);
                    }
                    check(sameOutcome(legacy.outcome(), typed.outcome()), "timing parity mismatch " + key(config));
                    check(legacy.elapsedNs() > 0 && typed.elapsedNs() > 0, "non-positive duration " + key(config));
                    long expected = config.policy().equals("generational")
                            ? POPULATION + (POPULATION - ELITES) * legacy.outcome().generations()
                            : POPULATION + legacy.outcome().generations();
                    check(legacy.outcome().evaluations() == expected && expected <= EVALUATION_CAP,
                            "timing accounting mismatch " + key(config));
                    out.println(timingRow(fork, config, "legacy", repetition, order, warmup, legacy));
                    out.println(timingRow(fork, config, "typed", repetition, order, warmup, typed));
                }
            }
            out.flush();
            check(!out.checkError(), "timing CSV writer failed");
        }
        System.out.println("timing fork=" + fork + " configs=" + configs.size() + " csv=" + csv);
    }

    /** Only the solve call sits between the clock reads; extraction and checks happen after the timer stops. */
    private static <S> Timed timeOne(Prepared<S> p) {
        long start = System.nanoTime();
        OptimizationResult<S> result = p.runner().solveWithReplacement(p.problem(), p.config(), p.crossover(),
                p.mutation(), p.selection(), p.policy());
        long elapsed = System.nanoTime() - start;
        Outcome outcome = new Outcome(result.getGenerations(), result.getEvaluations(), result.getTerminationReason(),
                Double.doubleToRawLongBits(result.getBestFitness()),
                bits(p.coordinates().apply(result.getBestSolution())));
        return new Timed(outcome, elapsed);
    }

    private static boolean sameOutcome(Outcome a, Outcome b) {
        return a.generations() == b.generations() && a.evaluations() == b.evaluations() && a.reason() == b.reason()
                && a.fitnessBits() == b.fitnessBits() && java.util.Arrays.equals(a.coordinateBits(), b.coordinateBits());
    }

    private static String timingRow(int fork, Config config, String variant, int repetition, String order,
                                    boolean warmup, Timed timed) {
        Outcome o = timed.outcome();
        return String.join(",", Integer.toString(fork), "real-vector-family", config.shape().name(),
                Long.toString(config.seed()), config.policy(), variant, Integer.toString(repetition), order,
                Boolean.toString(warmup), Integer.toString(POPULATION), Integer.toString(EVALUATION_CAP),
                Integer.toString(o.generations()), Long.toString(o.evaluations()), o.reason().name(),
                Long.toString(o.fitnessBits()), Integer.toString(o.coordinateBits().length),
                sha256Hex(longBytes(o.coordinateBits())), Long.toString(timed.elapsedNs()));
    }

    /** Canonical trace: per event index, coordinate length, raw coordinate bits, raw fitness bits (big-endian). */
    private static byte[] canonicalTrace(List<Event> trace) {
        long total = 0;
        for (Event e : trace) {
            total += 8 + 4 + 8L * e.coordinates().length + 8;
        }
        var buffer = ByteBuffer.allocate(Math.toIntExact(total));
        for (int i = 0; i < trace.size(); i++) {
            Event e = trace.get(i);
            buffer.putLong(i);
            buffer.putInt(e.coordinates().length);
            for (double v : e.coordinates()) {
                buffer.putLong(Double.doubleToRawLongBits(v));
            }
            buffer.putLong(e.fitnessBits());
        }
        return buffer.array();
    }

    private static long[] bits(double[] values) {
        long[] bits = new long[values.length];
        for (int i = 0; i < values.length; i++) {
            bits[i] = Double.doubleToRawLongBits(values[i]);
        }
        return bits;
    }

    private static byte[] longBytes(long[] values) {
        var buffer = ByteBuffer.allocate(values.length * Long.BYTES);
        for (long v : values) {
            buffer.putLong(v);
        }
        return buffer.array();
    }

    private static String sha256Hex(byte[] data) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    private static String hex(long[] values) {
        var joined = new ArrayList<String>();
        for (long v : values) {
            joined.add(Long.toHexString(v));
        }
        return String.join(" ", joined);
    }

    private static void selfCheck() throws IOException {
        var config = new Config(SHAPES.get(0), 42L, "generational");
        var base = correctnessRun("legacy", legacyBase(config), RealVectorFamilyBenchmark::toPrimitive, config, false, null);
        check(differences(base, base).isEmpty(), "positive control failed: identical runs reported differences");

        long plusZero = Double.doubleToRawLongBits(0.0);
        long minusZero = Double.doubleToRawLongBits(-0.0);
        var zeroA = new Run(base.key(), base.arm(), false, new Outcome(1, 1, TerminationReason.EVALUATION_BUDGET, 0L,
                new long[] {plusZero}), List.of(new Event(new double[] {0.0}, 0L)), base.traceSha256(), base.counts(),
                base.snapshots(), base.probe());
        var zeroB = new Run(zeroA.key(), zeroA.arm(), false, new Outcome(1, 1, TerminationReason.EVALUATION_BUDGET, 0L,
                new long[] {minusZero}), List.of(new Event(new double[] {-0.0}, 0L)), zeroA.traceSha256(),
                zeroA.counts(), zeroA.snapshots(), zeroA.probe());
        expectDetected("signed-zero final coordinate", differences(zeroA, zeroB));
        expectDetected("signed-zero trace coordinate", traceDifferenceList(zeroA.trace(), zeroB.trace()));

        var reversed = new ArrayList<>(base.trace());
        Collections.reverse(reversed);
        expectDetected("trace order", traceDifferenceList(base.trace(), reversed));

        var scored = new ArrayList<>(base.trace());
        Event first = scored.get(0);
        scored.set(0, new Event(first.coordinates(), first.fitnessBits() ^ 1L));
        expectDetected("trace fitness bit change", traceDifferenceList(base.trace(), scored));

        var extra = new Counts(base.counts().randomSolutions(), base.counts().evaluations(),
                base.counts().crossovers() + 1, base.counts().mutations(), base.counts().solvedChecks(), 0);
        var countChanged = new Run(base.key(), base.arm(), base.observed(), base.outcome(), base.trace(),
                base.traceSha256(), extra, base.snapshots(), base.probe());
        expectDetected("callback count mismatch", differences(base, countChanged));

        var altered = new Probe(base.probe().source(), base.probe().algorithm(),
                base.probe().nextLongs().clone(), base.probe().gaussianBits().clone());
        altered.nextLongs()[0] ^= 1L;
        var probeChanged = new Run(base.key(), base.arm(), base.observed(), base.outcome(), base.trace(),
                base.traceSha256(), base.counts(), base.snapshots(), altered);
        expectDetected("RNG probe mismatch", differences(base, probeChanged));
        System.out.println("selfcheck PASS: positive control and 6 detection checks");
    }

    private static List<String> traceDifferenceList(List<Event> a, List<Event> b) {
        String d = traceDifference(a, b);
        return d == null ? List.of() : List.of(d);
    }

    private static void expectDetected(String name, List<String> differences) {
        check(!differences.isEmpty(), "self-check failed to detect " + name);
        System.out.println("detected " + name + ": " + differences.get(0));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
