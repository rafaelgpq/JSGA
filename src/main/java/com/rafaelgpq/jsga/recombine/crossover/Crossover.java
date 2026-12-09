package com.rafaelgpq.jsga.recombine.crossover;

import com.rafaelgpq.jsga.model.Individual;

/**
 * Packed-binary recombination contract. Implementations operate on two compatible logical bit sequences and return two offspring without changing the parents. The packed operators canonicalize unused padding and retain evaluation state only when appropriate. This is distinct from the generic permutation crossover interface.
 */
@FunctionalInterface
public interface Crossover {
    /**
     * Produces two offspring from compatible parental genomes without modifying either input. Individual implementations specify cut selection and random draws; crossover probability gating is outside this interface.
     * @param parent1 first parent
     * @param parent2 second parent
     * @return two offspring in parental order
     */
    Individual[] crossover(Individual parent1, Individual parent2);
}
