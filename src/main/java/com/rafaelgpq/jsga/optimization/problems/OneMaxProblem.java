package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Unconstrained binary OneMax benchmark using a Boolean list, rather than the packed binary simulator. Minimization of the negative number of true bits is equivalent to maximizing the number of ones. The known global optimum is minus the configured length.
 */
public final class OneMaxProblem implements OptimizationProblem<List<Boolean>> {

    /**
     * Positive number of Boolean decision variables.
     */
    private final int length;

    /**
     * Constructs a fixed-length OneMax instance.
     * @param length positive chromosome length
     * @throws IllegalArgumentException if length is not positive
     */
    public OneMaxProblem(int length) {
        if (length <= 0) throw new IllegalArgumentException("OneMax length must be positive.");
        this.length = length;
    }

    /**
     * Returns the catalog display name, OneMax.
     * @return stable display label
     */
    @Override public String name() { return "OneMax"; }
    /**
     * Initializes the configured number of bits independently with one Boolean draw per locus.
     * @param random caller-owned random source
     * @return unmodifiable bit vector; feasibility is not enforced by initialization
     */
    @Override public List<Boolean> randomSolution(Random random) {
        return OptimizationUtils.randomBits(length, random);
    }

    /**
     * Counts true bits and negates the count; scores range from minus length to zero.
     * @param bits nonnull vector of exactly the configured length without null elements
     * @return negative count of ones
     * @throws IllegalArgumentException for an invalid vector
     */
    @Override
    public double evaluate(List<Boolean> bits) {
        requireLength(bits, length);
        int ones = 0;
        for (boolean bit : bits) if (bit) ones++;
        return -ones;
    }

    /**
     * Validates both fixed-length bit vectors and selects each child bit independently from one of the parents using a Boolean draw.
     * @param first first valid parent
     * @param second second valid parent
     * @param random caller-owned random source
     * @return unmodifiable child; neither parent is modified
     */
    @Override public List<Boolean> crossover(List<Boolean> first, List<Boolean> second, Random random) {
        requireLength(first, length);
        requireLength(second, length);
        return OptimizationUtils.uniformBits(first, second, random);
    }

    /**
     * Validates the bit vector and flips each bit when a uniform draw is strictly below the rate; draws occur even at rate zero or one. No constraint repair is performed.
     * @param bits valid candidate
     * @param rate per-locus probability, expected in [0, 1] (not checked here)
     * @param random caller-owned random source
     * @return unmodifiable mutated vector
     */
    @Override public List<Boolean> mutate(List<Boolean> bits, double rate, Random random) {
        requireLength(bits, length);
        return OptimizationUtils.mutateBits(bits, rate, random);
    }

    /**
     * Recognizes the known global optimum by exact equality; this method does not inspect a candidate.
     * @param fitness raw objective score
     * @return true exactly when the score is minus the configured length
     */
    @Override public boolean isSolved(double fitness) { return fitness == -length; }

    /**
     * Checks the list shape and rejects null elements without validating the element type or any domain-specific constraints.
     * @param solution vector to validate
     * @param expected required number of elements
     * @throws IllegalArgumentException for null list, incorrect length or null element
     */
    static void requireLength(List<?> solution, int expected) {
        if (solution == null || solution.size() != expected || solution.stream().anyMatch(Objects::isNull)) {
            throw new IllegalArgumentException("Solution length must be " + expected + ".");
        }
    }
}
