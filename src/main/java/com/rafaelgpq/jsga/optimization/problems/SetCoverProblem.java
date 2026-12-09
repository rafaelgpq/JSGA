package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Weighted set cover over a finite integer universe. One Boolean selects each available subset; the objective adds selected costs and a penalty per uncovered element. Initialization and variation may produce incomplete covers, and construction does not require the union of all subsets to cover the universe.
 */
public final class SetCoverProblem implements OptimizationProblem<List<Boolean>> {

    /**
     * Positive number of universe elements, indexed from zero.
     */
    private final int universeSize;
    /**
     * Private copy of the outer subset list and each inner list; duplicates within a subset are allowed.
     */
    private final List<List<Integer>> sets;
    /**
     * Private copy of the positive finite cost associated with each subset.
     */
    private final double[] costs;
    /**
     * Sum of all subset costs plus one, charged for each uncovered universe element.
     */
    private final double uncoveredPenalty;

    /**
     * Validates a positive universe size, nonempty nonnull subsets of legal indices, and one positive finite cost per subset. Copies the lists and costs, rejecting nonfinite total cost.
     * @param universeSize number of universe elements
     * @param sets available nonempty subsets
     * @param costs corresponding costs
     * @throws IllegalArgumentException for invalid dimensions, indices or costs
     */
    public SetCoverProblem(int universeSize, List<List<Integer>> sets, double[] costs) {
        if (universeSize <= 0 || sets == null || sets.isEmpty() || costs == null
                || costs.length != sets.size()) {
            throw new IllegalArgumentException("Set-cover universe, subsets, and costs are invalid.");
        }
        this.universeSize = universeSize;
        List<List<Integer>> copiedSets = new ArrayList<>(sets.size());
        for (List<Integer> subset : sets) {
            if (subset == null) throw new IllegalArgumentException("Cover subsets must not be null.");
            copiedSets.add(new ArrayList<>(subset));
        }
        this.sets = List.copyOf(copiedSets);
        this.costs = costs.clone();
        double totalCost = 0.0;
        for (int i = 0; i < this.sets.size(); i++) {
            if (this.sets.get(i).isEmpty() || this.sets.get(i).stream()
                    .anyMatch(element -> element == null || element < 0 || element >= universeSize)) {
                throw new IllegalArgumentException("Each subset must contain valid universe elements.");
            }
            if (!Double.isFinite(this.costs[i]) || this.costs[i] <= 0.0) {
                throw new IllegalArgumentException("Set costs must be positive and finite.");
            }
            totalCost += this.costs[i];
        }
        if (!Double.isFinite(totalCost)) {
            throw new IllegalArgumentException("Total set-cover cost must be finite.");
        }
        this.uncoveredPenalty = totalCost + 1.0;
    }

    /**
     * Returns the catalog display name, Set Cover.
     * @return stable display label
     */
    @Override public String name() { return "Set Cover"; }
    /**
     * Initializes one selection bit per subset independently with one Boolean draw per locus.
     * @param random caller-owned random source
     * @return unmodifiable bit vector; feasibility is not enforced by initialization
     */
    @Override public List<Boolean> randomSolution(Random random) {
        return OptimizationUtils.randomBits(sets.size(), random);
    }

    /**
     * Accumulates selected subset costs and marks covered elements in a Boolean array. Adds uncoveredPenalty once for each element absent from the union of selected subsets. Repeated occurrences of an element do not change coverage.
     * @param selected Boolean vector indexed by subset
     * @return total penalized cost, potentially nonfinite on arithmetic overflow
     * @throws IllegalArgumentException for invalid vector shape
     */
    @Override
    public double evaluate(List<Boolean> selected) {
        OneMaxProblem.requireLength(selected, sets.size());
        boolean[] covered = new boolean[universeSize];
        double cost = 0.0;
        for (int i = 0; i < selected.size(); i++) {
            if (selected.get(i)) {
                cost += costs[i];
                for (int element : sets.get(i)) covered[element] = true;
            }
        }
        for (boolean present : covered) if (!present) cost += uncoveredPenalty;
        return cost;
    }

    /**
     * Validates both subset-selection vectors and selects each child bit independently from one of the parents using a Boolean draw.
     * @param first first valid parent
     * @param second second valid parent
     * @param random caller-owned random source
     * @return unmodifiable child; neither parent is modified
     */
    @Override public List<Boolean> crossover(List<Boolean> first, List<Boolean> second, Random random) {
        OneMaxProblem.requireLength(first, sets.size());
        OneMaxProblem.requireLength(second, sets.size());
        return OptimizationUtils.uniformBits(first, second, random);
    }

    /**
     * Validates the subset-selection vector and flips each bit when a uniform draw is strictly below the rate; draws occur even at rate zero or one. No constraint repair is performed.
     * @param solution valid candidate
     * @param rate per-locus probability, expected in [0, 1] (not checked here)
     * @param random caller-owned random source
     * @return unmodifiable mutated vector
     */
    @Override public List<Boolean> mutate(List<Boolean> solution, double rate, Random random) {
        OneMaxProblem.requireLength(solution, sets.size());
        return OptimizationUtils.mutateBits(solution, rate, random);
    }
}
