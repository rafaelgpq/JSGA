package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.representation.RealVector;
import java.util.Objects;
import java.util.Random;

/**
 * Immutable RealVector adapter for neural network weight optimization. Reuses NeuralNetworkWeightProblem for scoring and variation; checks caller references and mutation rate, and copies outputs into finite typed vectors.
 */
public final class RealVectorNeuralNetworkProblem implements OptimizationProblem<RealVector> {
    /**
     * List-based neural network weight implementation.
     */
    private final NeuralNetworkWeightProblem delegate;

    /**
     * Constructs the delegated network and validates the training data and topology.
     * @param inputs sample matrix
     * @param targets target matrix
     * @param hiddenCount positive hidden width
     * @throws IllegalArgumentException for invalid training data or topology
     */
    public RealVectorNeuralNetworkProblem(double[][] inputs, double[][] targets, int hiddenCount) {
        delegate = new NeuralNetworkWeightProblem(inputs, targets, hiddenCount);
    }

    /**
     * Returns the delegate's display name.
     * @return catalog label
     */
    @Override public String name() { return delegate.name(); }
    /**
     * Preserves the delegate's minimization direction.
     * @return objective direction
     */
    @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
    /**
     * The delegated default stopping predicate never reports solved.
     * @param fitness raw objective
     * @return delegated stopping decision
     */
    @Override public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }

    /**
     * Delegates random initialization and copies the list into a typed real vector.
     * @param random nonnull caller-owned random source
     * @return immutable initial vector
     */
    @Override public RealVector randomSolution(Random random) {
        Objects.requireNonNull(random, "Run random must not be null.");
        return RealVector.copyOf(delegate.randomSolution(random));
    }

    /**
     * Converts a nonnull typed vector to a list and delegates scoring.
     * @param solution valid vector
     * @return delegated mean squared training error
     */
    @Override public double evaluate(RealVector solution) {
        return delegate.evaluate(Objects.requireNonNull(solution, "Solution must not be null.").toList());
    }

    /**
     * Validates nonnull parents and stream, delegates coordinate blending, and converts the result to an immutable real vector.
     * @param first valid first parent
     * @param second valid second parent
     * @param random nonnull caller-owned random source
     * @return immutable offspring
     */
    @Override public RealVector crossover(RealVector first, RealVector second, Random random) {
        Objects.requireNonNull(first, "First parent must not be null.");
        Objects.requireNonNull(second, "Second parent must not be null.");
        Objects.requireNonNull(random, "Run random must not be null.");
        return RealVector.copyOf(delegate.crossover(first.toList(), second.toList(), random));
    }

    /**
     * Validates nonnull candidate and stream and finite probability in [0, 1], delegates mutation, and converts the result to an immutable real vector.
     * @param solution valid vector
     * @param mutationRate per-coordinate probability
     * @param random caller-owned random source
     * @return immutable mutated vector
     * @throws IllegalArgumentException for invalid rate or vector
     */
    @Override public RealVector mutate(RealVector solution, double mutationRate, Random random) {
        Objects.requireNonNull(solution, "Solution must not be null.");
        Objects.requireNonNull(random, "Run random must not be null.");
        if (!Double.isFinite(mutationRate) || mutationRate < 0 || mutationRate > 1) {
            throw new IllegalArgumentException("Mutation rate must be finite and in [0, 1].");
        }
        return RealVector.copyOf(delegate.mutate(solution.toList(), mutationRate, random));
    }
}
