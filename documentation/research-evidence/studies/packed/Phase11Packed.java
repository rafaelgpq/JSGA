package com.rafaelgpq.jsga;
import com.rafaelgpq.jsga.diversity.*;
import com.rafaelgpq.jsga.model.*;
import com.rafaelgpq.jsga.init.*;
import com.rafaelgpq.jsga.evaluation.*;
import com.rafaelgpq.jsga.problem.*;
import com.rafaelgpq.jsga.recombine.crossover.*;
import com.rafaelgpq.jsga.recombine.mutation.*;
import java.util.*;

/** Untimed exploratory packed population diagnostics. */
public final class Phase11Packed {
 static String row(String mode,int n,int seed,int epoch,long eval,List<Individual> p,double historical,int stagnant) {
  Set<String> unique=new HashSet<>(); double h=0,e=0,best=Double.POSITIVE_INFINITY;
  for(var x:p){unique.add(Arrays.toString(x.getGene()));best=Math.min(best,x.getRawFitness());}
  for(int i=0;i<n;i++){int k=0;for(var x:p) k+=(x.getGene()[i/8] >>> (i%8))&1;double q=(double)k/p.size();h+=2.0*k*(p.size()-k)/(p.size()*(p.size()-1.0));if(q>0&&q<1)e-= (q*Math.log(q)+(1-q)*Math.log1p(-q))/Math.log(2);}
  return String.format(Locale.ROOT,"%s,%d,%d,%d,%d,%d,%.9f,%.9f,%.1f,%.1f,%d",mode,n,seed,epoch,eval,unique.size(),h/n,e/n,best,historical,stagnant);
 }
 static List<String> run(String mode,int n,int seed){
  var rows=new ArrayList<String>(); int size=20; long eval=0; double historical=Double.POSITIVE_INFINITY;int stagnant=0;
  if(mode.startsWith("persistent")){
   var runner=PersistentIslandRunner.random(new PersistentIslandRunner.Settings(size,n,4,seed,5,mode.endsWith("migration")?1:0,.5,.9,"bitflip",1.0/n));
   for(int epoch=0;epoch<=49;epoch++){var b=runner.snapshot();var p=b.islands().stream().flatMap(i->i.population().getAll().stream()).toList();eval=b.statistics().evaluations();double best=b.best().rawScore();if(best<historical){historical=best;stagnant=0;}else stagnant++;if(eval>1000)throw new AssertionError();rows.add(row(mode,n,seed,epoch,eval,p,historical,stagnant));if(epoch<49)runner.advance();}
  }else{
   var rng=new Random(seed);var p=PopulationFactory.create(size,n);new RandomInitializer(rng).initialize(p);
   Problem objective=mode.equals("deceptive")?(g,l)->{int score=0;for(int i=0;i<l;i+=4){int k=0;for(int j=0;j<4;j++)k+=(g[(i+j)/8] >>> ((i+j)%8))&1;score+=k==4?4:3-k;}return -score;}:new MaxOnesProblem();
   var evaluator=new FitnessEvaluator(g->objective.evaluate(g,n),null);eval=evaluator.evaluate(p);
   var crossover=new OnePointCrossover(n,rng);var mutation=new BitFlipMutation(1.0/n,n,rng);
   for(int epoch=0;epoch<=49;epoch++){double best=p.getAll().stream().mapToDouble(Individual::getRawFitness).min().orElseThrow();if(best<historical){historical=best;stagnant=0;}else stagnant++;if(eval>1000)throw new AssertionError();rows.add(row(mode,n,seed,epoch,eval,p.getAll(),historical,stagnant));if(epoch==49)break;
    if(mode.equals("consensus")){new CrowdingStrategy(n,.25,rng).apply(p,epoch);eval+=evaluator.evaluate(p);}
    else if(mode.equals("migration")){new IslandModelStrategy(4,5,1,n,size).apply(p,epoch);eval+=evaluator.evaluate(p);}
    else {var result=DeterministicCrowding.evolve(p,crossover,.9,mutation,objective,rng);p=result.survivors();eval+=result.evaluations();}
   }
  }return rows;
 }
 public static void main(String[] args){System.out.println("mode,bits,seed,epoch,evaluations,unique,hamming,entropy,best,historical,stagnant");for(String mode:List.of("deterministic","deceptive","consensus","migration","persistent-migration","persistent-control"))for(int n:new int[]{32,128})for(int seed=1;seed<=5;seed++){var a=run(mode,n,seed);if(!a.equals(run(mode,n,seed)))throw new AssertionError("replay");a.forEach(System.out::println);}}
}
