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
import com.rafaelgpq.jsga.optimization.replacement.SteadyStateReplacement;
import com.rafaelgpq.jsga.optimization.selection.TournamentParentSelection;
import com.rafaelgpq.jsga.representation.RealVector;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

/**
 * Public-JAR consumer for the real-vector family. Uses only public JSGA APIs; checks
 * fail with AssertionError. Not a training-success claim.
 */
public final class RealVectorFamilyExample {
    private static final long EXPECTED_GENERATIONS = 7;
    private static final long EXPECTED_EVALUATIONS = 13;

    private record Run(int generations, long evaluations, TerminationReason reason,
                       long fitnessBits, double[] coordinates) {}

    public static void main(String[] args) {
        var continuous = new RealVectorContinuousProblem(3, -2, 2, ContinuousFunctionProblem.Function.RASTRIGIN);
        var legacyContinuous = new ContinuousFunctionProblem(3, -2, 2, ContinuousFunctionProblem.Function.RASTRIGIN);
        var neural = new RealVectorNeuralNetworkProblem(new double[][] {{0}, {1}}, new double[][] {{.25}, {.75}}, 1);
        var legacyNeural = new NeuralNetworkWeightProblem(new double[][] {{0}, {1}}, new double[][] {{.25}, {.75}}, 1);

        var typedContinuousRun = typedRun(continuous, continuous::crossover, continuous::mutate, 3);
        var legacyContinuousRun = legacyRun(legacyContinuous, legacyContinuous::crossover, legacyContinuous::mutate, 3);
        var typedNeuralRun = typedRun(neural, neural::crossover, neural::mutate, 4);
        var legacyNeuralRun = legacyRun(legacyNeural, legacyNeural::crossover, legacyNeural::mutate, 4);

        System.out.println("continuous typed " + describe(typedContinuousRun));
        System.out.println("continuous legacy " + describe(legacyContinuousRun));
        System.out.println("neural typed " + describe(typedNeuralRun));
        System.out.println("neural legacy " + describe(legacyNeuralRun));
        System.out.println("note: recomputed fitness is an outside-budget check, not a runner evaluation");

        assertSameRun("continuous", typedContinuousRun, legacyContinuousRun);
        assertSameRun("neural", typedNeuralRun, legacyNeuralRun);
        assertSameRun("continuous-repeat", typedContinuousRun,
                typedRun(continuous, continuous::crossover, continuous::mutate, 3));
        assertSameRun("neural-repeat", typedNeuralRun,
                typedRun(neural, neural::crossover, neural::mutate, 4));

        conversionGate();
        System.out.println("RealVectorFamilyExample PASSED");
    }

    private static Run typedRun(OptimizationProblem<RealVector> problem, CrossoverOperator<RealVector> crossover,
                                MutationOperator<RealVector> mutation, int expectedLength) {
        return run(problem, crossover, mutation, RealVector::toArray, expectedLength);
    }

    private static Run legacyRun(OptimizationProblem<List<Double>> problem, CrossoverOperator<List<Double>> crossover,
                                 MutationOperator<List<Double>> mutation, int expectedLength) {
        return run(problem, crossover, mutation, RealVectorFamilyExample::toPrimitive, expectedLength);
    }

    private static <S> Run run(OptimizationProblem<S> problem, CrossoverOperator<S> crossover,
                               MutationOperator<S> mutation, Function<S, double[]> coordinates, int expectedLength) {
        var config = new OptimizationConfig(6, 20, 3, 1.0, .25, 42L, 13L);
        OptimizationResult<S> result = new GeneticAlgorithm().solveWithReplacement(problem, config,
                crossover, mutation, new TournamentParentSelection(3), new SteadyStateReplacement<S>());
        double[] values = coordinates.apply(result.getBestSolution());
        check(values.length == expectedLength, "Unexpected vector length " + values.length);
        check(Double.isFinite(result.getBestFitness()), "Fitness must be finite");
        check(result.getGenerations() == EXPECTED_GENERATIONS, "Expected 7 completed cycles");
        check(result.getEvaluations() == EXPECTED_EVALUATIONS, "Expected 13 direct evaluations");
        check(result.getTerminationReason() == TerminationReason.EVALUATION_BUDGET, "Expected EVALUATION_BUDGET");
        // Outside the runner budget: recomputes fitness from the returned coordinates.
        double recomputed = problem.evaluate(result.getBestSolution());
        check(Double.doubleToRawLongBits(recomputed) == Double.doubleToRawLongBits(result.getBestFitness()),
                "Recomputed fitness bits differ from result");
        return new Run(result.getGenerations(), result.getEvaluations(), result.getTerminationReason(),
                Double.doubleToRawLongBits(result.getBestFitness()), values);
    }

    private static void assertSameRun(String label, Run expected, Run actual) {
        check(Arrays.equals(bits(expected.coordinates), bits(actual.coordinates)), label + ": coordinate bits differ");
        check(expected.fitnessBits == actual.fitnessBits, label + ": fitness bits differ");
        check(expected.generations == actual.generations, label + ": generations differ");
        check(expected.evaluations == actual.evaluations, label + ": evaluations differ");
        check(expected.reason == actual.reason, label + ": termination differs");
    }

    private static String describe(Run run) {
        return "coords=" + Arrays.toString(run.coordinates) + " fitness=" + Double.longBitsToDouble(run.fitnessBits)
                + " G=" + run.generations + " E=" + run.evaluations + " reason=" + run.reason;
    }

    private static void conversionGate() {
        var mixed = new double[] {0.0, -0.0, Double.MIN_VALUE, -Double.MIN_VALUE,
                Double.MAX_VALUE, -Double.MAX_VALUE, 1.5, -2.25};
        var vector = RealVector.of(mixed);
        check(Arrays.equals(bits(mixed), bits(vector.toArray())), "array round trip lost bits");
        check(vector.equals(RealVector.copyOf(vector.toList())), "list round trip changed value");
        check(vector.hashCode() == RealVector.copyOf(vector.toList()).hashCode(), "hash inconsistent");
        check(!RealVector.of(0.0).equals(RealVector.of(-0.0)), "signed zeros must differ");
        check(RealVector.of().size() == 0 && RealVector.of().toArray().length == 0, "empty vector invalid");

        mixed[0] = 9.0;
        check(Double.doubleToRawLongBits(vector.get(0)) == Double.doubleToRawLongBits(0.0), "input array aliased");
        var output = vector.toArray();
        output[2] = 7.0;
        check(vector.get(2) == Double.MIN_VALUE, "output array aliased");

        var source = new ArrayList<>(List.of(1.0, -0.0, 2.5));
        var fromList = RealVector.copyOf(source);
        source.set(0, 99.0);
        check(fromList.get(0) == 1.0, "mutable input list aliased");
        var list = fromList.toList();
        expectThrows(UnsupportedOperationException.class, () -> list.set(0, 5.0));
        expectThrows(NullPointerException.class, () -> RealVector.of((double[]) null));
        expectThrows(NullPointerException.class, () -> RealVector.copyOf(null));
        expectThrows(NullPointerException.class, () -> RealVector.copyOf(Arrays.asList(1.0, null)));
        expectThrows(IllegalArgumentException.class, () -> RealVector.of(Double.NaN));
        expectThrows(IllegalArgumentException.class, () -> RealVector.of(Double.POSITIVE_INFINITY));
        System.out.println("conversion gate PASSED");
    }

    private static double[] toPrimitive(List<Double> values) {
        return values.stream().mapToDouble(Double::doubleValue).toArray();
    }

    private static long[] bits(double[] values) {
        return Arrays.stream(values).mapToLong(Double::doubleToRawLongBits).toArray();
    }

    private static void expectThrows(Class<? extends Throwable> type, Runnable action) {
        try {
            action.run();
        } catch (Throwable thrown) {
            if (type.isInstance(thrown)) return;
            throw new AssertionError("Expected " + type.getName() + " but got " + thrown, thrown);
        }
        throw new AssertionError("Expected " + type.getName());
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
