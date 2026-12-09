package com.rafaelgpq.jsga.recombine.mutation;

import com.rafaelgpq.jsga.model.Individual;

/**
 * Contract for packed-genome variation. Operators produce a separate offspring; rate interpretation and draw schedule depend on the implementation. The built-in operators exclude padding loci and use dirty flags to indicate when cached fitness cannot be reused.
 */
@FunctionalInterface
public interface Mutation {
    /**
     * Produces an offspring without modifying the source individual. An unchanged genome may retain its cached evaluation state; the concrete policy specifies how it uses randomness.
     * @param individual source candidate
     * @return resulting offspring
     */
    Individual mutate(Individual individual);
}
