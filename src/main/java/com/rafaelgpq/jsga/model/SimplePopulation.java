package com.rafaelgpq.jsga.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Mutable ordered population backed by an array list. The list structure is copied on construction and replacement, but individual objects are shared until explicitly cloned. The live list is exposed by {@link #getAll()}; this class does not enforce fitness validity or synchronization.
 */
public class SimplePopulation implements Population {
    /**
     * Backing list containing the individual references in slot order.
     */
    private List<Individual> individuals;

    /**
     * Constructs a population with a shallow copy of the supplied list.
     * @param individuals initial ordered member references
     * @throws NullPointerException if the list is null
     */
    public SimplePopulation(List<Individual> individuals) {
        this.individuals = new ArrayList<>(individuals);
    }

    /**
     * Constructs an empty population with its own mutable list.
     */
    public SimplePopulation() {
        this.individuals = new ArrayList<>();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int size() { return individuals.size(); }

    /**
     * {@inheritDoc}
     * @throws IndexOutOfBoundsException if the index is outside the current list
     */
    @Override
    public Individual get(int index) { return individuals.get(index); }

    /**
     * Replaces a slot with the supplied reference; does not clone it or update its evaluation flag.
     * @param index zero-based slot index
     * @param individual replacement member reference
     * @throws IndexOutOfBoundsException if the index is outside the current list
     */
    @Override
    public void set(int index, Individual individual) {
        individuals.set(index, individual);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void markAllForEvaluation() {
        for (Individual ind : individuals) ind.setNeedsEvaluation(true);
    }

    /**
     * Exchanges backing lists in constant time, without cloning or evaluating the members.
     * @param other another simple population
     * @throws IllegalArgumentException if the other population is not a {@code SimplePopulation}
     */
    @Override
    public void swapWith(Population other) {
        if (other instanceof SimplePopulation) {
            List<Individual> temp = this.individuals;
            this.individuals = ((SimplePopulation) other).individuals;
            ((SimplePopulation) other).individuals = temp;
        } else {
            throw new IllegalArgumentException("Population type mismatch during swap.");
        }
    }

    /**
     * Returns the live mutable list; structural changes through it immediately affect the population.
     * @return backing list, not a snapshot
     */
    @Override
    public List<Individual> getAll() { return individuals; }

    /**
     * Replaces the backing list with a shallow copy. Empty lists are allowed; members are not cloned.
     * @param individuals replacement member references
     * @throws NullPointerException if the list is null
     */
    @Override
    public void setIndividuals(List<Individual> individuals) {
        this.individuals = new ArrayList<>(individuals);
    }

    /**
     * Selects the minimum cached selection fitness, returning the actual member reference. Does not check evaluation validity.
     * @return member with minimum fitness
     * @throws IllegalStateException if the population is empty
     */
    @Override
    public Individual getBestIndividual() {
        return individuals.stream()
                .min(Comparator.comparingDouble(Individual::getFitness))
                .orElseThrow(() -> new IllegalStateException("Population is empty!"));
    }
}
