package com.rafaelgpq.jsga;
import java.util.*;
import com.rafaelgpq.jsga.model.*;
import com.rafaelgpq.jsga.init.*;
import com.rafaelgpq.jsga.evaluation.*;
import com.rafaelgpq.jsga.problem.*;
import com.rafaelgpq.jsga.random.*;
import com.rafaelgpq.jsga.selection.*;
import com.rafaelgpq.jsga.core.*;
import com.rafaelgpq.jsga.recombine.crossover.*;
import com.rafaelgpq.jsga.recombine.mutation.*;
import com.rafaelgpq.jsga.diversity.*;
import com.rafaelgpq.jsga.util.*;
public class EqualAudit {
 static final int P=32,B=1024;
 static void emit(int n,long seed,String mode,int epoch,int eval,int best,List<Individual> members){long d=0;var gs=new ArrayList<String>();for(var m:members){String g=DebugUtils.toBinaryString(m.getGene(),n);if(m.needsEvaluation()||m.getRawFitness()!=-g.chars().filter(c->c=='1').count())throw new AssertionError("cache");gs.add(g);}for(int j=0;j<n;j++){long ones=0;for(String g:gs)if(g.charAt(j)=='1')ones++;d+=ones*(P-ones);}System.out.printf(Locale.ROOT,"%d,%d,%s,%d,%d,%d,%d,%.9f%n",n,seed,mode,epoch,eval,best,new HashSet<>(gs).size(),2.0*d/(P*(P-1.0)*n));}
 public static void main(String[] args){System.out.println("length,seed,mode,epoch,evaluations,best,unique,hamming");for(int n:new int[]{32,128})for(long seed:new long[]{42,773,1234,2026,9876}){var init=new Random(seed);var genes=new ArrayList<String>();for(int i=0;i<P;i++){var s=new StringBuilder();for(int j=0;j<n;j++)s.append(init.nextBoolean()?'1':'0');genes.add(s.toString());}for(String mode:new String[]{"single","crowding","island-none","island-1-5","island-2-2"}){
 if(mode.startsWith("island")){int migration=mode.equals("island-none")?0:mode.equals("island-1-5")?1:2;int interval=migration==2?2:5;var r=PersistentIslandRunner.manual(new PersistentIslandRunner.Settings(P,n,4,seed,interval,migration,.25,.8,"bitflip",.01),genes);for(int e=0;e<=1000;e++){var b=r.snapshot();int count=Math.toIntExact(b.statistics().evaluations());if(count>B)throw new AssertionError("budget");var ms=new ArrayList<Individual>();for(var i:b.islands())ms.addAll(i.population().getAll());emit(n,seed,mode,e,count,b.best().rawScore(),ms);if(count>B-P)break;if(e==1000)throw new AssertionError("epoch cap");r.advance();}continue;}
 var rng=new StatefulRandom(seed);var p=PopulationFactory.create(P,n);var q=PopulationFactory.create(P,n);new ManualInitializer(genes).initialize(p);var obj=new MaxOnesProblem();var evaluator=new FitnessEvaluator(g->obj.evaluate(g,n),null);int count=evaluator.evaluate(p),best=0;var cross=CrossoverFactory.create("onepoint",n,rng);var mut=MutationFactory.create("bitflip",.01,n,false,rng);var rec=new Recombination(rng);rec.configure(cross,.8,mut);var sel=new TournamentSelector(.25);for(int e=0;e<=1000;e++){for(var m:p.getAll())best=Math.min(best,(int)m.getRawFitness());emit(n,seed,mode,e,count,best,p.getAll());if(count>B-P)break;if(e==1000)throw new AssertionError("epoch cap");if(mode.equals("crowding")){var result=DeterministicCrowding.evolve(p,cross,.8,mut,obj,rng);p=result.survivors();count+=result.evaluations();}else{sel.select(p,q,rng);rec.apply(q,e,Integer.MAX_VALUE);count+=evaluator.evaluate(q);var tmp=p;p=q;q=tmp;}}
 }}}}
