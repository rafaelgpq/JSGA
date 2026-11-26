package com.rafaelgpq.jsga.optimization.operator.permutation;

import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.representation.Permutation;

import java.util.HashSet;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * Cyclic order crossover (OX) for {@link Permutation} parents that share one identifier universe.
 *
 * <p>The child copies the parent {@code first} over a half-open interval
 * {@code [fromInclusive, toExclusive)}. The remaining identifiers are taken from {@code second}
 * in cyclic order, starting at position {@code toExclusive} and wrapping at the end, skipping
 * identifiers already copied. They fill the outside positions in the same cyclic order, starting
 * at {@code toExclusive} and skipping the copied interval. Identifiers are arbitrary distinct
 * integers and are never used as indices or sentinels.
 *
 * <p>The randomized overload draws two bounded values for parents of size two or more, samples a
 * nonempty interval, and never retries. Empty and singleton parents return an equal permutation
 * without consuming randomness. The class holds no state and never retains the supplied
 * {@link Random}.
 */
public final class OrderedCrossover implements CrossoverOperator<Permutation> {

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
        int size = first.size();
        if (size == 0) {
            return second;
        }
        int[] firstValues = first.toArray();
        int[] secondValues = second.toArray();
        int[] child = new int[size];
        Set<Integer> copied = new HashSet<>();
        for (int i = fromInclusive; i < toExclusive; i++) {
            child[i] = firstValues[i];
            copied.add(firstValues[i]);
        }
        int start = toExclusive % size;
        int position = start;
        for (int offset = 0; offset < size; offset++) {
            int value = secondValues[(start + offset) % size];
            if (copied.contains(value)) {
                continue;
            }
            child[position] = value;
            position = (position + 1) % size;
        }
        return Permutation.of(child);
    }
}
