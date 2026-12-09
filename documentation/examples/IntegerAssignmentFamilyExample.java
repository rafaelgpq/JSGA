import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationResult;
import com.rafaelgpq.jsga.optimization.TerminationReason;
import com.rafaelgpq.jsga.optimization.problems.BinPackingProblem;
import com.rafaelgpq.jsga.optimization.problems.GraphColoringProblem;
import com.rafaelgpq.jsga.optimization.problems.IntegerAssignmentBinPackingProblem;
import com.rafaelgpq.jsga.optimization.problems.IntegerAssignmentGraphColoringProblem;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.representation.IntegerAssignment;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.function.Supplier;

/**
 * Public-JAR consumer for the bounded integer assignment family. Uses only public JSGA APIs and
 * compiles against the built JAR alone. Checks fail with AssertionError (never Java assert).
 * Results are deterministic seeded characterization outputs, not optimality or speedup claims.
 */
public final class IntegerAssignmentFamilyExample {

    private static final int[] BIN_WEIGHTS = {7, 5, 9, 3, 6, 4, 8, 2, 5, 6};
    private static final int BIN_CAPACITY = 15;
    private static final long SEED = 42L;

    /** Literal results pinned from the sealed P8-F-R2 characterization test. */
    private record Expected(int[] solution, long fitnessBits, int generations, long evaluations,
                            TerminationReason reason) {}

    private static final Expected GRAPH_DEFAULT = new Expected(
            new int[] {1, 1, 1, 0, 0, 0, 3, 3, 3, 2, 2, 2}, 0x4010000000000000L, 10, 320, TerminationReason.SOLVED);
    private static final Expected GRAPH_BUDGET = new Expected(
            new int[] {1, 1, 1, 0, 3, 0, 3, 0, 3, 0, 2, 2}, 0x4057c00000000000L, 2, 88,
            TerminationReason.EVALUATION_BUDGET);
    private static final Expected BIN_DEFAULT = new Expected(
            new int[] {8, 8, 6, 8, 6, 3, 1, 3, 3, 1}, 0x4010000000000000L, 26, 784, TerminationReason.SOLVED);
    private static final Expected BIN_BUDGET = new Expected(
            new int[] {8, 3, 6, 8, 6, 9, 9, 3, 3, 4}, 0x4014000000000000L, 2, 88,
            TerminationReason.EVALUATION_BUDGET);

    /** Wraps a problem and counts direct evaluate calls made outside the runner. */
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

    public static void main(String[] args) {
        System.out.println("locale=" + java.util.Locale.getDefault());

        checkRun("graph-typed-default", GRAPH_DEFAULT, () -> typedGraph(), 0);
        checkRun("graph-legacy-default", GRAPH_DEFAULT, () -> legacyGraph(), 0);
        checkRun("graph-typed-budget", GRAPH_BUDGET, () -> typedGraph(), 100);
        checkRun("graph-legacy-budget", GRAPH_BUDGET, () -> legacyGraph(), 100);
        checkRun("bin-typed-default", BIN_DEFAULT, () -> typedBins(), 0);
        checkRun("bin-legacy-default", BIN_DEFAULT, () -> legacyBins(), 0);
        checkRun("bin-typed-budget", BIN_BUDGET, () -> typedBins(), 100);
        checkRun("bin-legacy-budget", BIN_BUDGET, () -> legacyBins(), 100);

        conversionGate();
        contractGate();
        defensiveCopyGate();
        System.out.println("IntegerAssignmentFamilyExample PASSED");
    }

    private static OptimizationProblem<IntegerAssignment> typedGraph() {
        return new IntegerAssignmentGraphColoringProblem(12, k3333Edges());
    }

    private static OptimizationProblem<List<Integer>> legacyGraph() {
        return new GraphColoringProblem(12, k3333Edges());
    }

    private static OptimizationProblem<IntegerAssignment> typedBins() {
        return new IntegerAssignmentBinPackingProblem(BIN_WEIGHTS, BIN_CAPACITY);
    }

    private static OptimizationProblem<List<Integer>> legacyBins() {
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

    /** Runs a fresh seeded GA and compares every observable result field with the pinned literal. */
    private static <S> void checkRun(String label, Expected expected, Supplier<OptimizationProblem<S>> factory,
                                     long maxEvaluations) {
        CountingProblem<S> problem = new CountingProblem<>(factory.get());
        OptimizationConfig config = new OptimizationConfig(30, 60, 3, 0.8, 0.1, SEED, maxEvaluations);
        OptimizationResult<S> result = new GeneticAlgorithm().solve(problem, config,
                problem::crossover, problem::mutate, new TournamentParentSelection(3));

        S best = result.getBestSolution();
        int[] solution = best instanceof IntegerAssignment typed
                ? typed.toArray()
                : ((List<?>) best).stream().mapToInt(v -> (Integer) v).toArray();
        long bits = Double.doubleToRawLongBits(result.getBestFitness());
        System.out.println(label + " solution=" + Arrays.toString(solution)
                + " bits=" + Long.toHexString(bits) + " G=" + result.getGenerations()
                + " E=" + result.getEvaluations() + " reason=" + result.getTerminationReason()
                + " directCalls=" + problem.directEvaluations);

        require(Arrays.equals(expected.solution(), solution), label + " solution");
        require(expected.fitnessBits() == bits, label + " fitness bits");
        require(expected.generations() == result.getGenerations(), label + " generations");
        require(expected.evaluations() == result.getEvaluations(), label + " evaluations");
        require(expected.reason() == result.getTerminationReason(), label + " reason");
        require(problem.directEvaluations == result.getEvaluations(), label + " direct evaluation count");
        // Recomputed objective is an outside-budget check, not a runner evaluation (delegate bypasses the counter).
        require(Double.doubleToRawLongBits(problem.delegate.evaluate(best)) == bits, label + " recomputed fitness");
    }

    private static void conversionGate() {
        IntegerAssignment value = IntegerAssignment.of(4, 0, 1, 2, 3);
        require(value.size() == 4, "size");
        require(value.upperBoundExclusive() == 4, "bound");
        require(value.get(2) == 2, "get");
        require(Arrays.equals(value.toArray(), new int[] {0, 1, 2, 3}), "array round trip");
        require(value.toList().equals(List.of(0, 1, 2, 3)), "list round trip");
        require(IntegerAssignment.copyOf(4, value.toList()).equals(value), "list copy equality");

        int[] copy = value.toArray();
        copy[0] = 3;
        require(value.get(0) == 0, "defensive array copy");
        requireThrows(() -> value.toList().add(9), UnsupportedOperationException.class, "immutable list");

        IntegerAssignment repeated = IntegerAssignment.of(4, 2, 2, 2, 2);
        require(repeated.size() == 4 && repeated.get(3) == 2, "repeated values preserved");
        require(Arrays.equals(repeated.toArray(), new int[] {2, 2, 2, 2}), "repeated array round trip");
        require(IntegerAssignment.copyOf(4, repeated.toList()).equals(repeated), "repeated list round trip");
        require(!IntegerAssignment.of(4, 1, 2).equals(IntegerAssignment.of(4, 2, 1)), "order-sensitive equality");
        require(!IntegerAssignment.of(4, 1, 2).equals(IntegerAssignment.of(5, 1, 2)), "bound-sensitive equality");
        require(IntegerAssignment.of(4, 1, 2).equals(IntegerAssignment.of(4, 1, 2)), "domain equality");
        require(IntegerAssignment.of(4, 1, 2).hashCode() == IntegerAssignment.of(4, 1, 2).hashCode(), "hash");
        System.out.println("conversion gate passed");
    }

    private static void contractGate() {
        requireThrows(() -> IntegerAssignment.of(0, 0), IllegalArgumentException.class, "invalid bound");
        requireThrows(() -> IntegerAssignment.of(4), IllegalArgumentException.class, "empty");
        requireThrows(() -> IntegerAssignment.copyOf(4, null), NullPointerException.class, "null list");
        requireThrows(() -> IntegerAssignment.copyOf(4, Arrays.asList(1, null)), NullPointerException.class, "null element");
        requireThrows(() -> IntegerAssignment.of(4, 4), IllegalArgumentException.class, "out of range high");
        requireThrows(() -> IntegerAssignment.of(4, -1), IllegalArgumentException.class, "out of range low");

        var graph = new IntegerAssignmentGraphColoringProblem(12, k3333Edges());
        requireThrows(() -> graph.evaluate(IntegerAssignment.of(5, new int[12])),
                IllegalArgumentException.class, "graph bound mismatch");
        requireThrows(() -> graph.evaluate(IntegerAssignment.of(4, new int[11])),
                IllegalArgumentException.class, "graph size mismatch");
        requireThrows(() -> graph.evaluate(null), NullPointerException.class, "graph null assignment");
        requireThrows(() -> graph.crossover(IntegerAssignment.of(4, new int[12]), IntegerAssignment.of(4, new int[11]),
                new Random(SEED)), IllegalArgumentException.class, "graph crossover length mismatch");
        requireThrows(() -> graph.mutate(IntegerAssignment.of(4, new int[12]), 1.5, new Random(SEED)),
                IllegalArgumentException.class, "graph invalid mutation rate");
        requireThrows(() -> graph.randomSolution(null), NullPointerException.class, "graph null random");

        var bins = new IntegerAssignmentBinPackingProblem(BIN_WEIGHTS, BIN_CAPACITY);
        requireThrows(() -> bins.evaluate(IntegerAssignment.of(10, new int[9])),
                IllegalArgumentException.class, "bin size mismatch");
        requireThrows(() -> bins.evaluate(IntegerAssignment.of(9, new int[10])),
                IllegalArgumentException.class, "bin bound mismatch");
        requireThrows(() -> bins.crossover(IntegerAssignment.of(10, new int[10]), IntegerAssignment.of(10, new int[9]),
                new Random(SEED)), IllegalArgumentException.class, "bin crossover length mismatch");
        requireThrows(() -> bins.mutate(IntegerAssignment.of(9, new int[10]), 0.1, new Random(SEED)),
                IllegalArgumentException.class, "bin mutate bound mismatch");
        requireThrows(() -> bins.mutate(IntegerAssignment.of(10, new int[10]), Double.NaN, new Random(SEED)),
                IllegalArgumentException.class, "bin non-finite mutation rate");
        requireThrows(() -> bins.randomSolution(null), NullPointerException.class, "bin null random");
        System.out.println("contract gate passed");
    }

    /** Constructor inputs are copied by the legacy consumers, so later caller mutation must not change results. */
    private static void defensiveCopyGate() {
        int[] weights = BIN_WEIGHTS.clone();
        var bins = new IntegerAssignmentBinPackingProblem(weights, BIN_CAPACITY);
        weights[0] = 15;
        Arrays.fill(weights, 1);
        IntegerAssignment sample = IntegerAssignment.of(10, BIN_DEFAULT.solution());
        require(bins.evaluate(sample) == Double.longBitsToDouble(BIN_DEFAULT.fitnessBits()),
                "bin constructor copy isolates caller array");

        List<GraphColoringProblem.Edge> edges = k3333Edges();
        var graph = new IntegerAssignmentGraphColoringProblem(12, edges);
        edges.clear();
        IntegerAssignment coloring = IntegerAssignment.of(4, GRAPH_DEFAULT.solution());
        require(graph.evaluate(coloring) == Double.longBitsToDouble(GRAPH_DEFAULT.fitnessBits()),
                "graph constructor copy isolates caller edge list");
        System.out.println("defensive copy gate passed");
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
    }

    private static void requireThrows(Runnable action, Class<? extends Throwable> type, String message) {
        try {
            action.run();
        } catch (Throwable thrown) {
            if (type.isInstance(thrown)) {
                return;
            }
            throw new AssertionError("FAILED: " + message + " threw " + thrown, thrown);
        }
        throw new AssertionError("FAILED: " + message + " did not throw");
    }
}
