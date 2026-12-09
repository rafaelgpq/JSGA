package com.rafaelgpq.jsga;

import java.util.*;
import com.rafaelgpq.jsga.core.Recombination;
import com.rafaelgpq.jsga.diversity.DeterministicCrowding;
import com.rafaelgpq.jsga.evaluation.FitnessEvaluator;
import com.rafaelgpq.jsga.init.ManualInitializer;
import com.rafaelgpq.jsga.model.*;
import com.rafaelgpq.jsga.problem.Problem;
import com.rafaelgpq.jsga.random.StatefulRandom;
import com.rafaelgpq.jsga.recombine.crossover.CrossoverFactory;
import com.rafaelgpq.jsga.recombine.mutation.MutationFactory;
import com.rafaelgpq.jsga.selection.SelectionFactory;
import com.rafaelgpq.jsga.elitism.ElitismHandler;
import com.rafaelgpq.jsga.util.DebugUtils;

/** Exploratory fixed-evaluation audit, no production modifications or timing claims. */
public final class SelectionAudit {
    private static final int BUDGET = 4096;
    private static final int BLOCK = 5;
    private static final int[] COST = {1, 2, 3, 4, 5, 0};
    private static final class Trap implements Problem {
        int calls, best = Integer.MAX_VALUE;
        @Override public double evaluate(byte[] gene, int length) {
            int score = 0;
            for (int i = 0; i < length; i += BLOCK) {
                int ones = 0;
                for (int j = i; j < i + BLOCK; j++) ones += (gene[j / 8] >>> (j % 8)) & 1;
                score += COST[ones];
            }
            calls++;
            best = Math.min(best, score);
            return score;
        }
    }
    private static int oracle(String gene) {
        int result = 0;
        for (int i = 0; i < gene.length(); i += BLOCK) {
            int ones = (int) gene.substring(i, i + BLOCK).chars().filter(c -> c == '1').count();
            result += ones == BLOCK ? 0 : ones + 1;
        }
        return result;
    }
    private static List<String> initialize(int n, int size, long seed) {
        var rng = new Random(seed);
        List<String> genes = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            var gene = new StringBuilder(n);
            for (int j = 0; j < n; j++) gene.append(rng.nextBoolean() ? '1' : '0');
            genes.add(gene.toString());
        }
        return genes;
    }
    private static void observe(int n, int size, long seed, String mode, int epoch, int count, Trap objective, Population pop) {
        if (count != size * (epoch + 1) || objective.calls != count || pop.size() != size) throw new AssertionError("budget/population");
        int best = Integer.MAX_VALUE, optima = 0, localTraps = 0;
        long pairs = 0, total = 0;
        Set<String> unique = new HashSet<>();
        int[] ones = new int[n];
        for (Individual member : pop.getAll()) {
            String gene = DebugUtils.toBinaryString(member.getGene(), n);
            int score = oracle(gene);
            if (member.needsEvaluation() || member.getRawFitness() != score || member.getFitness() != score || gene.length() != n) throw new AssertionError("cache");
            best = Math.min(best, score);
            total += score;
            if (score == 0) optima++;
            if (gene.indexOf('1') < 0) localTraps++;
            unique.add(gene);
            for (int j = 0; j < n; j++) if (gene.charAt(j) == '1') ones[j]++;
        }
        for (int value : ones) pairs += (long) value * (size - value);
        if (objective.best > best) throw new AssertionError("best-ever");
        System.out.printf(Locale.ROOT, "%d,%d,%d,%s,%d,%d,%d,%d,%d,%.9f,%d,%.9f,%d%n", n,size,seed,mode,epoch,count,objective.best,best,optima,total/(double)size,unique.size(),2.0*pairs/(size*(size-1.0)*n),localTraps);
    }
    public static void main(String[] args) {
        System.out.println("length,population,seed,mode,epoch,evaluations,best_ever,best_survivor,optima,mean,unique,hamming,all_zero");
        for (int n : new int[]{20,80,160}) for (int size : new int[]{32,128}) for (long seed=11; seed<=15; seed++) {
            List<String> genes = initialize(n,size,seed);
            for (String kind : List.of("tournament","roulette","rank","sus")) for (boolean elite : new boolean[]{false,true}) {
                String mode=kind+(elite?"-elite":"-plain");
                var rng = new StatefulRandom(seed);
                Population pop=PopulationFactory.create(size,n), scratch=PopulationFactory.create(size,n);
                new ManualInitializer(genes).initialize(pop);
                Trap objective=new Trap();
                var evaluator = new FitnessEvaluator(g -> objective.evaluate(g,n),null);
                int count=evaluator.evaluate(pop);
                var crossover=CrossoverFactory.create("onepoint",n,rng);
                var mutation=MutationFactory.create("bitflip",.01,n,false,rng);
                var recombination=new Recombination(rng);
                recombination.configure(crossover,.8,mutation);
                var selector=SelectionFactory.create(kind,2.0/size);
                var elitism=new ElitismHandler(elite);
                for (int epoch=0;;epoch++) {
                    observe(n,size,seed,mode,epoch,count,objective,pop);
                    if (count==BUDGET) break;
                    if (count>BUDGET-size) throw new AssertionError("budget overshoot");
                    double oldBest=pop.getBestIndividual().getFitness();
                    selector.select(pop,scratch,rng);
                    recombination.apply(scratch,epoch,Integer.MAX_VALUE);
                    for (Individual member:scratch.getAll()) member.setNeedsEvaluation(true);
                    count+=evaluator.evaluate(scratch);
                    // Production handler logs injections to stdout; retain CSV integrity.
                    var stdout=System.out;
                    try { System.setOut(System.err); elitism.apply(pop,scratch); }
                    finally { System.setOut(stdout); }
                    if (elite && scratch.getBestIndividual().getFitness()>oldBest) throw new AssertionError("elite lost");
                    Population swap=pop;pop=scratch;scratch=swap;
                }
            }
        }
    }
}
