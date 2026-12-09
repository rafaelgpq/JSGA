package com.rafaelgpq.jsga.model;

/**
 * Mutable packed-binary candidate contract. Genome edits, objective values and evaluation validity are separate state; the caller must keep them consistent. The supplied implementation uses least-significant-bit-first packing and exposes mutable genome storage.
 */
public interface Individual {
    /**
     * Returns the packed genome. Do not assume a defensive copy: {@link SimpleIndividual} returns its backing array.
     * @return packed genome bytes
     */
    byte[] getGene();
    /**
     * Replaces the packed genome; callers must maintain the logical length and evaluation validity.
     * @param gene replacement packed bytes
     */
    void setGene(byte[] gene);

    /**
     * Returns the selection-facing fitness, which can differ from the raw objective after diversity adjustment.
     * @return cached selection-facing fitness (lower is better in the packed engine)
     */
    double getFitness();
    /**
     * Sets selection-facing fitness without changing the raw objective or dirty flag in the supplied implementation.
     * @param value replacement selection fitness
     */
    void setFitness(double value);

    /**
     * Returns the last cached objective value before diversity adjustment.
     * @return raw objective value
     */
    double getRawFitness();
    /**
     * Stores the raw objective independently of selection-facing fitness.
     * @param value replacement raw objective value
     */
    void setRawFitness(double value);

    /**
     * Reports whether the cached objective needs recomputation.
     * @return true when evaluation is required
     */
    boolean needsEvaluation();
    /**
     * Sets the objective-cache validity flag independently of the genome.
     * @param value true to require evaluation, false to mark the cached value usable
     */
    void setNeedsEvaluation(boolean value);

    /**
     * Returns the number of logical genome bits, not the capacity of the backing array.
     * @return logical bit count
     */
    int getGeneLength();
    /**
     * Toggles one logical bit in the genome. The supplied implementation does not mark the individual dirty automatically.
     * @param bitIndex zero-based logical bit index
     * @throws IndexOutOfBoundsException if the index lies outside the logical genome in the supplied implementation
     */
    void flipBit(int bitIndex);

    /**
     * Copies the candidate, including cached fitness and evaluation state. The supplied implementation also copies the genome array.
     * @return candidate copy
     */
    Individual clone();
}
