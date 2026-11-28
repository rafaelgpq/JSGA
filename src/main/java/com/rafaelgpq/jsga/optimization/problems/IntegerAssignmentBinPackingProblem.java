package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.representation.IntegerAssignment;
import java.util.Objects;
import java.util.Random;

/**
 * Opt-in typed adapter for {@link BinPackingProblem} over immutable {@link IntegerAssignment} values.
 * Every objective, initialization and variation computation is delegated to the legacy consumer, so the
 * RNG order and objective arithmetic are identical. Typed values must have one bin choice per item, with
 * the exclusive bound equal to the item count. Null values and RNGs, and mutation rates that are
 * nonfinite or outside [0,1], are rejected before any random draw. Legacy list APIs keep their direct
 * behavior.
 */
public final class IntegerAssignmentBinPackingProblem implements OptimizationProblem<IntegerAssignment> {

    private final BinPackingProblem delegate;
    private final int itemCount;

    public IntegerAssignmentBinPackingProblem(int[] weights, int capacity) {
        this.delegate = new BinPackingProblem(weights, capacity);
        this.itemCount = weights.length;
    }

    @Override public String name() { return delegate.name(); }
    @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
    @Override public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }

    @Override
    public IntegerAssignment randomSolution(Random random) {
        Objects.requireNonNull(random, "Run random must not be null.");
        return IntegerAssignment.copyOf(itemCount, delegate.randomSolution(random));
    }

    @Override
    public double evaluate(IntegerAssignment solution) {
        validate(solution);
        return delegate.evaluate(solution.toList());
    }

    @Override
    public IntegerAssignment crossover(IntegerAssignment first, IntegerAssignment second, Random random) {
        validate(first);
        validate(second);
        Objects.requireNonNull(random, "Run random must not be null.");
        return IntegerAssignment.copyOf(itemCount, delegate.crossover(first.toList(), second.toList(), random));
    }

    @Override
    public IntegerAssignment mutate(IntegerAssignment solution, double mutationRate, Random random) {
        validate(solution);
        Objects.requireNonNull(random, "Run random must not be null.");
        if (!Double.isFinite(mutationRate) || mutationRate < 0 || mutationRate > 1) {
            throw new IllegalArgumentException("Mutation rate must be finite and in [0, 1].");
        }
        return IntegerAssignment.copyOf(itemCount, delegate.mutate(solution.toList(), mutationRate, random));
    }

    private void validate(IntegerAssignment assignment) {
        Objects.requireNonNull(assignment, "Assignment must not be null.");
        if (assignment.size() != itemCount || assignment.upperBoundExclusive() != itemCount) {
            throw new IllegalArgumentException("Assignment must select a bin for every item.");
        }
    }
}
