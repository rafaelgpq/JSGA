package com.rafaelgpq.jsga.optimization.selection;

import java.util.Random;

/**
 * Lazily samples parent indices for one prepared selection round.
 *
 * <p>Each successful call returns one valid zero-based index and consumes the supplied {@link Random}
 * only as the policy requires. The sampler does not retain the random source. After the prepared
 * budget is exhausted, further calls throw {@link IllegalStateException} before drawing. Samplers are
 * stateful and must be confined to one thread.
 */
@FunctionalInterface
public interface ParentSampler {

    /**
     * Returns the next parent index.
     *
     * @param random source of randomness used by this call
     * @return a zero-based index into the prepared fitness list
     * @throws NullPointerException if {@code random} is null; the budget is not consumed
     * @throws IllegalStateException if the prepared budget is exhausted
     */
    int select(Random random);
}
