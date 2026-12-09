package com.rafaelgpq.jsga.optimization.selection;

import java.util.Random;

/**
 * Stateful lazy parent-index sampler for one prepared round of the generic optimizer. Each successful pick consumes one unit of the round budget and uses the supplied Random only according to the selected policy. The sampler does not retain the generator. Exhaustion is checked before drawing, and instances are confined to one thread. Distinct picks are not guaranteed: multiple offspring may share a parent.
 */
@FunctionalInterface
public interface ParentSampler {

    /**
     * Returns the next zero-based index in the original prepared fitness-list order, consuming one successful-pick allowance.
     * @param random nonnull source of randomness for this call
     * @return valid parent index
     * @throws NullPointerException if random is null; the budget is not consumed
     * @throws IllegalStateException if the prepared budget is exhausted
     */
    int select(Random random);
}
