package com.rafaelgpq.jsga.optimization.operator.permutation;

import com.rafaelgpq.jsga.optimization.operator.MutationOperator;
import com.rafaelgpq.jsga.representation.Permutation;

import java.util.Objects;
import java.util.Random;

/**
 * Swap mutation for {@link Permutation} values.
 *
 * <p>The {@code mutationRate} is the probability of one swap per invocation. It must be finite and
 * within {@code [0, 1]}; invalid rates are rejected before any randomness is consumed. A rate of
 * zero, or a permutation of size zero or one, returns the input unchanged without drawing values.
 * Otherwise one {@link Random#nextDouble()} gate is drawn, and the mutation applies when the gate
 * is strictly less than the rate. A successful mutation exchanges two distinct positions using
 * exactly two bounded integer draws. The result is a new immutable permutation with the same
 * identifier universe, and the input is never modified.
 *
 * <p>The class holds no state and never retains the supplied {@link Random}.
 */
public final class SwapMutation implements MutationOperator<Permutation> {

    /**
     * Returns the input unchanged, or a copy with one swap of two distinct positions, according to
     * the rate-gated contract described on this class.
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

    private static void validateRate(double mutationRate) {
        if (!Double.isFinite(mutationRate) || mutationRate < 0.0 || mutationRate > 1.0) {
            throw new IllegalArgumentException(
                    "Mutation rate must be finite and within [0, 1]: " + mutationRate);
        }
    }
}
