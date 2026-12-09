package com.rafaelgpq.jsga;

import java.nio.file.*;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.*;
import com.rafaelgpq.jsga.util.DebugUtils;

/** Functional scalability/restart audit. No timing or fixed-budget comparison. */
public final class IslandRestartAudit {
    static void validate(PersistentIslandRunner.Boundary b, PersistentIslandRunner.Settings s) {
        long eval=0, sum=0; int members=0, min=0, max=Integer.MIN_VALUE;
        for (var island:b.islands()) {
            if(island.population().size()!=s.islandSize(island.id())) throw new AssertionError("partition");
            long local=0; int localMin=0, localMax=Integer.MIN_VALUE;
            for(var m:island.population().getAll()) {
                String g=DebugUtils.toBinaryString(m.getGene(),s.geneLength());
                int score=-(int)g.chars().filter(c->c=='1').count();
                if(g.length()!=s.geneLength() || m.needsEvaluation() || m.getRawFitness()!=score || m.getFitness()!=score) throw new AssertionError("fitness oracle");
                local+=score; localMin=Math.min(localMin,score); localMax=Math.max(localMax,score); members++;
            }
            var st=island.statistics();
            if(st.scoreSum()!=local || st.minimum()!=localMin || st.maximum()!=localMax || st.size()!=island.population().size() || st.evaluations()<st.size() || st.evaluations()>(long)st.size()*(b.completedEpoch()+1)) throw new AssertionError("local counters");
            eval+=st.evaluations(); sum+=local; min=Math.min(min,localMin); max=Math.max(max,localMax);
        }
        var st=b.statistics();
        if(members!=s.populationSize() || st.size()!=members || st.evaluations()!=eval || st.scoreSum()!=sum || st.minimum()!=min || st.maximum()!=max || b.best().rawScore()>min) throw new AssertionError("aggregate counters");
    }
    public static void main(String[] args) throws Exception {
        Path root=Path.of(args[0]); Files.createDirectory(root); Path config=Files.writeString(root.resolve("config.txt"),"audit-only\n");
        System.out.println("population,length,islands,seed,migration,epochs,evaluations,best,checkpoint_sha256,corruption_rejected");
        int id=0;
        for(int p:new int[]{33,129,257}) for(int n:new int[]{31,129,513}) for(int k:new int[]{3,8}) for(int migration:new int[]{0,2}) {
            long seed=2026+id; var settings=new PersistentIslandRunner.Settings(p,n,k,seed,5,migration,.25,.8,"bitflip",.01);
            var codec=new PersistentIslandCheckpoint(settings,null);
            var full=PersistentIslandRunner.random(settings); var restart=PersistentIslandRunner.random(settings);
            Path a=root.resolve("a-"+id), b=root.resolve("b-"+id); var wa=codec.output(a,config,null); var wb=codec.output(b,config,null);
            for(int epoch=0;epoch<=100;epoch++) {
                var x=full.snapshot(); var y=restart.snapshot(); validate(x,settings); validate(y,settings);
                if(epoch%17==0 || epoch==100) {
                    wa.write(x); wb.write(y);
                    if(Files.mismatch(a,b)!=-1) throw new AssertionError("checkpoint mismatch");
                    restart=codec.read(b,100);
                }
                if(epoch!=100){full.advance();restart.advance();}
            }
            byte[] bytes=Files.readAllBytes(a); String digest=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            Path bad=root.resolve("bad-"+id); Files.write(bad,Arrays.copyOf(bytes,bytes.length-10));
            boolean rejected=false; try{codec.read(bad,100);}catch(IOException|IllegalArgumentException ex){rejected=true;}
            if(!rejected)throw new AssertionError("truncated checkpoint accepted");
            var end=full.snapshot();
            System.out.printf(Locale.ROOT,"%d,%d,%d,%d,%d,100,%d,%d,%s,%s%n",p,n,k,seed,migration,end.statistics().evaluations(),end.best().rawScore(),digest,rejected);
            Files.delete(a); Files.delete(b); Files.delete(bad); id++;
        }
        Files.delete(config); Files.delete(root);
    }
}
