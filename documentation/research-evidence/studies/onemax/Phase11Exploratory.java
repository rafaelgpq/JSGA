import com.rafaelgpq.jsga.optimization.*;
import com.rafaelgpq.jsga.optimization.problems.OneMaxProblem;
import java.util.List;

/** Non-timed diagnostic only; not a scientific acceptance protocol. */
public final class Phase11Exploratory {
    public static void main(String[] args) {
        System.out.println("length,population,seed,initial_ones,final_ones,evaluations,generations,termination");
        for (int length : new int[]{32, 128, 512}) {
            for (int population : new int[]{20, 80}) {
                for (long seed : new long[]{1, 2, 3, 4, 5}) {
                    var problem = new OneMaxProblem(length);
                    var ga = new GeneticAlgorithm();
                    var initial = ga.solve(problem, new OptimizationConfig(population, 0, 3, .9, 1.0/length, seed));
                    var config = new OptimizationConfig(population, 100, 3, .9, 1.0/length, seed, 2000);
                    var result = ga.solve(problem, config);
                    var replay = ga.solve(problem, config);
                    if (result.getEvaluations() > 2000 || result.getBestSolution().size() != length
                            || problem.evaluate(result.getBestSolution()) != result.getBestFitness()
                            || !result.getBestSolution().equals(replay.getBestSolution())
                            || result.getEvaluations() != replay.getEvaluations()
                            || result.getGenerations() != replay.getGenerations()
                            || result.getTerminationReason() != replay.getTerminationReason()
                            || result.getBestFitness() > initial.getBestFitness()) {
                        throw new AssertionError("diagnostic contract failed: " + length + "/" + population + "/" + seed);
                    }
                    System.out.printf("%d,%d,%d,%.0f,%.0f,%d,%d,%s%n", length,population,seed,-initial.getBestFitness(),-result.getBestFitness(),result.getEvaluations(),result.getGenerations(),result.getTerminationReason());
                }
            }
        }
    }
}
