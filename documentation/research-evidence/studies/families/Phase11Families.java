import com.rafaelgpq.jsga.optimization.*;
import com.rafaelgpq.jsga.optimization.problems.*;
import java.util.*;

/** Untimed exploratory diagnostics; not qualification or scientific acceptance. */
public final class Phase11Families {
    private static <S> void run(String family, int size, OptimizationProblem<S> problem, double optimum) {
        for (int population : new int[]{20, 80}) {
            for (long seed : new long[]{1, 2, 3, 4, 5}) {
                var ga = new GeneticAlgorithm();
                var initial = ga.solve(problem, new OptimizationConfig(population, 0, 3, .9, 1.0/size, seed));
                var config = new OptimizationConfig(population, 100, 3, .9, 1.0/size, seed, 2000);
                var result = ga.solve(problem, config);
                var replay = ga.solve(problem, config);
                double score = result.getBestFitness();
                if (!Double.isFinite(score) || score < optimum - 1e-9 || score > initial.getBestFitness()
                        || problem.evaluate(result.getBestSolution()) != score || result.getEvaluations() > 2000
                        || !result.getBestSolution().equals(replay.getBestSolution())
                        || score != replay.getBestFitness() || result.getEvaluations() != replay.getEvaluations()
                        || result.getGenerations() != replay.getGenerations()
                        || result.getTerminationReason() != replay.getTerminationReason()) {
                    throw new AssertionError(family + "/" + size + "/" + seed);
                }
                System.out.printf(Locale.ROOT, "%s,%d,%d,%d,%.17g,%.17g,%.17g,%d,%d,%s%n", family,size,population,seed,initial.getBestFitness(),score,optimum,result.getEvaluations(),result.getGenerations(),result.getTerminationReason());
            }
        }
    }
    public static void main(String[] args) {
        System.out.println("family,size,population,seed,initial,final,optimum,evaluations,generations,termination");
        for (int n : new int[]{8,16,32}) {
            var cities = new ArrayList<TspProblem.City>();
            var edges = new ArrayList<GraphColoringProblem.Edge>();
            for (int i=0;i<n;i++) {
                double angle = 2*Math.PI*i/n;
                cities.add(new TspProblem.City(Math.cos(angle),Math.sin(angle)));
                edges.add(new GraphColoringProblem.Edge(i,(i+1)%n));
            }
            run("permutation",n,new PermutationTspProblem(cities),2*n*Math.sin(Math.PI/n));
            run("real-vector",n,new RealVectorContinuousProblem(n,-5,5,ContinuousFunctionProblem.Function.SPHERE),0);
            run("integer-assignment",n,new IntegerAssignmentGraphColoringProblem(n,edges),2);
        }
    }
}
