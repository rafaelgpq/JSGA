import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.problems.OneMaxProblem;

/** A minimal, repeatable optimization using only the library's public API. */
public final class FirstOptimization {
    public static void main(String[] args) {
        var problem = new OneMaxProblem(24);
        var config = new OptimizationConfig(80, 150, 3, 0.9, 0.04, 12345L);
        var result = new GeneticAlgorithm().solve(problem, config);
        System.out.printf(java.util.Locale.ROOT,
                "ones=%d generations=%d evaluations=%d termination=%s%n",
                (int) -result.getBestFitness(), result.getGenerations(),
                result.getEvaluations(), result.getTerminationReason());
        if (result.getBestFitness() != -24) throw new AssertionError("Seeded fixture changed");
    }
}
