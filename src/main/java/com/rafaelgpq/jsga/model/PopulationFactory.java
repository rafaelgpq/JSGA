package com.rafaelgpq.jsga.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Factory for zero-filled packed-binary populations and detached copies. Actual random or manual initialization is performed separately by the initialization subsystem.
 */
public class PopulationFactory {
    /**
     * Allocates independently stored, zero-filled genomes of the requested logical length. Every new individual initially requires evaluation. Zero population size is allowed.
     * @param size nonnegative number of individuals
     * @param geneLength positive logical bits per genome
     * @return new population with independently allocated arrays
     * @throws IllegalArgumentException if size is negative or gene length is not positive
     */
    public static Population create(int size, int geneLength) {
        if (size < 0) {
            throw new IllegalArgumentException("Population size must not be negative.");
        }
        if (geneLength <= 0) {
            throw new IllegalArgumentException("Gene length must be greater than zero.");
        }
        List<Individual> individuals = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            byte[] gene = new byte[geneLength / 8 + (geneLength % 8 == 0 ? 0 : 1)];
            individuals.add(new SimpleIndividual(gene, geneLength));
        }
        return new SimplePopulation(individuals);
    }

    /**
     * Clones each member in iteration order into a new simple population. With simple individuals this also detaches the genome arrays while preserving cached objective and dirty state.
     * @param original source population
     * @return new population containing member clones
     * @throws NullPointerException if the source is null
     */
    public static Population copy(Population original) {
        List<Individual> clones = new ArrayList<>(original.size());
        for (Individual ind : original.getAll()) {
            clones.add(ind.clone());
        }
        return new SimplePopulation(clones);
    }
}
