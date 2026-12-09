package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.representation.IntegerAssignment;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Immutable bounded-integer adapter for four-color graph coloring. Scoring and random variation reuse the list-based GraphColoringProblem implementation; the typed domain checks exact length and exclusive bound. No independent feasibility repair is added.
 */
public final class IntegerAssignmentGraphColoringProblem implements OptimizationProblem<IntegerAssignment> {

    /**
     * Exclusive color identifier bound; legal colors are zero through three.
     */
    private static final int COLORS = 4;

    /**
     * List-based four-color graph coloring delegate, retaining its objective and stopping semantics.
     */
    private final GraphColoringProblem delegate;
    /**
     * Required number of assignment positions (vertices).
     */
    private final int vertices;

    /**
     * Constructs the delegated graph instance and records its vertex count.
     * @param vertices positive number of vertices
     * @param edges graph edges
     * @throws IllegalArgumentException for invalid graph
     */
    public IntegerAssignmentGraphColoringProblem(int vertices, List<GraphColoringProblem.Edge> edges) {
        this.delegate = new GraphColoringProblem(vertices, edges);
        this.vertices = vertices;
    }

    /**
     * Returns the delegate's display label.
     * @return catalog name
     */
    @Override public String name() { return delegate.name(); }
    /**
     * Uses the delegated minimization direction.
     * @return objective direction
     */
    @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
    /**
     * Delegates the score-at-most-four stopping predicate. It can accept a conflicting two-vertex coloring; inspect conflicts independently.
     * @param fitness raw score
     * @return delegated stopping decision
     */
    @Override public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }

    /**
     * Uses the delegate's random initializer and copies the resulting list into a typed assignment with exclusive bound COLORS.
     * @param random nonnull caller-owned random source
     * @return immutable assignment
     */
    @Override
    public IntegerAssignment randomSolution(Random random) {
        Objects.requireNonNull(random, "Run random must not be null.");
        return IntegerAssignment.copyOf(COLORS, delegate.randomSolution(random));
    }

    /**
     * Checks the typed domain, then evaluates its list form without modifying it.
     * @param solution nonnull valid assignment
     * @return delegated penalized score
     */
    @Override
    public double evaluate(IntegerAssignment solution) {
        validate(solution);
        return delegate.evaluate(solution.toList());
    }

    /**
     * Checks both typed parents and the random source, then delegates per-position crossover and converts back to the same typed domain.
     * @param first valid first parent
     * @param second valid second parent
     * @param random nonnull caller-owned random source
     * @return immutable child
     */
    @Override
    public IntegerAssignment crossover(IntegerAssignment first, IntegerAssignment second, Random random) {
        validate(first);
        validate(second);
        Objects.requireNonNull(random, "Run random must not be null.");
        return IntegerAssignment.copyOf(COLORS, delegate.crossover(first.toList(), second.toList(), random));
    }

    /**
     * Checks the typed domain and a finite rate in [0, 1], delegates bounded per-position mutation, then copies the result.
     * @param solution valid candidate
     * @param mutationRate per-position probability
     * @param random nonnull caller-owned random source
     * @return immutable result
     * @throws IllegalArgumentException for invalid domain or rate
     */
    @Override
    public IntegerAssignment mutate(IntegerAssignment solution, double mutationRate, Random random) {
        validate(solution);
        Objects.requireNonNull(random, "Run random must not be null.");
        if (!Double.isFinite(mutationRate) || mutationRate < 0 || mutationRate > 1) {
            throw new IllegalArgumentException("Mutation rate must be finite and in [0, 1].");
        }
        return IntegerAssignment.copyOf(COLORS, delegate.mutate(solution.toList(), mutationRate, random));
    }

    /**
     * Checks nonnull assignment, exact length vertices, and exclusive bound COLORS. Domain membership is not feasibility.
     * @param assignment candidate
     * @throws NullPointerException for null
     * @throws IllegalArgumentException for wrong length or bound
     */
    private void validate(IntegerAssignment assignment) {
        Objects.requireNonNull(assignment, "Assignment must not be null.");
        if (assignment.size() != vertices || assignment.upperBoundExclusive() != COLORS) {
            throw new IllegalArgumentException("Assignment must assign one of four colors to every vertex.");
        }
    }
}
