package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.optimization.OptimizationUtils;

import java.util.List;
import java.util.Random;

/**
 * 0/1 knapsack: one Boolean per item, with the objective of maximizing selected value subject to a weight capacity. Minimizes negative selected value plus an excess-weight penalty. Variation does not guarantee feasibility; arithmetic uses long weights and double values.
 */
public final class KnapsackProblem implements OptimizationProblem<List<Boolean>> {

    /**
     * Private defensive copy of positive integer item weights in decision-vector order.
     */
    private final int[] weights;
    /**
     * Private defensive copy of positive finite item values in the same order.
     */
    private final double[] values;
    /**
     * Positive total weight capacity.
     */
    private final int capacity;
    /**
     * Total item value plus one, used as the penalty per unit of excess weight; floating-point rounding can affect the mathematical strictness of this penalty.
     */
    private final double infeasibilityPenalty;

    /**
     * Validates matching nonempty arrays, positive weights, positive finite values and positive capacity; copies both arrays. Rejects a nonfinite sum of values.
     * @param weights item weights
     * @param values item values
     * @param capacity maximum feasible total weight
     * @throws IllegalArgumentException for invalid arrays, capacity, entries or total value
     */
    public KnapsackProblem(int[] weights, double[] values, int capacity) {
        if (weights == null || values == null || weights.length == 0 || weights.length != values.length
                || capacity <= 0) {
            throw new IllegalArgumentException("Knapsack weights, values, and capacity are invalid.");
        }
        this.weights = weights.clone();
        this.values = values.clone();
        this.capacity = capacity;
        double totalValue = 0.0;
        for (int i = 0; i < weights.length; i++) {
            if (weights[i] <= 0 || !Double.isFinite(values[i]) || values[i] <= 0.0) {
                throw new IllegalArgumentException("Item weights and values must be positive and finite.");
            }
            totalValue += values[i];
        }
        if (!Double.isFinite(totalValue)) {
            throw new IllegalArgumentException("Total knapsack value must be finite.");
        }
        this.infeasibilityPenalty = totalValue + 1.0;
    }

    /**
     * Returns the catalog display name, 0/1 Knapsack.
     * @return stable display label
     */
    @Override public String name() { return "0/1 Knapsack"; }
    /**
     * Initializes one bit per item independently with one Boolean draw per locus.
     * @param random caller-owned random source
     * @return unmodifiable bit vector; feasibility is not enforced by initialization
     */
    @Override public List<Boolean> randomSolution(Random random) {
        return OptimizationUtils.randomBits(weights.length, random);
    }

    /**
     * Sums weights and values of selected items. Returns negative value when total weight is at most capacity; otherwise adds the penalty multiplied by excess weight. Does not repair or discard an overweight selection. Very large values can overflow the penalized score.
     * @param selected Boolean item-selection vector
     * @return penalized minimization objective
     * @throws IllegalArgumentException for invalid vector shape
     */
    @Override
    public double evaluate(List<Boolean> selected) {
        OneMaxProblem.requireLength(selected, weights.length);
        long totalWeight = 0L;
        double totalValue = 0.0;
        for (int i = 0; i < selected.size(); i++) {
            if (selected.get(i)) {
                totalWeight += weights[i];
                totalValue += values[i];
            }
        }
        return totalWeight <= capacity
                ? -totalValue
                : infeasibilityPenalty * (totalWeight - capacity) - totalValue;
    }

    /**
     * Validates both item-selection vectors and selects each child bit independently from one of the parents using a Boolean draw.
     * @param first first valid parent
     * @param second second valid parent
     * @param random caller-owned random source
     * @return unmodifiable child; neither parent is modified
     */
    @Override public List<Boolean> crossover(List<Boolean> first, List<Boolean> second, Random random) {
        OneMaxProblem.requireLength(first, weights.length);
        OneMaxProblem.requireLength(second, weights.length);
        return OptimizationUtils.uniformBits(first, second, random);
    }

    /**
     * Validates the item-selection vector and flips each bit when a uniform draw is strictly below the rate; draws occur even at rate zero or one. No constraint repair is performed.
     * @param solution valid candidate
     * @param rate per-locus probability, expected in [0, 1] (not checked here)
     * @param random caller-owned random source
     * @return unmodifiable mutated vector
     */
    @Override public List<Boolean> mutate(List<Boolean> solution, double rate, Random random) {
        OneMaxProblem.requireLength(solution, weights.length);
        return OptimizationUtils.mutateBits(solution, rate, random);
    }
}
