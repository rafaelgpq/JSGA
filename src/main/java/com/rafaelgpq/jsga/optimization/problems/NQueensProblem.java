package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.List;
import java.util.Random;

/**
 * N-Queens benchmark using a list permutation of row indices: position is column, value is row. This prevents row and column conflicts structurally. Minimizes the number of attacking diagonal pairs, with known optimum zero for the supported board sizes.
 */
public final class NQueensProblem implements OptimizationProblem<List<Integer>> {

    /**
     * Board side length and number of queens; at least four.
     */
    private final int size;

    /**
     * Constructs a board of the requested size.
     * @param size side length, at least four
     * @throws IllegalArgumentException for smaller sizes
     */
    public NQueensProblem(int size) {
        if (size < 4) throw new IllegalArgumentException("N-Queens size must be at least four.");
        this.size = size;
    }

    /**
     * Returns a label containing the board size.
     * @return size followed by -Queens
     */
    @Override public String name() { return size + "-Queens"; }
    /**
     * Shuffles the complete row-index range using the supplied stream.
     * @param random caller-owned random source
     * @return immutable row permutation
     */
    @Override public List<Integer> randomSolution(Random random) {
        return OptimizationUtils.randomPermutation(size, random);
    }

    /**
     * Visits each unordered pair of columns exactly once. Counts a conflict if absolute row difference equals column difference; zero denotes a nonattacking placement.
     * @param rows valid row permutation
     * @return number of attacking diagonal pairs, accumulated as an int
     * @throws IllegalArgumentException for invalid permutation
     */
    @Override
    public double evaluate(List<Integer> rows) {
        validate(rows);
        int conflicts = 0;
        for (int first = 0; first < size; first++) {
            for (int second = first + 1; second < size; second++) {
                if (Math.abs(rows.get(first) - rows.get(second)) == second - first) conflicts++;
            }
        }
        return conflicts;
    }

    /**
     * Validates both row permutations and delegates to list-based ordered crossover with inclusive cut indices.
     * @param first first row permutation
     * @param second second row permutation
     * @param random caller-owned random source
     * @return immutable child permutation
     */
    @Override public List<Integer> crossover(List<Integer> first, List<Integer> second, Random random) {
        validate(first);
        validate(second);
        return OptimizationUtils.orderedCrossover(first, second, random);
    }

    /**
     * Validates the permutation, then attempts a swap at each position according to the rate; a selected partner can be the same position.
     * @param rows valid row permutation
     * @param rate per-position swap probability, expected in [0, 1]
     * @param random caller-owned random source
     * @return immutable permutation
     */
    @Override public List<Integer> mutate(List<Integer> rows, double rate, Random random) {
        validate(rows);
        return OptimizationUtils.swapMutation(rows, rate, random);
    }

    /**
     * Recognizes a conflict-free score of exactly zero.
     * @param fitness raw conflict count
     * @return whether fitness is zero
     */
    @Override public boolean isSolved(double fitness) { return fitness == 0.0; }

    /**
     * Checks size, nonnull row indices in the board range and uniqueness.
     * @param rows proposed placement
     * @throws IllegalArgumentException for invalid permutation
     */
    private void validate(List<Integer> rows) {
        if (rows == null || rows.size() != size
                || rows.stream().anyMatch(row -> row == null || row < 0 || row >= size)
                || rows.stream().distinct().count() != size) {
            throw new IllegalArgumentException("N-Queens solution must be a permutation of board rows.");
        }
    }
}
