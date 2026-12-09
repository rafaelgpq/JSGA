import com.rafaelgpq.jsga.optimization.*;
import com.rafaelgpq.jsga.optimization.problems.*;
import com.rafaelgpq.jsga.optimization.replacement.*;
import com.rafaelgpq.jsga.optimization.selection.*;
import java.util.*;

/** Untimed diagnostic of actual survivor populations, not formal acceptance. */
public final class Phase11Diversity {
    static <S> void run(OptimizationProblem<S> problem, int n, int pop, long seed, int elites) {
        var config = new OptimizationConfig(pop,100,3,.9,1.0/n,seed,2000);
        var delegate = new GenerationalReplacement<S>(elites);
        List<String> rows = new ArrayList<>();
        ReplacementPolicy<S> observed = new ReplacementPolicy<>() {
            int generation;
            public int offspringCount(int size) { return delegate.offspringCount(size); }
            private void record(List<EvaluatedSolution<S>> slots) {
                var unique = new HashSet<S>();
                double best = Double.POSITIVE_INFINITY, worst = Double.NEGATIVE_INFINITY;
                for (var slot : slots) { unique.add(slot.solution()); best=Math.min(best,slot.fitness()); worst=Math.max(worst,slot.fitness()); }
                rows.add(String.format(Locale.ROOT,"%d,%d,%.17g,%.17g",generation,unique.size(),best,worst));
            }
            public List<EvaluatedSolution<S>> replace(List<EvaluatedSolution<S>> parents,List<EvaluatedSolution<S>> children,ObjectiveDirection direction,Random random) {
                if (generation==0) record(parents);
                var next=delegate.replace(parents,children,direction,random); generation++; record(next); return next;
            }
        };
        var ga=new GeneticAlgorithm();
        var selection=new TournamentParentSelection(3);
        var result=ga.solveWithReplacement(problem,config,problem::crossover,problem::mutate,selection,observed);
        var replay=ga.solveWithReplacement(problem,config,problem::crossover,problem::mutate,selection,delegate);
        if (!result.getBestSolution().equals(replay.getBestSolution()) || result.getBestFitness()!=replay.getBestFitness() || result.getEvaluations()!=replay.getEvaluations() || result.getGenerations()!=replay.getGenerations() || result.getTerminationReason()!=replay.getTerminationReason() || result.getEvaluations()>2000 || (!rows.isEmpty() && rows.size()!=result.getGenerations()+1)) throw new AssertionError("observer changed result");
        for (String row:rows) System.out.printf(Locale.ROOT,"%s,%d,%d,%d,%d,%s%n",problem.name(),n,pop,seed,elites,row);
        System.err.printf(Locale.ROOT,"%s,%d,%d,%d,%d,%d,%d,%s%n",problem.name(),n,pop,seed,elites,result.getGenerations(),result.getEvaluations(),result.getTerminationReason());
    }
    public static void main(String[] args) {
        System.out.println("problem,size,population,seed,elites,generation,unique,best_min,worst_max");
        System.err.println("problem,size,population,seed,elites,generations,evaluations,termination");
        for(int n:new int[]{32,128}) for(int pop:new int[]{20,80}) for(long seed=1;seed<=5;seed++) for(int elites:new int[]{0,1,4}) run(new OneMaxProblem(n),n,pop,seed,elites);
    }
}
