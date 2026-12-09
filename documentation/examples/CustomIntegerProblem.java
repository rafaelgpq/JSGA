import com.rafaelgpq.jsga.optimization.GeneticAlgorithm;
import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationConfig;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import java.util.Random;

/** Teaching example: maximize 100 - (x-7)^2 for integer x in [0, 15]. */
public final class CustomIntegerProblem implements OptimizationProblem<Integer> {
    public String name() { return "Integer hill"; }
    public ObjectiveDirection objectiveDirection() { return ObjectiveDirection.MAXIMIZE; }
    public Integer randomSolution(Random rng) { return rng.nextInt(16); }
    public double evaluate(Integer x) { return 100.0 - (x - 7) * (x - 7); }
    public Integer crossover(Integer a, Integer b, Random rng) {
        return rng.nextBoolean() ? a : b;
    }
    public Integer mutate(Integer x, double rate, Random rng) {
        return rng.nextDouble() < rate ? rng.nextInt(16) : x;
    }
    public boolean isSolved(double score) { return score == 100.0; }
    public static void main(String[] args) {
        var config = new OptimizationConfig(12, 40, 2, 0.8, 0.2, 42L, 100);
        var result = new GeneticAlgorithm().solve(new CustomIntegerProblem(), config);
        System.out.printf(java.util.Locale.ROOT, "x=%d score=%.0f evaluations=%d termination=%s%n",
                result.getBestSolution(), result.getBestFitness(), result.getEvaluations(),
                result.getTerminationReason());
        if (result.getBestSolution() != 7 || result.getBestFitness() != 100.0 || result.getEvaluations() > 100)
            throw new AssertionError("Fixture or budget changed");
    }
}
