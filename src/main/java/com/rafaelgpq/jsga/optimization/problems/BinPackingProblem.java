package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;

import java.util.List;
import java.util.Random;

/**
 * One-dimensional bin packing using a list of bin assignments, with at most one available bin per item. Minimizes used bins plus (item count + 1) times total capacity overflow. The volume lower bound is sufficient to certify optimality when attained by a feasible assignment, but may be unattainable.
 */
public final class BinPackingProblem implements OptimizationProblem<List<Integer>> {

    /**
     * Private defensive copy of positive item weights; every item fits an empty bin.
     */
    private final int[] weights;
    /**
     * Positive capacity shared by every bin.
     */
    private final int capacity;
    /**
     * Ceiling of total item weight divided by capacity, a lower bound on the number of feasible bins.
     */
    private final int lowerBound;

    /**
     * Validates nonempty positive weights and capacity and requires each individual weight to fit. Copies the weights and computes the volume lower bound using long arithmetic.
     * @param weights item weights
     * @param capacity capacity of each bin
     * @throws IllegalArgumentException for invalid weights or capacity
     */
    public BinPackingProblem(int[] weights, int capacity) {
        if (weights == null || weights.length == 0 || capacity <= 0) {
            throw new IllegalArgumentException("Bin-packing items and capacity are invalid.");
        }
        this.weights = weights.clone();
        this.capacity = capacity;
        long totalWeight = 0;
        for (int weight : weights) {
            if (weight <= 0 || weight > capacity) {
                throw new IllegalArgumentException("Every item weight must fit a bin and be positive.");
            }
            totalWeight += weight;
        }
        this.lowerBound = (int) ((totalWeight + capacity - 1L) / capacity);
    }

    /**
     * Returns the catalog display name, Bin Packing.
     * @return stable display label
     */
    @Override public String name() { return "Bin Packing"; }

    /**
     * Samples a legal identifier independently for each item from the available bin indices; repeated identifiers are allowed.
     * @param random caller-owned random source
     * @return immutable assignment; feasibility is not guaranteed
     */
    @Override
    public List<Integer> randomSolution(Random random) {
        return IntegerAssignmentOperators.randomAssignment(weights.length, weights.length, random);
    }

    /**
     * Accumulates long loads for all bin identifiers, counts nonempty bins and sums positive load excesses. Returns used bins plus (item count + 1) times overflow. A score at the volume lower bound certifies a feasible optimal packing.
     * @param assignment one legal bin identifier per item
     * @return penalized minimization score
     * @throws IllegalArgumentException for invalid assignment
     */
    @Override
    public double evaluate(List<Integer> assignment) {
        validate(assignment);
        long[] loads = new long[weights.length];
        boolean[] used = new boolean[weights.length];
        int binsUsed = 0;
        long overflow = 0;
        for (int i = 0; i < weights.length; i++) {
            int bin = assignment.get(i);
            if (!used[bin]) {
                used[bin] = true;
                binsUsed++;
            }
            loads[bin] += weights[i];
        }
        for (long load : loads) overflow += Math.max(0L, load - capacity);
        return binsUsed + (weights.length + 1.0) * overflow;
    }

    /**
     * Validates both bin assignments and takes each child identifier from one of the parents.
     * @param first valid first assignment
     * @param second valid second assignment
     * @param random caller-owned random source
     * @return immutable child with unchanged parents
     */
    @Override
    public List<Integer> crossover(List<Integer> first, List<Integer> second, Random random) {
        validate(first);
        validate(second);
        return IntegerAssignmentOperators.uniformCrossover(first, second, random);
    }

    /**
     * Validates the bin assignment and delegates to bounded per-position mutation. A replacement identifier may equal the old one; no feasibility repair is performed.
     * @param assignment valid candidate
     * @param rate per-position mutation probability
     * @param random caller-owned random source
     * @return immutable mutated assignment
     */
    @Override
    public List<Integer> mutate(List<Integer> assignment, double rate, Random random) {
        validate(assignment);
        return IntegerAssignmentOperators.perPositionMutation(assignment, weights.length, rate, random);
    }

    /**
     * Recognizes exact equality to the volume lower bound. The bound is not guaranteed attainable, even for valid instances.
     * @param fitness raw packing score
     * @return true if the lower-bound score is attained
     */
    @Override public boolean isSolved(double fitness) { return fitness == lowerBound; }

    /**
     * Checks that each item has a nonnull bin identifier from zero through item count minus one. Does not check load feasibility.
     * @param assignment candidate
     * @throws IllegalArgumentException for invalid shape or identifier
     */
    private void validate(List<Integer> assignment) {
        if (assignment == null || assignment.size() != weights.length
                || assignment.stream().anyMatch(bin -> bin == null || bin < 0 || bin >= weights.length)) {
            throw new IllegalArgumentException("Bin assignment must select a valid bin for every item.");
        }
    }
}
