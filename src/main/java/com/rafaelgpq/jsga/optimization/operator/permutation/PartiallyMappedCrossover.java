package com.rafaelgpq.jsga.optimization.operator.permutation;

import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.representation.Permutation;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Random;

/**
 * Partially mapped crossover (PMX) for {@link Permutation} parents that share one identifier
 * universe.
 *
 * <p>The child receives the parent {@code first} over a half-open interval
 * {@code [fromInclusive, toExclusive)}. Each outside position starts with the identifier from
 * {@code second} at that position, then follows the interval mapping {@code first[i] -> second[i]}
 * until it reaches an identifier that is not mapped. Cuts are zero-based; identifiers are arbitrary
 * distinct integers and are never used as indices or sentinels.
 *
 * <p>The randomized overload draws two bounded values for parents of size two or more, samples a
 * nonempty interval, and never retries. Empty and singleton parents return {@code second} without
 * consuming randomness. The class holds no state and never retains the supplied {@link Random}.
 */
public final class PartiallyMappedCrossover implements CrossoverOperator<Permutation> {

    /**
     * Returns a child by sampling a nonempty cut interval with exactly two draws when the parents
     * have size two or more.
     *
     * @throws NullPointerException if a parent or {@code random} is null
     * @throws IllegalArgumentException if the parents differ in size or identifier universe
     */
    @Override
    public Permutation crossover(Permutation first, Permutation second, Random random) {
        validateParents(first, second);
        Objects.requireNonNull(random, "Random");
        int size = first.size();
        if (size < 2) {
            return second;
        }
        int a = random.nextInt(size + 1);
        int b = random.nextInt(size);
        if (b >= a) {
            b++;
        }
        return build(first, second, Math.min(a, b), Math.max(a, b));
    }

    /**
     * Returns the child for an explicit zero-based half-open interval. Empty intervals return a
     * child equal to {@code second}; the full interval returns a child equal to {@code first}.
     *
     * @throws NullPointerException if a parent is null
     * @throws IllegalArgumentException if the parents differ in size or identifier universe, or if
     *     {@code 0 <= fromInclusive <= toExclusive <= size} does not hold
     */
    public Permutation crossover(Permutation first, Permutation second,
                                 int fromInclusive, int toExclusive) {
        validateParents(first, second);
        int size = first.size();
        if (fromInclusive < 0 || toExclusive < fromInclusive || toExclusive > size) {
            throw new IllegalArgumentException("Invalid cut interval [" + fromInclusive + ", "
                    + toExclusive + ") for size " + size);
        }
        return build(first, second, fromInclusive, toExclusive);
    }

    private static void validateParents(Permutation first, Permutation second) {
        Objects.requireNonNull(first, "First parent");
        Objects.requireNonNull(second, "Second parent");
        if (!first.hasSameElementsAs(second)) {
            throw new IllegalArgumentException(
                    "Parents must have the same size and identifier universe");
        }
    }

    private static Permutation build(Permutation first, Permutation second,
                                     int fromInclusive, int toExclusive) {
        int[] firstValues = first.toArray();
        int[] secondValues = second.toArray();
        int[] child = secondValues.clone();
        Map<Integer, Integer> mapping = new HashMap<>();
        for (int i = fromInclusive; i < toExclusive; i++) {
            mapping.put(firstValues[i], secondValues[i]);
            child[i] = firstValues[i];
        }
        for (int i = 0; i < child.length; i++) {
            if (i >= fromInclusive && i < toExclusive) {
                continue;
            }
            int candidate = secondValues[i];
            while (mapping.containsKey(candidate)) {
                candidate = mapping.get(candidate);
            }
            child[i] = candidate;
        }
        return Permutation.of(child);
    }
}
