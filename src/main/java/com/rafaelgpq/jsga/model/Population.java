package com.rafaelgpq.jsga.model;

import java.util.List;

/**
 * Ordered collection of packed-binary individuals. The engine uses slot indices for selection and replacement; implementations may expose mutable storage. See {@link SimplePopulation} for ownership and swap semantics.
 */
public interface Population {
    /**
     * Reports the number of occupied slots.
     * @return population size
     */
    int size();
    /**
     * Accesses the individual occupying a slot.
     * @param index zero-based slot index
     * @return individual at that index
     */
    Individual get(int index);
    /**
     * Finds the individual with the lowest cached selection fitness in the supplied implementation; no objective evaluation is performed.
     * @return best individual reference
     * @throws IllegalStateException if the supplied implementation is empty
     */
    Individual getBestIndividual();
    /**
     * Replaces the individual at a slot.
     * @param index zero-based slot index
     * @param individual replacement individual
     */
    void set(int index, Individual individual);
    /**
     * Marks every member as requiring objective evaluation without changing its genome.
     */
    void markAllForEvaluation();
    /**
     * Exchanges population contents with another compatible population.
     * @param other population with which to exchange contents
     */
    void swapWith(Population other);
    /**
     * Exposes the collection of members. The supplied implementation returns a mutable backing list.
     * @return ordered member list
     */
    List<Individual> getAll();
    /**
     * Replaces the collection of members. The supplied implementation copies the list structure but retains member references.
     * @param individuals replacement members in slot order
     */
    void setIndividuals(List<Individual> individuals);
}
