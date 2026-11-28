package com.rafaelgpq.jsga.optimization.problems;

import com.rafaelgpq.jsga.optimization.ObjectiveDirection;
import com.rafaelgpq.jsga.optimization.OptimizationProblem;
import com.rafaelgpq.jsga.representation.RealVector;
import java.util.Objects;
import java.util.Random;

/**
 * Opt-in finite-vector adapter for the existing neural-network weight consumer.
 * Delegates copied training data, flat weight layout, objective and variation to
 * the unchanged list implementation. Finite evaluator weights are not restricted
 * to the narrower initialization interval or the mutation projection interval.
 *
 * <p>Randomized methods require the supplied run RNG. Mutation rate is finite in
 * [0,1]; zero still draws all legacy gates and projects weights to [-5,5]. The
 * adapter adds no independent optimizer, cache, solved predicate or hidden RNG.
 */
public final class RealVectorNeuralNetworkProblem implements OptimizationProblem<RealVector> {
    private final NeuralNetworkWeightProblem delegate;

    public RealVectorNeuralNetworkProblem(double[][] inputs, double[][] targets, int hiddenCount) {
        delegate = new NeuralNetworkWeightProblem(inputs, targets, hiddenCount);
    }

    @Override public String name() { return delegate.name(); }
    @Override public ObjectiveDirection objectiveDirection() { return delegate.objectiveDirection(); }
    @Override public boolean isSolved(double fitness) { return delegate.isSolved(fitness); }

    @Override public RealVector randomSolution(Random random) {
        Objects.requireNonNull(random, "Run random must not be null.");
        return RealVector.copyOf(delegate.randomSolution(random));
    }

    @Override public double evaluate(RealVector solution) {
        return delegate.evaluate(Objects.requireNonNull(solution, "Solution must not be null.").toList());
    }

    @Override public RealVector crossover(RealVector first, RealVector second, Random random) {
        Objects.requireNonNull(first, "First parent must not be null.");
        Objects.requireNonNull(second, "Second parent must not be null.");
        Objects.requireNonNull(random, "Run random must not be null.");
        return RealVector.copyOf(delegate.crossover(first.toList(), second.toList(), random));
    }

    @Override public RealVector mutate(RealVector solution, double mutationRate, Random random) {
        Objects.requireNonNull(solution, "Solution must not be null.");
        Objects.requireNonNull(random, "Run random must not be null.");
        if (!Double.isFinite(mutationRate) || mutationRate < 0 || mutationRate > 1) {
            throw new IllegalArgumentException("Mutation rate must be finite and in [0, 1].");
        }
        return RealVector.copyOf(delegate.mutate(solution.toList(), mutationRate, random));
    }
}
