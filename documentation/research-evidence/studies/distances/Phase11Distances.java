import com.rafaelgpq.jsga.optimization.*;
import com.rafaelgpq.jsga.optimization.problems.*;
import com.rafaelgpq.jsga.optimization.replacement.*;
import com.rafaelgpq.jsga.optimization.selection.*;
import java.util.*;

/** Untimed diagnostic of actual survivor populations, not formal acceptance. */
public final class Phase11Distances {
    static void run(OptimizationProblem<List<Boolean>> problem, int n, int pop, long seed, int elites) {
        var config = new OptimizationConfig(pop,2000,3,.9,1.0/n,seed,2000);
        ReplacementPolicy<List<Boolean>> delegate = elites < 0 ? new SteadyStateReplacement<>() : new GenerationalReplacement<>(elites);
        List<String> rows = new ArrayList<>();
        ReplacementPolicy<List<Boolean>> observed = new ReplacementPolicy<>() {
            int generation;
            double historical = Double.POSITIVE_INFINITY;
            int stagnant;
            public int offspringCount(int size) { return delegate.offspringCount(size); }
            private void record(List<EvaluatedSolution<List<Boolean>>> slots) {
                var unique = new HashSet<List<Boolean>>();
                double best = Double.POSITIVE_INFINITY, worst = Double.NEGATIVE_INFINITY;
                for (var slot : slots) { unique.add(slot.solution()); best=Math.min(best,slot.fitness()); worst=Math.max(worst,slot.fitness()); }
                double hamming=0, entropy=0;
                for(int locus=0;locus<n;locus++) {
                    int ones=0; for(var slot:slots) if(slot.solution().get(locus)) ones++;
                    double p=(double)ones/slots.size();
                    hamming += 2.0*ones*(slots.size()-ones)/(slots.size()*(slots.size()-1.0));
                    if(p>0 && p<1) entropy -= (p*Math.log(p)+(1-p)*Math.log(1-p))/Math.log(2);
                }
                if(best<historical) { historical=best; stagnant=0; } else stagnant++;
                long evaluations=pop+(long)generation*delegate.offspringCount(pop);
                rows.add(String.format(Locale.ROOT,"%d,%d,%.17g,%.17g,%.17g,%.17g,%d,%d",generation,unique.size(),best,worst,hamming/n,entropy/n,stagnant,evaluations));
            }
            public List<EvaluatedSolution<List<Boolean>>> replace(List<EvaluatedSolution<List<Boolean>>> parents,List<EvaluatedSolution<List<Boolean>>> children,ObjectiveDirection direction,Random random) {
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
        System.out.println("problem,size,population,seed,elites,generation,unique,best_min,worst_max,hamming,entropy,stagnant_cycles,evaluations");
        System.err.println("problem,size,population,seed,elites,generations,evaluations,termination");
        for(int n:new int[]{32,128}) for(int pop:new int[]{20,80}) for(long seed=1;seed<=5;seed++) for(int elites:new int[]{-1,0,1,4}) run(new OneMaxProblem(n),n,pop,seed,elites);
    }
}
