package com.rafaelgpq.jsga.util;

import com.rafaelgpq.jsga.model.Individual;
import com.rafaelgpq.jsga.model.Population;
import com.rafaelgpq.jsga.track.BestSetManager;

import java.util.List;
import java.util.Locale;

/**
 * Human-readable packed-population diagnostic output. Uses logical locus ordering, excludes unused padding where a gene length is supplied, and displays stored fitness rather than recomputing the objective.
 */
public class DebugUtils {

    /**
     * Prints slot-by-slot genome and stored fitness changes to standard output. Assumes the successor has at least as many slots as the prior population; this is not lineage matching.
     * @param prev prior population
     * @param next successor population
     */
    public static void compareGenerations(Population prev, Population next) {
        System.out.println("🧬 Comparison of Populations:");
        for (int i = 0; i < prev.size(); i++) {
            String prevChrom = toBinaryString(prev.get(i).getGene(), prev.get(i).getGeneLength());
            String nextChrom = toBinaryString(next.get(i).getGene(), next.get(i).getGeneLength());

            System.out.printf(Locale.ROOT, "  [%d] FROM %s → TO %s  (fit: %.2f → %.2f)%n",
                    i,
                    prevChrom,
                    nextChrom,
                    prev.get(i).getFitness(),
                    next.get(i).getFitness()
            );
        }
    }

    /**
     * Prints the generation label and each member's logical genome and stored fitness.
     * @param population current population
     * @param generation label for the snapshot
     */
    public static void printPopulation(Population population, int generation) {
        System.out.println("\n📊 Generation " + generation + " population:");
        for (int i = 0; i < population.size(); i++) {
            Individual ind = population.get(i);
            System.out.printf(Locale.ROOT, "  [%d] %s  Fitness: %.2f%n",
                    i,
                    toBinaryString(ind.getGene(), ind.getGeneLength()),
                    ind.getFitness());
        }
    }

    /**
     * Prints the ranked best-ever archive, including stored fitness, generation and trial number, then the first entry as champion. An empty archive is reported explicitly.
     * @param bestSetManager archive provider
     */
    public static void printBestSet(BestSetManager bestSetManager) {
        List<BestSetManager.TrackedIndividual> ranked = bestSetManager.getBestSet();
        System.out.println("\n🏆 BEST SOLUTIONS FOUND (ranked, most-fit first; lower fitness = better) 🏆");
        if (ranked.isEmpty()) {
            System.out.println("  (no individuals were recorded)");
            return;
        }
        for (int i = 0; i < ranked.size(); i++) {
            BestSetManager.TrackedIndividual tracked = ranked.get(i);
            Individual ind = tracked.individual;
            System.out.printf(Locale.ROOT, "  #%d  %s  Fitness: %.6f  (generation %d, trial %d)%n",
                    i + 1,
                    toBinaryString(ind.getGene(), ind.getGeneLength()),
                    ind.getFitness(),
                    tracked.generation,
                    tracked.trialNumber);
        }
        BestSetManager.TrackedIndividual champion = ranked.get(0);
        System.out.printf(Locale.ROOT, "%n👑 Overall best: %s  Fitness: %.6f  (found at generation %d, trial %d)%n",
                toBinaryString(champion.individual.getGene(), champion.individual.getGeneLength()),
                champion.individual.getFitness(),
                champion.generation,
                champion.trialNumber);
    }

    /**
     * Renders bits least-significant first within each byte, stopping at the requested logical length or end of array. Does not verify that the byte array is large enough.
     * @param gene packed genome bytes
     * @param geneLength requested logical bit count
     * @return binary text in locus order
     */
    public static String toBinaryString(byte[] gene, int geneLength) {
        StringBuilder sb = new StringBuilder();
        int totalBits = 0;
        for (byte b : gene) {
            for (int i = 0; i < 8 && totalBits < geneLength; i++) {
                sb.append((b >> i & 1) == 1 ? '1' : '0');
                totalBits++;
            }
        }
        return sb.toString();
    }
}
