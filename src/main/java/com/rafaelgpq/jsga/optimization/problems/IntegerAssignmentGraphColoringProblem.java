package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.representation.IntegerAssignment;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Opt-in typed adapter for {@link GraphColoringProblem} over immutable {@link IntegerAssignment} values.
 * Every objective, initialization and variation computation is delegated to the legacy consumer, so the
 * RNG order and objective arithmetic are identical. Typed values must have one color (bound four) per
 * vertex. Null values and RNGs, and mutation rates that are nonfinite or outside [0,1], are rejected before
 * any random draw. Legacy list APIs keep their direct behavior.
 */
public final class IntegerAssignmentGraphColoringProblem implements OptimizationProblem<IntegerAssignment> {

    private static final int COLORS = 4;

    private final GraphColoringProblem delegate;
    private final int vertices;

    public IntegerAssignmentGraphColoringProblem(int vertices, List<GraphColoringProblem.Edge> edges) {
        this.delegate = new GraphColoringProblem(vertices, edges);
        this.vertices = vertices;
    }

    @Override public String name() { return delegate.name(); }
    @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
    @Override public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }

    @Override
    public IntegerAssignment randomSolution(Random random) {
        Objects.requireNonNull(random, "Run random must not be null.");
        return IntegerAssignment.copyOf(COLORS, delegate.randomSolution(random));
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
        return IntegerAssignment.copyOf(COLORS, delegate.crossover(first.toList(), second.toList(), random));
    }

    @Override
    public IntegerAssignment mutate(IntegerAssignment solution, double mutationRate, Random random) {
        validate(solution);
        Objects.requireNonNull(random, "Run random must not be null.");
        if (!Double.isFinite(mutationRate) || mutationRate < 0 || mutationRate > 1) {
            throw new IllegalArgumentException("Mutation rate must be finite and in [0, 1].");
        }
        return IntegerAssignment.copyOf(COLORS, delegate.mutate(solution.toList(), mutationRate, random));
    }

    private void validate(IntegerAssignment assignment) {
        Objects.requireNonNull(assignment, "Assignment must not be null.");
        if (assignment.size() != vertices || assignment.upperBoundExclusive() != COLORS) {
            throw new IllegalArgumentException("Assignment must assign one of four colors to every vertex.");
        }
    }
}
