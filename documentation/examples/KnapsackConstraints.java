import com.rafaelgpq.jsga.optimization.*;
import com.rafaelgpq.jsga.optimization.problems.KnapsackProblem;
import java.util.List;
import java.util.Locale;

/** Checks feasibility separately from the penalized score and enumerates a tiny oracle. */
public final class KnapsackConstraints {
    public static void main(String[] args) {
        int[] weights = {2,3,4,5}; double[] values = {3,4,5,8}; int capacity = 7;
        var problem = new KnapsackProblem(weights, values, capacity);
        var result = new GeneticAlgorithm().solve(problem, new OptimizationConfig(32,50,3,.9,.1,31));
        int weight = 0; double value = 0, optimum = 0;
        for(int i=0;i<weights.length;i++) if(result.getBestSolution().get(i)) {weight+=weights[i];value+=values[i];}
        for(int mask=0;mask<(1<<weights.length);mask++) {
            int w=0; double v=0;
            for(int i=0;i<weights.length;i++) if((mask&(1<<i))!=0){w+=weights[i];v+=values[i];}
            if(w<=capacity) optimum=Math.max(optimum,v);
        }
        if(weight>capacity || value!=optimum || result.getBestFitness()!=-value) throw new AssertionError("Fixture changed");
        System.out.printf(Locale.ROOT,"selected=%s weight=%d capacity=%d value=%.0f oracle=%.0f%n",result.getBestSolution(),weight,capacity,value,optimum);
    }
}
