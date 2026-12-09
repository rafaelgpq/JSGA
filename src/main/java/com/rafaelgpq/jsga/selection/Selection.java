package com.rafaelgpq.jsga.selection;

import com.rafaelgpq.jsga.model.Population;

import java.util.random.RandomGenerator;

/**
 * Contract for filling a preallocated packed-binary population from another population. Built-in policies minimize cached selection fitness, which may differ from raw objectives after diversity adjustment; they do not evaluate individuals.
 */
@FunctionalInterface
public interface Selection {
    /**
     * Overwrites target slots with clones of selected candidates, allowing repeated winners across slots. Source and target must be distinct objects; callers must not use separate wrappers over the same mutable backing storage. Built-in policies validate finite cached fitness but do not check dirty flags. A zero-size target consumes no randomness after argument and identity validation.
     * @param from source population with finite cached selection fitness when selection is needed
     * @param to distinct preallocated destination population
     * @param random caller-owned random generator; draw count depends on policy
     * @throws NullPointerException if a required argument is null
     * @throws IllegalArgumentException if populations alias or a nonempty target has an empty or invalid source
     */
    void select(
            Population from,
            Population to,
            RandomGenerator random);
}
