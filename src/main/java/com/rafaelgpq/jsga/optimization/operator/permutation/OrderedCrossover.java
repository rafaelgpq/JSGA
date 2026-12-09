package com.rafaelgpq.jsga.optimization.operator.permutation;

import com.rafaelgpq.jsga.optimization.operator.CrossoverOperator;
import com.rafaelgpq.jsga.representation.Permutation;

import java.util.HashSet;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * OX crossover for immutable permutations sharing an identifier universe. Copies the first parent segment, then scans the second parent cyclically starting at the right cut. Skips identifiers already copied and fills remaining slots in cyclic order. Empty parents return the second parent directly. Identifiers are arbitrary integers, not indices or sentinels. The operator is stateless and never retains its caller-owned random source.
 */
public final class OrderedCrossover implements CrossoverOperator<Permutation> {

    /**
     * Validates both parents before checking the random source. For size at least two, draws one cut from size+1 possible boundaries and one from size, mapping the second draw around the first to select distinct cuts without retry. Sorts the cuts and produces one child. For empty or singleton parents, returns the second parent without draws.
     * @param first parent donating the copied interval
     * @param second parent supplying the remaining identifiers
     * @param random nonnull caller-owned random source
     * @return immutable child containing the same universe
     * @throws NullPointerException if a parent or random is null
     * @throws IllegalArgumentException if the parents have different identifier universes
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
     * Applies OX with explicit zero-based half-open cuts; consumes no randomness. Empty intervals yield a child equal to the second parent; a full interval yields a child equal to the first.
     * @param first parent donating the copied interval
     * @param second parent supplying remaining identifiers
     * @param fromInclusive left cut, inclusive
     * @param toExclusive right cut, exclusive
     * @return immutable permutation over the common universe
     * @throws NullPointerException if either parent is null
     * @throws IllegalArgumentException if universes differ or cuts do not satisfy {@code 0 <= fromInclusive <= toExclusive <= size}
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

    /**
     * Checks nonnull parents and matching identifier sets, independently of their order.
     * @param first first parent
     * @param second second parent
     * @throws NullPointerException if either parent is null
     * @throws IllegalArgumentException if their identifier universes differ
     */
    private static void validateParents(Permutation first, Permutation second) {
        Objects.requireNonNull(first, "First parent");
        Objects.requireNonNull(second, "Second parent");
        if (!first.hasSameElementsAs(second)) {
            throw new IllegalArgumentException(
                    "Parents must have the same size and identifier universe");
        }
    }

    /**
     * Copies the first parent segment, then scans the second parent cyclically starting at the right cut. Skips identifiers already copied and fills remaining slots in cyclic order. Empty parents return the second parent directly. Neither parent is mutated.
     * @param first validated segment donor
     * @param second validated other parent
     * @param fromInclusive validated left cut
     * @param toExclusive validated right cut
     * @return immutable permutation containing each original identifier exactly once
     */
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
