import com.rafaelgpq.jsga.optimization.*;
import com.rafaelgpq.jsga.optimization.problems.*;
import com.rafaelgpq.jsga.optimization.operator.permutation.*;
import com.rafaelgpq.jsga.representation.Permutation;
import java.util.List;
import java.util.Locale;

/** Uses a square with a known closed-tour optimum of four distance units. */
public final class PermutationTour {
    public static void main(String[] args) {
        var cities = List.of(new TspProblem.City(0,0), new TspProblem.City(1,0),
                new TspProblem.City(1,1), new TspProblem.City(0,1));
        var problem = new PermutationTspProblem(cities, TspProblem.LocalSearch.NONE,
                new PartiallyMappedCrossover(), new SwapMutation());
        var result = new GeneticAlgorithm().solve(problem, new OptimizationConfig(32, 30, 3, .9, .15, 29));
        Permutation tour = result.getBestSolution();
        if (!tour.hasSameElementsAs(Permutation.of(0,1,2,3))) throw new AssertionError("Invalid city universe");
        if (Math.abs(problem.evaluate(tour)-4.0) > 1e-12) throw new AssertionError("Square optimum not reproduced");
        System.out.printf(Locale.ROOT, "tour=%s distance=%.2f calls=%d%n", tour, result.getBestFitness(), result.getEvaluations());
    }
}
