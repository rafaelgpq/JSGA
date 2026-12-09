package com.rafaelgpq.jsga.optimization.operator.permutation;

import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.representation.Permutation;

import java.util.Objects;
import java.util.Random;

/**
 * Stateless permutation mutation that preserves the identifier universe by exchanging two distinct positions. The rate is a per-invocation probability of one swap, not a per-position probability. The input is immutable; the random source belongs to the caller.
 */
public final class SwapMutation implements MutationOperator<Permutation> {

    /**
     * Checks input and random source, then validates the rate. Zero rate and lengths below two return the input without draws. Otherwise draws a uniform gate and accepts only when it is strictly below the rate (even rate one draws a gate). On acceptance, draws an index from size and another from size-1, mapping the latter around the first to avoid retries. Swaps in a detached array.
     * @param solution immutable permutation
     * @param mutationRate finite probability in [0, 1]
     * @param random nonnull caller-owned random source
     * @return unchanged input on rejection or a fresh swapped permutation
     * @throws NullPointerException if solution or random is null
     * @throws IllegalArgumentException if the rate is nonfinite or outside [0, 1]
     */
    @Override
    public Permutation mutate(Permutation solution, double mutationRate, Random random) {
        Objects.requireNonNull(solution, "Solution");
        Objects.requireNonNull(random, "Random");
        validateRate(mutationRate);
        int size = solution.size();
        if (mutationRate == 0.0 || size < 2) {
            return solution;
        }
        if (random.nextDouble() >= mutationRate) {
            return solution;
        }
        int first = random.nextInt(size);
        int second = random.nextInt(size - 1);
        if (second >= first) {
            second++;
        }
        int[] values = solution.toArray();
        int temporary = values[first];
        values[first] = values[second];
        values[second] = temporary;
        return Permutation.of(values);
    }

    /**
     * Validates the per-invocation probability before any random draw.
     * @param mutationRate proposed probability
     * @throws IllegalArgumentException if rate is NaN, infinite, negative or greater than one
     */
    private static void validateRate(double mutationRate) {
        if (!Double.isFinite(mutationRate) || mutationRate < 0.0 || mutationRate > 1.0) {
            throw new IllegalArgumentException(
                    "Mutation rate must be finite and within [0, 1]: " + mutationRate);
        }
    }
}
