package com.rafaelgpq.jsga.track;

import com.rafaelgpq.jsga.model.Individual;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Bounded archive of candidates ranked by ascending cached fitness (minimization). Candidates are cloned when admitted; optional duplicate suppression compares complete packed genome bytes, not fitness or logical phenotype. This archive does not reevaluate candidates and is not thread-safe.
 */
public class BestSetManager {

    /**
     * Maximum number of retained entries; strictly positive.
     */
    private final int savesize;
    /**
     * Whether identical packed genomes can occupy multiple archive slots.
     */
    private final boolean allowDuplicates;
    /**
     * Mutable internal collection of admitted candidate clones and their discovery metadata; sorted only when queried.
     */
    private final List<TrackedIndividual> bestSet = new ArrayList<>();

    /**
     * Creates an empty bounded archive.
     * @param savesize maximum positive entry count
     * @param allowDuplicates true to permit repeated genome bytes
     * @throws IllegalArgumentException if savesize is nonpositive
     */
    public BestSetManager(int savesize, boolean allowDuplicates) {
        if (savesize <= 0) {
            throw new IllegalArgumentException("Save size must be greater than zero.");
        }
        this.savesize = savesize;
        this.allowDuplicates = allowDuplicates;
    }

    /**
     * Validates finite cached fitness and nonnegative discovery metadata. When duplicates are forbidden, an already represented byte sequence is ignored even if its fitness changed. Admits a clone if space remains; otherwise replaces a worst entry only on strict fitness improvement. Does not evaluate or modify the candidate.
     * @param candidate nonnull candidate with finite cached fitness
     * @param generation nonnegative discovery generation
     * @param trialCount nonnegative discovery trial count
     * @throws NullPointerException if candidate is null
     * @throws IllegalArgumentException if fitness is nonfinite or metadata is negative
     */
    public void trySave(Individual candidate, int generation, long trialCount) {
        Objects.requireNonNull(candidate, "Candidate individual must not be null.");
        if (!Double.isFinite(candidate.getFitness())) {
            throw new IllegalArgumentException("Candidate fitness must be finite.");
        }
        if (generation < 0 || trialCount < 0) {
            throw new IllegalArgumentException("Generation and trial count must not be negative.");
        }
        if (!allowDuplicates) {
            for (TrackedIndividual t : bestSet) {
                if (sameGene(candidate, t.individual)) return;
            }
        }

        if (bestSet.size() < savesize) {
            bestSet.add(new TrackedIndividual(candidate.clone(), generation, trialCount));
        } else {
            TrackedIndividual worst = bestSet.stream()
                    .max(Comparator.comparingDouble(t -> t.individual.getFitness()))
                    .orElse(null);
            if (worst != null && candidate.getFitness() < worst.individual.getFitness()) {
                bestSet.remove(worst);
                bestSet.add(new TrackedIndividual(candidate.clone(), generation, trialCount));
            }
        }
    }

    /**
     * Returns a new structurally unmodifiable list sorted from lowest to highest cached fitness. Entries and their mutable individuals are shared with the archive, so callers must not mutate them if they want to preserve archive invariants.
     * @return ranked shallow snapshot of tracked entries
     */
    public List<TrackedIndividual> getBestSet() {
        List<TrackedIndividual> ranked = new ArrayList<>(bestSet);
        ranked.sort(Comparator.comparingDouble(tracked -> tracked.individual.getFitness()));
        return Collections.unmodifiableList(ranked);
    }

    /**
     * Compares the entire packed storage arrays, including padding bytes; unequal storage lengths cannot match.
     * @param a first candidate
     * @param b second candidate
     * @return true when their genome bytes are identical
     */
    private boolean sameGene(Individual a, Individual b) {
        byte[] g1 = a.getGene();
        byte[] g2 = b.getGene();
        if (g1.length != g2.length) return false;
        for (int i = 0; i < g1.length; i++) {
            if (g1[i] != g2[i]) return false;
        }
        return true;
    }

    /**
     * Discovery metadata associated with an archived candidate. Public final fields fix the references and counters, not the mutable state of the referenced individual.
     */
    public static class TrackedIndividual {
        /**
         * Candidate reference supplied to this entry; archive admission supplies a clone.
         */
        public final Individual individual;
        /**
         * Generation at which the candidate was admitted.
         */
        public final int generation;
        /**
         * Trial counter at which the candidate was admitted.
         */
        public final long trialNumber;

        /**
         * Stores the supplied individual reference and metadata directly, without cloning or validation. Use the enclosing archive for validated admission.
         * @param individual candidate reference
         * @param generation recorded discovery generation
         * @param trialNumber recorded trial count
         */
        public TrackedIndividual(Individual individual, int generation, long trialNumber) {
            this.individual = individual;
            this.generation = generation;
            this.trialNumber = trialNumber;
        }
    }
}
