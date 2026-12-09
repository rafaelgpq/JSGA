import com.rafaelgpq.jsga.optimization.*;
import com.rafaelgpq.jsga.optimization.problems.OneMaxProblem;
import com.rafaelgpq.jsga.optimization.replacement.*;
import com.rafaelgpq.jsga.optimization.selection.*;
import java.util.List;
import java.util.Locale;

/** Contrasts two survivor policies across seeds using equal direct evaluation caps. */
public final class PolicyComparison {
    public static void main(String[] args) {
        OneMaxProblem problem = new OneMaxProblem(64);
        GeneticAlgorithm ga = new GeneticAlgorithm();
        for (long seed : new long[]{17, 18, 19}) {
            var config = new OptimizationConfig(24, 500, 3, .9, 1.0 / 64, seed, 254);
            run(ga, problem, config, "generational", new GenerationalReplacement<>(1));
            run(ga, problem, config, "steady", new SteadyStateReplacement<>());
        }
    }
    private static void run(GeneticAlgorithm ga, OneMaxProblem problem, OptimizationConfig config,
                            String policy, ReplacementPolicy<List<Boolean>> replacement) {
        var result = ga.solveWithReplacement(problem, config, problem::crossover, problem::mutate,
                new LinearRankParentSelection(), replacement);
        if (result.getEvaluations() > config.getMaxEvaluations()) throw new AssertionError("Budget exceeded");
        if (problem.evaluate(result.getBestSolution()) != result.getBestFitness()) throw new AssertionError("Score mismatch");
        System.out.printf(Locale.ROOT, "seed=%d policy=%s ones=%.0f cycles=%d calls=%d stop=%s%n",
                config.getSeed(), policy, -result.getBestFitness(), result.getGenerations(),
                result.getEvaluations(), result.getTerminationReason());
    }
}
