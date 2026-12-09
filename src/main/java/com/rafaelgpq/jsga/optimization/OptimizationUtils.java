package com.rafaelgpq.jsga.optimization;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * List-based initialization and variation utilities shared by generic problems. They construct structurally unmodifiable outputs without changing caller lists. They rely on domain callers for valid inputs; unlike the validated representation-specific operators, most helpers do not independently validate rates, finite bounds or permutation membership.
 */
public final class OptimizationUtils {

    /**
     * Prevents instantiation of this static helper class.
     */
    private OptimizationUtils() {
    }

    /**
     * Draws one random boolean per position.
     * @param length nonnegative number of bits
     * @param random caller-owned source
     * @return unmodifiable ordered bit list
     * @throws IllegalArgumentException if length is negative
     */
    public static List<Boolean> randomBits(int length, Random random) {
        List<Boolean> bits = new ArrayList<>(length);
        for (int i = 0; i < length; i++) bits.add(random.nextBoolean());
        return List.copyOf(bits);
    }

    /**
     * Chooses one parent at each locus with an independent boolean draw. Requires equal lengths; no mutation is performed.
     * @param first first nonnull bit list
     * @param second second bit list of equal length
     * @param random caller-owned source
     * @return unmodifiable offspring bits
     * @throws IllegalArgumentException if either list is null or lengths differ
     */
    public static List<Boolean> uniformBits(List<Boolean> first, List<Boolean> second, Random random) {
        requireSameLength(first, second);
        List<Boolean> child = new ArrayList<>(first.size());
        for (int i = 0; i < first.size(); i++) child.add(random.nextBoolean() ? first.get(i) : second.get(i));
        return List.copyOf(child);
    }

    /**
     * Copies the bits and draws one uniform value per locus; flips each bit when the draw is strictly below the supplied rate, including draws at rate zero and one. The caller validates the rate.
     * @param bits nonnull bit list
     * @param rate per-bit probability
     * @param random caller-owned source
     * @return unmodifiable mutated list
     */
    public static List<Boolean> mutateBits(List<Boolean> bits, double rate, Random random) {
        List<Boolean> mutant = new ArrayList<>(bits);
        for (int i = 0; i < mutant.size(); i++) {
            if (random.nextDouble() < rate) mutant.set(i, !mutant.get(i));
        }
        return List.copyOf(mutant);
    }

    /**
     * Shuffles the ordered identifier range from zero through length minus one using Collections.shuffle.
     * @param length nonnegative permutation length
     * @param random caller-owned source
     * @return unmodifiable permutation
     * @throws IllegalArgumentException if length is negative
     */
    public static List<Integer> randomPermutation(int length, Random random) {
        List<Integer> values = new ArrayList<>(length);
        for (int i = 0; i < length; i++) values.add(i);
        Collections.shuffle(values, random);
        return List.copyOf(values);
    }

    /**
     * List-based ordered crossover. For length below two returns an immutable copy without draws. Otherwise draws two cut indexes, orders them, copies the inclusive first-parent segment and fills remaining positions cyclically from the second parent, skipping used identifiers. Requires valid equal-universe permutations; only length/null validation is explicit. This is distinct from the generic permutation operator's cut convention.
     * @param first first valid permutation
     * @param second second permutation over the same universe
     * @param random caller-owned source
     * @return unmodifiable child
     * @throws IllegalArgumentException if parents are null or lengths differ
     */
    public static List<Integer> orderedCrossover(List<Integer> first, List<Integer> second, Random random) {
        requireSameLength(first, second);
        int length = first.size();
        if (length < 2) return List.copyOf(first);
        int start = random.nextInt(length);
        int end = random.nextInt(length);
        if (start > end) {
            int temp = start;
            start = end;
            end = temp;
        }

        List<Integer> child = new ArrayList<>(Collections.nCopies(length, null));
        Set<Integer> used = new HashSet<>();
        for (int i = start; i <= end; i++) {
            child.set(i, first.get(i));
            used.add(first.get(i));
        }
        int target = (end + 1) % length;
        for (int offset = 0; offset < length; offset++) {
            int value = second.get((end + 1 + offset) % length);
            if (!used.add(value)) continue;
            child.set(target, value);
            target = (target + 1) % length;
        }
        return List.copyOf(child);
    }

    /**
     * Copies the sequence and, for each position of a list longer than one, draws a probability gate. On acceptance swaps with a uniformly drawn position, which may equal the current position. Multiple swaps can occur, unlike the single-swap permutation operator.
     * @param values nonnull identifier list
     * @param rate per-position probability, validated by caller
     * @param random caller-owned source
     * @return unmodifiable reordered list
     */
    public static List<Integer> swapMutation(List<Integer> values, double rate, Random random) {
        List<Integer> mutant = new ArrayList<>(values);
        for (int i = 0; i < mutant.size(); i++) {
            if (mutant.size() > 1 && random.nextDouble() < rate) {
                int other = random.nextInt(mutant.size());
                Collections.swap(mutant, i, other);
            }
        }
        return List.copyOf(mutant);
    }

    /**
     * Generates each coordinate by affine interpolation of one uniform draw between the supplied bounds. The caller must ensure valid finite arithmetic and ordered bounds; rounding can reach an endpoint.
     * @param length nonnegative number of coordinates
     * @param minimum lower bound
     * @param maximum upper bound
     * @param random caller-owned source
     * @return unmodifiable coordinates
     * @throws IllegalArgumentException if length is negative
     */
    public static List<Double> randomValues(int length, double minimum, double maximum, Random random) {
        List<Double> values = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            values.add(minimum + random.nextDouble() * (maximum - minimum));
        }
        return List.copyOf(values);
    }

    /**
     * For each coordinate draws a blend coefficient alpha, combines parents as alpha times first plus (1-alpha) times second, then draws a mutation gate. On acceptance adds Gaussian noise with scale 0.1 times the bound span. Clamps the result to the supplied bounds. Caller must supply compatible finite coordinates, valid bounds and rate.
     * @param first first coordinate list
     * @param second second coordinate list of equal length
     * @param rate per-coordinate mutation probability
     * @param minimum lower clipping bound
     * @param maximum upper clipping bound
     * @param random caller-owned source
     * @return unmodifiable offspring coordinates
     * @throws IllegalArgumentException if either list is null or lengths differ
     */
    public static List<Double> blendAndMutate(List<Double> first, List<Double> second, double rate,
                                               double minimum, double maximum, Random random) {
        requireSameLength(first, second);
        List<Double> child = new ArrayList<>(first.size());
        for (int i = 0; i < first.size(); i++) {
            double alpha = random.nextDouble();
            double value = alpha * first.get(i) + (1.0 - alpha) * second.get(i);
            if (random.nextDouble() < rate) value += random.nextGaussian() * (maximum - minimum) * 0.1;
            child.add(Math.max(minimum, Math.min(maximum, value)));
        }
        return List.copyOf(child);
    }

    /**
     * Checks parent shape, not element values or domain membership.
     * @param first first parent list
     * @param second second parent list
     * @throws IllegalArgumentException if either is null or lengths differ
     */
    private static void requireSameLength(List<?> first, List<?> second) {
        if (first == null || second == null || first.size() != second.size()) {
            throw new IllegalArgumentException("Parent solutions must be non-null and have equal lengths.");
        }
    }
}
